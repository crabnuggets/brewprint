# UI design direction

This document records the owner's visual and interaction preferences for Brewprint. It is a working design brief, with confirmed preferences separated from proposals and open questions.

Use the vocabulary in [the glossary](../GLOSSARY.md) and the journeys in [the UX draft](ux.md). The UX draft describes proposed behavior; this brief adds the visual direction. Typography option A has been selected. The app's appearance is drawn in the [Brewprint design canvas](design/README.md), which is the reference for how every screen looks and moves. Design changes there first, then implement them.

## Confirmed direction

- The app should feel crisp, clean, and premium.
- Avoid a coffee or cafe theme. The subject matter does not need to determine the colors or decoration.
- Use some glassmorphic styling.
- Keep glass effects selective.
- Use a custom visual identity and avoid stock Android styling.
- Prefer spacious screens with fewer details visible at once.
- Support both light and dark appearances with a mostly monochrome palette.
- Follow the device appearance by default, with an in-app override for light or dark appearance.
- Use softly rounded rectangles for controls and containers.
- Use softly filled form fields with subtle rounded borders. Show required indicators in a neutral tone, and show errors after the user edits or leaves a field. Untouched empty fields stay neutral; invalid required values still block saving.
- Use a custom monochrome floating bottom navigation with a softly rounded selected state and no inner rectangular fill or shadow. Keep it compact: every destination shows only its icon, the selected one in a soft pill with a filled icon, and screen readers hear each name. When a sync fails, Settings carries a small dark dot, never red, that screen readers hear as "Sync failed". The middle of the bar holds the brew action, with Brew and History to its left and Library and Settings to its right, so it stays centred whichever destination is selected.
- Place an icon Back action beside the title on create, edit, detail, and picker screens.
- Use the understated typography of option A from the generated comparison.
- Reduce unnecessary subtext. Every line should help the user understand information or take an action.
- Stay monochrome, and separate levels by contrast and weight rather than color. Section titles are darker and heavier than body text; secondary labels are lighter. A title, a label, and an action should never share one tone.
- The one accent is red, kept for actions that delete or discard: "Discard brew", "Delete brew", "Delete beans", and a History or beans row swiped past its delete threshold. A destructive button has a soft red fill with darker red text; a swiped row turns solid red. Archiving stays neutral, since brew records keep the archived item's details. The one exception is amber, used only for a beans row swiped past its archive or unarchive threshold. Claude's clay marks only Claude's tasting notes waiting to be saved; see [Drafts from Claude](#drafts-from-claude).
- Header actions on a screen are 40 dp round icon buttons with no text, beside the title on the right: a red trash icon for "Discard brew" on setup and Finish brew, "Discard changes" on saved tasting notes with unsaved edits, and on a Library item a pencil for "Edit" with a ⋮ "More actions" menu for duplicating, archiving or unarchiving and, for beans, deleting. Each keeps its name for screen readers and as a long-press tooltip.
- Do not outline buttons. A primary action is filled near-black (near-white in dark appearance). A secondary action has a soft gray fill. Text-only actions also get a soft fill so they read as buttons, not prose. Buttons are softly rounded rectangles (16 dp), not pills, and shrink slightly while pressed. Use an icon on an action only where it adds meaning, such as Pause, skip, and Save.
- Show an inline "Change …" action as a 40 dp round icon button with a soft fill, beside the value it changes: a pencil for a value edited in place (date, total brew time), and a sliders icon for "Change setup", which leaves the screen. Each keeps its name for screen readers and as a long-press tooltip, and has a 48 dp touch target. Full-width actions such as "Repeat" and "Edit brew" keep their text labels.

## Drafts from Claude

Claude's tasting notes waiting to be saved sit in Claude's box: a pale clay fill (#FBF1EC; #2A1E19 in dark appearance), a 1.5 dp dashed clay line, and a clay spark and heading, "Tasting notes from Claude" (#9A4428, 5.9:1 on the fill; #E8957A, 6.9:1, in dark appearance). The dashed line means "not saved yet"; the stack of several brews' notes draws solid cards instead (see [Lists and gestures](#lists-and-gestures)). The owner accepted this on 2026-11-30 ([Tasting notes page](https://claude.ai/artifact/FdiWCE989aXrtCL1MLZsmw#page-notes)).

- Clay is for Claude's unsaved tasting notes only. It never fills a button, so it stays apart from the red of deleting and discarding.
- "Review notes" always carries the spark, and always sits inside the box with the draft it opens. It is the usual filled primary button.
- The Blueprint theme draws the same box in graphite, since its red pencil already means "act on this" or "Next time".

## Choices

- **One of a few.** A segmented control: a soft track with equal segments, and the selected one a filled block with no tick. The block slides to a new choice in about 280 ms, and fades in place when the group was empty. With nothing selected the track runs full width; once something is selected it narrows over about 300 ms and a 40 dp round "×" appears at its right to clear it.
- **Any of several.** Separate softly rounded blocks in even columns, soft gray when off and filled when on, with no tick or outline: one row for up to four choices, three columns for more.
- **Narrow screens and large text.** When the screen's width divided by the text scale is under 300 dp, segments stack in one column and blocks use two columns.

The tasting journal uses both; the owner accepted them on 2026-11-24 ([Tasting notes page](https://claude.ai/artifact/FdiWCE989aXrtCL1MLZsmw#page-notes)).

## Recipe page figures

A recipe's page shows its coffee, water and ratio as three figures in the largest type on the page (34 sp), each under a small label, with units smaller and in the secondary colour. Its details sit beneath them in the same card as label and value rows, and its pours share one card below. The owner accepted this on 2026-12-12 ([Library page](https://claude.ai/artifact/FdiWCE989aXrtCL1MLZsmw#page-library)).

- **Fit is measured.** The figures sit three across only when each figure and the line under it fits on one line, with at least 24 dp between neighbours. When they don't, coffee and water share a row and the ratio takes the next; when those two don't fit either, the three stack. Long values and large text decide this, not the screen's width. The type never shrinks and nothing is cut off. Columns are equal, and one grows when its figure needs more.
- **Details.** A label never wraps. Its value sits at the row's end in semibold; a value that doesn't fit beside the label goes under it from the start, semibold on one line and regular once it runs to more.
- **Pours.** The start-time column is as wide as the latest start, so names line up. A long name wraps under itself and the reading to pour to stays on the first line. When the screen's width divided by the text scale is under 300 dp, the start and the reading share the first line and the name takes the next.
- **Spacing.** Sections sit 28 dp apart, a heading 12 dp above its card, and text 18 dp inside a card. Hairlines between rows are inset 18 dp.
- **Source.** "Source" and its button share a row; the button goes under the label when it doesn't fit, and a long site name is cut with an ellipsis and keeps its icon.
- **Brew action.** "Brew with this recipe" and "Brew with these beans" drop their icon when it would push the label onto a second line.
- **Blueprint.** The figures and details are one title block: light rules between the figure cells and between rows, running to the frame, and a double rule before the details. Brews and Pours are plain cards.

## Scale chip

The name of the scale in use sits beside the title of the brew sheet and the Scale screen as quiet text with a scale icon. While another paired scale is on, it is a soft-filled button with an arrow, and tapping it grows the chip itself into the "Choose a scale" list: the same surface anchored at the chip's top right, the icon and name staying where they were, the arrow turning over. The size and corners change over about 320 ms and the rows fade in after a short delay. It is not a bottom sheet or the stock dropdown menu.

## Scale pill

With a scale paired, every screen except Brew, which has its scale card, the Scale screen and a brew's screens shows the scale pill in its header, before any header actions. It is a 36 dp soft-filled pill with the scale icon and the reading to 0.1 g ("15.2 g"), or "Off" or "– g" in a lighter tone, and no scale name. Its touch area is 48 dp tall. Tapping it opens the Scale screen; TalkBack hears "Scale, 15.2 grams". It keeps one width for every reading from 0 to 999.9 g and for each status, so a changing reading never moves the title or the actions.

The pill never jumps. When the header's contents change, such as the title moving to its own line, it glides to its new place over about 300 ms. While the header slides away it stays in view, moving with the header's slide to the top right corner and turning from the soft fill into the surface with a hairline and a soft shadow; it returns with the header. Pairing or forgetting a scale fades it in or out.

A header's title stays on the row while it fits there on one line. When the pill and the actions leave too little room, as for a long recipe name on a narrow phone, the title takes its own line beneath the row, at full width, instead of breaking into a narrow column.

## Screen chrome while scrolling

- **Header.** A screen's header, with its title, Back action, and header actions, slides away as the content scrolls down and returns as soon as it scrolls up. Android Back keeps working while it is hidden. The scale pill stays in view, at the top right corner. On the brew sheet the header stays while a timer runs, so the scale status is always in view.
- **Bottom navigation.** The floating navigation hides as the content scrolls down and returns when it scrolls up or reaches the end.
- **Brew action.** "New brew", or "Resume brew" while a brew is in progress, sits in the middle of the bottom navigation on every destination. It is a filled primary icon button with the selected pill's corners: "+" for New brew and "▶" for Resume brew, with no text label; screen readers hear its name. It never covers the screen's content. It hides and returns with the navigation, and stays in view with it while TalkBack is on. Screen readers reach it after the screen's content, between History and Library.
- **Footer actions.** Actions pinned to the bottom of a screen, such as Pause, the skip action, and "Save brew", never hide. On the running brew sheet they take one row of buttons with "Finish brew" as a smaller action beneath. Actions that share a row split it evenly; when one would not fit its share, as on a narrow screen or with large text, they stack at full width with a gap, never staggered.

## Lists and gestures

Swiping a History row left, past 65% of the row, deletes that brew, with "Undo" for 5 seconds. Swiping it right, past 40%, repeats it. The same actions stay on the brew record, and screen readers offer them as actions on the row, so swiping is never required. The full list of brews with a recipe, beans or a batch swipes as History does; the three recent brews on the item's own page only open. In the Library, beans rows swipe left: a short swipe, past 30% of the row, archives the beans and turns the row amber; a long one, past 65%, deletes them and turns it red. Each threshold gives the same haptics as History, and both actions offer "Undo" for 5 seconds and are offered to screen readers as actions on the row. On the archived beans list, the short swipe unarchives instead, also in amber. Recipe and grinder rows do not swipe; archiving a grinder can need a choice of replacement. Rows do not swipe while picking beans for a brew.

In the stack of [Claude's tasting notes](ux.md#reviewing-several-brews-notes), the top card follows the finger and leans up to 8° as it goes: right saves Claude's notes and left discards them, each with "Undo" for 5 seconds. "Save", on the primary fill, or "Discard", on red, fades in at the card's top corner as the swipe nears the point where letting go acts (40% of the card's width, with History's haptics). Let go past it, the card leaves to that side in about 220 ms, and the next one grows into place.

The stack's cards are solid, not dashed: there the whole screen is Claude's unsaved notes, so the dashed line has nothing to set apart. The top card is the pale clay fill with a faint clay hairline, 28 dp corners and a soft shadow. Up to two blank cards lie beneath it, turned 2.5° and -3.5°, each a deeper clay. "Review notes" stays the filled primary button inside the card; "Discard" (soft red) and "Save" (soft gray) share the footer.

While a row is swiped, the action behind it shows on soft gray. Once the swipe passes the point where letting go acts (65% of the row for Delete, 40% for Repeat), the phone gives one firm haptic, the fill changes over about 120 ms (to red for Delete, to the solid primary fill for Repeat), and the icon grows slightly. Pulling back under that point gives a lighter haptic and returns to gray. Haptics follow the phone's own settings.

Every row swipe, in History and the Library, acts on where the finger lifts, never on how fast it moved, so a quick flick does nothing. A drag becomes a swipe only when it starts at least twice as far across as up or down; a steeper drag scrolls the page. A touch that stops the page scrolling does not swipe the row it lands on.

## Motion

Motion should feel calm and continuous rather than snappy: about 250–400 ms with a gentle ease-out, and nothing that bounces. The canvas's [Motion page](https://claude.ai/artifact/FdiWCE989aXrtCL1MLZsmw#page-motion) demonstrates every animation the app has, with its exact durations, delays and easing; small feedback, such as a press or a swipe arming, runs shorter, at 120–140 ms.

- **Screens.** Opening a screen slides it in a short distance while it fades in; Back reverses it. Switching destinations cross-fades. The Library's own screens (a section, an item, its editor) move the same way. A screen on its way out keeps what it showed: starting a brew does not add "Brew in progress" to the Brew screen as it fades. Its first frame already sits below its header. The navigation, with its brew action, slides away with the screen it belongs to, and the action keeps its icon as it goes.
- **Focus card.** On each step change, the state word, labels, and large numbers swap with a short blur cross-fade, for example "On scale" to "Time left" when a pour ends. It starts on the same step change as the vibration and sound, so they land together. Numbers that count within a step, brew time and time left, change in place with fixed-width digits; only the bars move continuously, so the card has one moving thing between steps.
- **Cards.** Cards grow and shrink smoothly when their content changes, such as the full plan, the scale steps, and the Undo bar.
- **Chrome.** The header and bottom navigation slide in and out with the scroll. Button labels that change in place, such as Pause and Resume or the skip label, cross-fade.
- **Reduced motion.** When Android's "Remove animations" is on, every change happens immediately. Where blur is unavailable (before Android 12), the swap is a plain cross-fade.

The Android platform remains the target in the UX draft. Custom styling should retain its Back behavior, accessibility support, and other interaction requirements.

## Typography and copy

Option A uses a neutral modern sans serif, restrained heading sizes and weights, readable body text, and clear numeric values with visible units. Carry this direction into both light and dark appearances. Exact typeface and sizes remain open.

Remove decorative taglines such as "A good cup starts here" from the generated concept. A screen title such as "Brew" and an action such as "New brew" are sufficient without a supporting slogan. Do not replace removed subtext with another tagline.

Avoid subtitles that repeat the title or explain an obvious action. Retain concise help where it affects a choice, explains an unfamiliar field, identifies an error, or distinguishes values such as "Last recorded setting". Place optional explanations beside the relevant control or behind an explicit help action.

## Proposed visual treatment

The following details interpret the confirmed direction and remain open for review.

- Use generous spacing and a clear type hierarchy. Give primary actions and brewing values visual priority.
- Start with concise summaries and reveal secondary details when requested. Keep units, required choices, and validation messages visible where needed.
- Apply restrained translucency, blur, fine borders, and soft highlights to selected floating controls or overlays. Keep reading and form areas clear and legible.
- Keep text contrast reliable over glass effects. Provide an opaque treatment where transparency makes content harder to read.
- Use consistent custom typography, controls, and navigation styling across Brew, History, Library, and Settings.

Exact palette values, any limited accent colors, typefaces, corner radii, and the specific placement of selective glass effects are undecided. Offer System, Light, and Dark appearance choices, with System as the default.

## Experimental: blueprint theme

Settings → Experimental → Theme offers "Blueprint" beside the default "Monochrome". Its tokens and substitutions are on the canvas's [Theme guide](https://claude.ai/artifact/FdiWCE989aXrtCL1MLZsmw#page-themes). It is an opt-in experiment: the confirmed direction above, including "Avoid a coffee or cafe theme" and the monochrome palette, still describes the default theme. Both themes keep the same behavior, content, order, and accessibility; a theme may change color, type, shape, decoration, and motion. A screen never shows a value, a line, or an action in one theme that it leaves out in the other, and never in a different order.

- **Paper and type.** Graphite on vellum with an 8 dp grid, heavier every 40 dp. App text is set in Overpass. The user's own words (tasting notes, "Next time") are set in Kalam, like pencil. Cards have 6 dp corners and buttons 10 dp.
- **Red pencil.** One accent, used only for what to act on now or what to change next time: the grams to pour to, the target line on the live curve, and "Next time". Late starts in the timing table stay graphite; they are a record, not a task.
- **Title blocks.** Setup values sit in labelled cells in both themes; the blueprint draws them as a title block with ruled cells and drafting lines, where Monochrome uses a soft card with hairlines. On the brew record, Preparation is one such block, and "Next time" closes the tasting journal beneath a double rule. The timing table is ruled to match, inside the same card as the rest of "Timing and water". The latest brew on Brew has a four-cell strip of recipe, dose, ratio, and grind under a double rule. Cells halve, then stack, on narrow screens or with large text. A recipe's page is a title block too, with its own [fit rule](#recipe-page-figures).
- **Drafting lines.** A heavy border whose lines run a few dp past each corner, light rules between cells, and a double rule under headings and before the revision row.
- **Cafe touch.** A strip of drafting tape on the latest brew and on the record's tasting notes. Decorative only.

No ring or arrow is drawn from "Next time" to a setting: the app cannot tell which setting a note is about.

## Grinder setting dial

### Confirmed concept

Show the dial only when the user explicitly chooses to adjust the grind setting. Pop up a semi-realistic half wheel on the right side of the screen. Its interaction should emulate turning a physical grinder dial. Give gentle device haptic feedback for each click.

Offer multiple wheel materials or finishes that the user can select per grinder. Each grinder remembers its selected finish. Brushed metal, matte black, and frosted glass are candidates; the initial set and default remain open.

The wheel stops when the user's finger stops, with precise clicks and no momentum after release. Each click represents one whole tick and gives gentle haptic feedback. Keep the visible setting synchronized with those clicks.

Apply changes to the current form or brew draft as the user turns the wheel. Opening it already expresses the intent to adjust, so no separate dial-level Done or Cancel action is needed. Dismissing the dial keeps the selected value in the form or draft. Existing save and discard rules still determine when the grinder's last recorded setting is updated.

The exact gesture, rotation direction, dismissal interaction, and location of the per-grinder material selector still need decisions.

### The wheel's look

The wheel is a rendered object, not a drawing: it is modelled in Blender and the app draws two image layers ([`tools/grinder-wheel`](../tools/grinder-wheel/README.md)). The owner accepted this on 2026-12-12 ([New brew page](https://claude.ai/artifact/FdiWCE989aXrtCL1MLZsmw#page-newbrew)).

- **Body.** The face brushed in circles, the knurled bezel, the hub, the light and the shadow. It never turns. Everything on it repeats every tick, so it is right at every setting, and its highlights stay where the light is, as on a real wheel.
- **Marks.** The 120 tick marks, every fifth one longer, turn 3° a tick. The wheel carries no numerals.
- **Brushed metal.** Spun aluminium with dark filled marks.
- **Matte black.** Black anodised, its chamfers cut back to bright metal, with white marks.
- **Frosted glass.** The dialog shows through it, so it is pale in light appearance and smoky in dark. Its marks take the text colour and its hub is aluminium.
- **Dark appearance.** The same renders. Metal and matte are drawn at 90% brightness so they don't glare.
- **Pointer.** A short mark in the text colour, just outside the rim at the wheel's left, so it shows against every finish.

### Proposed behavior and constraints

- Display the selected whole-tick value and its unit beside the wheel. The value is also where it is typed: it carries a pencil, and tapping it puts a cursor in the number and opens the number keyboard. There is no separate text field. The wheel follows each valid value as it is typed. Done on the keyboard, turning the wheel, or closing the dial ends typing.
- While the typed number is not a whole tick in range, the error takes the place of the range under it and the form or draft keeps its last valid setting. Ending typing shows that setting again. A setting not chosen yet reads "—" and starts empty, with no error until something is typed.
- Keep the same precise tick behavior across all selectable wheel materials. A material choice changes its appearance.
- Keep the adjustment local to the current form or brew draft. Existing save and discard rules determine when it updates the grinder's last recorded setting.
- Preserve the distinction between a historical brew's setting and the grinder's last recorded setting when repeating a brew.
- Use whole ticks from 0 through 200, inclusive, for every grind setting entry and wheel adjustment.
- Provide direct numeric entry and accessible wheel adjustment semantics. Do not show separate increase or decrease buttons.
- Respect device haptic preferences. The setting must remain usable without vibration and with reduced motion.
- Keep the wheel clear of system edge gestures, and keep its controls reachable at larger text sizes.
- Each grinder has its own reference point. Do not infer a finer/coarser direction from the tick value.

These details extend the whole-tick entry described in the UX draft. They do not connect to or change the physical grinder.

## Remaining refinements

- Exact light and dark palettes and any limited accent colors.
- Which navigation elements or overlays receive the selective glass effects.
- Exact typeface and sizes within the selected understated typography direction.
- Exact corner radii for cards and other containers; buttons use 16 dp.
- Default wheel material, and where the user selects a material for each grinder.
- Wheel gesture and rotation direction.
- Dial opening animation and dismissal interaction, with no separate confirmation step.
