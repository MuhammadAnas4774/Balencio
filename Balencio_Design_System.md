# Balencio design system: Parcel Slip

How the app looks and why, for anyone changing a screen. The money rules and the reasons behind each choice are in [the redesign doc](docs/superpowers/specs/2026-12-27-balencio-redesign-design.md).

The idea: every record looks like a courier's label. A white or peach slip, a tear line where the money begins, a barcode, and a rubber stamp for the status. Everything around those pieces stays plain and has plenty of space.

The logo is a B that is one of these slips. The upper bowl is the peach label with a barcode that rises like a chart, the lower bowl is the paper with a parcel on it, and the tear line runs across its waist. Its shape follows the B of the title font. `LogoView` draws it in the app, the app icon uses the same shapes, and `brand/balencio-mark.svg` is a copy for use elsewhere. The earlier logo is in `brand/old`.

## Colour

Only these. They are in `res/values/colors.xml`.

| Name | Value | Used for |
|---|---|---|
| `purple_900` | `#312C51` | Headers, bottom bar, dark buttons, words on peach |
| `purple_600` | `#48426D` | Small text, second buttons on purple, Dispatched |
| `peach_400` | `#F0C38E` | Main button, slips that hold a total, Received |
| `coral_400` | `#F1AA9B` | Return |
| `success_500` | `#3FA66B` | Paid parcels |
| `payment_surface_icon` | `#C8E6C9` | Behind the word Paid, and behind payments |
| `purchase_border` | `#E0DAF5` | Behind the word Dispatched, and quiet buttons |
| `error_500` | `#E1574C` | The box and icon of a field with a mistake |
| `ink_900` | `#1E1B33` | Normal text |
| `ink_500` | `#8884A3` | Field outlines and dashes. Never words: too faint |
| `ink_100` | `#E7E4F0` | Thin lines, light text on purple |
| `surface_50`, `surface_0` | `#F7F5F2`, `#FFFFFF` | Page, slips |

- Words on peach, coral or green are always dark.
- A mistake is written in purple with a red icon and outline, because the red is too light for small words.
- A status always shows its word, never colour alone.

## Type

Both fonts are packed in the app, so they work offline.

| Style | Font and size | Used for |
|---|---|---|
| `Text.Display` | Sofia Sans Extra Condensed Black, up to 104 | The one big number or tracking number on a page |
| `Text.Title` | Extra Condensed ExtraBold, 40 to 48 | Page and sheet titles |
| `Text.Number` | Extra Condensed ExtraBold, 28 to 42, even-width digits | Every amount |
| `Text.Section` | Sofia Sans ExtraBold, 19 | Headings inside a page |
| `Text`, `Text.Strong` | Sofia Sans, 17 | Normal words, names |
| `Text.Small` | Sofia Sans, 15 | The second line under a name |

A big number shrinks to fit its place instead of being cut off.

## Space and shape

- 24dp page margins and slip padding, 14dp between slips, 28dp between sections.
- Corners 10dp. Sheets 20dp. Stamps 4dp.
- Main buttons are 60dp high. Nothing you tap is under 48dp.
- Slips are set apart by space, not by outlines or shadows.
- One peach button on a page: the next thing to do.

## Full screen

The app uses the whole screen. The battery bar and the phone's own bottom bar are hidden on every page, sheet and question, and swiping in from the top or bottom edge shows them for a moment.

- Pages come from `FullScreenActivity`. Questions are shown with `ask()`, never `show()`, or the bars come back.
- Colour runs up behind the camera, and words start below it: use `belowCamera()` on the first block of a page. `HeaderView` already does.
- The keyboard pushes the page up, and the bottom bar steps aside for it.

## Parts

All in `ui/kit`. Build screens from these before drawing anything new.

| Part | What it does |
|---|---|
| `TearView` | Dashes with a notch cut from each edge. Goes above the money |
| `StampView` | A parcel's status, tilted 4 degrees |
| `BarcodeView` | A real Code 128 barcode of the tracking number |
| `FieldView`, `DateFieldView` | Name above, box, then a hint or mistake below |
| `OneLineView` | A tracking number, written smaller when it is long so it stays on one line |
| `HeaderView` | Back, title and one button on inner pages |
| `BottomBarView` | Four tabs and the + button |
| `EmptyView` | What belongs in an empty list, and the button to add it |
| `Sheet` | A panel from the bottom, for a short question |
| `Money`, `Dates` | How every amount and day is written |
| `CourierView` | The four usual couriers as one-tap choices, and Other with a box for its name. In `ui/orders` |
| `SlipFrameView` | The outline of a slip over the camera, notches and all. In `ui/scan` |

A number the app filled in by itself says where it came from under its box ("From the slip"), until the person changes it. If the app is not sure of a number, it leaves the box empty and says so. "Could not read it" and "the slip does not have it" are different, and it says which.

## Motion

Motion shows what changed and nothing else.

- A stamp presses down when a status changes in front of you, with a short vibration.
- Pages slide in slightly, tabs only fade, buttons shrink to 97% under the finger.
- Under 300ms, except sheets at 380ms. Starts fast and slows down.
- With animations off in the phone's settings, nothing moves.

## Drawings

There are no picture files in the app. Every picture is drawn in code, in the app's colours, and moves. They are in `ui/art`, all built on `SceneView`.

| Drawing | Where | What happens |
|---|---|---|
| `LogoView` | Opening, log in | The label arrives, the paper feeds out from the tear line, the bars rise and the parcel lands on it. About a second. Tap it to see it again |
| `DeliveryScene` | Welcome 1, an empty Home | A van drives in. A parcel travels its route, stamped Dispatched, Received, then Paid |
| `ShopScene` | Welcome 2, no shops yet | The awning unrolls, stock lands on the shelf, the bill slides out |
| `BalanceScene` | Welcome 3, no resellers yet, nothing to pay | A parcel tips the scale, and coins drop until it is level |
| `ParcelScene` | An empty list | A parcel drops in and lands |

- Each plays its entrance once when it is first seen. After that only a quiet loop runs, and it stops while hidden.
- One thing leads in every scene, and the rest follow it. Nothing makes the person wait: buttons work from the start.
- With animations off in the phone's settings, the finished picture is simply there.
- Pieces that keep their shape are a `sprite`: drawn once, then only moved, turned or faded. Check a new scene on a phone with the lab page in the test build; it should not miss frames.
- A new picture means a new scene, never an image file. A test fails if one is added.

## Words

- Say it the way people say it: "It came back", "You keep", "Pay all Rs 17,500".
- The button says what will happen, and the message afterwards uses the same word.
- A mistake says how to fix it: "Type it like 03001234567".
- Before deleting, say what else goes and how much is still owed. If it can be undone, offer Undo.
- Capital letter at the start only.
- Amounts are `Rs 6,660`, whole rupees, digits 0 to 9 whatever the phone's language. A minus goes in front: `−Rs 280`.

## Checks before a screen is done

- 320dp and 412dp wide, and with 1.5x text: nothing cut off.
- Rs 12,345,678 and a 40-letter name.
- Empty, and with a mistake showing.
- Phone turned halfway through a form: nothing typed is lost.
- Screen reader: icon buttons have names, headings are marked.
