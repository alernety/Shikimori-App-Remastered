# Rate editing and status picking are full-width ModalBottomSheets; the XML EditRateFragment is deleted

Rate editing has a single surface: the `RateEditDialog` composable rendered as a full-width `ModalBottomSheet` that slides up from the bottom, shared by the details screen and the lists screen. Rate status picking is likewise a full-width `ModalBottomSheet` with one icon row per status (`RateStatusDialogRequestDialog` in `ui/rates/RatesDialogs.kt`). The XML `EditRateFragment` and its six layouts are deleted rather than ported.

## Considered Options

- A centred `AlertDialog`/`DialogFragment` variant: rejected — the user picked the full-width, slide-from-bottom sheet over the dialog variant (#114, #115), and the two had drifted in functionality.
- Porting `EditRateFragment` to Compose in place: rejected — ADR-0014 deletes the old view dirs per feature; the sheet is the Compose counterpart.

## Consequences

- `EditRateFragment.kt` and six layouts deleted (ac152cc4); one edit path to maintain instead of two.
- Status rows render the same vector icon as every other surface via `rateStatusIcon` (ADR-0015).
- Full-width sheets are the house style for rate surfaces; the details-screen status picker (`DetailsDialogs.kt`) follows the same pattern.