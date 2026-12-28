![Balencio](docs/readme/banner.svg)

Balencio is an Android app for people who buy stock from shops, send parcels to customers cash on delivery, and let resellers send parcels too. It keeps track of three things that are easy to lose: whether you are ahead, who you still have to pay, and where each parcel is.

It works fully offline. Everything is saved on the phone, and the app does not ask for internet access. The only thing it asks for is the camera, to read courier slips.

| Home | Orders | One parcel | It came back |
|---|---|---|---|
| ![Home, with the amount you are ahead by](docs/readme/home.webp) | ![List of parcels by day](docs/readme/orders.webp) | ![One parcel, as a shipping label and receipt](docs/readme/order.webp) | ![Choosing who pays for a returned parcel](docs/readme/return.webp) |

*Names and amounts in the pictures are made up.*

## What it does

- **Parcels.** Write one down once. Delivery and tax come off by themselves, and you see what you keep while you type. Each parcel has a barcode a scanner can read, and moves from Dispatched to Received to Paid.
- **Scan a slip.** Point the camera at a Leopards, TCS, M&P or PostEx slip, or choose a photo of one, and the tracking number, price, weight and courier fill in. You check them, choose who sent it and save. For any other courier, choose Other and type its name.
- **Returns.** When a reseller's parcel comes back, the reseller pays for the delivery. If it was your mistake, switch it to yourself and set the amount.
- **Shops.** What you bought, what you paid and what you still owe, with the full history.
- **Resellers.** What each one has earned, what is still on the way, and what you have paid them.
- **To pay.** Everyone you owe in one list, biggest first, with anyone who owes you kept apart.
- **Reports.** Each month: parcels sent and returned, what you kept, tax, delivery, and profit by reseller.

Anything can be edited or deleted. Deleting asks first and tells you what goes with it, and most changes can be undone.

## How the money is counted

| Parcel | You keep | The reseller gets |
|---|---|---|
| You sent it | Price − tax − delivery | |
| A reseller sent it | Your price, in full | Price − your price − tax − delivery |
| Came back, reseller pays | 0 | − the return amount |
| Came back, you pay | − the return amount | 0 |

Tax is 4% of the price. Delivery is Rs 280 up to 1 kg, Rs 380 up to 3 kg and Rs 480 above that.

**You are ahead by** what you keep from all parcels, minus everything you bought from shops. Stock counts on the day you buy it, so paying a shop later does not change the number.

These rules live in one file, [`CalcEngine.kt`](app/src/main/java/com/balencio/app/data/engine/CalcEngine.kt).

## Run it

You need JDK 17 and the Android SDK with platform 34. The app runs on Android 7.0 and newer.

**In Android Studio:** open the folder, let it sync, and press Run.

**From the command line on Windows:**

```bat
gradlew.bat assembleDebug
gradlew.bat testDebugUnitTest
```

The first command builds the app into `app\build\outputs\apk\debug`. The second runs all the tests on the computer, with no phone needed.

**On your own phone:** turn on USB debugging, plug the phone in, and double-click `run-on-phone.bat`. It builds a full speed version, installs it and opens it. Installing again keeps what is saved.

On Mac or Linux, run `gradle wrapper` once to create the `gradlew` script, which is not in the repository.

## Drawn in code

There are no picture files in the app. The logo, the welcome pages and the pictures on empty pages are drawn with shapes in Kotlin, and they move.

| ![A van driving while a parcel goes from Dispatched to Paid](docs/readme/delivery.webp) | ![A shop opening and its bill sliding out](docs/readme/shop.webp) | ![Coins levelling a scale](docs/readme/balance.webp) |
|---|---|---|

Each plays once and then repeats a quiet loop while it can be seen. If animations are turned off on the phone, the finished picture is simply there.

## Find your way around

Kotlin, XML layouts with ViewBinding, Room, Navigation and Material 3. One activity for logging in, one for the app, and a view model for each screen.

| Under `app/src/main/java/com/balencio/app` | What is there |
|---|---|
| `data/engine` | Every money rule, with no Android code |
| `data/db`, `data/model` | The Room database, its tables, and the updates that keep saved parcels when a new version changes them |
| `data/slip` | Finding the tracking number, price, weight and courier among the words and codes on a slip |
| `data/repository` | The rules for saving: duplicates, returns, undo, accounts |
| `ui/kit` | Shared parts: slips, stamps, barcode, fields, sheets, full screen |
| `ui/art` | The drawings |
| `ui/scan` | The camera page, and reading a chosen photo |
| `ui/home`, `ui/orders`, `ui/common` and the rest | The screens |

The tests open the real screens and use them: they tap, type, turn the phone, and walk through every page on a small phone, a tall one, on its side and with large text.

More to read:

- [Design system](Balencio_Design_System.md): colours, type, parts, motion and wording
- [Scanning a slip](docs/superpowers/specs/2026-12-28-scan-slip-design.md): how it reads, and what it leaves empty
- [Redesign document](docs/superpowers/specs/2026-12-27-balencio-redesign-design.md): what was decided, and why

## Good to know

- The data exists only on the phone. Uninstalling the app deletes it.
- PostEx slips have no weight on them, so that one is always typed in.
- Slips are read on the phone and the picture is not kept. Handwriting is not read. What the app cannot tell for sure, it leaves empty.
- Tests use made-up slips. Real ones show customers' names and addresses, so do not add them here.
- A forgotten password is reset by unlocking the phone, because there is no server to send an email.
- Several people can have accounts on one phone, but they cannot share data between phones.

The app uses the [Sofia Sans](https://github.com/lettersoup/Sofia-Sans) fonts under the [SIL Open Font License](licenses/SofiaSans-OFL.txt). Slips are read with Google's [ML Kit](https://developers.google.com/ml-kit), packed inside the app with its usage reports removed.
