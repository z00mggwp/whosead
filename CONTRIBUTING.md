# Contributing

- `Judge.kt` decides and knows nothing of Android. A new ad network is one line in `AD_SCREENS`, with a test if its name could be mistaken for something else.
- `Phone.kt` asks Android, `MainActivity.kt` draws the page. No libraries are used.
- Texts are in `app/src/main/res/values/strings.xml`. For a new language, copy the file to `values-xx`.
- `emulator-test.sh` shows a pretended ad (`badapp`) in an emulator and checks what whosead says.
