# JARVIS AI – Android Hindi Assistant

Kotlin Android voice assistant with Hindi speech recognition, Hindi text-to-speech, basic Android intents, and optional OpenAI chat.

## Build APK
Push to main or run Actions → Build JARVIS APK → Run workflow. Download the JARVIS-debug-APK artifact from the completed run.

## First launch
1. Allow microphone permission.
2. Tap AI API Key सेट करें and enter your own API key for AI chat. Basic phone commands work without it.
3. Tap the microphone button and speak Hindi commands.

## Starter commands
WhatsApp/YouTube/Chrome खोलो; कैमरा खोलो; बैटरी कितनी है; समय बताओ; तारीख बताओ; Wi-Fi/Bluetooth/सेटिंग खोलो; अलार्म खोलो; Google पर सर्च करो; आवाज़ बढ़ाओ/कम करो।

## Wake phrase limitation
Hey JARVIS is an experimental foreground-only speech-recognition loop. Android SpeechRecognizer is not a dedicated always-on hotword engine. It is not guaranteed with the screen off or while the app is backgrounded. True always-on wake-word detection requires a dedicated wake-word engine, its model/license, and a microphone foreground service subject to Android restrictions.

## Security
Never hardcode API keys in source code or commit them to GitHub. The app stores the key locally in private preferences. This starter does not automate payments or silently send messages.
