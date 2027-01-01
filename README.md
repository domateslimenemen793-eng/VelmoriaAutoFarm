# Velmoria Auto Farm (Android project)

This is an Android Studio project, not a prebuilt APK.

## Build
1. Open this folder in Android Studio.
2. Allow Gradle sync and install Android SDK Platform 35 if prompted.
3. Build > Build Bundle(s) / APK(s) > Build APK(s).
4. Install the generated APK on your Android phone.

## Use
1. Open the app and tap "Erişilebilirlik iznini aç".
2. Enable "Velmoria Auto Farm" under Android Accessibility settings.
3. Return to the app. Enter the attack and HP-potion button coordinates on a 0–1000 screen scale.
4. Start the farm; stop it from the app.

## Important limitations
- Potion use is timer-based, not triggered by actual HP-bar detection.
- Coordinates may need recalibration after screen rotation or resolution changes.
- Android may restrict accessibility gestures while another app is active; test cautiously.
- This tool does not move the character or detect enemies. It repeats taps only.
- Use only where the game's rules permit automation.
