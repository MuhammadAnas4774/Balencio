# Balencio — Design System & UI Specification

**Calculate · Track · Grow**
Android Native App (Kotlin & Java) — COD Profit, Purchase & Sales Manager

This document translates the Balencio brand (logo + reference palette) into a concrete design system for the screens described in the Application Logic Map: Splash/Login, Dashboard, Shops, Orders, and Resellers.

---

## 1. Brand Overview

The Balencio mark is a 3D "B" built from a shipping box, a bar chart, and a rising arrow — purchasing, tracking, and growth in one symbol. The wordmark sits in a confident geometric sans, dark navy-purple, with a single peach accent dot. The visual language is: **trustworthy financial app** (deep purple, structured) with **optimistic energy** (warm peach/coral accents, upward motion).

Design principles for the build:

- **Numbers first.** Every screen exists to show money owed, money earned, or money collected. Figures should always have the strongest visual weight on the screen.
- **Status at a glance.** Orders move through Dispatched → Received → Return/Paid. Color-coding status everywhere (chips, dots, card edges) lets the user scan a list without reading.
- **Calm dark-purple chrome, warm action color.** Structural UI (app bar, bottom nav, dashboard hero) uses the navy/purple family. Anything actionable (primary buttons, FAB, "amount due" emphasis) uses the peach/coral family so it's never lost against the purple.

---

## 2. Color System

### 2.1 Brand Palette (from logo + reference palette)

| Token | Hex | Role |
|---|---|---|
| `purple/900` Deep Navy Purple | `#312C51` | App bar, bottom nav background, headers, primary text on light surfaces |
| `purple/600` Medium Purple | `#48426D` | Primary buttons, selected states, "Dispatched" status |
| `peach/400` Light Peach | `#F0C38E` | Primary accent — CTAs, highlighted stat card, FAB, "Received" status |
| `coral/400` Soft Coral | `#F1AA9B` | Secondary accent — alerts, "Return" status, destructive-adjacent emphasis (not full error red) |

### 2.2 Semantic Colors (extending the brand palette)

The brand palette alone can't carry "positive vs negative" financial meaning, so two semantic colors are added — kept muted so they sit comfortably next to the purple/peach palette rather than clashing:

| Token | Hex | Role |
|---|---|---|
| `success/500` | `#3FA66B` | Paid/settled status, positive Net Business Position, money collected |
| `error/500` | `#E1574C` | Negative Net Business Position, reseller owes-you-back amounts, validation errors |
| `warning/400` | `#F0C38E` (reuse peach) | Pending/expected amounts not yet collected |

### 2.3 Neutrals

| Token | Hex | Role |
|---|---|---|
| `surface/0` | `#FFFFFF` | Cards, sheets, input fields |
| `surface/50` | `#F7F5F2` | Screen background (light theme) |
| `ink/900` | `#1E1B33` | Body text on light surfaces |
| `ink/500` | `#8884A3` | Secondary/muted text, placeholder, dividers on purple |
| `ink/100` | `#E7E4F0` | Hairline dividers, disabled fills |

### 2.4 Status Color Map (use everywhere a status appears)

| Order/Payment Status | Color | Notes |
|---|---|---|
| Dispatched | `purple/600 #48426D` | Neutral "in motion" |
| Received | `peach/400 #F0C38E` | Money collected, awaiting payout/settlement |
| Return | `coral/400 #F1AA9B` | Failed delivery — warm but not alarming-red |
| Paid | `success/500 #3FA66B` | Fully settled |

### 2.5 Theming Approach

- **Light theme by default.** Screens dealing with line-item entry (Add Purchase, Add Order, Add Reseller) and dense lists (Shops, Orders) use `surface/50` background with white `surface/0` cards — financial data is easier to scan on light backgrounds.
- **Dark "hero" treatment on the Dashboard only.** The Dashboard's top summary block uses a `purple/900` card (mirroring the reference mockup's dark purple phone frame with a peach highlight card) to make the headline number — **Net Business Position** — feel like the most important thing on screen. Below the hero, the rest of the dashboard reverts to light cards.

### 2.6 Android Resource Reference

```xml
<!-- res/values/colors.xml -->
<resources>
    <color name="purple_900">#312C51</color>
    <color name="purple_600">#48426D</color>
    <color name="peach_400">#F0C38E</color>
    <color name="coral_400">#F1AA9B</color>

    <color name="success_500">#3FA66B</color>
    <color name="error_500">#E1574C</color>

    <color name="surface_0">#FFFFFF</color>
    <color name="surface_50">#F7F5F2</color>
    <color name="ink_900">#1E1B33</color>
    <color name="ink_500">#8884A3</color>
    <color name="ink_100">#E7E4F0</color>
</resources>
```

---

## 3. Typography

The logo's wordmark is a rounded geometric sans — closest free/Android-friendly match is **Poppins**. Pair it with a highly legible workhorse font for body/data so dense lists of rupee amounts stay readable at small sizes.

| Role | Font | Weight | Size (sp) | Use |
|---|---|---|---|---|
| Display | Poppins | SemiBold | 28 | Splash title, onboarding headline |
| H1 | Poppins | SemiBold | 22 | Screen titles ("Dashboard", "Shops") |
| H2 | Poppins | Medium | 18 | Section headers, card titles |
| Body | Inter (or Roboto) | Regular | 14 | Form labels, list secondary text |
| Body Strong | Inter | Medium | 14 | List primary text (shop name, tracking ID) |
| Figure / Money | Poppins | SemiBold, tabular figures | 16–24 (context-dependent) | Every rupee amount — balances, totals, profit |
| Caption | Inter | Regular | 12 | Timestamps, helper text, field hints |
| Button Label | Poppins | Medium | 14 | All buttons, chips |

**Rule:** Any time a number represents money, render it in Poppins SemiBold with tabular/monospaced figures so columns of amounts align — this matters a lot in the Orders and Reseller list screens where users compare numbers down a column.

---

## 4. Spacing & Layout Grid

Base unit: **4dp**.

| Token | Value | Use |
|---|---|---|
| `space/xs` | 4dp | Icon-to-label gap |
| `space/sm` | 8dp | Inside chips, tight stacks |
| `space/md` | 16dp | Standard card padding, screen horizontal margin |
| `space/lg` | 24dp | Section spacing |
| `space/xl` | 32dp | Above/below hero dashboard card |
| `space/xxl` | 48dp | Splash logo vertical centering offset |

Screen horizontal margin: **16dp** standard, **20dp** on tablets/large screens.

---

## 5. Shape & Elevation

| Element | Corner Radius | Elevation |
|---|---|---|
| Stat / summary cards | 20dp | 2dp soft shadow, `ink/900` at 8% opacity |
| List item cards (shop, order, reseller rows) | 16dp | 1dp or flat with hairline divider instead |
| Buttons (primary/secondary) | 14dp | None — flat fill |
| FAB (Add Shop / Add Order / Add Reseller) | Full circle | 4dp |
| Bottom sheets (filters, status change) | 24dp top corners only | 8dp |
| Chips (status, filter) | Full pill | None |
| Input fields | 12dp | None — 1dp `ink/100` border, `purple/600` border on focus |

---

## 6. Iconography

- Style: **outlined, 2dp stroke**, rounded line caps — keeps things friendly and matches the logo's soft 3D edges without competing with it.
- Bottom nav icons: filled when active (in `peach/400` or `purple/600` depending on theme), outlined when inactive (`ink/500`).
- Status icons: small filled dot (8dp) using the status color map (2.4), placed before status text in chips and list rows — this is the fastest way for a user to scan a long order list.

---

## 7. Component Library

### 7.1 Buttons

| Variant | Background | Text | Use |
|---|---|---|---|
| Primary | `peach/400` | `purple/900` | Main CTA: "Add Order", "Save Payment", "Create Account" |
| Secondary | `purple/600` | `surface/0` | Navigation actions, "View All" |
| Outline | Transparent, `purple/600` border | `purple/600` | Cancel, secondary form actions |
| Destructive text | Transparent | `error/500` | Delete shop/reseller/order |

Buttons are full-width on forms (Add Shop, Add Order, Add Reseller, Login/Signup), and inline/compact in list rows (e.g., "Record Payment" on a shop row).

### 7.2 Stat Cards (Dashboard)

Each dashboard figure from Section 7 of the logic map gets its own card:

- **Hero card** (dark `purple/900`, full-width): Net Business Position — large Poppins SemiBold figure, colored `success/500` if positive or `error/500` if negative, with a small up/down arrow icon echoing the logo's growth arrow.
- **Secondary stat cards** (2-column grid, light `surface/0`): Total Payable to Shops, Total Reseller Profit Owed, Expected Receivable, Already Collected, Total Parcels Sent (with a tiny status breakdown row of 4 colored dots + counts).

### 7.3 List Row Pattern (Shops / Orders / Resellers)

A consistent three-zone row, inspired by the reference palette's avatar-and-balance list pattern:

1. **Left:** circular avatar/initial badge (for resellers/shops) or a status dot (for orders).
2. **Middle:** primary text (shop name / tracking ID / reseller name) + secondary caption (last purchase date / order date / phone number).
3. **Right:** the money figure, right-aligned, Poppins SemiBold, colored by sign (red if owed/negative, default ink if neutral, green if settled).

Tapping a row opens the detail screen (Shop Detail, Order Detail, Reseller Detail).

### 7.4 Status Chip

Pill-shaped, 28dp tall, colored background at 15% opacity of the status color with the full-strength status color as text/dot — e.g., a "Return" chip uses `coral/400` at 15% fill with solid `coral/400` text and dot. Used in: order list rows, filter chips on the Orders screen, status selector on Order Detail.

### 7.5 Input Fields

Outlined style, label floats above on focus, `purple/600` focus border, `error/500` border + helper text on validation failure (e.g., invalid Pakistani phone format, password mismatch). Numeric fields (Parcel Amount, Total Amount, Weight) right-align entered digits and show a small "Rs." prefix.

### 7.6 Bottom Navigation

4 tabs matching the app's core sections: **Dashboard · Shops · Orders · Resellers**. `purple/900` background, active icon+label in `peach/400`, inactive in `ink/500` at reduced opacity. This stays fixed across the whole app per the navigation logic in the spec (Bottom Nav: Shops / Orders / Resellers / Dashboard).

---

## 8. Screen-by-Screen Specs

### 8.1 Splash Screen
Full-bleed `purple/900` background, Balencio logo mark centered (no wordmark needed if mark is distinctive enough at small size, otherwise mark + wordmark stacked), tagline "Calculate · Track · Grow" in `peach/400` Caption below. Duration ~1.5–2s per the logic map; no interaction.

### 8.2 Transition / Onboarding
Light `surface/50` background, 2–3 swipeable illustration panels (simple line-art in `purple/600`/`peach/400`) introducing Shops, Orders, Resellers concepts. Peach pill "Skip" top-right, peach primary button "Get Started" on final panel.

### 8.3 Login
`surface/50` background, logo mark at top, two outlined inputs (Phone/Email, Password), `purple/600` "Forgot Password?" text link, full-width `peach/400` primary "Login" button, bottom text link to Signup in `purple/600`.

### 8.4 Signup
Same chrome as Login. Fields: Full Name, Pakistani Phone, Email, Password, Confirm Password — inline validation per the rules in Section 3 of the spec (phone format, email format, password length, confirm-match). Disabled (grayed, `ink/100`) "Create Account" button until all validations pass, becomes `peach/400` once valid.

### 8.5 Dashboard
As described in 7.2 above: dark hero card (Net Business Position) at top, 2-column light stat cards below for the remaining five metrics, with a small "as of [live]" caption since figures recalculate instantly per the spec's LiveData behavior.

### 8.6 Shops
List of shop rows (7.3 pattern) sorted by balance descending by default, each row's amount in `error/500` if balance > 0 (you owe them) or muted gray if 0. Top app bar search icon. FAB (peach, `+` icon) opens Add Shop.

**Shop Detail:** Header card with shop name, phone, account number, and large balance figure. Tabs or sections for Purchases (list) and Payments (list). Two FABs or a segmented action row: "Add Purchase" (secondary purple) / "Record Payment" (primary peach).

**Add Shop / Add Purchase:** Standard form sheet, outlined inputs per Section 7.5, primary peach Save button.

### 8.7 Orders
Top filter bar: Date Range pickers + horizontally scrollable status chips (All/Dispatched/Received/Return/Paid per 7.4) + Reseller dropdown. List rows show tracking ID, date, status chip, and net amount (color-coded by status per 2.4). A subtotal bar pinned above the bottom nav shows the sum of the currently filtered list, in Poppins SemiBold.

**Add Order:** Form with Tracking ID, Date (Material date picker), Weight, Parcel Amount, Dispatched By (segmented control: Myself / Reseller — selecting Reseller reveals the Real Amount field per 5.3), Status (defaults to Dispatched, shown as a chip selector).

**Order Detail:** Shows the full breakdown — Parcel Amount, Tax, Delivery Charge, Net Amount / Real Amount, and (if reseller order) Reseller Net Profit — as a small itemized receipt-style card, since this maps directly to the calculation logic in Section 5 and 9 of the spec. Status changed via a bottom sheet with the four status chips.

### 8.8 Resellers
List rows (7.3 pattern) showing reseller name, phone, and **payable profit** (green if positive, red if they owe you back, per the worked example in 6.2). FAB opens Add Reseller.

**Reseller Detail:** Two clearly separated sections — "Payable Now" (Received/Paid orders, counted) and "Expected, Not Yet Payable" (Dispatched orders, grayed/muted per the spec's explicit display rule in 6.2) — this distinction must be visually obvious, e.g., the pending section sits in a `ink/100`-bordered card with a small "pending" icon. "Settle Payment" primary button records a payout.

---

## 9. Motion & Feedback

- Status chip changes animate with a quick color-crossfade (150ms) rather than a hard cut, since status changes recalculate money on screen and a flash helps the user register that something updated.
- Dashboard figures animate count-up (counter animation, ~400ms) whenever a screen is opened or a figure changes live, reinforcing the "Calculate · Track · Grow" brand promise.
- Snackbars for confirmations (payment recorded, payout settled) use `purple/900` background with `peach/400` action text.

---

## 10. Accessibility

- Maintain minimum 4.5:1 contrast for body text: `ink/900` on `surface/0`/`surface/50` passes; `surface/0` text on `purple/900` passes; verify `purple/900` text on `peach/400` (used for the hero dashboard's accent elements) before shipping.
- Status must never be color-only — every status chip and dot is paired with a text label, never color alone, since red/green color-blindness is common and this is a financial app.
- Touch targets minimum 48dp, especially on dense list rows (Shops/Orders/Resellers) where rows may be tappable in multiple zones (row vs. inline action button).

---

*This design system is derived from the Balencio logo and provided reference color palette, and mapped against every screen and data flow defined in the Balencio Application Logic Map.*
