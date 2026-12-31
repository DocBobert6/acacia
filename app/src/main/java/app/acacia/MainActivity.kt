package app.acacia

import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.Bundle
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import org.wpewebkit.wpeview.WPEChromeClient
import org.wpewebkit.wpeview.WPEView
import org.wpewebkit.wpeview.WPEViewClient

/**
 * Build 1 — engine proof. One WPE page, floating Otto-frost address pill,
 * back/forward/reload. Tabs, blocking, player and the rest arrive per
 * BUILD-PLAN.md; nothing here assumes fork APIs (Maven wpeview 0.3.3,
 * WPE WebKit 2.50.6, old WPEView API surface).
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val startUrl = intent?.dataString ?: Address.HOME_URL
        setContent { BrowserScreen(startUrl) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val url = intent.dataString ?: return
        EngineHolder.view?.loadUrl(url)
    }
}

/** Single-page holder for Build 1; replaced by the tab model in Build 3. */
object EngineHolder {
    var view: AcaciaWPEView? = null
}

/**
 * WPEView with the shell-side input fixes for the old Maven engine
 * (0.3.3 / WPE 2.50.6; upstream fixed the autofocus keyboard in 2.54,
 * which the Build 2 fork brings):
 *
 * 1. No keyboard at launch. The engine shows the IME whenever a page
 *    element gains focus, including programmatic autofocus (Wikipedia's
 *    portal search box), via onInputMethodContextIn -> requestFocus ->
 *    showSoftInput. Denying focus until the user has actually touched
 *    the page stops that chain; a real tap on a page field sets the
 *    flag first (dispatchTouchEvent runs before the focus change), so
 *    tap-to-type still raises the keyboard. Reset on each navigation
 *    so an autofocus field on the next page stays quiet too.
 *
 * 2. Touch-cancel forwarding. The engine's PageSurfaceView only
 *    forwards DOWN/MOVE/UP and drops ACTION_CANCEL, so a cancelled
 *    gesture (keyboard-dismiss swipe, system gesture) leaves the
 *    engine's touch sequence dangling and later touches/scrolls die.
 *    Translate CANCEL to UP so the sequence always terminates.
 */
class AcaciaWPEView(context: Context) : WPEView(context) {

    /** True once the user has touched the page since the last load. */
    var userTouchedPage: Boolean = false

    override fun requestFocus(direction: Int, previouslyFocusedRect: Rect?): Boolean {
        if (!userTouchedPage) return false
        return super.requestFocus(direction, previouslyFocusedRect)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                userTouchedPage = true
                if (!hasFocus()) requestFocus()
            }
            MotionEvent.ACTION_CANCEL -> {
                val up = MotionEvent.obtain(ev)
                up.action = MotionEvent.ACTION_UP
                val handled = super.dispatchTouchEvent(up)
                up.recycle()
                return handled
            }
        }
        return super.dispatchTouchEvent(ev)
    }
}

@Composable
private fun BrowserScreen(startUrl: String) {
    val palette = if (isSystemInDarkTheme()) DarkPalette else LightPalette
    var currentUrl by remember { mutableStateOf(startUrl) }
    var progress by remember { mutableIntStateOf(0) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var engineFailed by remember { mutableStateOf(false) }

    BackHandler(enabled = canGoBack) { EngineHolder.view?.goBack() }

    Box(
        Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        if (engineFailed) {
            EngineFailure(palette)
        } else {
            AndroidView(
                // Page sits below the status bar (mockup spec); the frost
                // pill still floats over the page at the bottom.
                modifier = Modifier.fillMaxSize().statusBarsPadding(),
                factory = { context ->
                    try {
                        AcaciaWPEView(context).also { view ->
                            EngineHolder.view = view
                            view.setWPEViewClient(object : WPEViewClient() {
                                override fun onPageStarted(v: WPEView, url: String) {
                                    // New page: programmatic focus must not
                                    // raise the keyboard (see AcaciaWPEView).
                                    view.userTouchedPage = false
                                    currentUrl = url
                                }

                                override fun onPageFinished(v: WPEView, url: String) {
                                    // Old-API ceiling: WPESettings exposes no
                                    // meta-viewport switch, and WPE lays out
                                    // at desktop width ignoring the page's
                                    // viewport meta. Interim shell fix until
                                    // the Build 2 fork exposes the setting:
                                    // set a device-width viewport in-page.
                                    v.evaluateJavascript(
                                        if (view.userTouchedPage) VIEWPORT_JS
                                        else VIEWPORT_AND_BLUR_JS,
                                        null,
                                    )
                                    currentUrl = url
                                    canGoBack = v.canGoBack()
                                    canGoForward = v.canGoForward()
                                }
                            })
                            view.setWPEChromeClient(object : WPEChromeClient {
                                override fun onProgressChanged(v: WPEView, p: Int) {
                                    progress = p
                                    canGoBack = v.canGoBack()
                                    canGoForward = v.canGoForward()
                                }
                            })
                            view.loadUrl(startUrl)
                        }
                    } catch (t: Throwable) {
                        // Native engine unavailable (e.g. Robolectric startup
                        // gate, wrong ABI). Show it plainly, never crash.
                        engineFailed = true
                        android.widget.FrameLayout(context)
                    }
                },
            )
        }

        if (progress in 1..99) {
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .fillMaxWidth(progress / 100f)
                    .height(2.dp)
                    .background(palette.systemBlue)
            )
        }

        AddressPill(
            palette = palette,
            currentUrl = currentUrl,
            canGoBack = canGoBack,
            canGoForward = canGoForward,
            loading = progress in 1..99,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                // Pill rides above the keyboard while editing (Safari
                // behaviour). Union of IME + navigation bars: whichever
                // is taller wins, so no double-padding when the keyboard
                // (which already spans the nav-bar area) is up, and the
                // animated IME inset carries the pill smoothly both ways.
                // Status-bar padding lives on the page container only.
                .windowInsetsPadding(
                    WindowInsets.navigationBars.union(WindowInsets.ime)
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun EngineFailure(palette: BrowserPalette) {
    Box(Modifier.fillMaxSize().statusBarsPadding(), contentAlignment = Alignment.Center) {
        Text(
            text = "WPE engine unavailable on this device",
            color = palette.secondaryLabel,
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(32.dp),
        )
    }
}

@Composable
private fun AddressPill(
    palette: BrowserPalette,
    currentUrl: String,
    canGoBack: Boolean,
    canGoForward: Boolean,
    loading: Boolean,
    modifier: Modifier = Modifier,
) {
    var editing by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf(TextFieldValue("")) }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    // Root cause of the alpha.1 tap failure: onFocusChanged fired
    // isFocused=false on first composition, before the focus request
    // landed, and flipped editing straight back off. Only a focus loss
    // AFTER focus was gained may end editing now.
    var hadFocus by remember { mutableStateOf(false) }
    LaunchedEffect(editing) {
        if (editing) {
            focusRequester.requestFocus()
            keyboard?.show()
        } else {
            hadFocus = false
            keyboard?.hide()
        }
    }
    BackHandler(enabled = editing) { editing = false }
    val shape = RoundedCornerShape(26.dp)

    Row(
        modifier
            .fillMaxWidth()
            .shadow(12.dp, shape)
            .clip(shape)
            .background(palette.frost)
            .border(0.5.dp, palette.frostEdge, shape)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PillButton("‹", "Back", palette, enabled = canGoBack) {
            EngineHolder.view?.goBack()
        }
        PillButton("›", "Forward", palette, enabled = canGoForward) {
            EngineHolder.view?.goForward()
        }
        Box(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(palette.groupedBackground.copy(alpha = 0.65f))
                .clickable(enabled = !editing) {
                    draft = TextFieldValue(
                        currentUrl,
                        selection = TextRange(0, currentUrl.length),
                    )
                    editing = true
                }
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .semantics { contentDescription = "Address" },
        ) {
            if (editing) {
                BasicTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    singleLine = true,
                    textStyle = TextStyle(color = palette.label, fontSize = 16.sp),
                    cursorBrush = SolidColor(palette.systemBlue),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Go,
                    ),
                    keyboardActions = KeyboardActions(
                        onGo = {
                            EngineHolder.view?.loadUrl(Address.normalize(draft.text))
                            editing = false
                            focusManager.clearFocus()
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged {
                            if (it.isFocused) hadFocus = true
                            else if (hadFocus) editing = false
                        },
                )
            } else {
                Text(
                    text = Address.displayHost(currentUrl),
                    color = palette.label,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        PillButton(
            glyph = if (loading) "✕" else "↻",
            label = if (loading) "Stop" else "Reload",
            palette = palette,
            enabled = true,
        ) {
            if (loading) EngineHolder.view?.stopLoading()
            else EngineHolder.view?.reload()
        }
    }
}

@Composable
private fun PillButton(
    glyph: String,
    label: String,
    palette: BrowserPalette,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .alpha(if (enabled) 1f else 0.3f)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(text = glyph, color = palette.systemBlue, fontSize = 22.sp)
    }
}

/** Interim device-width viewport (see onPageFinished). Idempotent. */
private const val VIEWPORT_JS =
    "(function(){var m=document.querySelector('meta[name=viewport]');" +
        "if(!m){m=document.createElement('meta');m.name='viewport';" +
        "document.head.appendChild(m);}" +
        "m.content='width=device-width, initial-scale=1';})()"

/**
 * Viewport shim plus autofocus release. If the page focused an editable
 * element by itself (autofocus), blur it: the keyboard stays down, and
 * a later real tap on that field is a genuine focus change, which is
 * what makes the engine raise the keyboard then. Only run when the
 * user has not touched the page yet, so real typing focus is kept.
 */
private const val VIEWPORT_AND_BLUR_JS =
    VIEWPORT_JS + ";" +
        "(function(){var a=document.activeElement;" +
        "if(a&&a!==document.body&&a.blur)a.blur();})()"
