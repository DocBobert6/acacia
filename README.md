# Acacia

An Android web browser on WPE Android / WebKit, with an iOS 27 Safari-style
interface: Otto blur glass, the actual iOS 27 semantic palette in light and
dark, Inter in place of SF Pro. No Apple assets, fonts, or symbols.

- Package: `app.acacia`, arm64, minSdk 31.
- Engine: WPE Android (`org.wpewebkit.wpeview`). 0.1.0-alpha.1 uses the
  published Maven package (WPE WebKit 2.50.6) as an engine proof; a
  source-built fork tracking current WPE WebKit follows.
- Plan: `docs/BUILD-PLAN.md` — 6 phases, 18 device-gated builds (tabs,
  blocking, fullscreen player, rubber-banding, form controls).

Status: alpha engine proof. One page, address pill, back/forward/reload.
Nothing is proven on a device until the device gate passes. Known ceiling:
Widevine DRM does not play in WPE, so DRM-protected video will not work.

Licence: GPL-3.0. WPE Android and WebKit components keep their own licences
(LGPL-2.1 / BSD / LGPL-2.1-or-later as applicable).
