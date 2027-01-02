# LTC Books: full guide

[← Back to the download](../README.md)

A simple e-book reader for EPUB files on your phone.

> **Early version.** The book list has been tested. The reading page itself has not: the test phone on the computer couldn't show it. If a book stays blank or the app closes, please report it.

## What it does

- **Your books in one place**, with covers. **Continue reading** is on top.
- **Tap the sides to turn the page**, tap the middle for the buttons. Books in Arabic and other right-to-left languages turn the other way.
- **Text and colour:** text size, font, line spacing, **Light**, **Sepia** or **Dark**, and **Pages** or **Scroll**.
- **Contents** and a slider to move through the book.
- **Remembers your page** in every book.

## Install

1. On your phone, tap [this download link](https://github.com/pouiyhgfc/ltc-books/raw/download/LTC-Books.apk). Your browser may warn about `.apk` files: choose to download anyway.
2. Open the file. Android asks once whether your browser may install apps: allow it, go back and tap **Install**.
3. Open LTC Books. Tap **Allow access**, see below.

You need Android 13 or newer and a 64-bit (arm64) phone, which is nearly every phone from recent years.

### Updates

When there's a new version, a line appears at the top the next time you open the app. Tap **View** to see what's new and **Update** to install it. Your settings stay.

The first time, Android asks whether LTC Books may install apps. Allow it, go back and tap **Update** again. Android then shows its own install screen.

**Settings** shows your version at the top, with the button **Check for updates**. Turn off **Check automatically** if you only want to check yourself. Version 1.1 and older can't do this yet: install the new version once from the download link.

Android only shows e-books to apps with **All files access**. The app opens that settings screen for you: turn on **Allow access to manage all files** and go back. The app uses it to find e-books and to move one to the trash when you ask.

Put an `.epub` file in Downloads and it shows up by itself.

## Good to know

- Only EPUB. For PDF there is [LTC PDF](https://github.com/pouiyhgfc/ltc-pdf).
- Books with copy protection from a store or library can only be read in the app you got them from.
- No reading aloud yet.

## Privacy

The app uses the internet for one thing: looking on GitHub for a new version, at most once a day, and downloading it if you tap **Update**. Nothing about you or your books is sent. As with any website, GitHub does see your IP address. You can turn it off in **Settings**. Pictures or other content that a book wants to load from the internet are blocked. No account, no ads, no tracking. A link in a book opens in your browser. If you have Android's own backup turned on, that backup also holds what this app remembers, such as your settings, what you opened and where you stopped.

## Build it yourself

You need JDK 21 and the Android SDK (platform 37).

```
./gradlew testDebugUnitTest :app:assembleRelease
```

The app ends up in `app/build/outputs/apk/release/`. Without the signing key you get a test version, signed with Android's own debug key. Android won't install that over the version from the Download button: remove that one first, which also removes its settings and your place in each book.

Notes on how it's built (in Dutch): [techniek.md](techniek.md). Sources used: [referenties.md](referenties.md).

## Credits and licence

- [Readium Kotlin Toolkit](https://github.com/readium/kotlin-toolkit), BSD 3-Clause
- [Jetpack Compose and AndroidX](https://developer.android.com/jetpack/androidx), Apache 2.0
- [Figtree](https://github.com/erikdkennedy/figtree) typeface, SIL Open Font License 1.1 ([text](../deel/src/main/assets/OFL-Figtree.txt))

This app is free software under the [GNU GPL 3.0](../LICENSE). You may use, change and share it, as long as you share the source code under the same licence.
