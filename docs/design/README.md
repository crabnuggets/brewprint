# Design

Brewprint is designed first and built second. The owner's Claude Design canvas, [Brewprint](https://claude.ai/artifact/FdiWCE989aXrtCL1MLZsmw), is the reference for how every screen looks and moves. [UI design direction](../ui-design.md) records the visual rules and [UX journeys](../ux.md) the behavior; where the canvas and those docs disagree, the docs win and the canvas is corrected.

## Workflow

1. **Design.** Change or add artboards on the canvas. Start from the page that holds the screen, copy its board, and edit the copy. Use the shared stylesheet's classes and colour variables, never a typed hex value, and follow the [Theme guide](https://claude.ai/artifact/FdiWCE989aXrtCL1MLZsmw#page-themes): design in Monochrome light, and add dark or Blueprint boards only where the guide's substitutions apply. Specify motion the way the [Motion](https://claude.ai/artifact/FdiWCE989aXrtCL1MLZsmw#page-motion) page does: trigger, property, duration, delay and easing.
2. **Accept.** The owner reviews the boards on the canvas. Mark a proposed board in its title until it is accepted.
3. **Implement.** Build the screen to match the accepted boards. Keep the canvas's words, order, spacing, type and motion; adapt only for screen sizes, large text, system insets and touch targets, and say where you did.
4. **Keep it true.** When the app ships a change, the canvas must already show it. If an implementation had to differ, update the board in the same piece of work.

## Pages

| Page | What it shows |
| --- | --- |
| [Logo](https://claude.ai/artifact/FdiWCE989aXrtCL1MLZsmw#page-logo) | The print bean logo |
| [Theme guide](https://claude.ai/artifact/FdiWCE989aXrtCL1MLZsmw#page-themes) | How to style a screen in any theme, and each theme's tokens and components |
| [Brew](https://claude.ai/artifact/FdiWCE989aXrtCL1MLZsmw#page-brew) | The Brew tab: first run, most recent brew, drafts and tasting notes from Claude, a brew in progress, the Scale card, the run-out date and breaks |
| [New brew](https://claude.ai/artifact/FdiWCE989aXrtCL1MLZsmw#page-newbrew) | Brew setup with the last brew of the chosen beans and recipe, the grinder dial, the brew sheet with its "Next time" reminder, and the scale steps before the timer |
| [Brew timer](https://claude.ai/artifact/FdiWCE989aXrtCL1MLZsmw#page-timer) | The timer: pour, wait, paused, plan, drawdown, with a scale and its live curve, iced |
| [Finish and record](https://claude.ai/artifact/FdiWCE989aXrtCL1MLZsmw#page-record) | Finish brew, and the brew record with its timing and water, comparing it with another brew, and its links to the Library |
| [Tasting notes](https://claude.ai/artifact/FdiWCE989aXrtCL1MLZsmw#page-notes) | The tasting journal, its choices, Claude's notes and Discard changes |
| [History](https://claude.ai/artifact/FdiWCE989aXrtCL1MLZsmw#page-history) | History, swiping a brew to repeat or delete, Undo |
| [Library](https://claude.ai/artifact/FdiWCE989aXrtCL1MLZsmw#page-library) | Recipes, the recipe editor, beans, batches and their weights, a beans' grind history, the brews with a recipe, beans or batch, grinders, drafts from Claude |
| [Scale](https://claude.ai/artifact/FdiWCE989aXrtCL1MLZsmw#page-scale) | The Scale screen, the header scale pill, Choose a scale, the home screen widget |
| [Settings](https://claude.ai/artifact/FdiWCE989aXrtCL1MLZsmw#page-settings) | Settings, coffee scales, account, version and updates |
| [Motion](https://claude.ai/artifact/FdiWCE989aXrtCL1MLZsmw#page-motion) | Every animation, as working demos, with its timings and source |

The screen pages were redrawn on 2026-12-06 from screenshots of the app as built at that date, and the Motion page from the timings in the Compose code. The boards show the app at 412 × 892 dp without the status bar. Sample beans, recipes, times and notes are illustrative.

## Screenshots of the app

The Robolectric tests in `app/src/test/java/com/brewprint/ui/` save screenshots of most screens under `~/.cache/brewprint-android/` (each test names its folder). Run them to compare the app with the canvas:

```sh
./gradlew :app:testDebugUnitTest --tests 'com.brewprint.ui.*'
```

[`reviews/`](reviews/) keeps screenshots attached to past design reviews. They are a record, not a reference.
