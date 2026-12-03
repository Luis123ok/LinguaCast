# LinguaCast 🎙️ → 🌎

[![CI](https://github.com/Luis123ok/LinguaCast/actions/workflows/ci.yml/badge.svg)](https://github.com/Luis123ok/LinguaCast/actions/workflows/ci.yml)
[![Release](https://github.com/Luis123ok/LinguaCast/actions/workflows/release.yml/badge.svg)](https://github.com/Luis123ok/LinguaCast/releases)
![Kotlin](https://img.shields.io/badge/Kotlin-2.1-7F52FF?logo=kotlin&logoColor=white)
![Platforms](https://img.shields.io/badge/platforms-Android%20%7C%20Desktop%20%7C%20Web-3D5AFE)
[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)

**Real-time voice translation between 10 languages (Spanish, English, Russian, Chinese, Hindi, Arabic, French, Portuguese, German and Japanese), with live AI analysis, on Android, Desktop and Web — built with Kotlin Multiplatform and Compose Multiplatform.**

LinguaCast listens while people talk, shows live captions with their translation, detects which language each person is speaking, and keeps a running **summary, key ideas and tone** of the conversation. A laptop can **host live captions** for a classroom or a meeting: phones and browser tabs in the same room join over Wi-Fi, speak into their own device, and everybody sees the same translated subtitles.

### ▶️ Try it online: **[luis123ok.github.io/LinguaCast](https://luis123ok.github.io/LinguaCast/)**

Open it in Chrome or Edge → **Try the Demo** → tap the microphone. No installation and no API key needed.
(The online version supports Demo, Live Translator and Face-to-Face. To *join* a Desktop host, run the Web app locally — browsers block `ws://` connections from an `https://` page.)

> Built for the Kotlin Multiplatform Contest 2026 by Luis Guillermo Huarcaya Tito (Systems Engineering student, Universidad Nacional de Cañete, Peru).

---

## ✨ Features

| Feature | What it does |
|---|---|
| **Live Translator** | Pick any two of the 10 languages (*From* / *To*) and speak. Words appear as you talk; each sentence is translated into the other language. |
| **Automatic language detection** | Gemini detects the language of every utterance (shown as `ES › EN`, `RU › ES`…). On Desktop it's fully automatic from the audio. |
| **Live analysis** | Every few sentences the app refreshes a summary, 3–5 key ideas, the sentiment (positive / neutral / negative) and the formality. It can be written in English, Spanish or Russian. |
| **Face-to-Face mode** | The screen is split in two halves for two people at a table, each with their own mic and language (each person picks their language). On Android the top half is rotated so the other person can read it. |
| **Online meetings** | Like a video call, but for languages: **Start a meeting** on any device and share the code (`K7Q-M2X`) or the link `…/LinguaCast/?room=K7QM2X`. Anyone, on any network, joins from the Android app or just by opening the link in a browser. The host translates everyone's speech once and all participants see the same captions. No IP addresses. |
| **Language recognition panel** | Shows the language detected in the last sentence, the language it is being translated into, and how many sentences were heard in each language. |
| **Host Live Captions (Desktop, same Wi-Fi)** | The laptop runs a small WebSocket server. Phones (Android app) and browsers (Web app) join with the address shown on screen, and their speech is translated once and broadcast to everyone. |
| **Presentation mode** | Huge captions for a projector or a TV. |
| **Demo mode** | A scripted conversation that shows every feature **without an API key or a microphone**. |
| **Free-tier friendly** | A rate limiter and a queue that merges pending sentences keep the app inside the Gemini API free tier. |

## 📱 Platforms

| Platform | Speech input | Status |
|---|---|---|
| **Android** (8.0+) | Android `SpeechRecognizer` (partial results while you speak) | ✅ |
| **Desktop** (Windows / Linux / macOS) | Microphone via `javax.sound` + voice-activity detection → audio transcribed by Gemini | ✅ Can host sessions |
| **Web** (Kotlin/Wasm, Chrome or Edge) | Browser Web Speech API via Kotlin/Wasm JS interop | ✅ |

## 🧱 Architecture

```mermaid
flowchart LR
    subgraph platform["Platform-specific (small)"]
        A["Android<br/>SpeechRecognizer"]
        D["Desktop<br/>javax.sound + VAD"]
        W["Web<br/>Web Speech API"]
        H["Desktop<br/>Ktor WebSocket server"]
    end
    subgraph common["commonMain (shared by all platforms)"]
        S["SpeechInput interface"]
        C["LiveController /<br/>ConversationController"]
        B{"TranscriptBackend"}
        P["ProcessingBackend<br/>queue + merge + analysis"]
        HB["HostBackend"]
        R["RemoteBackend<br/>Ktor WebSocket client"]
        G["GeminiEngine<br/>Ktor + kotlinx.serialization"]
        UI["Compose Multiplatform UI"]
    end
    A & D & W --> S --> C --> B
    B --> P --> G
    B --> HB --> P
    HB <--> H
    B --> R <-->|"ws://host:8765/live"| H
    C --> UI
```

- **Everything above the platform box is in `commonMain`**: UI, controllers, the Gemini client, the live-session protocol, the WebSocket client and the settings.
- Each platform only provides a `SpeechInput` implementation, a Ktor engine (`createHttpClient()`), and — on Desktop only — the `LiveHost` server.
- The live session protocol is a `@Serializable sealed interface SessionMessage`, compiled for every platform, so host and clients can't disagree on the format.

### Shared code

| Source set | Share of Kotlin lines (approx.) | Contents |
|---|---|---|
| `commonMain` | ~80 % | UI, AI engine, demo, backends, protocol, settings |
| `desktopMain` | ~10 % | microphone + VAD, Ktor server, `main()` |
| `androidMain` | ~6 % | `SpeechRecognizer`, `MainActivity` |
| `wasmJsMain` | ~4 % | Web Speech API interop, `main()` |

Run `find composeApp/src -name '*.kt' | xargs wc -l` to check the numbers.

### Libraries

Kotlin 2.1 · Compose Multiplatform 1.8 · Ktor 3 (client on all platforms, server on Desktop) · kotlinx.coroutines · kotlinx.serialization · multiplatform-settings · Gemini API (REST, `gemini-flash-lite-latest` by default).

```
composeApp/src
├── commonMain/kotlin/io/github/luis123ok/linguacast
│   ├── App.kt                  ← navigation + wiring
│   ├── Platform.kt             ← expect declarations + PlatformServices
│   ├── ai/                     ← GeminiEngine, DemoEngine, prompts, rate limiter
│   ├── model/                  ← Language, Segment, Analysis, TranscriptState
│   ├── session/                ← Processing/Host/Remote backends, protocol, LiveHost
│   ├── settings/               ← persistent preferences
│   ├── speech/                 ← SpeechInput interface + demo input
│   └── ui/                     ← home, live, conversation, settings, components, theme
├── commonTest/                 ← unit tests for the shared logic
├── androidMain/                ← MainActivity, AndroidSpeechInput
├── desktopMain/                ← main(), DesktopSpeechInput, KtorLiveHost
└── wasmJsMain/                 ← main(), WebSpeechInput, index.html
```

---

## ⬇️ Quick download (no build needed)

Every version tag builds ready-to-use binaries on GitHub Actions and attaches them to the
[**Releases page**](https://github.com/Luis123ok/LinguaCast/releases):

| Platform | File | How to install |
|---|---|---|
| Android | `LinguaCast-android.apk` | Open it on the phone → allow "Install unknown apps" for your browser/file manager → Install. |
| Windows | `LinguaCast-1.0.0.msi` | Double-click and follow the installer. |
| macOS | `LinguaCast-1.0.0.dmg` | Open and drag LinguaCast to Applications (right-click → Open the first time). |
| Linux | `linguacast_1.0.0-1_amd64.deb` | `sudo apt install ./linguacast_1.0.0-1_amd64.deb` |
| Web | `LinguaCast-web.zip` | Serve the folder with any static server, e.g. `npx serve`, then open it in Chrome. |

## 🚀 Installation from source

### Requirements

- **JDK 17 or newer** (the one bundled with Android Studio works).
- **Android Studio** (latest stable) with the *Kotlin Multiplatform* plugin, to run the Android app. Desktop and Web can also be run from a terminal.
- **Google Chrome or Microsoft Edge** for the Web app (they support the Web Speech API).
- A **free Gemini API key** (optional, only for real translation — Demo mode works without one).

### 1. Get the code

```bash
git clone https://github.com/Luis123ok/LinguaCast.git
cd LinguaCast
```

### 2. Get a free Gemini API key (2 minutes, no credit card)

1. Open <https://aistudio.google.com/apikey> and sign in with a Google account.
2. Click **Create API key** → choose or create a project → copy the key.
3. Give the key to the app in **one** of these ways:
   - **In the app:** open **Settings ⚙️**, paste the key and tap **Save**. It is remembered on that device/browser.
   - **At build time (recommended for your own machine):** add this line to `local.properties` in the project root
     (the file is git-ignored, so the key is never committed):
     ```properties
     GEMINI_API_KEY=your_key_here
     ```
     Every build you make locally (Android, Desktop and Web) then starts with the key already set and opens
     directly in the Live Translator. You can also use an environment variable named `GEMINI_API_KEY`.
   > ⚠️ Never commit the key or add it as a CI secret: anything built into the public Web demo can be read by anyone.

### 3. Run it

| Platform | Command (run from the project folder) | Notes |
|---|---|---|
| **Desktop** | `./gradlew :composeApp:run` (Windows: `gradlew.bat :composeApp:run`) | Allow microphone access if the OS asks. |
| **Web** | `./gradlew :composeApp:wasmJsBrowserDevelopmentRun` | Opens <http://localhost:8080>. Use Chrome or Edge and allow the microphone. |
| **Android** | In Android Studio, select the `composeApp` run configuration and press ▶ — or `./gradlew :composeApp:installDebug` with a device connected. | Needs the Google app for speech recognition (preinstalled on most phones). Allow the microphone when asked. |

The first build downloads dependencies and can take a few minutes.

---

## 🧪 How to try the key features

### A. Demo — no key, no microphone (30 seconds)
1. Launch on any platform → **Try the Demo**.
2. Tap the **microphone**. A scripted conversation between a tour guide and a tourist plays word by word.
3. Watch the captions get translated (`ES → EN`, `EN → ES`) and the **Live analysis** panel fill in the summary, key ideas, sentiment and formality.
4. Try the **presentation** button (top right) for big captions.

### B. Live Translator (needs API key)
1. **Live Translator** → choose the language you'll speak (Desktop can stay on **Auto**).
2. Tap the mic and speak a few sentences in Spanish or English. Pause briefly between sentences.
3. Each sentence appears with its translation; after ~3 sentences the analysis panel updates.
4. In **Settings**, switch *Live analysis language* to *Español* to get the analysis in Spanish.

### C. Face-to-Face (needs API key)
1. **Face-to-Face**. The bottom half is Spanish, the top half English (swap with ⇅).
2. Person A taps the bottom mic and speaks Spanish → the top half shows it in English, large.
3. Person B taps the top mic and answers in English → the bottom half shows it in Spanish.

### D. Online meeting (needs an API key on the host device only)
1. On one device: **Meeting → Start a new meeting**. The banner shows a code like **K7Q-M2X** and a link, with a **Copy link** button.
2. On other devices, on any network:
   - **Android app:** *Meeting* → type the code → **Join**.
   - **Any browser:** open the link (e.g. `https://luis123ok.github.io/LinguaCast/?room=K7QM2X`) — it joins automatically.
3. Speak on any device: the host translates it and everyone sees the captions and the live analysis.

Meetings travel through a [Supabase Realtime](https://supabase.com/docs/guides/realtime) broadcast channel, using its WebSocket
protocol directly from shared Kotlin code (`RelayChannel.kt`). To use your own free Supabase project, put its URL and
publishable key in [`RelayConfig.kt`](composeApp/src/commonMain/kotlin/io/github/luis123ok/linguacast/session/RelayConfig.kt).

### E. Live Captions on the same Wi-Fi, without internet relay (needs API key on the Desktop only)
1. Put the computer and the phone on the **same Wi-Fi**.
2. **Desktop** → **Host Live Captions**. The banner shows an address like `192.168.1.5:8765`.
3. **Android** → *Join Live Captions* → type that address → **Join**.
   **Web**: run the Web app on the same computer, or on any computer on the network, and join with the same address (`localhost` works on the host computer itself).
4. Speak on the phone: the words appear on the laptop and in every connected device, translated once by the host. Speak on the laptop too — everyone sees it.
5. Turn on **presentation mode** on the laptop and put it on a projector: instant bilingual subtitles for a class.

> **Windows tip:** the first time you host, Windows Firewall asks whether Java can accept connections — allow it on **private networks**, otherwise phones can't connect.

### Run the tests and the style check

```bash
./gradlew :composeApp:desktopTest
ktlint "composeApp/src/**/*.kt"      # optional: https://pinterest.github.io/ktlint/
```

The tests cover the session protocol (round-trip and address parsing) and the processing pipeline (translation, analysis and merging of queued sentences) using a fake AI engine.

## 🤖 Continuous integration and delivery

| Workflow | Trigger | What it does |
|---|---|---|
| [`ci.yml`](.github/workflows/ci.yml) | every push / pull request | ktlint (Kotlin Coding Conventions, see [`.editorconfig`](.editorconfig)), unit tests, and builds for **Android (APK)**, **Desktop (.deb)** and **Web (Wasm)**. Builds are downloadable as workflow artifacts. |
| [`release.yml`](.github/workflows/release.yml) | tag `v*` | Builds installers on Linux, Windows and macOS runners plus the APK and the Web bundle, and publishes a GitHub Release. |
| [`pages.yml`](.github/workflows/pages.yml) | push to `main` | Deploys the Web app to GitHub Pages (public repositories). |

---

## 🔧 Troubleshooting

| Problem | Fix |
|---|---|
| "Add your free Gemini API key" | Paste a key in Settings, or use Demo mode. |
| "Free-tier limit reached" | The free tier allows a limited number of requests per minute; the app waits and retries. Speak in longer sentences or pause for a moment. |
| "Gemini rejected the API key" | Copy the key again from AI Studio. If the model was retired, set the model in Settings to one listed at <https://ai.google.dev/gemini-api/docs/models>. |
| Web: "This browser has no speech recognition" | Use Chrome or Edge. |
| Android: speech recognizer error | Make sure the Google app is installed and updated, and that the microphone permission is granted. |
| Phone can't join | Same Wi-Fi? Firewall allowed? Try the other address shown in the banner. |
| Desktop: nothing is transcribed | Check the system's default microphone and speak a bit louder; the voice detector ignores clips shorter than 0.6 s. |

## 🔒 Privacy

- Audio or text is sent only to the Gemini API, and only while the microphone is on.
- Your API key stays in local storage on your device (SharedPreferences / Java Preferences / browser localStorage).
- Live sessions stay inside your local network (plain `ws://`), with no external server.

## 📄 License

[MIT](LICENSE) © 2026 Luis Guillermo Huarcaya Tito

The app bundles [Noto Sans](https://github.com/notofonts/latin-greek-cyrillic), Noto Sans Devanagari, Noto Sans Arabic and a
subset of [Noto Sans CJK](https://github.com/notofonts/noto-cjk) (so every script renders on the Web too), all licensed under the
SIL Open Font License 1.1 ([Noto Sans](third_party/NotoSans-OFL.txt), [Noto CJK](third_party/NotoSansCJK-OFL.txt)).
