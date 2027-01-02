# LTC Books

[<img src="docs/download.svg" alt="Download LTC Books" width="360">](https://github.com/pouiyhgfc/ltc-books/raw/download/LTC-Books.apk)

A simple e-book reader for EPUB files on your phone.

> **Early version.** The book list has been tested. The reading page itself has not: the test phone on the computer couldn't show it. If a book stays blank or the app closes, please report it.

## What it does

- **Your books in one place**, with covers. **Continue reading** is on top.
- **Tap the sides to turn the page**, tap the middle for the buttons. Books in Arabic and other right-to-left languages turn the other way.
- **Text and colour:** text size, font, line spacing, **Light**, **Sepia** or **Dark**, and **Pages** or **Scroll**.
- **Contents** and a slider to move through the book.
- **Remembers your page** in every book.

## Install

1. On your phone, tap the **Download** button above, or [this link](https://github.com/pouiyhgfc/ltc-books/raw/download/LTC-Books.apk). Your browser may warn about `.apk` files: choose to download anyway.
2. Open the file. Android asks once whether your browser may install apps: allow it, go back and tap **Install**.
3. Open LTC Books. Tap **Allow access**, see below.

You need Android 13 or newer and a 64-bit (arm64) phone, which is nearly every phone from recent years. Updates install over the old version and keep your settings.

Android only shows e-books to apps with **All files access**. The app opens that settings screen for you: turn on **Allow access to manage all files** and go back. The app uses it to find e-books and to move one to the trash when you ask.

Put an `.epub` file in Downloads and it shows up by itself.

## Good to know

- Only EPUB. For PDF there is [LTC PDF](https://github.com/pouiyhgfc/ltc-pdf).
- Books with copy protection from a store or library can only be read in the app you got them from.
- No reading aloud yet.

## Privacy

The app has no internet permission, so it can't send anything. No account, no ads, no tracking. A link in a book opens in your browser. If you have Android's own backup turned on, that backup also holds what this app remembers, such as your settings, what you opened and where you stopped.

## Build it yourself

You need JDK 21 and the Android SDK (platform 37).

```
./gradlew testDebugUnitTest :app:assembleRelease
```

The app ends up in `app/build/outputs/apk/release/`. Without the signing key you get a test version, signed with Android's own debug key. Android won't install that over the version from the Download button: remove that one first, which also removes its settings and your place in each book.

Notes on how it's built (in Dutch): [docs/techniek.md](docs/techniek.md).

## Credits and licence

- [Readium Kotlin Toolkit](https://github.com/readium/kotlin-toolkit), BSD 3-Clause
- [Jetpack Compose and AndroidX](https://developer.android.com/jetpack/androidx), Apache 2.0
- [Figtree](https://github.com/erikdkennedy/figtree) typeface, SIL Open Font License 1.1 ([text](deel/src/main/assets/OFL-Figtree.txt))

This app is free software under the [GNU GPL 3.0](LICENSE). You may use, change and share it, as long as you share the source code under the same licence.
