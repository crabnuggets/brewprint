# UI mockup reference

The current visual baseline is **v1**, generated on 2026-11-01 and accepted by the owner as a rough reference for how Brewprint should look. The full-resolution PNGs are stored with the documentation so agents can inspect them from any checkout.

## Before building UI

Read [UI design direction](../../ui-design.md) and [UX journeys](../../ux.md), then open the relevant PNGs in an image viewer. The written docs define behavior, scope, and accessibility requirements; these images illustrate appearance. Resolve conflicts in favor of the written requirements and call out any visual compromise.

Match the overall hierarchy, spaciousness, monochrome light and dark appearances, softly rounded controls, and selective glass treatment. Adapt the layout to screen sizes, large text, Android system insets, and accessible touch targets. Exact pixels, typeface, palette values, corner radii, and the illustrated brushed-metal dial finish remain open as described in the design brief.

Implement responsive UI using the images as references. Sample beans, times, settings, and notes are illustrative content. Phone frames, status bars, and the surrounding presentation canvas belong to the mockup, not the app layout.

## Screens

| Reference | Left screen | Right screen |
| --- | --- | --- |
| [Brew and setup](v1/01-brew-and-setup.png) | Brew home, light | New brew setup, light |
| [Dial and brew sheet](v1/02-dial-and-brew-sheet.png) | Grind adjustment overlay, dark | Static brew sheet, dark |
| [Tasting and History](v1/03-tasting-and-history.png) | Finish brew with optional notes, light | History, newest first, light |

### Brew and setup

![Light appearance for Brew home and new brew setup](v1/01-brew-and-setup.png)

### Dial and brew sheet

![Dark appearance for the grinder dial overlay and static brew sheet](v1/02-dial-and-brew-sheet.png)

### Tasting and History

![Optional tasting notes and History in light appearance](v1/03-tasting-and-history.png)

## Brew timer

The [brew timer boards](brew-timer/index.html) were accepted by the owner on 2026-11-14 after three rounds of review. They are hand-written HTML rendered to PNG, in light appearance. Behavior is defined in [UX journeys](../../ux.md#brew-timer).

| Reference | Screens |
| --- | --- |
| [Running the timer](brew-timer/01-running.png) | Before the first pour, pour, wait, just after a skip |
| [Pause, plan, drawdown, finish](brew-timer/02-pause-plan-drawdown-finish.png) | Paused, full plan, drawdown, Finish brew review |
| [Recipes, forgotten brew, record](brew-timer/03-recipes-forgotten-record.png) | Two pulses, ten pulses, a forgotten brew, the saved record |
| [Live notification](brew-timer/04-live-notification.png) | Lock screen, collapsed and Undo, paused and drawdown, Settings |

The notification screens show the standard Android 16 progress template. How ColorOS presents it is unverified.

## Bluetooth scale

The [scale boards](bt-scale/index.html) were accepted by the owner on 2026-11-18 after a council review of three proposals. The combined flow is boards S1 and S2; boards A, B and C are the rejected proposals, kept for reference. Behavior is defined in [UX journeys](../../ux.md#brewing-with-a-scale), which supersedes the boards where they differ: a weighed dose rescales the brew's pulses, so the plan line shows the weighed dose and the ratio heads for the recipe's own ratio. [synthesis.md](bt-scale/synthesis.md) records the council's scores and reasoning.

| Reference | Screens |
| --- | --- |
| [Pairing to the first pour](bt-scale/s1.png) | Pairing offer, dose, armed, pour with live curve |
| [Waits, a lost scale, finishing, the record](bt-scale/s2.png) | Wait, scale lost, drawdown, Finish brew review, saved record |

## Scale widget

The [scale widget board](scale-widget/index.html) shows the 2x2 home screen widget for weighing, taring and turning the scale off, with its notification and every state. The owner accepted it on 2026-12-02, and it was then revised through council review. It is hand-written HTML rendered to PNG, in the style of the draft notifications board. Behavior is defined in [UX journeys](../../ux.md#scale-widget), which supersedes the board where they differ.

| Reference | Screens |
| --- | --- |
| [Scale widget](scale-widget/w1.png) | The widget on the home screen, the "Scale connection" notification, and fourteen states, including the compact and narrowest layouts and dark appearance |

## v2 polish (proposed)

The [v2 polish boards](v2-polish/index.html) are **proposed, awaiting the owner's review**. They refine contrast, buttons, scrolling chrome, the brew sheet chart, Finish brew, and the brew record's timing table, in light and dark. They are hand-written HTML rendered to PNG at 412 dp phone width, with a 360 dp check for the timing table. Behavior is defined in [UI design direction](../../ui-design.md) and [UX journeys](../../ux.md), which supersede the boards where they differ. Motion is described on board 2 and is reviewed in the app.

| Reference | Screens |
| --- | --- |
| [Look and feel](v2-polish/b1.png) | Brew, History scrolling and swiping, History dark with Undo, buttons and navigation parts |
| [Brew sheet](v2-polish/b2.png) | Pour and wait with the labelled chart, dark pour, motion frames |
| [Finish brew and the record](v2-polish/b3.png) | Finish brew results card, brew record, timing and water at 412 dp and 360 dp |

## v3 blueprint (proposed)

The [v3 blueprint boards](v3-blueprint/index.html) are **three alternative directions**. B, revised with title blocks, is built as the experimental Blueprint theme in Settings; see [the blueprint theme](../../ui-design.md#experimental-blueprint-theme). Monochrome stays the default. They explore a "blueprint" identity that plays on the app's name, with small cafe touches. This departs from two confirmed points in the [UI design direction](../../ui-design.md): "Avoid a coffee or cafe theme", and a mostly monochrome palette for A and B. The brief keeps those points for the default theme. Each board shows the same content: Brew, the brew sheet during a pour with a scale, and the brew record, in light and dark. A parts panel shows the palette, type, and controls.

| Reference | Direction |
| --- | --- |
| [A, Cyanotype](v3-blueprint/a.png) | Chalk lines on Prussian blue, with a blueline print for light appearance. Archivo is set wide for titles and narrow for numbers. Cards are ruled frames, and the record is a title block. Cafe touch: a photogram of beans and a cup ring. |
| [B, Redline](v3-blueprint/b.png) | Graphite on gridded vellum. A red pencil marks only the current target and "Next time". The user's own notes are set in Kalam, and the app's text in Overpass. Cafe touch: drafting tape and a cup-ring stain. |
| [B, revised with title blocks](v3-blueprint/b2.png) | **Built as the experimental Blueprint theme.** B with A's title block: setup and results in ruled, labelled cells; "Next time" in the block's revision row, ringed to the setting it is about; a ruled timing schedule; a four-cell strip on the latest brew. Tables use drafting line weights: a heavy border that overshoots its corners, light inner rules, and a double rule under headings and before the revision row. The brew sheet drops B's ring on the plan strip, so red marks only the pour target. |
| [C, Patent figure](v3-blueprint/c.png) | Black ink on white, with a photostat negative for dark appearance. Engraved line art and hatching replace grey fills. The latest brew is drawn as Fig. 1, with numbered callouts. Set in Newsreader. Cafe touch: engraving like a coffee-bag label. |

## v2 improvements

The owner accepted the v2 screens on 2026-11-23 after three rounds of council review. They live in the owner's Claude Design canvas, [Brewprint logo](https://claude.ai/artifact/FdiWCE989aXrtCL1MLZsmw), on pages 1 to 6: Brew home and theme parity, the brew record, Settings and the Library, the recipe editor and iced timer, and bean batches with brew setup. Its "Theme guide" page records the only places a screen's markup may differ between Monochrome and Blueprint. Behavior is defined in [UX journeys](../../ux.md), which supersedes the canvas where they differ.

## v3: Scale screen, paired scales, tare, tasting choices, discard changes

The owner accepted these screens on 2026-11-24. They are pages 7 to 11 of the same canvas, [Brewprint logo](https://claude.ai/artifact/FdiWCE989aXrtCL1MLZsmw): the Scale screen and its card on Brew, more than one paired scale with "Choose a scale", "Tare" on the coffee step, the tasting journal's choices, and "Discard changes" on saved tasting notes. The pages are still titled "proposed"; every board on them is the chosen design. Boards 8o and 10f are interactive and hold the intended animation timings. Behavior is defined in [UX journeys](../../ux.md), which supersedes the canvas where they differ.

## Draft notifications

The owner accepted the [draft notifications board](draft-notifications/index.html) on 2026-11-25. It is hand-written HTML rendered to PNG in light appearance, in the style of the brew timer boards. Behavior is defined in [UX journeys](../../ux.md#notifications-for-drafts-from-claude), which supersedes the board where they differ.

| Reference | Screens |
| --- | --- |
| [Drafts from Claude, as notifications](draft-notifications/n1.png) | One draft on the lock screen, several drafts grouped, the one-time offer on Brew, the Settings switch with permission blocked |

## Tasting notes from Claude

The owner accepted the [tasting notes from Claude boards](claude-notes/index.html) on 2026-11-30. They are hand-written HTML rendered to PNG, in the style of the draft notifications board. The accepted design is board 6, with History's tag and the review screen from board 5: Claude's notes in a pale clay box with a dashed line, and "Review notes", with a spark, inside the box. Boards 2 to 4 are the steps that led there, kept for reference; board 2's "no Claude orange" was later reversed by the owner. Behavior is defined in [UX journeys](../../ux.md#tasting-notes-from-claude) and the colors in [UI design direction](../../ui-design.md#drafts-from-claude), which supersede the boards where they differ. The boards still float "New brew" at the bottom right; it now sits in the middle of the navigation.

| Reference | Screens |
| --- | --- |
| [1. Before](claude-notes/b1.png) | Brew, Brew without a draft, the brew record, History, as they were |
| [2. Three ways on Brew](claude-notes/b2.png) | A card at the top, the draft inside the brew's card, a tag and a filled button |
| [3. Option B, monochrome](claude-notes/b3.png) | The brew record, an older brew, History, dark |
| [4. Claude's color](claude-notes/b4.png) | Line and spark, tinted box, clay button, tinted box in dark |
| [5. The tinted box across the app](claude-notes/b5.png) | The brew record, an older brew, **History's tag**, **the review screen beside red** |
| [6. Review inside the draft](claude-notes/b6.png) | **Accepted.** Most recent brew, the brew record, an older brew, dark |

## Coverage and revisions

Library, recipe editing, guided tasting fields, appearance settings, empty states, draft resumption, validation, and failure states are not illustrated. Build those from the written docs using the same visual language. A missing control or state in a mockup does not remove a written requirement.

The [generation prompts](v1/prompts.md) record how these images were made with built-in imagegen. They are provenance; use the design and UX docs for requirements. A [local HTML gallery](v1/index.html) is also available.

For a new visual direction, add a separate version directory and update this document's current baseline and links after owner acceptance. Keep earlier versions available so later agents can distinguish accepted direction from experiments.
