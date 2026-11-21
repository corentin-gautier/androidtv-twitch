---
id: doc-6
title: "Pitfalls"
type: other
---

## Focus

- The player's root is focusable (it catches remote keys while the overlay is hidden). Compose would then use Back to move focus from a button up to it and swallow the press: `PlayerScreen` handles Back in `onPreviewKeyEvent`. Check this before making another screen root focusable.
- Home rows use a `BringIntoViewSpec` that pins the focused card just below its row heading, exactly at the first row's resting position. A few pixels off and the screen jumps on focus.
- The top-bar search field is a button until OK is pressed (`focusProperties { canFocus = editing }`): a plain text field would open the keyboard and trap Left/Right as focus passes.

## Device

- Before sending `DPAD_CENTER` through adb, screenshot to see where the focus is: the profile button opens the sign-out dialog.
- Installing kills the running app: check the TV is not playing first.
- Video frames come out black or tiled in screenshots (hardware overlay): trust the UI, not the video.
- The Google TV launcher caches icons per version: after changing the icon, bump `versionCode`.

## Not verified yet

- Switching source when a mid-roll ad starts has never been observed on a real ad break.
