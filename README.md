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

## Smart Discovery — free search

The **کشف هوشمند** screen searches public web results for people or businesses. It uses DuckDuckGo's public HTML search page through a small Cloudflare Worker. No paid search API, API key, or subscription is used.

1. Create a Cloudflare account and install Wrangler:
   `npm install --global wrangler`
2. Authenticate:
   `wrangler login`
3. From `discovery-worker/`, deploy:
   `wrangler deploy`
4. In the app, open **کشف هوشمند → تنظیم سرویس** and enter the deployed Worker HTTPS URL.

The Worker does not require secrets. Cloudflare Workers has a free usage allowance; usage beyond that allowance is not part of this design and must not be enabled with paid billing. DuckDuckGo's HTML page is not an official structured search API, so automated access can be rate-limited or temporarily blocked. Search availability is best-effort, not guaranteed.

Only phone numbers and emails visible in public result titles/snippets are extracted. A result is not proof that a number belongs to the searched person or company. Always open the source and verify it before saving or calling. The feature is manual and never runs automatically on incoming calls.
