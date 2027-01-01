# Acacia

An Android web browser on WPE Android / WebKit, with an iOS 27 Safari-style
interface: Otto blur glass, the actual iOS 27 semantic palette in light and
dark, Inter in place of SF Pro. No Apple assets, fonts, or symbols.

- Package: `app.acacia`, arm64, minSdk 31.
- Engine: WPE Android (`org.wpewebkit.wpeview`), source-built fork at
  [DocBobert6/wpe-android-acacia](https://github.com/DocBobert6/wpe-android-acacia)
  (WPE WebKit 2.55.2.4, arm64). CI downloads the fork's engine AAR and
  verifies its SHA-256; no engine binary is committed here.
- Plan: `docs/BUILD-PLAN.md` — 6 phases, 18 device-gated builds (tabs,
  blocking, fullscreen player, rubber-banding, form controls).

Status: alpha engine proof. One page, address pill, back/forward/reload.
Nothing is proven on a device until the device gate passes. Known ceiling:
Widevine DRM does not play in WPE, so DRM-protected video will not work.

Licence: GPL-3.0. WPE Android and WebKit components keep their own licences
(LGPL-2.1 / BSD / LGPL-2.1-or-later as applicable).
