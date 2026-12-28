# Phone Assistant

A Persian-first Android companion for recent calls and contact management.

## Product direction

- The app has two main destinations: **Home** (recent calls) and **Contacts**.
- It does not become the device's default dialer and does not provide its own keypad.
- Every call action hands the number to Android's native dialer with `ACTION_DIAL`.
- Contact and call details provide quick access to installed messaging apps.
- Installed messaging apps are detected through Android package visibility; unavailable apps are shown as not installed.
- WhatsApp and Telegram use their phone-based conversation links when the recipient can be resolved by those services.
- Other messengers are opened when installed. If their public Android integration does not expose a supported phone-to-chat link, the user may need to select the contact inside that messenger.
- No message is sent automatically.

## Android

- Kotlin and Jetpack Compose
- Minimum SDK: 26
- Compile / Target SDK: 35
- Application ID: `ir.behnamghafari.phone`

## Build and tests

GitHub Actions runs unit tests, builds the debug APK, and stores it as a workflow artifact. Increment the app version before each validation build.
