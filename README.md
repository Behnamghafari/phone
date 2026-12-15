# Phone

A modern Android phone app designed to become the device's default dialer.

## Product direction

- Minimal, polished Persian-first interface with RTL support.
- Default Dialer integration using Android Telecom.
- Contacts, recent calls, and a dedicated in-call experience.
- Per-number actions for calls, SMS, WhatsApp, and Telegram.
- Iranian caller identification using lawful public sources, with source and confidence indicators.
- Contact discovery limited to public, authorized data and privacy-respecting matching.

## Android

- Kotlin and Jetpack Compose
- AndroidX and Android Telecom
- Minimum SDK: 26
- Compile / Target SDK: 35
- Application ID: `ir.behnamghafari.phone`

## Build and tests

GitHub Actions runs unit tests, builds the debug APK, and stores it as a workflow artifact. Each development build increments the app version before testing.

## Latest fix

- Version 1.0.6 fixes startup initialization by deferring SharedPreferences reads until the Activity is created.


## Language and number formatting

- The interface follows the device language: Persian uses right-to-left layout; other supported system languages use left-to-right layout with English labels.
- Phone numbers and numeric keypad digits are always displayed with Latin digits (0–9).
- The in-call screen follows the same language and layout direction.
