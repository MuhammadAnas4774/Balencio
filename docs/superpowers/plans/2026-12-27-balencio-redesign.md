# Balencio Redesign Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Rebuild every Balencio screen in the Parcel Slip look, with correct money totals, a choice of who pays for returns, and no dead buttons, while keeping saved data.

**Architecture:** One Android module, MVVM as today: Room DAOs, Repositories, ViewModels with LiveData, Fragments with ViewBinding. All money rules sit in `CalcEngine`, which has no Android code. Shared visual parts live in `ui/kit`, and screens are built only from those.

**Tech Stack:** Kotlin 1.9.22, AGP 8.2.2, Gradle 8.4, Java 17, Room 2.6.1, Navigation 2.7.7 with SafeArgs, Material 1.11.0. Tests: JUnit 4 and Robolectric on the PC, no phone needed.

**Spec:** [2026-12-27-balencio-redesign-design.md](../specs/2026-12-27-balencio-redesign-design.md)

**Execution:** inline in one session. Commit after each task on branch `redesign`. Never push or merge.

## Global Constraints

- compileSdk and targetSdk 34, minSdk 24. Works fully offline.
- Colours only from the spec's table. Text on peach, coral or green is dark. Small text on white is `purple_600`, never `ink_500`.
- Page margin 24dp, slip padding 24dp, 14dp between slips, 28dp between sections, corners 10dp, sheets 20dp, main buttons 60dp high, touch targets at least 48dp.
- Fonts: Sofia Sans for words, Sofia Sans Extra Condensed for numbers and titles, both in `res/font`.
- Motion under 300ms, sheets 380ms, ease-out `(0.23, 1, 0.32, 1)`, press scale 0.97. No movement when `ValueAnimator.areAnimatorsEnabled()` is false.
- Copy: plain words, sentence case, no all-caps labels, no middle dots, no arrows in button text. Every string is in `strings.xml`.
- Never use destructive migration. Never change version 1 of the schema.
- Run tests with `gradlew.bat testDebugUnitTest`, build with `gradlew.bat assembleDebug`. A phase is finished when both pass and its screens have been looked at.

## Review Focus

1. **Phone set to Urdu or Arabic:** amounts still use the digits 0-9 with commas. Pinned in Task 2.
2. **Save tapped twice quickly:** only one record is saved. Pinned in Task 9.
3. **Phone turned sideways, or the app left and reopened, halfway through a form:** what was typed is still there. Pinned in Task 9.
4. **Very large amounts, long names and long tracking numbers:** nothing is cut off or overlaps at Rs 12,345,678 and 40 characters, also with 1.5x text. Pinned in Task 5.
5. **A parcel saved late in the evening:** the chosen date does not shift a day, and a "to" date includes that whole day. Pinned in Task 2.

## File map

| Path under `app/src/main/java/com/balencio/app/` | Job |
|---|---|
| `data/engine/CalcEngine.kt` | Every money rule |
| `data/model/Order.kt` | Adds `ReturnPayer`, `returnPaidBy`, `returnCharge` |
| `data/model/Views.kt` (new) | Read models: `ShopBalance`, `ResellerBalance`, `OrderRow`, `OrderTotals`, `OrderFilter`, `MonthReport` |
| `data/db/*` | Version 2, `MIGRATION_1_2`, live total queries |
| `data/repository/*` | Rules on saving: duplicates, returns, undo |
| `ui/kit/*` (new) | `Money`, `Dates`, `Code128`, `BarcodeView`, `StampView`, `ParcelIconView`, `TearView`, `BottomBarView`, `Sheet`, `Snack`, `Motion` |
| `ui/auth`, `ui/account` (new) | Welcome, log in, sign up, forgot password, account |
| `ui/dashboard` | Home, `ToPayFragment`, `BreakdownSheet`, `AddSheet`, `ReportsFragment` |
| `ui/orders`, `ui/shops`, `ui/resellers` | Lists, details, forms, sheets |

Deleted when replaced: `CurvedBottomNavView`, `DebtDetailsFragment`, `ShopTransactionsFragment` and its ViewModel, their layouts, and unused images. The three `*_bg.py` helper scripts in the repo stay as they are.

---

## Phase 1: Ready to run

### Task 1: Build the current app here, with a test setup

**Files:** Modify `app/build.gradle`. Create `app/schemas/com.balencio.app.data.db.BalencioDatabase/1.json` (generated), `app/src/test/java/com/balencio/app/SmokeTest.kt`.

- [ ] Run `gradlew.bat assembleDebug` on the untouched app. Expected: `BUILD SUCCESSFUL`. Fix only what stops the build, and record it in the commit.
- [ ] Set `exportSchema = true` with the kapt argument `room.schemaLocation=$projectDir/schemas`, build, and commit `1.json` before any schema change.
- [ ] Add `org.robolectric:robolectric`, `androidx.test:core-ktx`, `androidx.arch.core:core-testing`, and `testOptions.unitTests.includeAndroidResources = true`.
- [ ] `SmokeTest.loginOpens()`: launch `AuthActivity` with Robolectric and assert the login or welcome view is shown. Expected: PASS.
- [ ] Phone check, when one is connected: `run-on-phone.bat` installs and opens the app.
- [ ] Commit.

---

## Phase 2: Correct money

### Task 2: Money rules, formatting and dates

**Files:** Modify `CalcEngine.kt`, `Order.kt`. Create `ui/kit/Money.kt`, `ui/kit/Dates.kt`. Tests: `CalcEngineTest`, `MoneyTest`, `DatesTest`.

**Produces:**
```kotlin
enum class ReturnPayer { SELF, RESELLER }
// Order gains: val returnPaidBy: ReturnPayer? = null, val returnCharge: Double? = null
object CalcEngine {
    fun deliveryCharge(weightKg: Double): Double
    fun taxAmount(baseAmount: Double, status: OrderStatus): Double
    fun yourNetAmount(order: Order): Double
    fun resellerNetProfitOnOrder(order: Order): Double
    fun resellerEarned(orders: List<Order>): Double      // Received + Paid + returns charged to them
    fun resellerOnTheWay(orders: List<Order>): Double    // Dispatched only
    fun defaultReturnPayer(type: DispatchedByType): ReturnPayer
    fun aheadBy(keptFromParcels: Double, boughtFromShops: Double): Double
}
object Money { fun rs(amount: Double): String; fun plain(amount: Double): String; fun parse(text: String): Double? }
object Dates { fun fromPicker(utcMillis: Long): Long; fun toPicker(localMillis: Long): Long; fun startOfDay(ms: Long): Long; fun endOfDay(ms: Long): Long; fun dayLabel(ms: Long, now: Long): String }
```

- [ ] Write failing tests with these exact values:
  - Own parcel 3,000 at 2.5 kg keeps 2,500. Own parcel 6,000 at 1 kg keeps 5,480.
  - Delivery: 1.0 → 280, 1.01 → 380, 3.0 → 380, 3.01 → 480.
  - Reseller parcel 6,000, real 4,500, 1 kg: you keep 4,500, reseller gets 980.
  - Same parcel returned, reseller pays 280: you 0, reseller −280. You pay 280: you −280, reseller 0. You pay 1,500: you −1,500, reseller 0.
  - Own parcel returned with charge 280: −280, whatever the parcel's price. Charge 0: 0.
  - `resellerEarned` for one Received (980), one Dispatched (980) and one return charged to them (280) is 700. `resellerOnTheWay` is 980.
  - `aheadBy(15000, 10000)` is 5,000. It has no payment input, so paying a shop cannot change it.
  - `Money.rs(6660.0)` is `Rs 6,660`; `rs(-280.0)` is `−Rs 280`; `rs(-0.4)` is `Rs 0`; `parse("12,500")` is 12500; `parse("")` and `parse("abc")` are null.
  - With `Locale.setDefault(Locale("ur","PK"))` and `Locale("ar","EG")`, `rs(1234567.0)` is still `Rs 1,234,567`.
  - In time zones Asia/Karachi and America/New_York, picking 26 December gives a local date of 26 December, and `toPicker(fromPicker(x)) == x`. `endOfDay` is 23:59:59.999 local.
  - `dayLabel`: `Today`, `Yesterday`, `24 December`, and `24 December 2025` for another year.
- [ ] Run them, see them fail, implement, see them pass. Remove the unused formula 11, 13, 14 and 15 helpers and `formatRs`. Commit.

### Task 3: Database version 2 and live totals

**Files:** Modify `BalencioDatabase.kt`, `Converters.kt`, all DAOs. Create `data/model/Views.kt`. Tests: `MigrationTest`, `ShopDaoTest`, `OrderDaoTest`.

**Produces:**
```kotlin
val MIGRATION_1_2: Migration
data class ShopBalance(@Embedded val shop: Shop, val bought: Double, val paid: Double) { val owed get() = bought - paid }
data class OrderRow(@Embedded val order: Order, val resellerName: String?)
data class OrderTotals(val collected: Double, val toCome: Double, val returns: Double, val dispatched: Int, val received: Int, val returned: Int, val paid: Int) { val kept: Double; val parcels: Int }
data class OrderFilter(val status: OrderStatus? = null, val from: Long? = null, val to: Long? = null, val resellerId: Long? = null, val search: String = "")
ShopDao.observeBalances(userId): LiveData<List<ShopBalance>>   // most owed first, then name
ShopDao.observeBalance(shopId): LiveData<ShopBalance?>
OrderDao.observeRows(userId, status, from, to, resellerId, search): LiveData<List<OrderRow>>
OrderDao.observeTotals(userId): LiveData<OrderTotals>
```
`update`, `delete` and by-id reads are added for purchases, shop payments and payouts.

- [ ] `MigrationTest`: create a version 1 file from the SQL in `1.json`; insert a self return (6,000, 1 kg, stored net 5,720), a reseller return, and a Paid order; open with Room. Assert: self return is `SELF`, charge 280, net −280; reseller return is `RESELLER`, charge equal to its delivery, net 0; the Paid order is unchanged; the row count is the same.
- [ ] `ShopDaoTest`: purchases 25,000 and 12,500 with payments 20,000 and then 5,000 give owed 17,500 and then 12,500. The LiveData emits again after a payment. A shop with nothing gives 0.
- [ ] `OrderDaoTest`: each filter alone, all together, and search `4815` matches `TRK-4815`. Search `%` matches nothing. An order at 23:30 on the "to" date is included. Another user's orders never appear.
- [ ] Implement, pass, commit `2.json` with it.

### Task 4: Saving rules in the repositories

**Files:** Modify `OrderRepository`, `ShopRepository`, `ResellerRepository`, `AuthRepository`, `SessionManager`, existing ViewModels where signatures change, `AndroidManifest.xml`. Create `res/xml/backup_rules.xml`, `res/xml/data_extraction_rules.xml`. Tests: one per repository.

**Produces:**
```kotlin
sealed class SaveResult { data class Saved(val id: Long) : SaveResult(); data class Duplicate(val existingId: Long) : SaveResult() }
OrderRepository.save(order: Order): SaveResult                   // id 0 adds, else updates; recalculates stored money
OrderRepository.setStatus(orderId: Long, status: OrderStatus)    // not for RETURN; clears the return fields
OrderRepository.markReturned(orderId: Long, payer: ReturnPayer, amount: Double)
OrderRepository.delete(order: Order); OrderRepository.restore(order: Order)
ShopRepository.save(shop: Shop, openingBalance: Double = 0.0): SaveResult   // one database transaction
ResellerRepository.save(reseller: Reseller): SaveResult
ResellerRepository.observeBalances(userId: Long): LiveData<List<ResellerBalance>>
data class ResellerBalance(val reseller: Reseller, val earned: Double, val paidOut: Double, val onTheWay: Double, val parcels: Int) { val owed get() = earned - paidOut }
AuthRepository.resetPassword(userId: Long, newPassword: String); changePassword(userId, current, new): AuthResult
AuthRepository.findAccount(identifier: String): User?; matchesBoth(phone: String, email: String): User?
```

- [ ] `OrderRepositoryTest`: `trk-4815 ` is a duplicate of `TRK-4815` for the same user, not for another user, and not of itself when edited. Marking returned and then Received again restores net 4,500 and clears both return fields. Negative return amounts are refused. A self-sent parcel can never be charged to a reseller. Delete then restore gives back the same row.
- [ ] `ShopRepositoryTest`: opening balance 8,200 is saved with the shop; duplicate names are refused, ignoring case and spaces.
- [ ] `ResellerRepositoryTest`: the balance changes after a status change, a payout and a return, with no change to the resellers table. Deleting a reseller keeps their orders.
- [ ] `AuthRepositoryTest`: sign up with `Sana@Mail.com`, log in with `sana@mail.com` and ` SANA@MAIL.COM `; a second sign up in different case is refused; `+923001234567` and `03001234567` are the same account; reset and change password work, and the old password stops working.
- [ ] Session: exclude the encrypted session file from Android backup, and start signed out if it cannot be read, because a restored copy has no key and crashes the app on opening.
- [ ] Keep the old screens compiling against the new methods. All tests and `assembleDebug` pass. Commit.

---

## Phase 3: The new look

### Task 5: Shared parts

**Files:** Create everything in `ui/kit`, `res/font/*`, `res/animator/press.xml`, icons, `res/values/{colors,dimens,styles,themes,attrs}.xml`, launcher icon, `app/src/test/.../ScreenshotRule.kt`. Tests: `Code128Test`, `KitTest`.

**Produces:**
```kotlin
object Code128 { fun modules(text: String): BooleanArray? }      // null when it cannot be encoded
class BarcodeView { var code: String }                            // hidden when null
class StampView { fun show(status: OrderStatus, press: Boolean = false) }
class ParcelIconView { fun show(status: OrderStatus) }
class TearView                                                    // attrs: notchColor, lineColor
class BottomBarView { enum class Tab { HOME, SHOPS, ORDERS, RESELLERS }; var onTab: (Tab) -> Unit; var onAdd: () -> Unit; fun select(tab: Tab) }
abstract class Sheet : BottomSheetDialogFragment()
fun Fragment.snack(text: String, undo: (() -> Unit)? = null)
fun screenshot(view: View, name: String)                          // test helper, writes build/screens/<name>.png
```
Styles: `Text.Display`, `Text.Title`, `Text.Number`, `Text.Body`, `Text.BodyStrong`, `Text.Small`, `Button.Main`, `Button.Quiet`, `Button.Dark`, `Slip`, `Slip.Peach`, `Field`.

- [ ] `Code128Test`: `modules("TRK-4815")` has the right start, checksum and stop pattern, checked against a value worked out by hand in the test; `modules("ٹریک")` and `modules("")` are null.
- [ ] `KitTest`: each stamp shows its word and has it as the content description; `press` does not animate when animations are off; at Rs 12,345,678, 40-character names and font scale 1.5, no text view on a sample slip is cut off or overlaps.
- [ ] New launcher icon (adaptive, plus older sizes), opening screen with `androidx.core:core-splashscreen`, no 3 second wait.
- [ ] Look at the screenshots of every part. Commit.

---

## Phase 4: Getting in

### Task 6: Welcome, log in, sign up, forgot password, account

**Files:** Modify `ui/auth/*`, `auth_nav_graph.xml`, `SplashActivity`. Create `ForgotPasswordFragment`, `ui/account/AccountFragment`, `ChangePasswordSheet`. Test: `AuthScreensTest`.

- [ ] Tests: sign up opens `MainActivity`; each wrong field shows its message under that field; "Forgot password?" opens its screen; with no phone lock, both phone and email are required; with a lock, `KeyguardManager.createConfirmDeviceCredentialIntent` is asked first and a cancelled check changes nothing; log out clears the session and Back does not return to the app; the welcome pages show once.
- [ ] Build, look at the screenshots, commit.

---

## Phase 5: Home, To pay, + sheet

### Task 7: Home and its sheets

**Files:** Modify `MainActivity`, `activity_main.xml`, `nav_graph.xml`, `DashboardFragment`, `DashboardViewModel`. Create `ToPayFragment`, `BreakdownSheet`, `AddSheet`, `ui/common/PaySheet.kt`. Tests: `HomeTest`, `ToPayTest`.

**Produces:** `PaySheet.forShop(id: Long?)`, `PaySheet.forReseller(id: Long?)`; null shows a picker. Navigation argument `status` on Orders.

- [ ] `HomeTest`: 61,360 kept and 54,700 bought shows `6,660` and "You are ahead by"; 5,000 kept and 9,000 bought shows "You are behind by" and `4,000`; tapping each parcel status opens Orders with that filter; every control on the screen has an action.
- [ ] `ToPayTest`: biggest first; someone below zero is in "They owe you" and not in the total; paying 500 too much asks first, and Cancel saves nothing.
- [ ] Remove `DebtDetailsFragment`, MPAndroidChart, jitpack and `CurvedBottomNavView`. Build, look, commit.

---

## Phase 6: Orders

### Task 8: List, filter, one order, returns

**Files:** Modify `OrdersFragment`, `OrderDetailFragment`, `OrderViewModel` and layouts. Create `OrderFilterSheet`, `ReturnSheet`, `OrderMoney.kt`. Test: `OrdersTest`.

- [ ] Tests: the total equals the sum of the rows shown under every filter; changing filters quickly ends on the last one; active filters show as chips and removing one updates the list; the main button goes Received, then Paid, then disappears; "It came back" on a reseller's parcel starts on "Hina pays" with 280; switching to "I pay" with 1,500 saves net −1,500; a self-sent parcel shows no payer choice; Undo restores; Delete asks first.
- [ ] Build, look, commit.

### Task 9: New and edit parcel

**Files:** Modify `AddOrderFragment` (argument `orderId: Long = -1`) and its layout. Create `ui/kit/FormGuard.kt`. Test: `ParcelFormTest`.

**Produces:** `FormGuard`, used by every form: `fun guard(isChanged: () -> Boolean)` asks before leaving, and `fun saveOnce(block: suspend () -> SaveResult)` disables the button until it finishes, then closes the form only on `Saved`.

- [ ] Tests: typing 3,000 and 2.5 shows "You keep" 2,500; choosing a reseller shows the price field and their profit; a duplicate number shows a link to that order; tapping Save twice saves one order; recreating the activity keeps the text, the date and the chosen reseller; the picker opens on the chosen date; edit loads and saves the same row; leaving with changes asks first.
- [ ] Build, look, commit.

---

## Phase 7: Shops

### Task 10: Shops

**Files:** Modify `ui/shops/*` and layouts (forms take `shopId`, `purchaseId`). Remove `ShopTransactions*`. Create `EntrySheet` for editing or deleting a payment. Test: `ShopsTest`.

- [ ] Tests: 25,000 + 12,500 − 20,000 shows 17,500 in the list, on the shop and in To pay; history mixes purchases and payments, newest first; the date filter has a visible clear button; edit and delete work for shops, purchases and payments; deleting a shop that is owed 17,500 names that amount; leaving the list while it loads does not crash.
- [ ] Build, look, commit.

---

## Phase 8: Resellers

### Task 11: Resellers

**Files:** Modify `ui/resellers/*` and layouts (form takes `resellerId`). Test: `ResellersTest`.

- [ ] Tests: the list shows real balances; a return charged to Hina lowers hers by 280; a negative balance reads "Bilal owes you Rs 280"; each parcel shows its own status; payments can be edited and deleted; a deleted reseller's parcels read "Deleted reseller".
- [ ] Build, look, commit.

---

## Phase 9: Reports and final check

### Task 12: Reports

**Files:** Create `ReportsFragment`, `ReportsViewModel`, `CalcEngine.monthReport(orders: List<Order>, purchases: List<Purchase>, month: YearMonthKey): MonthReport`. Test: `ReportTest`.

- [ ] Tests: a parcel on the last evening of a month counts in that month; returns count in "lost on returns" only when you paid; an empty month reads zeros and says so; profit by reseller adds up to the total.
- [ ] Build, look, commit.

### Task 13: Final check

- [ ] Remove unused images, strings, layouts and permissions; `gradlew.bat lintDebug` has no errors.
- [ ] Walk every screen at 320dp and 412dp wide, at 1.5x text, and with animations off. Compare each with the board.
- [ ] Install over the original version 1 app with data in it, and confirm everything is still there.
- [ ] On the phone: every button on every screen does something.
- [ ] Update `Balencio_Design_System.md` to the new look. Review the whole branch. Commit.
