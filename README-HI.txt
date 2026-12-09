SWEETY AI - ANDROID STARTER PROJECT
===================================

Package: com.sweety.ai
App name: SWEETY AI
Version: 1.0

INCLUDED
--------
1. SWEETY, JARVIS aur ULTRON ke teen modes
2. Gemini AI chat (API key manually enter karein)
3. Hindi speech-to-text input
4. Hindi Text-to-Speech replies
5. Hey Jarvis / Hey Ultron phrase par mode switch (jab voice input active ho)
6. YouTube, WhatsApp, Chrome, Camera aur Android Settings launch commands
7. Time aur date commands
8. Blue JARVIS, red ULTRON aur pink SWEETY themes
9. GitHub Actions debug APK build workflow

TERMUX BUILD NOTE
-----------------
Android APK build ke liye Android SDK + Gradle + JDK 17 chahiye.
Is ZIP mein Gradle wrapper binary include nahi hai. GitHub par upload karke
Actions tab > Build SWEETY AI APK > Run workflow se build kar sakte hain.
Artifact "SWEETY-AI-debug-apk" se app-debug.apk milega.

GEMINI API
----------
App kholkar API KEY par tap karein aur apni Gemini API key paste karein.
Key sirf app ke current session ki memory mein rakhi jaati hai.
APK ke andar client-side API key ko production secret na samjhein.
Public release ke liye secure backend/proxy banana chahiye.
Current model ID: gemini-2.5-flash. Availability Google AI Studio/API project
par depend karti hai.

VOICE LIMITATION
----------------
Voice button Android speech recognition activity ko kholta hai.
Hey Jarvis / Hey Ultron mode switching voice recognition ke active session
mein kaam karti hai. App band hone par background always-listening wake-word
service abhi included nahi hai.

NEXT FEATURES TO BUILD
----------------------
Chat history/cloud sync, login, secure backend, image generation, photo
understanding, web search, file assistant, advanced hands-free wake-word
foreground service, accessibility-based in-app automation.
