# Balencio redesign: Parcel Slip

Date: 27 December 2026. Branch: `redesign`. Status: approved 27 December 2026.

## What this is for

Balencio keeps the money straight for someone who buys stock from shops, sends parcels to customers, and lets resellers send parcels too. It has to answer three questions fast: am I ahead, who do I still have to pay, and where is each parcel.

The app already has the right parts. It does not look finished, several buttons do nothing, and some totals are wrong. This redesign rebuilds every screen in the Parcel Slip look, fixes the totals, and makes every button work.

**Goals**

- Every screen redesigned, with plenty of space, in the colours the app already has.
- Every total correct, with tests that prove it.
- No dead buttons. Add, edit and delete work everywhere.
- For each returned parcel, you choose who pays and how much.
- Smooth on a normal phone. Works fully offline.
- Data already saved in the app is kept.

**Not included:** cloud backup or sync, more than one person sharing data, iPhone, dark mode, Play Store release. The data lives only on the phone, so uninstalling the app erases it.

**This has failed if** it feels cramped, a total is wrong, an update loses saved data, or a button does nothing.

## Approaches considered

| Look | Trade-off |
|---|---|
| A. The Balance: one large scale showing in against out | Strong Home screen, but the idea does not carry over to lists and forms |
| **B. Parcel Slip: every record looks like a courier label (picked)** | Belongs to this business and works on every screen. The first version was too tight, so this one has fewer lines and boxes and bigger gaps |
| C. Khata: a ruled account book | Familiar and calm, but the plainest of the three |

| How to build it | Trade-off |
|---|---|
| **Keep Kotlin, XML screens and the current database (picked)** | Saved data stays and the working logic is reused |
| Rewrite in Jetpack Compose | Modern, but rewrites working code for no visible gain |

Pictures of the main screens are on the design board, page "Parcel Slip".

## Money rules

Amounts are whole rupees on screen. Delivery (280 up to 1 kg, 380 up to 3 kg, 480 above) and 4% tax stay as they are.

### One parcel

| Parcel | You keep | Reseller gets |
|---|---|---|
| You sent it | customer pays − tax − delivery | nothing |
| A reseller sent it | your price, in full | (customer pays − your price) − tax − delivery |
| Came back, reseller pays | 0 | − the return amount |
| Came back, you pay | − the return amount | 0 |

A returned parcel has no tax and no sale. This replaces formula 6 and formula 10 in the PDF, which still counted the parcel's price after it came back.

### Who pays for a return

- "It came back" opens a sheet asking who pays the delivery and how much.
- **Sent by a reseller:** "Reseller pays" is already selected. You can switch to "I pay".
- **Sent by you:** you pay. There is no reseller to charge, so only the amount is asked.
- The amount starts at the parcel's delivery charge. You can change it to anything from 0 up.
- A sentence under the amount says exactly what will happen, before you save.
- You can change the choice later from the order page, or undo the return.

### What you owe

- **A shop:** everything bought minus everything paid.
- **A reseller:** their profit on Received and Paid parcels, minus returns charged to them, minus what you already paid them.
- **Below zero** means they owe you. The app says "Bilal owes you Rs 280". It is not mixed into the total you owe others.
- Paying more than you owe is allowed, but the app asks first: "That is Rs 500 more than you owe. Save it as an advance?"

### The big number on Home

**You are ahead by = what you keep from all parcels − everything you bought from shops.** Below zero it reads "You are behind by".

This changes formula 15 in the PDF, which goes wrong in two ways:

- **Paying a shop makes you look richer.** Buy stock for 10,000 and keep 15,000 from parcels: you are 5,000 ahead. After you pay the shop its 10,000, the PDF formula says 15,000. The right answer is still 5,000.
- **A reseller's profit is taken off twice** until you pay them. On a parcel where you keep 4,500 and Hina earns 980, the PDF formula says 3,520 until she is paid.

"What you keep" covers Dispatched, Received and Paid parcels, plus any returns you paid for.

## Look

**Colours.** Only the app's existing colours.

| Role | Colour |
|---|---|
| Headers, bottom bar, main text on peach | purple `#312C51` |
| Second purple, small text, Dispatched | `#48426D` |
| Main button, totals slip, Received | peach `#F0C38E` |
| Returned | coral `#F1AA9B` |
| Paid | green `#3FA66B`, with tint `#C8E6C9` |
| Mistakes and delete | red `#E1574C` |
| Page background, slips | `#F7F5F2`, `#FFFFFF` |

Grey `#8884A3` is too faint for small text on white, so small text uses `#48426D`. Text on peach, coral or green is always dark. Red words on a white page are drawn in purple with a red icon, because the red is too light for small text.

**Type.** Sofia Sans for words, Sofia Sans Extra Condensed for numbers and titles. Both are free to use and are packed inside the app, so they work offline.

**Space.** 24dp page margins, 24dp inside slips, 14dp between slips, 28dp between sections. Corners are 10dp, and sheets 20dp. Buttons are 60dp high; nothing you tap is under 48dp. Slips are separated by space, not outlines.

**Signature pieces**

- **Slip:** white or peach, with a dashed tear line and two notches where the money part begins.
- **Barcode:** a real Code 128 barcode of the tracking number, so a scanner can read it.
- **Stamp:** the status, slightly tilted, always with the word and never colour alone.
- **Parcel icon:** a small box in the status colour.

**Motion.** Motion only shows what changed: the stamp presses down with a short vibration when a status changes, sheets slide up, a slip opens into its order page, buttons shrink slightly under the finger. Everything is under 300ms, except sheets at 380ms. With animations turned off in the phone's settings, screens change with no movement.

## Screens

**Opening.** The 3 second wait is removed. A new app icon, a parcel box in peach on purple, is also the opening screen.

**Welcome.** Three short pages, shown once, with "Skip".

**Log in and Sign up.** One field for phone or email; capital letters do not matter. Signing up takes you straight into the app. Mistakes show under the field they belong to.

**Forgot password.** The app has no server, so no email can be sent. You enter your phone or email, confirm it is your phone with its own PIN or fingerprint, then set a new password. If the phone has no lock, you must enter both the phone number and the email on the account.

**Home.** The big number, what it is made of, parcels by status, and how much you owe shops and resellers. Tapping the big number shows it in parts: already paid to you, still to come, lost on returns, and bought from shops. Tapping a parcel status opens that list. Tapping Shops or Resellers opens To pay.

**To pay.** Everyone you owe, biggest first, with "Pay" on each, and a separate part for anyone who owes you. This replaces the pie chart page.

**The + button.** A sheet: New parcel, Stock bought, Pay a shop, Pay a reseller, New shop, New reseller.

**Orders.** Slips grouped by day, with status chips, search by tracking number, and a filter sheet for dates and reseller. Active filters show as removable chips. The total always matches the list shown.

**One order.** The label, the stamp, and how the money splits. The main button is the next step: "Mark as received", then "Mark as paid". "It came back" is available until the parcel is paid. The menu has Edit, Change status and Delete.

**New or edit parcel.** "You keep" updates while you type. For a reseller's parcel, a field for your price and a line with their profit appear. A tracking number already used is refused, with a link to that order. A loss is shown but not blocked.

**Shops, One shop, New or edit shop.** The list shows what you owe each shop, biggest first. A shop's page has the balance, "Add purchase", "Record payment", and one history of purchases and payments with a date filter. Tapping an entry edits or deletes it. Two shops cannot have the same name.

**Resellers, One reseller, New or edit reseller.** Built the same way as shops: what you owe them, what is still on the way, their parcels, "Pay" and past payments.

**Reports.** One page per month: parcels sent, came back, what you kept, tax, delivery, lost on returns, bought from shops, and profit by reseller.

**Account.** Your name and phone, change password, log out, and the "Made By Thara" line that is on Home today.

**Everywhere**

- An empty list says what goes there and has the button to add it.
- Deleting asks first and says what else goes with it. Deleting a shop removes its purchases and payments. Deleting a reseller removes their payments; their parcels stay, marked "Deleted reseller". If money is still owed, the message says how much.
- After a change that can be reversed, a short message offers "Undo".
- Leaving a form with unsaved typing asks first.
- Screens work with large text and with the screen reader.

## Problems being fixed

| Problem today | Fix |
|---|---|
| Total owed to shops is wrong as soon as a shop has several purchases or a payment | Add purchases and payments separately |
| Total owed to resellers does not update after a payment or status change | Recalculate from live data |
| The order list can show the wrong filter after a change | One live query per filter |
| A shop's opening balance can be lost, because the form closes before saving finishes | Close only after saving. Same for every form |
| Quick actions, the resellers card and Forgot password do nothing | All work or are replaced |
| "0 Transactions" and "Good morning" are fixed text | Real values, or removed |
| No log out, edit, or delete for most things | Added everywhere |
| Date and reseller filters exist in code but have no buttons | Filter sheet |
| Reseller list shows "—" for profit | Real balance |
| Capital letters in an email can block log in or allow two accounts | Same handling in both places |
| Every parcel on a reseller's page has the same status dot | Correct status |
| The parcel date picker always opens on today | Opens on the chosen date |
| Leaving Shops while it loads can crash | Loading stops with the screen |
| The debt chart uses the shop colour when only resellers are owed | Chart replaced by To pay |
| The shop date filter only clears with a long press | A visible clear button |
| No app icon | New icon |
| "Received" label is peach on pale peach and cannot be read | Dark text |

## For the builder

- **Structure.** Keep the single-module MVVM setup with Repositories, ViewModels and XML with ViewBinding. All money rules live in `CalcEngine`, with no Android code, so they can be tested alone. Totals come from observed Room queries, never one-off reads.
- **Database version 2.** `orders` gains `returnPaidBy` (text, null, `SELF` or `RESELLER`) and `returnCharge` (real, null). The migration sets existing returns to the default payer and the stored delivery charge, and recalculates their `netAmount`. Export the version 1 schema first, so the migration can be tested against it. Never use destructive migration.
- **Unique tracking numbers and shop names** are checked in the repository, ignoring case and outer spaces, per user. No unique index, because existing data may already contain duplicates and the update would crash.
- **Status changes.** Moving out of Return clears both return fields.
- **Removed.** MPAndroidChart and jitpack, downloadable fonts, unused images, the INTERNET permission if nothing needs it after that, and the fixed Java path in `gradle.properties`. Repair `.gitignore`.
- **Tests.** Write the test first for every money rule, the migration, the shop and reseller totals, filters, and account rules. Each phase ends with all tests passing, a build, and a run on a phone or emulator.
- **Left to the builder:** class names, layout structure, exact wording of small messages, icon drawing.

## Phases

Each phase is committed on the `redesign` branch. Nothing is pushed or merged without being asked. Every phase ends with something to look at on the phone.

1. **Ready to run:** the current app builds here and opens on your phone with one command.
2. **Correct money:** rules, returns, database update and totals, with tests.
3. **The new look:** fonts, colours, slip, stamp, barcode, bottom bar, app icon.
4. **Getting in:** opening, welcome, log in, sign up, forgot password, account.
5. **Home, To pay and the + sheet.**
6. **Orders:** list, search, filters, one order, returns, new and edit.
7. **Shops.**
8. **Resellers.**
9. **Reports and final check:** every screen and button on the phone, small and large screens, large text, animations off.

## Changes after approval

- **No picture files (asked for on 27 December 2026).** The logo and every illustration are drawn in code and animated. The app icon is the redrawn B logo instead of the plain parcel box.
- **Opening.** The logo draws itself in about one second, once, when the app opens. A tap skips it. The old version waited 3 seconds.
- **Full screen (asked for on 27 December 2026).** The battery bar and the phone's bottom bar are hidden everywhere. The three-dot menus became sheets, because the small pop-up menu brought the bars back.
- **New logo (asked for on 27 December 2026).** The old mark did not go with the title font or the slips. The new one is a B made from the app's own slip.
