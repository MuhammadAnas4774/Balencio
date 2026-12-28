# Filling a parcel from its courier slip

Approved in conversation on 2026-12-28.

## What and why

On New parcel, the person points the camera at a courier slip, or chooses a photo of one, and the app fills in the **tracking number**, the **amount** and the **weight**. They choose who sent it, the reseller, your price and the date themselves. It saves typing every parcel and avoids wrong numbers.

Slips: Leopards, TCS, M&P and PostEx.

Each parcel also has a **courier**: one of those four, or Other with its name typed in. It shows on the parcel's page and in the list. The slip chooses it when it is sure, and the person can always change it.

## Rules

- Only the tracking number, amount, weight and courier are read. Names, phones and addresses are never picked out, shown or saved.
- Nothing is saved until the person taps Save parcel.
- What the slip filled in says "From the slip" until it is changed.
- What cannot be read, or could mean two things, stays empty. A gap is better than a wrong amount.
- A second slip replaces everything the first one filled in, so two parcels never mix. What was typed by hand stays unless the new slip has it.
- If the tracking number is already saved, the form says so at once and offers to open that parcel.
- Rs 0 to collect means the parcel is already paid for. The price stays empty, and the form asks for what the customer paid.
- PostEx prints no weight, and Leopards prints "1.00 (Grams)" when nobody weighed the parcel. The app says the slip has no weight and does not keep looking for one.
- Two different slips in one picture: nothing is taken from either, and the app asks for one at a time. Copies of one slip are fine.
- A new parcel needs a courier. One saved before couriers existed has none, says nothing about it, and can be changed without choosing one.
- The picture is used for reading and is not kept.
- It works without internet. The app asks for the camera and nothing else.

## Approaches

| Way | For | Against |
|---|---|---|
| **Live camera, reading many frames (picked)** | A number counts only when two frames agree, so fewer mistakes. No shutter button | More work than a single photo |
| Take one photo, then read it | Simpler | One blurred photo is one wrong amount |
| Send the photo to an online reader | Reads more kinds of slip | Needs internet, costs money, sends customers' details away |

Choosing a photo uses the same reader on one picture, tried in all four directions if it is sideways.

## How it reads

| Courier | What its codes hold | Where the print differs |
|---|---|---|
| Leopards | Square code: whole number, a number we do not use, amount | "Tracking No" leaves out the two letters in front. The amount is under a barcode, below and right of its name |
| TCS | The number, 12 digits. A second barcode holds the amount, "RS1300" | The number has no name beside it |
| M&P | The number, 15 digits, or a mulphilog.com link that ends in it | "Tracking/CN#". On a tax invoice "Amount" is the courier's fee, so only an amount called COD counts |
| PostEx | The number, 14 digits. Another barcode is the shop's order number | No weight |

- **Codes first:** an amount in a code is taken over the printed one, because a code is read exactly or not at all.
- **Tracking number:** from the barcode. A slip can have several, so the one printed beside "Tracking", "CN" or "Consignment" wins, then the one that looks most like a tracking number. Phone numbers are never taken. With no readable barcode, the printed number beside those words is used.
- **Amount:** the number beside, right of, or under "COD Amount" and words like it. Declared value, insurance and charges are never taken.
- **Courier:** from its website or name in the print, the form of its codes, and the length of the number. A courier named in a customer's address is outvoted. Not sure means not chosen.
- **Weight:** the number beside "Weight". Grams become kilos. With no unit, 50 or more is grams and anything less is kilos.

## Left out

Reading handwriting. Reading the reseller, customer or date. Scanning several parcels in a row. Finding a saved parcel by scanning.

## Checked against real slips

The layouts above come from 14 pictures of real slips: 3 Leopards, 3 TCS, 4 M&P and 4 PostEx. Those pictures hold customers' details and must never go in this public repository. The tests copy their layouts with made-up names and numbers.

Read on a phone with the app's own reader, every made-up slip came out right, and no real one gave a wrong tracking number or price that we could check. Most of the real pictures are small, so some values stay empty. Small pictures are enlarged before reading, which found more.

Still to check: the camera, on paper slips.
