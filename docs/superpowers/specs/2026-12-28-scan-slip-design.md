# Filling a parcel from its courier slip

Approved in conversation on 2026-12-28.

## What and why

On New parcel, the person points the camera at a courier slip, or chooses a photo of one, and the app fills in the **tracking number**, the **amount** and the **weight**. They choose who sent it, the reseller, your price and the date themselves. It saves typing every parcel and avoids wrong numbers.

Slips: Leopards, TCS, M&P and PostEx.

## Rules

- Only those three things are read. Names, phones and addresses are never picked out, shown or saved.
- Nothing is saved until the person taps Save parcel.
- What the slip filled in says "From the slip" until it is changed.
- What cannot be read, or could mean two things, stays empty. A gap is better than a wrong amount.
- A second slip replaces everything the first one filled in, so two parcels never mix. What was typed by hand stays unless the new slip has it.
- If the tracking number is already saved, the form says so at once and offers to open that parcel.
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

- **Tracking number:** from the barcode. A slip can have several, so the one printed beside "Tracking", "CN" or "Consignment" wins, then the one that looks most like a tracking number. Phone numbers are never taken. With no readable barcode, the printed number beside those words is used.
- **Amount:** the number beside, right of, or under "COD Amount" and words like it. Declared value, insurance and charges are never taken.
- **Weight:** the number beside "Weight". Grams become kilos. With no unit, 50 or more is grams and anything less is kilos.

## Left out

Reading handwriting. Reading the reseller, customer, date or courier. Scanning several parcels in a row. Finding a saved parcel by scanning.

## Still to do with real slips

No courier publishes its slip layout, so the wording is based on common ones and has to be checked against real slips from each courier. Those photos hold customers' details and must never go in this public repository; tests use made-up slips.
