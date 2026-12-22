# exsnap

**Snapchat on your terms — the website itself is the endpoint.**

One Android app that rides Snapchat's desktop web login portal
(snapchat.com) as its endpoint: log in once inside the app, stay in the
web chat (web.snapchat.com), watch your snaps and the Spotlight/reels
feed. Same philosophy as [exwa](https://github.com/orubus-dev/exwhatsapp)
and [exchord](https://github.com/orubus-dev/exchord): the client is
yours, the session is yours.

```
ENDPOINT → snapchat.com desktop login portal → web.snapchat.com chat
SCOPE    → snaps you receive · chat · reels/Spotlight — VIEWING ONLY
WORM     → desktop Chrome UA makes the portal serve the real web app
           instead of the "get the app" wall a mobile browser hits
SESSION  → cookies + DOM storage persist; the login survives restarts
```

## Install

Grab the APK from **Actions → android → exsnap-debug** (every push builds
one), or build it yourself:

```bash
gradle assembleDebug
```

Requires Android 7.0+ (minSdk 24). Permission: INTERNET — that is the
whole list.

## The scope wall (deliberate)

exsnap is a **watching client**, not a camera client:

- The manifest carries **no CAMERA, no RECORD_AUDIO** — there is no code
  path that could capture, because there is no permission to capture with.
- At the code level the WebView **denies every page-side capture request**
  (`onPermissionRequest → deny`). The web portal can show you snaps and
  reels; it can never take one from this client.
- Taking pictures, recording, posting a snap of your own — out of scope
  by design. Use the official app for that; exsnap is for consuming.

## How it works

- **Desktop UA default** — Snapchat's mobile web path dead-ends at the
  app-store wall; the desktop portal serves the login form and, after
  login, the full web client. The ⋮ menu can flip to the mobile UA if a
  surface ever prefers it (the flag persists).
- **Quick jumps** — the ⋮ menu pins the three surfaces: home/login
  portal, web chat (snaps & friends), Spotlight/reels.
- **Session hygiene** — "wipe session" clears cookies, DOM storage and
  the WebView cache: logged out, fresh start.
- Snapchat-surface links stay in-house; anything else hands off to your
  normal browser.

## Scope honesty

- The web portal shows what Snapchat serves a desktop browser. If the
  portal changes, exsnap rides the change — that is the deal when the
  website itself is the endpoint. Some surfaces may still ask for the
  app; the UA toggle is the lever to try.
- No telemetry, no analytics, no network call that is not Snapchat's.

## Repo layout

```
app/src/main/java/com/orubus/exsnap/
  MainActivity.kt   the web lane: portal ride, UA worm, scope wall, menu
  Store.kt          app-private persistence + session wipe
```

MIT license. Not affiliated with Snap Inc. Use your own account.
