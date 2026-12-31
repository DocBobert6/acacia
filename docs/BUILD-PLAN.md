# Acacia — Full Build Plan

**Authorised:** 2026-12-31 by Robert: "Everything is perfect. Draft the full build plan, bundling
things where it's logical and safe to do so. Audit the plan, make sure that it's good and solid,
and then tell me how many phases and builds exactly, and begin building."
**Mockup spec:** artifact `acacia-mockup`, judged "perfect" including the player state.
Visual parity with the mockup is spec.
**Blocking design:** `~/workspace/your_files/acacia-adblock-research/REPORT.md` (2026-12-31).

## Exact count

**6 phases, 18 builds.** Engine-risk items are deliberately unbundled; shell/UI items that share
surfaces and gates are bundled. Every build is device-gated on Robert's Pixel 10a, one gate step
at a time; nothing is proven until his device confirms it. A red CI run stops the line: fix,
verify green, then push anything new.

## Judgment defaults (flagged; Robert can overrule any of these)

1. Working name / repo: **acacia** — placeholder only. Robert, 2026-12-31: "We need a name
   before the builds." Repo creation and package ID are **held** until he picks the name;
   candidates are being screened with him. Local scaffold uses the placeholder so the rename
   is a mechanical swap before first push.
2. Package ID: **`app.acacia`** (placeholder, same hold).
3. **Private** GitHub repo under DocBobert6 initially. Code kept GPL-3.0-compatible so a public
   GPL-3.0 release stays open; the public-vs-private decision is still Robert's (see §Decisions owed).
4. Permanent signing key generated once, stored as a CI secret, with a verified backup outside
   the repo (workspace keystore backup, same pattern as other apps). Same key for every build so
   installs upgrade in place.
5. Version scheme: `0.1.0-alpha.N` / versionCode N, one alpha per build, until Phase 5.
6. arm64 only (Robert's Pixel 10a); split APKs only if it ever goes public.
7. Build 1 uses the published Maven `org.wpewebkit.wpeview:wpeview:0.3.3` (WPE WebKit 2.50.6)
   to prove the engine on device fast; Build 2 replaces it with our source-built fork tracking
   current WPE (2.54.6 stable at plan time). Rationale in §CI strategy.

## Settled decisions this plan is audited against

- Engine: WPE Android (Igalia wpe-android, LGPL-2.1, `org.wpewebkit.wpeview.WebView`, arm64).
  **Fork is mandatory** — no UserContentManager / UserContentFilterStore / user-script Java/JNI API.
- Material: **Otto blur glass/frost, not Liquid Glass.** Palette: actual Safari iOS 27, light+dark,
  systemBlue `#0088FF`/`#0091FF`, red `#FF383C`/`#FF4245`, orange `#FF8D28`/`#FF9230`,
  purple `#CB30E0`/`#DB34F2`, teal `#00C3D0`/`#00D2E0`; backgrounds white/`#F2F2F7` light,
  black/`#1C1C1E`/`#2C2C2E` dark. Inter variable substitutes SF Pro; no Apple assets/fonts/symbols
  ever; original glyphs.
- Blocking: four layers (native content filters sharded <150k with exceptions repeated per shard;
  document-start isolated scriptlet runtime; narrow native hooks `$redirect`/`$removeparam`/`$csp`/
  CNAME/exact reporting; ITP + strict popup policy, one foreground tab per genuine gesture, no
  popunders). Defaults uBO + EasyList + EasyPrivacy + AdGuard sets, annoyances opt-in, no
  acceptable ads ever. Converter: wblock-engine evaluated first, adblock-rust fallback. Nothing
  silently dropped. No Pioneer-parity claim until measured on the Pixel.
- Player: Bare Browser-style takeover (injected script hides site controls, fullscreens the same
  `<video>`, native chrome over it; **no media picker**, no re-streaming), iOS 27 AVKit layout in
  Otto frost, Fit/Fill/Stretch/Crop + pinch zoom 1–3x + pan + double-tap reset. Cross-origin
  iframe needs per-frame injection from the fork. Widevine DRM does not play in WPE — honest ceiling.
- Elastic rubber-banding in the engine scrolling stack, never SurfaceView translation
  (honest-or-not-at-all). Fonts: `-apple-system`/`system-ui` mapped to Inter via fontconfig.
  Form controls: Safari/HIGDroid render theme + native wheel pickers for date/time/color/select.
- Standing rules: research fixes before building; device gates one step at a time; dex
  255-register guard + Robolectric startup gate in CI permanently; APK filenames end `.apk`;
  release notes use vague Bug fixes/Maintenance rollups; bundle only where logical and safe,
  never bundle un-ordered scope.

## Phases and builds

### Phase 0 — Engine proof (builds 1–2, unbundled: highest risk first)

**Build 1 — Maven engine proof.** Private repo, CI (unit tests, Robolectric startup gate, dex
255-register guard, signed release APK as Actions artifact + GitHub release), minimal app: one
WPE page full-screen, floating Otto-frost address pill (translucent recipe; live blur over the
SurfaceView is a later proof), back/forward/reload, typed URL + search fallback, loading progress,
iOS 27 palette light/dark following system. Proves: engine loads/renders/scrolls/IME on arm64,
APK size, cold start feel. Gate step 1: install, page loads, scroll + type in address pill.
Risks: Maven AAR API drift vs docs (mitigated by inspecting the actual AAR before writing code);
SurfaceView compositing; IME behaviour unknown.

**Build 2 — Fork + source build.** Fork wpe-android; CI job builds dependencies via Cerbero and
WPE WebKit current stable from source, publishes the fork's `wpeview` AAR as a cached artifact;
app consumes it unchanged. Same shell, new engine. Proves: we can build and carry the engine
ourselves — the foundation every later fork patch stands on. Gate: same page/scroll/typing checks
on the fork engine; record APK size/startup/memory vs Build 1. Risks: Cerbero build time vs
GitHub job limits (see §CI strategy), toolchain pinning, upstream drift. **Kill criterion:** if
the source build cannot be made reproducible in CI, stop and report before any feature work —
the whole blocking/player design depends on the fork.

### Phase 1 — Browser core (builds 3–5)

**Build 3 — Tabs, private mode, start page, history.** One WebPage per tab, normal + private
WebContexts, tab overview per mockup, start page (favorites, Privacy Report placeholder, reading
list shell), history + bookmarks stores, session restore. Bundled: all share the tab/context
model and the same gate (open/switch/close/private). Risks: page lifecycle/memory with many tabs,
private-context data leakage (test explicitly).

**Build 4 — Downloads, uploads, permissions, SSL.** Download manager with progress + open,
file-upload picker, camera/mic/location/notification permission prompts (default deny,
gesture-gated, remembered per origin), SSL error interstitial, external-scheme handling.
Bundled: all are chrome-client callback surfaces. Risks: callback coverage gaps in wpe-android
(each gap becomes a fork patch, logged); WebRTC disabled in WPE 2.54 — camera/mic may be
permission-only until upstream restores it, stated honestly in-app.

**Build 5 — Page menu, find, share, settings.** Page-menu/privacy sheet per mockup (Reader stub
until Phase 3 data exists, Find on Page, per-site switches shell), share sheet, settings
(appearance, search engine, privacy defaults), site-settings list. Bundled: one sheet/settings
surface family. Risks: reader-mode extraction quality (defer full reader if it fights the gate).

### Phase 2 — The Safari look, honestly (builds 6–8)

**Build 6 — Chrome parity + Otto frost proof.** Address pill compacts on scroll, tab overview and
sheets to mockup parity, light/dark both device-checked, and the **live-blur-over-SurfaceView
proof**: sample/blur the page under the pill efficiently, or fall back to the matched translucent
Otto recipe and say so. Gate: side-by-side against mockup screenshots. Risks: blur cost/frame
pacing; pill-compaction gesture conflicts with page scroll.

**Build 7 — Fonts + form controls.** Inter bundled; fontconfig aliases `-apple-system`,
`BlinkMacSystemFont`, `system-ui`, generic families to Inter + defined serif/mono/emoji fallback;
Safari/HIGDroid render theme for text/search/password/number/textarea, checkbox/radio/switch/
range/progress, buttons, scrollbars, selection, focus rings, light/dark; native wheel pickers
for date/time/color/select via chrome-client callbacks. Bundled: one "web content looks native"
surface, one gate (form-controls test page vs mockup). Risks: render-theme patch depth in
WebKit/WPE; emoji fallback quality.

**Build 8 — Elastic rubber-banding.** Engine scrolling-stack overscroll: main-frame + nested
scrollers, iOS resistance curve, momentum into the bounce, interruptible spring-back,
`overscroll-behavior` respected, pinch-zoom and fixed-element correctness, toolbar coordination.
Unbundled: deepest engine patch in the plan, own gate (bounce feel vs mockup/Safari reference).
Risks: scroll architecture resistance; if honest implementation proves impossible at this layer,
report the ceiling rather than shipping a SurfaceView fake.

### Phase 3 — Blocking (builds 9–13, report §12 order)

**Build 9 — Content-filter binding.** Fork: UserContentManager / UserContentFilter /
UserContentFilterStore JNI + Layer 1 API; one converted EasyList shard attached; prove network
block + cosmetic hide + exception + per-site off on device. Unbundled: first fork API, everything
in Phase 3 stands on it. Risks: async compile lifetime, compiled-cache invalidation.

**Build 10 — Converter + lists + updates + privacy panel.** Evaluate wblock-engine first
(adblock-rust fallback) on the default set; sharding 50–100k with exceptions repeated per shard,
dedupe first; conversion report (compiled/script-runtime/native-hook/unsupported, nothing silent);
bundled seed + daily-max conditional updates, atomic swap with rollback, visible staleness;
privacy panel with honest counts only (popups, ITP third parties, stripped params, list totals —
no fabricated ad counts). Bundled: one pipeline, one gate (counts + a known ad page clean).
Risks: converter Android portability; compile time/memory on device; Peter Lowe non-commercial
term — runtime-fetch or exclude from seed.

**Build 11 — Script runtime.** Document-start isolated-world all-frames user scripts (fork);
bundled uBO/AdGuard scriptlet library, per-origin dispatch, procedural cosmetic evaluator with
CPU budget + self-throttle, cosmetic exceptions, per-site scriptlet/cosmetic switches. Unbundled:
privileged injection surface, own security audit before the gate. Risks: detectability, page
breakage, scroll jank from procedural rules.

**Build 12 — ITP + strict popups.** ITP on by default + Storage Access prompt forwarding (fork);
richer WindowRequest metadata (fork: target URL, opener/frame origin, source kind, gesture age);
strict policy table (report §8.2) with `$popup`/`$popunder` list input, blocked-popup sheet,
per-site exceptions; navigation query stripping (click IDs; UTM per Robert's pending decision).
Bundled: one policy surface, one gate (synthetic popup corpus). Risks: OAuth/payment breakage —
Standard mode exists as the escape; tab-under correlation correctness.

**Build 13 — Native hooks.** Subresource request hook for `$redirect` placeholders,
`$removeparam` on subresources, `$csp`/header rules; CNAME uncloaking with latency budget;
exact blocked-request reporting instrumentation (only then may the UI show blocked counts).
Unbundled: network-process patch, highest carry cost. Risks: per-request overhead (hook sees
table matches only), DNS data availability in the port.

### Phase 4 — Fullscreen player (builds 14–15)

**Build 14 — Takeover + AVKit-look chrome.** Injected script hides site controls (shadow-root
aware), fullscreens the same `<video>`; native Otto-frost chrome in iOS 27 AVKit layout (close,
PiP, route, centre transport ±15/play-pause, bottom capsule scrubber + times + captions/speed);
Fit/Fill/Stretch/Crop + pinch zoom 1–3x + pan + double-tap reset as CSS transforms/object-fit on
the element. Gate: a real site video, takeover seamless, scaling/zoom feel. Risks: site player
variety; fullscreen callback plumbing; caption track access.

**Build 15 — Per-frame injection + player depth.** Fork per-frame script injection so cross-origin
iframe embeds (YouTube etc.) take over too; captions/audio-track menus, speed, PiP, background
audio behaviour stated honestly. Unbundled from 14: fork injection is its own risk. Ceiling:
Widevine DRM never plays in WPE; say so in-app where a DRM site fails.

### Phase 5 — Hardening + daily-driver verdict (builds 16–18)

**Build 16 — Pioneer bake-off.** Report §11 protocol: same lists/pages/network vs Pioneer on the
Pixel, visible ads, tracker requests, popups, breakage, load/memory/scroll; fix what loses,
re-measure. No parity claim before this build's numbers. Gate: Robert's verdict on the corpus.

**Build 17 — Performance + robustness.** Startup/memory/thermal budgets measured and tuned;
20-tab behaviour; crash/session-restore integrity (no resurrected popups/permissions);
TalkBack/accessibility pass; battery session test. Bundled: one measurement-driven pass.

**Build 18 — Release hardening.** In-app updater (GitHub releases), engine-update runbook
(security rebuild cadence), README/about accuracy audit, licence/attribution completeness,
final mockup-parity audit, 1.0-candidate. Public-vs-private executed per Robert's decision.

## Fork strategy

- One tracking fork of wpe-android; patches kept small, table-driven, upstreamed where Igalia
  will take them. Patch inventory: content-filter/script/style bindings (9, 11), WindowRequest
  metadata + Storage Access forwarding (12), request/header hooks + reporting (13), per-frame
  injection (15), render theme (7), overscroll (8), fontconfig aliases (7).
- Rebase onto each WPE stable; security releases rebuilt promptly — this is the permanent cost,
  stated plainly. Every patch re-justified at each bump; a patch that can't be carried degrades
  to reported-unsupported in the UI, never silent.
- Never depend on Maven freshness after Build 1 (published packages lag upstream: 2.50.6-based
  vs 2.54.6 stable at plan time).

## CI strategy

- App CI (every push): unit tests, Robolectric startup gate, dex 255-register guard, signed
  release APK artifact; tag push publishes the GitHub release. Local Gradle builds are
  impossible in the sandbox; CI is the only build route.
- Engine CI (Build 2+): Cerbero dependency builds are heavy (potentially hours cold). Honest
  handling: cache Cerbero artifacts keyed by recipe/toolchain hash in Actions cache + release
  assets; build the engine AAR in a separate workflow whose output the app workflow consumes;
  if a cold build exceeds GitHub's 6-hour job limit, split dependency stages across chained
  jobs with artifact hand-off. First cold build is a measured experiment, not an assumption —
  Build 2's gate includes the actual CI wall-clock.
- Build 1 on Maven is deliberate: it proves engine-on-device (the riskiest unknown for Robert's
  gate) in one fast build instead of serialising his first look behind a Cerbero bring-up.
  The fork/source build is Build 2, unbundled, with its own kill criterion.

## Signing + updates

- One permanent keystore; CI secret + verified backup outside the repo; certificate continuity
  checked on every release download before reporting.
- List updates: daily-max check, conditional requests, atomic swap + rollback (Build 10).
- Engine/app updates: GitHub releases + in-app updater (Build 18); security WPE releases
  rebuilt promptly on our cadence, not Maven's.

## Decisions owed by Robert (from adblock report §14; not decided here)

1. Public GPL-3.0 or private/personal? (Plan defaults private-first, GPL-compatible.)
2. Annoyance/cookie lists opt-in (plan default) or on by default?
3. Strict popup default with Standard available (plan default), or strict only?
4. Query stripping: click IDs only, or UTM too, on cross-site navigations?
5. Element zapper / custom rules in v1, or after Pioneer parity is measured?
6. Acceptance margin vs Pioneer for load time/memory (Build 16).

## Audit (decision-by-decision, 2026-12-31)

Checked against every settled decision and the adblock report before Build 1 started:

1. **Fork mandatory** — plan has fork as Build 2 with kill criterion; no phase depends on
   unexposed APIs before their fork build. ✔ (Fix applied: Build 1 explicitly labelled a Maven
   proof, not the foundation; nothing in Build 1 may assume fork APIs.)
2. **Otto frost, not Liquid Glass; iOS 27 palette; Inter; no Apple assets** — Build 1 ships the
   palette + translucent Otto recipe; live-blur proof is Build 6 with honest fallback; fonts
   Build 7. No Liquid Glass anywhere. ✔
3. **Mockup parity** — each mockup state maps to a build: start/tabs/private (3), page menu (5,
   data completed 10/12), form controls (7), article pill compaction (6), player (14–15).
   ✔ (Fix applied: Privacy Report on start page is a placeholder until Build 10 data exists —
   labelled as such, no fake counts, per report §10.)
4. **Four-layer blocking** — layers land in report §12 order: filters (9–10), script runtime
   (11), ITP/popups (12), native hooks (13). Sharding <150k, exceptions repeated, dedupe,
   nothing silently dropped, wblock-engine first, annoyances opt-in, no acceptable ads. ✔
5. **Strict popups** — policy table + WindowRequest metadata + blocked sheet in Build 12;
   shell long-press new-tab bypasses policy by design. ✔
6. **Player takeover, no media picker** — Builds 14–15; same-element fullscreen; per-frame
   injection unbundled; Widevine ceiling stated. ✔
7. **Rubber-banding honest-or-not-at-all** — engine-layer Build 8, unbundled, ceiling reported
   rather than faked if it fails. ✔
8. **Bundling discipline** — bundled only shared-surface/shared-gate shell work (3, 4, 5, 7, 10,
   12, 17); every engine/fork/network risk unbundled (2, 8, 9, 11, 13, 15). No un-ordered scope:
   zapper/custom rules, reader depth, and DoH are not smuggled in; they await decisions. ✔
9. **Standing rules** — dex guard + startup gate from Build 1 CI permanently; gates one step at
   a time; `.apk` filenames; vague Bug fixes/Maintenance release notes; red CI stops the line;
   research-before-fix applies inside every build. ✔
10. **Ceilings named, not hidden** — blur-over-SurfaceView (6), WebRTC disabled in WPE 2.54 (4),
    Widevine (15), ITP sub-behaviour verification (12), CNAME DNS data (13), Cerbero CI limits
    (2), permanent maintenance (fork strategy). ✔
11. **Six open decisions** — listed, defaulted only where a build needs a value, none decided
    for Robert. ✔

12. **Build 1 engine reality check (AAR inspected 2026-12-31, before writing code).** Maven
    `wpeview:0.3.3` is the **old API surface** — `org.wpewebkit.wpeview.WPEView` /
    `WPEViewClient` / `WPEChromeClient`, not main-branch `WebView`/`WebPage`/`WebContext`.
    Consequences folded into Build 1: code written against the inspected AAR (javap-verified
    signatures), `WPEApplication` as the Application class, minSdk 31 (AAR-declared),
    `extractNativeLibs=true`, keep-rules for `org.wpewebkit.**`/`org.freedesktop.**` (AAR ships
    no consumer ProGuard rules and JNI resolves by name), arm64-only packaging (AAR is 175 MB
    with both ABIs; arm64 slice ≈78 MB compressed native + GStreamer assets, so expect a
    ~85–95 MB APK — measured for real at the Build 1 gate). The old-API gap strengthens the
    Build 2 fork case: tabs/private contexts (Build 3) assume the new API, so Build 2 is on
    the critical path and stays unbundled with its kill criterion. ✔

Audit verdict: plan is solid as written after the fixes noted in items 1, 3 and 12.
**6 phases, 18 builds exactly.**

## Status

- 2026-12-31: plan drafted + audited. Build 1 scaffold prepared locally at
  `~/workspace/acacia/` (placeholder name/package). **Repo creation, signing key and
  first push held pending Robert's name choice.**
