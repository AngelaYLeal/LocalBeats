# LocalBeats – offline Spotify-style local music player - CREATED WITH CLAUDE

Kotlin + Jetpack Compose + Media3 + Room. No internet permission, no login.

## Build the APK (beginner checklist)
1. Install Android Studio from https://developer.android.com/studio (accept the defaults).
2. Unzip LocalBeats.zip. In Android Studio choose File > Open and select the "LocalBeats" folder
   (the one that contains settings.gradle.kts). Click "Trust Project".
3. Wait for "Gradle sync" (bottom bar) to finish; the first time it downloads a lot.
   - If it says "Install missing SDK Platform 35", click the blue link and accept.
   - If it offers to upgrade Gradle/Android Gradle Plugin, choose "Don't remind me / Not now".
4. Build > Build Bundle(s) / APK(s) > Build APK(s).
5. Click "locate" in the popup, or open app/build/outputs/apk/debug/app-debug.apk.
6. Copy app-debug.apk to your phone (USB cable, Google Drive, Telegram "Saved Messages"...).
7. On the phone: open the file, allow "Install unknown apps" for the app you opened it from, tap Install.
8. Open LocalBeats, tap "Allow access to music" and allow notifications.
