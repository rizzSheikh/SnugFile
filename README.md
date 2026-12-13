# SnugFile

Make a photo or PDF fit a size limit, for job, exam, visa and government upload forms.

- Everything happens on your phone. No internet permission, and no other permissions either.
- No accounts, ads, analytics or trackers.
- Your original file is never changed.

**Status:** version 1.0.0, all the features below work. Android 7.0 (API 24) and up.

## Download

**[Download SnugFile 1.0.0 (APK, 1.5 MB)](https://github.com/rizzSheikh/SnugFile/releases/download/v1.0.0/SnugFile-1.0.0.apk)**

Open the file on your phone and allow your browser to install apps when Android asks. All versions are on the [releases page](https://github.com/rizzSheikh/SnugFile/releases).

## How it works

1. Pick a photo or PDF, or share one to SnugFile from another app.
2. Set the size limit.
3. Tap **Make it fit**, check the preview, then save or share.

## Features

### Size limits

- One-tap limits: 50 KB, 100 KB, 200 KB, 300 KB and 1 MB.
- Or type your own maximum, and a minimum if the form has one, in KB or MB.
- Forms disagree on what a KB is, so the maximum counts it as 1000 bytes and the minimum as 1024.
- A result below your minimum is padded up to it. The picture does not change.

### Photos

- Opens JPEG, PNG, WebP and HEIC/HEIF (where your phone can decode it). Saves as JPEG.
- Keeps the best quality that fits, and shrinks the picture only when quality is not enough.
- Set an exact pixel size (width and height); the photo is cropped to that shape.
- Crop freely, square (1:1) or to your pixel size's shape, by dragging or with buttons.
- Keeps the photo upright, fills transparency with white, and removes metadata such as location.
- A JPEG that already fits and carries no private metadata is passed through unchanged.

### PDFs

- A PDF that already fits is kept as it is.
- Otherwise each page is turned into a picture at the best quality that fits, with page-by-page progress.

### Result, save and share

- Shows the size before and after, with page count or pixel size.
- Preview with pinch to zoom and swipe between pages.
- If the file cannot fit, it says so and shows the smallest size reached.
- Saving reads the saved file back to check it, and never writes over an existing file.
- Suggests a name with the size in it, such as `photo_195KB.jpg`.
- Share straight to another app.

## Limitations

- Rebuilt PDFs lose selectable and searchable text.
- PDFs that need rebuilding can have up to 100 pages.
- Password-protected PDFs cannot be opened.
- Files up to 100 MB.
- English only.

## Build

Android Studio, or:

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug
./gradlew :app:connectedDebugAndroidTest   # tests on a connected phone
```

Kotlin, Jetpack Compose, Material 3, Koin, Navigation Compose.

## Licence

SnugFile is free software under the [GNU General Public License v3.0 or later](LICENSE), with no warranty.
