# AA Suite

**Screen mirroring, a web browser, YouTube's TV interface, your EZVIZ cameras and a digital dashboard on your car's Android Auto display.**

[![Platform](https://img.shields.io/badge/platform-Android%20Auto-3ddc84)](https://developer.android.com/training/cars)
[![Min SDK](https://img.shields.io/badge/minSdk-26-blue)](https://apilevels.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.x-7f52ff)](https://kotlinlang.org/)
[![Version](https://img.shields.io/badge/version-0.18-orange)](#distribution)
[![License](https://img.shields.io/badge/license-MIT-green)](LICENSE)

[![Buy me a coffee](https://ko-fi.com/img/githubbutton_sm.svg)](https://ko-fi.com/ialias)

🇮🇹 [Leggi in italiano](README.it.md)

![A YouTube video and the Toro dashboard sharing the car display](docs/screenshots/split-thirds.jpg)

Android Auto gives you maps, music and messages. AA Suite adds five things
it deliberately leaves out: **your phone's screen**, a **real web browser**,
**YouTube in TV mode**, which a passenger can drive from their own phone with the
ordinary cast button, your **EZVIZ cameras**, and a **dashboard** with speed,
fuel economy and trip cost, no adapter needed. Any two of them can share the
screen.

It works by registering as a *navigation* car app — the only category granted
`ACCESS_SURFACE` — and then drawing whatever it likes on the car's surface.

> [!IMPORTANT]
> **Personal use.** This app cannot be published on the Play Store: mirroring a
> phone screen and showing web content on the car display are both outside what
> Play's Android Auto policies allow for public distribution. It is installed
> through Play Console's **internal testing** track. See [Distribution](#distribution).

---

## Contents

- [The car menu](#the-car-menu)
- [The five modes](#the-five-modes)
- [Two apps at once](#two-apps-at-once)
- [Map and dashboard](#map-and-dashboard)
- [Next to Maps](#next-to-maps)
- [Sharing a link with the car](#sharing-a-link-with-the-car)
- [Settings](#settings)
- [Architecture](#architecture)
- [Requirements](#requirements)
- [Building](#building)
- [One-time phone setup](#one-time-phone-setup)
- [Running without a car](#running-without-a-car)
- [Distribution](#distribution)
- [Testing](#testing)
- [Known limitations](#known-limitations)
- [License](#license)

---

## The car menu

![The AA Suite menu on Android Auto, with the five modes](docs/screenshots/menu.png)

The menu can be a **grid**, as here, or a **list**: switch it from the
**Settings** screen behind the ⚙ action in the top right.

---

## The five modes

### Screen mirroring

Puts the phone's screen on the car display.

- `MediaProjection` feeds a `VirtualDisplay` that writes into the part of the car
  display given to the mirror
- **Taps and swipes** made on the car display are mapped back into phone
  coordinates and replayed as real gestures through an accessibility service
- Action bar: menu · play/pause · back · home
- Two renderings: **aspect-fit** (whole screen, black bars) or **fill screen**
  (center-crop, edges trimmed)
- The phone's brightness can drop to its minimum while mirroring — the car
  display is unaffected, the battery is not

### Web browser

A genuine browser rendered on the car display.

- A `WebView` lives on a private `VirtualDisplay` shown through a `Presentation`,
  backed by the car surface
- Car taps become `MotionEvent`s dispatched into the view hierarchy
- **Bookmarks** are edited on the phone and browsed from the car
- Google search or a direct URL from the car's search screen
- A page can also be pushed from the phone to the car display with one tap
- Tapping a text field opens the **car's keyboard**; for logins there is **Sign
  in from the phone**, which shares its cookies with the car browser
- Streaming sites get the desktop version (switchable from the action bar),
  HTML5 full screen and the phone's DRM

### YouTube Cast

The phone connected to the car behaves like a **YouTube smart TV**.

![YouTube TV pairing screen](docs/screenshots/youtube-pairing.png)

- Loads `youtube.com/tv` behind a smart-TV user agent, which serves the leanback
  interface
- The car display is narrower than a TV, so the WebView **zooms out** until the
  page has a 1280px viewport to lay itself out in, instead of being squeezed
- **Pair once**: on the car, Settings → *Link with TV code*; on the passenger's
  phone, YouTube → *Watch on TV* → enter the code. It goes over the internet, so
  no shared network is needed, and it survives restarts in the WebView's cookies
- From then on the passenger's cast button sends videos to the car
- Audio comes out of the car speakers through Android Auto itself
- **No ads**: a script injected before the page's own ones strips the ad
  schedule from the data the player reads, so videos start straight away

> [!NOTE]
> **Out of reach:** acting as a receiver for Netflix, Disney+ or Prime Video.
> Those apps only talk to certified Chromecast receivers with hardware DRM — no
> third-party app can stand in for one.

### EZVIZ cameras

Opens the EZVIZ app on the phone and mirrors it to the car display, in one tap.

- EZVIZ offers no web player a `WebView` could show, so the **phone's own app**
  is used: already signed in, with every camera on the account
- Cameras are picked by touching the car display, as in screen mirroring
- Needs the EZVIZ app on the phone, the accessibility service, and the phone
  unlocked

### Phone apps

The apps you use most open from the car menu with one tap, as EZVIZ does.

- Choose them on the phone, under **Scegli le app**
- They show up in the menu one by one; when there are more than the car shows,
  they all sit behind the **App** entry
- They are seen and controlled as in mirroring, so they need the accessibility
  service and the phone unlocked

### Dashboard

Speed, fuel economy and trip cost on six dashboards, with no adapter: the
button with the three panes shows them all together, and you tap the one you want.
The same choice is on the phone, under **Configura il cruscotto**.

![The screen to choose from, with the six dashboards](docs/screenshots/dashboards.png)

| Elettrica | Toro | Rossa |
|---|---|---|
| ![Elettrica dashboard](docs/screenshots/dashboard-elettrica.png) | ![Toro dashboard](docs/screenshots/dashboard-toro.png) | ![Rossa dashboard](docs/screenshots/dashboard-rossa.png) |

| Dashboard | What it looks like |
|---|---|
| Crossover | A Japanese crossover: two digital dials in a curved screen, the trip's screen and the consumption graph. This is the default one |
| Elettrica | Nothing behind the wheel, one large screen in the middle: the car in its lane, consumption and the trip |
| Rossa | An Italian supercar: a big yellow dial between two displays, a carbon wheel with paddles |
| Spider | A Sixties roadster: chrome dials, counters on drums, a wooden wheel |
| Toro | All edges: speed lights a band of blades, and the figures sit around a hexagon |
| Berlina | A German saloon: one wide pane of glass with the dials and the trip's screen |

They are interiors drawn in 3D, with no brands on them. Hands and figures are
live, and the wheel turns with the bends. With the map, the dashboard is in front
of you and the road shows through the windscreen:

![The map seen from the driver's seat of the Crossover](docs/screenshots/dashboard-car.png)

| Reading | Where it comes from |
|---|---|
| Speed | Android Auto, else the car's or the phone's GPS |
| Fuel and range | Android Auto, **if the car shares them** |
| Altitude and heading | The car's or the phone's GPS (altitude from Android 14) |
| Distance, driving time, average and top speed | Worked out from the speed; the distance is set right by the car's odometer, **if the car shares it** |
| Slope | The phone's barometer, else the GPS altitude |
| Temperature and sky | [Open-Meteo](https://open-meteo.com), every 10 minutes |
| Consumption and cost | **Estimated**, see below |

- Price per litre, the car's usual average and the tank size are typed on the
  phone, under **Configura il cruscotto**
- Android Auto does not report consumption: the app estimates it from speed,
  acceleration and slope, around the car's usual average, and works out the cents
  per kilometre of that moment. If the car shares its fuel level,
  after a fifth of a tank the measured average takes over
- From 3 °C down the dashboard warns that there may be **ice**. It is the
  temperature forecast for the area, not one measured by the car
- For the weather the position, rounded to about 1 km, goes to Open-Meteo, with
  no name or account. Turn it off under **Configura il cruscotto**
- The trip adds up whichever mode is open; a new one starts after a 30-minute
  stop, or with the reset button
- If *Apri un attimo AA Suite sul telefono* shows up, Android has not granted the
  GPS yet: open the app on the phone once, and it stays on until the end
- Every car shares different data: **Settings → Dati della tua auto** lists what
  really arrives from the one you are plugged into

---

## Two apps at once

Any two modes can share the screen: YouTube and the dashboard, screen mirroring
and the browser, and so on. Every mode has the split-screen button.
Android Auto hides the buttons after a few seconds: the one with three dots
always stays, and touching it brings the others back.

- Pick the second app, then the layout: **stacked**, **halves**, **large and
  small**, or a **picture in the corner**, right or left
- Next to another app the dashboard keeps a layout of its own: a band at the
  bottom to begin with

| Large and small | Picture in the corner |
|---|---|
| ![YouTube video next to the dashboard](docs/screenshots/split-thirds.jpg) | ![YouTube video in a corner of the Rossa dashboard](docs/screenshots/split-corner.jpg) |

- **Swap** trades places without reloading anything: the video goes on
- Taps reach the app under your finger
- Pages and the mirrored phone stay beside Android Auto's bar and buttons, not
  below them; with *fill screen* they use the whole display instead
- Short of room, the dashboard frames just its main instrument by itself
- This works inside AA Suite: next to Maps, Android Auto only shows the media
  card, see below

---

## Map and dashboard

Android Auto keeps one navigation app on screen at a time, and Maps cannot be
embedded in another app. There are two ways to have a map and the dashboard
together.

**Inside AA Suite**, with a map from OpenStreetMap: the map button on the
dashboard opens the map with the dashboard in front of it. No keys, accounts or terms
to accept: the location permission is enough.

- Three layouts from the split-screen button: **from the driver's seat**, with the
  map through the windscreen and the dashboard in front, **dashboard on the right** (large and small) or a **full map** with the dashboard
  in a corner
- The destination is searched from the car (when parked, like any keyboard),
  picked from the last five, or shared from the phone: from Google Maps,
  **Share → AA Suite**, or just a written address
- Above the map, the next turn and the arrival, drawn by Android Auto as for any
  navigation app; the voice is the phone's own, in Italian
- Take another road and the route is worked out again
- Drag the map to look around, tap it to go back to the car
- Map: [OpenFreeMap](https://openfreemap.org) and
  [MapLibre](https://maplibre.org); routes: the
  [FOSSGIS](https://routing.openstreetmap.de/about.html) server; data ©
  [OpenStreetMap](https://www.openstreetmap.org/copyright), where
  [mistakes can be fixed](https://www.openstreetmap.org/fixthemap)

**Next to Android Auto's Maps**: AA Suite's media side has a **Dashboard** item.
Started, the card next to the map shows speed, trip cost, economy and
temperature, with a small speedometer as artwork, refreshed every two seconds.
Pause stops it; a video or a song takes its place.

---

## Next to Maps

When another app takes the screen (Maps, the reversing camera) the open page
**stays alive**: the sound goes on, and coming back picks up where you left.

- AA Suite is a **media app** too: title, artwork, play/pause and skip appear on
  the card next to the map, as with Spotify, and answer the steering wheel buttons
- There is also a **widget** with the same controls, for the Android Auto versions
  that show widgets and for the phone's home screen
- Android Auto allows no video there: next to the map you listen and control, to
  watch you go back to AA Suite
- Google does not document how the launcher treats an app that is both navigation
  and media: if the icon disappears or stops opening the menu, the media half can
  be switched off from the phone

---

## Sharing a link with the car

**From the phone plugged into the car**: in any app, **Share → AA Suite**. If the
car is not connected yet, the link waits and opens as soon as it is.

A place shared from Google Maps, or an address, goes to AA Suite's navigator
(see [Map and dashboard](#map-and-dashboard)).

YouTube videos open in the YouTube mode, everything else in the browser. If you
are not signed in, YouTube first asks who is watching: tap *Watch as guest* and
the video starts.

**From a passenger's phone** AA Share does the same:

```mermaid
sequenceDiagram
    participant P as Passenger's phone (AA Share)
    participant C as Car phone (ShareServer :8977)
    participant D as Car display
    P->>C: POST /open — shared text
    Note over C: first URL extracted
    C->>D: open in the car browser
    C-->>P: 200 OK / 400 no URL found
```

- **AA Share** (the `companion/` module) is a minimal app that appears in the
  share sheet and posts the text to the car phone
- The destination is the network's **DHCP gateway** — the intended setup is the
  car phone's hotspot
- On the car side `ShareServer` is a bare-sockets HTTP server, alive for as long
  as the Android Auto session, which pulls the first URL out of the text and
  opens it in the car browser

---

## Settings

Behind the ⚙ action on the main menu:

| Setting | What it does |
|---|---|
| **Menu layout** | Grid or list |
| **Landscape rotation lock** | Forces the phone into landscape through an invisible overlay window — useful while mirroring |
| **Fill screen** | Center-crops the mirrored screen; in the web modes it crops the video to cover the whole display |

Layout and fill-screen persist across restarts. The rotation lock is volatile by
nature: it reflects whether the overlay is currently up.

---

## Architecture

```mermaid
graph TD
    Host["Android Auto host (car display)"] -->|surface + input| Stage["Stage — VirtualDisplay + Presentation"]
    Stage --> Mirror[MirrorPane]
    Stage --> Web["WebDisplay — WebView (browser, YouTube)"]
    Stage --> Dash["DashboardPane — WebView (dashboard)"]
    Mirror --> Service["MirrorService — MediaProjection"]
    Mirror --> A11y["Accessibility service — taps and swipes"]
    Dash --> Vehicle["VehicleMonitor — car data, GPS, barometer"]
    Share["ShareServer :8977"] --> Web
    Companion["AA Share (second phone)"] -->|POST /open| Share
```

Exactly one `SurfaceCallback` is registered per session: `Stage` owns it and puts
one or two `Pane`s on the screen, because the host does not re-deliver
`onSurfaceAvailable` when the callback changes. The panes outlive the surface:
when the car takes the screen back they go on without one.

### Modules

| Module | Contents |
|---|---|
| `app/` | The main app, installed on the phone that plugs into the car |
| `companion/` | **AA Share**, for the passenger's phone |

### Packages

| Package | Responsibility |
|---|---|
| `core/` | Pure, testable logic: aspect fit/fill maths, touch mapping, scroll gesture path, web viewport, URL resolution, mirror state reducer, layout of the two apps, fuel estimate, slope |
| `mirror/` | Foreground service, `MediaProjection`, the `FrameSource` abstraction, `MirrorPane` |
| `car/` | Car App Library screens and `Stage`, which divides the screen between the apps |
| `browser/` | `WebDisplay`: a WebView on the car display, with touch, scrolling and back; media session and widget |
| `input/` | Accessibility (tap, swipe, back, home), media keys, rotation lock, brightness saver |
| `share/` | Sharing from the phone, the HTTP server for the passenger's and parsing of the received text |
| `setup/` | Phone-side setup activity, site sign-in, bookmarks, phone apps, preferences |
| `navigation/` | The navigator: the map in the car, destinations, turns for Android Auto |
| `vehicle/` | The car's and the trip's data: Android Auto, GPS, barometer, weather; the dashboard in the media card |

The dashboards are in `app/src/main/assets/dashboard/`, one file per style: two
pictures of the interior (dash and wheel) with SVG instruments in between. The
pictures are made with [Blender](https://www.blender.org) from `tools/cruscotti/`:
`blender -b -P abitacoli.py -- rossa <folder>`, then
`python componi.py <folder> app/src/main/assets/dashboard`.

### Three things worth knowing

**Scrolling is a finger, not a `scrollBy`.** The host reports scrolling as a
stream of small distances. Replaying each one through `WebView.scrollBy()` moves
only the root document, which a modern page never scrolls — its content sits in
containers with their own overflow. AA Suite folds them into **one real drag**
instead: `ACTION_DOWN` at the centre, a trail of `ACTION_MOVE`, and the finger
lifts 140 ms after the last event. That scrolls whatever container is under it.

**The virtual display cannot outgrow the surface.** The host paints the buffer
pixel for pixel, so a `VirtualDisplay` larger than the surface produces a
magnified crop, not more room. To give a TV page the wide viewport it expects you
change the WebView's zoom, not the display's resolution.

**A TV's back button is not the browser history.** YouTube's TV interface routes
navigation itself and leaves the WebView history empty, so `goBack()` has nowhere
to go. Back reaches it as a `keydown` carrying the remote back-key codes
(Escape, webOS, Tizen), injected through JavaScript — a native key event would
need the WebView to hold the focus, which it never does inside a `Presentation`.

---

## Requirements

- Android 8+ phone (`minSdk 26`), 10+ recommended
- The **Android Auto** app installed on the phone
- A car or head unit with Android Auto over USB — developed and tested against a
  Nissan Qashqai J12 and the Desktop Head Unit

## Building

```bash
./gradlew installDebug             # main app, phone in USB debugging
./gradlew :companion:installDebug  # AA Share, on the passenger's phone
./gradlew test                     # unit tests
./gradlew bundleRelease            # signed AAB for Play Console
```

Release signing reads `keystore/keystore.properties` and its keystore, both kept
out of version control; without them the signing config is simply skipped and
debug builds still work.

## One-time phone setup

1. **Android Auto** app → Settings → tap *Version* ten times to unlock developer
   mode
2. ⋮ → **Developer settings** → enable **Unknown sources** (required for builds
   installed over adb)
3. Settings → **Customise launcher** → enable **AA Suite**
4. Open AA Suite on the phone and grant: screen capture, the accessibility
   service, and "Display over other apps"

## Running without a car

On Windows, double-click `prova-su-pc.cmd`: it waits for the phone plugged in by
USB and opens Google's car simulator, with a pretend speed, fuel level and
odometer driven from its window (`speed 20`, `fuel 60`).

By hand:

```bash
# Android Studio → SDK Manager → SDK Tools → Android Auto Desktop Head Unit
# On the phone: Android Auto → Developer settings → Start head unit server
adb forward tcp:5277 tcp:5277
"$LOCALAPPDATA/Android/Sdk/extras/google/auto/desktop-head-unit.exe"
```

Order matters: the phone's server must already be listening when the DHU starts,
or it sits on *Waiting for phone*. A `~/.android/headunit.ini` pins the emulated
display's resolution, which is worth setting before taking screenshots.

## Distribution

Template-based Android Auto apps **do not appear on real cars** unless they were
installed from the Play Store, even with unknown sources enabled. Testing in an
actual car therefore means uploading the AAB to Play Console's **internal
testing** track and installing from there.

## Testing

Unit tests cover the pure logic in `core/`, with no Android dependencies: fit and
fill geometry, car-to-phone touch mapping, the scroll gesture path, web viewport
zoom, the mirror state reducer, shared-URL parsing, bookmark encoding, the share
server's HTTP handling, the fuel estimate, the slope, the odometer correction, the
layout of the two apps, trip and tank maths, and places in Google Maps links;
also the translation of the navigator's turns for Android Auto.

```bash
./gradlew test
node app/src/test/js/youtube-adblock.test.js   # the YouTube ad blocker
node app/src/test/js/web-media.test.js         # the pages' media controls
```

## Known limitations

- **YouTube ads:** those YouTube stitches into the video stream on its servers
  cannot be told apart from the video, and a change to YouTube's data format can
  bring the others back until the script is updated
- **YouTube Cast, back button:** it takes two presses to leave a video — the
  cause has not been isolated yet
- **Dashboard, consumption:** it is an estimate. It counts hills, but not wind,
  load or air conditioning, and is as good as the average typed on the phone
- **Map:** no live traffic and no speed cameras. Map and routes come from free
  services without guarantees, and do not load without a network
- **Dashboard next to Maps:** there is one card, so music and the dashboard do not
  fit together. Unless AA Suite was opened in the car at least once, speed and
  the car's data may not come through
- **Google sign-in:** Google may refuse a login made inside a WebView
- **16:9 video on a 2:1 display:** side bars remain unless *fill screen* is on,
  which crops the picture in exchange
- **Receiving casts from Netflix, Disney+, Prime Video:** impossible by licensing
  and DRM, not a bug waiting to be fixed

## License

[MIT](LICENSE) © 2026 iAlias

The video in the screenshots is *Big Buck Bunny*, © Blender Foundation, CC BY 3.0.
