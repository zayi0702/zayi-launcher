# Zayi Launcher 1.0.2 — premium e-ink UI

Design read: an e-ink home screen for one reader on a Bigme B6.
Main job: open the right app in one tap, with no motion, no colour.
Premium here is print quality: type, spacing rhythm, alignment,
consistent icon tiles, clear hierarchy. Not shadow, not gradient.

Reference ideas only: Niagara / Before Launcher minimalism
(left-aligned type, few words, no decoration) and e-ink launchers
(paged, bordered, invert on press). No assets copied.
Identity: sharp square corners and a 2x2 grid mark, same as the
launcher icon. Serif display type for clock and screen titles,
because this is a reading device. Sans for controls and labels.

## Audit of 1.0.1 (defects first)

1. No press feedback at all. Indication draws nothing and no
   component reads pressed state. E-ink rule is press = invert.
2. No focus state. Keyboard / D-pad focus is invisible.
3. Disabled looks enabled. Pager Previous/Next and disabled
   buttons keep full black border and text.
4. No loading state on buttons. Update check is plain text,
   no progress bar, and a check error has no Retry button.
   App-template rule: checking bar, percent bar, error + Retry.
5. Uniform everything: 4dp radius, 2dp border, bold labels on
   every level. Primary and secondary actions look the same.
   Hierarchy is flat, so it reads generic.
6. Home mixes centred clock/status with left-aligned Favorites.
   Battery and Wi-Fi join with three spaces, no structure.
   No rule, no rhythm, dead space has no anchor.
7. App cells have no container. App icons arrive with different
   padding and grey weight, so the grid looks ragged. Labels wrap
   to two lines, so row heights vary. Cell side padding is 4dp,
   off the spacing scale.
8. Every search/hidden row is a full bordered box. A wall of
   identical boxes reads cheap and heavy on e-ink.
9. Search field is stock Material: floating label plus placeholder
   say the same thing twice. No clear button, no result count.
10. Settings and Changelog scroll. E-ink rule is paginate,
    do not scroll. Toggle rows nest a bordered On/Off box inside
    a bordered row (card in card).
11. Options screen: four identical full-width buttons, no app
    icon, Uninstall not separated from safe actions.
12. Empty states are two loose lines of text, no action.
13. Red update dot has no border. On e-ink it renders as a
    soft grey blob with no edge.

## Tokens

- Ink #000000 on paper #FFFFFF, 21:1. Inverted swaps them.
- Muted #444444 on white, 9.74:1. Inverted muted #BBBBBB
  on black, 10.94:1. Notes and placeholders only.
- Disabled #6B6B6B on white, 5.33:1. Inverted #9A9A9A on
  black, 7.46:1. Still readable, clearly weaker.
- Red #FF0000 dot only, with a 2dp ink border. On colour
  screens it is the update signal. On e-ink the border keeps
  its shape. Text beside it also says an update waits.
- Radius 0. Sharp squares match the icon mark and print.
  Reason: rounded corners are the generic Material default.
- Borders: hairline 1dp rules, control border 2dp,
  focus border 4dp, press = full invert in one frame.
- Page padding 24dp. Gap 12dp. Targets 56dp min, rows 64-72dp.
- Type: serif display (clock 80sp normal, titles 30sp bold),
  sans body 17/16sp, labels 17sp bold, section labels 13sp
  bold with 1.8sp letter spacing, uppercase. Section labels
  are functional group names with counts, not decoration.

## States, every control

- Rest: ink border 2dp, paper fill. Primary action filled ink.
- Pressed: inverted fill and text (icon inverts too), one frame.
- Focused: border grows to 4dp. No layout shift.
- Disabled: grey text and 1dp grey border, no fill.
- Loading: button shows segmented static blocks and the label
  names the work. No spinner, no animation.
- Empty: bordered box, title, one note, one action button.
- Error: bordered box with the plain reason and a Retry button.

## Screens

- Home: small wordmark row, left-aligned serif clock, date,
  status line with separators, thick rule, FAVORITES label with
  count, fixed-height icon tiles, bottom action row 64dp.
- Drawer: header with count, same tile grid, pager with
  arrows and disabled states.
- Search: labelled field with clear button, result count,
  hairline rows with icon tiles, empty state with Clear action.
- Options: icon tile, name, state line, primary favorite
  action filled, safe actions, rule, Uninstall last with note.
- Settings: two pages, no scroll. Display page and App page.
  Hairline toggle rows, segmented icon-size control.
- Hidden: hairline rows, Show action, empty state.
- Update: checking bar, download percent bar, installing
  label, error box with Retry, changelog text, Close.
- Changelog: paged by measured block lines, no scroll.
