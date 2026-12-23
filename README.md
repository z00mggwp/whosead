> **Note:** This project is no longer actively developed. The code and releases stay available.

# whosead

A full screen ad pops up on your Android phone, and you did not even open an app. Which one was it? `whosead` names it, and the button to uninstall it is right below.

![whosead names Super Flashlight as the app behind the ad](docs/phone.png)

(Super Flashlight is made up. It is the app that the tests use.)

## Use it

1. Download `whosead.apk` from [Releases](https://github.com/z00mggwp/whosead/releases) on your phone and open it. Android 8 or newer.
2. Allow it to see which app was on the screen. It asks for this once.
3. The next time an ad pops up, close it and open whosead.

The app has no internet permission, so the list cannot leave your phone. Nothing runs in the background: Android keeps the list by itself, so ads from before the installation are found too.

Android warns about every app that is not from the Play Store. The file is built by GitHub from this code, and `SHA256SUMS` lets you check it. A newer version may ask you to uninstall the old one first.

## How it knows

Android notes every screen that comes to the front, with the name of the app and of the screen. The big ad networks always use the same screen names. So:

- **This one did it**: an app came up with the screen of an ad network, without having been open. Ads inside a game you are playing do not count.
- **Take a look at this**: an app without an icon came to the front. That can be harmless, a keyboard for example.
- Everything else of the last 24 hours is in the list below, so you can look up the minute yourself.

## What it cannot see

- Ads drawn over the screen without a screen of their own ("display over other apps").
- Ads in notifications, and web pages an app opens in your browser. The list then shows the browser and what was there before it.
- Apps that came with the phone are never accused, even if they show ads.
- An ad network it does not know, if the app has an icon. [Add yours](https://github.com/z00mggwp/whosead/issues/1).

It was tested in emulators of Android 9 and 14 with a pretended ad app, not yet with a real one.

## Build it

Open the folder in Android Studio, or run `gradle :app:testDebugUnitTest :app:assembleDebug` with Gradle 8.9 and Java 17. See [CONTRIBUTING.md](CONTRIBUTING.md). MIT license.
