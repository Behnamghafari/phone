# Phone Assistant

A Persian-first Android companion for recent calls and contact management.

## Product direction

- The app has two main destinations: **Home** (recent calls) and **Contacts**.
- It does not become the device's default dialer and does not provide its own keypad.
- Every call action hands the number to Android's native dialer with `ACTION_DIAL`.
- Contact and call details provide quick access to installed messaging apps.
- Installed messaging apps are detected through Android package visibility; unavailable apps are shown as not installed.
- WhatsApp and Telegram use their phone-based conversation links when the recipient can be resolved by those services.
- Eitaa, Bale, Rubika, and Soroush Plus open username-based profile/chat links when a username is available. If only a phone number is known, the app asks for that person's messenger username and saves it locally for future direct access.
- The Messenger tab searches the phone's local contacts by name or number and can open a supplied public username link. It does not claim to search private messenger directories where no supported public interface exists.
- No message is sent automatically.

## Android

- Kotlin and Jetpack Compose
- Minimum SDK: 26
- Compile / Target SDK: 35
- Application ID: `ir.behnamghafari.phone`

## Build and tests

GitHub Actions runs unit tests, builds only the signed optimized Release APK, verifies its signature, and stores it as a workflow artifact. Increment the app version before each validation build.
