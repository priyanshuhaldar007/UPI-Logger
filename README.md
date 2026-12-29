# UPI Note Logger

An Android app that turns UPI payment screens into a reviewable, exportable log.

UPI apps show the amount and payee on one screen and the note you typed on another, which makes it hard to get "what was this payment for?" into a spreadsheet. UPI Note Logger captures both screens from a floating overlay, reads them with on-device OCR, pairs them into one record, and exports the result as CSV.

The parser and crop regions are currently tuned for [super.money](https://super.money). Other UPI apps are not supported yet.

## How it works

1. Start a capture session from the app and grant the overlay and screen capture permissions.
2. Open a payment in super.money. Tap **A** on the overlay on the payment result screen (amount, payee, VPA).
3. Open the payment details and tap **B** (note, transaction IDs).
4. The two captures are merged into one record.
5. Check the records in **Review**, fix any OCR mistakes, then export.

## Features

- **Floating capture overlay** with separate A and B buttons
- **On-device OCR** using ML Kit text recognition, run on cropped regions to reduce noise
- **Automatic pairing** by UPI reference number, falling back to the most recent unpaired capture of the other type within 10 minutes
- **Manual merge** for pairs the app misses
- **Review tools**: swipeable card stack or list, search, filters and editing, with the original screenshot at hand
- **Re-analyze all**: rerun OCR and parsing on saved captures after the parser improves
- **CSV export** to `Downloads/UpiNoteLogger` or the share sheet, with a UTF-8 BOM so ₹ displays correctly in Excel
- **Storage controls**: delete a month of data or all saved screenshots

## Architecture

```
super.money screen
      │  tap A or B
      ▼
CaptureOverlayService    MediaProjection frame, saved as PNG, then cropped
      ▼
OcrProcessor             ML Kit text, rebuilt in reading order
      ▼
FieldParser              amount, payee, VPA, reference number, note
      ▼
TransactionRepository    pairs A with B, handles merging and reprocessing
      ▼
Room database
      ▼
MainViewModel            StateFlow
      ▼
Compose UI               Home, Review, Export ──► CsvExporter
```

Source lives in `app/src/main/java/com/priyanshuhaldar/upinotelogger/`:

| Path | Responsibility |
|---|---|
| `service/` | Foreground service, floating overlay and screen capture |
| `ocr/` | ML Kit wrapper and text normalization |
| `parser/` | Extracts fields from OCR text |
| `data/` | Room entity, DAO, database and repository |
| `export/` | CSV generation and sharing |
| `ui/` | Compose screens, components, theme and view model |

**Stack:** Kotlin, Jetpack Compose, Material 3, Room, Coroutines and Flow, ML Kit, Coil.

## Building

You need JDK 17 or newer, and an Android Studio version that supports Android Gradle Plugin 9.1 with the Android 36.1 SDK installed. The app runs on Android 7.0 (API 24) and up.

1. Clone the repository:

   ```bash
   git clone https://github.com/priyanshuhaldar007/UPI-Logger.git
   cd UPI-Logger
   ```

2. Create the debug keystore. The build expects `debug.keystore` in the project root, and it is not committed:

   ```bash
   keytool -genkeypair -keystore debug.keystore -storepass android \
     -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 \
     -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
   ```

3. Open the folder in Android Studio, let Gradle sync, and run the `app` configuration on a device.

The Gradle wrapper scripts are not committed yet. To build from the terminal, install Gradle 9.3.1 and generate them first:

```bash
gradle wrapper --gradle-version 9.3.1
./gradlew assembleDebug
```

## Tests

```bash
./gradlew testDebugUnitTest
```

`FieldParserTest` covers field extraction from OCR text. `TransactionRepositoryTest` uses Robolectric to cover pairing, merging and reprocessing.

## Privacy

- OCR runs on the device. The app has no server or account, and its code makes no network requests.
- The app's own manifest does not request internet access. Libraries can add permissions when manifests are merged, so check the merged manifest if this matters to you.
- Screenshots and records are kept in the app's private storage. Exported CSV files are not private, because they go to the shared Downloads folder.
- Android backup is enabled with default rules, so app data may be included in your device's cloud backup.

## Known limitations

- Crop regions are fixed percentages of the screen, so unusual aspect ratios may read poorly.
- The 10 minute pairing fallback can join the wrong captures if you log several payments quickly. Check merged records before exporting.
- There are no database migrations yet. A schema change currently clears saved records.
