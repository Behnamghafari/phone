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


## Smart Discovery service

The Android app's **کشف هوشمند** page uses a small Cloudflare Worker as a secure proxy to Brave Search. The Brave API key must never be placed in the APK or in this repository.

1. Create a Brave Search API key from https://api-dashboard.search.brave.com/ and review its current pricing and terms.
2. Install Wrangler and authenticate with your Cloudflare account:
   `npm install --global wrangler`
   `wrangler login`
3. From `discovery-worker/`, configure both server-side secrets:
   `wrangler secret put BRAVE_API_KEY`
   `wrangler secret put APP_ACCESS_TOKEN`
   Use a long random value for `APP_ACCESS_TOKEN` (for example, generate one with `openssl rand -hex 32`). Keep that value private.
4. Deploy the Worker:
   `wrangler deploy`
5. In the app, open **کشف هوشمند → تنظیم سرویس**, enter the deployed Worker HTTPS URL and the same app access token.

The Worker searches public web pages with Iran/Persian targeting. It only extracts phone numbers and emails present in returned public titles/snippets; it does not verify ownership or guarantee that a number belongs to the searched person/business. Users must open and review the cited source before relying on a number. The feature is manual and does not run on incoming calls.
