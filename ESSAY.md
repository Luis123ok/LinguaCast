# LinguaCast — Contest Essay

<!-- DRAFT: edit this in your own words before submitting. It must be truthful and about 300 words. -->

My name is Luis Guillermo Huarcaya Tito. I am a Systems Engineering student in my eighth semester at the Universidad Nacional de Cañete, in a small coastal province south of Lima, Peru. My main interests are AI systems and software that people can actually use, and I have worked on university projects in computer vision, IoT and web development.

The idea for LinguaCast came from a simple problem around me. Cañete receives tourists, exchange students and visiting professors who speak English, while most people here speak only Spanish. Translation apps exist, but they are built for one person holding one phone. I wanted something for a room: a teacher speaking in front of a class, a guide with a group, or two people sitting at a table.

LinguaCast listens while people talk, shows live captions with their translation, detects the language of each sentence, and keeps a running summary, key ideas and tone of the conversation. A laptop can host live captions: phones and browser tabs on the same Wi-Fi join, speak into their own device, and everyone sees the same bilingual subtitles, which can also be shown on a projector.

Kotlin Multiplatform made this possible for one student in a short time. The user interface (Compose Multiplatform), the Gemini API client, the live-session protocol, the WebSocket client and the processing pipeline are written once in common code and run on Android, Desktop and Web. Each platform contributes only what is truly different: Android's speech recognizer, the desktop microphone with a small voice detector and a Ktor WebSocket server, and the browser's Web Speech API through Kotlin/Wasm interop. Ktor, kotlinx.serialization and coroutines let the same code talk to Gemini and to other devices.

<!-- Optional, if you decide to mention it: "I used an AI coding assistant to help write parts of the code, and I reviewed, tested and adapted everything myself." -->

My goal is to keep improving LinguaCast so that language stops being a barrier in classrooms like mine.
