# Filter coffee app UX and user journeys

This is a proposed first version for a personal Android app. Its main job is to help you remember what you brewed, notice what you enjoy in coffee, and repeat a brew with a small adjustment. Product choices below are draft assumptions for review, not implementation commitments.

Use the terms in [the glossary](../GLOSSARY.md). On forms, use familiar labels such as "Coffee dose, g", "Grind setting, ticks", and "Variety / cultivar". Keep "ticks" as the user's unit; "clicks" is another common label for a stepped grinder's adjustments.

See [the UI design direction](ui-design.md) for the owner's visual preferences and grinder dial interaction concept.

## Scope and defaults

The app stores beans, grinders, recipes, and brew records on the device and works offline without an account. Signing in with Google is optional and keeps them in the user's account, so they return after a reinstall or on a new phone (see [Account and sync](#account-and-sync)). An optional Bluetooth coffee scale can guide a brew (see [Brewing with a scale](#brewing-with-a-scale)); other equipment integrations, sharing, inventory quantities, and analytics are outside this draft's scope, with two exceptions. The [run-out date](#run-out-date) says roughly when all the beans will run out, from the bag weights entered and the average of the last two weeks' brews; the app shows no grams or cups left, and never says when to order. A beans' [grind history](#grind-history) shows each recipe's recorded settings for those beans on one grinder, brew by brew, and works out nothing from them. Comparing one brew's record with one other brew of the same recipe is not analytics either: there are no averages, trends, scores or suggestions.

The app remembers the default grinder, each grinder's last recorded tick setting, and the most recently used beans and recipe. It shows these choices before each brew so the user can correct them. The app cannot know the physical grinder's current setting; the UI calls it "Last recorded setting".

Recipes describe the brewing plan. Beans, grinder, and tick setting belong to an individual brew record, so the same recipe can be used with another coffee or grinder.

## Navigation

Use four bottom navigation destinations:

- Brew: the everyday starting point. "New brew" sits in the middle of the bottom navigation, on every destination, and becomes "Resume brew" while a brew is in progress. Above the most recent brew, a card shows a brew in progress, another the drafts from Claude waiting, and another the tasting notes from Claude waiting, for one older brew or shared by several brews. With a scale paired, a one-line "Scale" card sits above the most recent brew, with the scale's name and its live reading, or "Off"; it opens the [Scale screen](#weighing-without-a-brew). Under it, once a bag has a weight, a card gives the [run-out date](#run-out-date). The most recent brew shows its beans, its recipe, dose, ratio, and grind setting, the start of its tasting notes and its "Next time" reminder, then "Repeat" and the tasting notes action. While Claude's notes for it wait, they take the place of its own notes, in Claude's box with "Review notes" inside, and "Repeat" follows at full width.
- History: completed brew records, newest first. Open a record to inspect, edit, or repeat it.
- Library: a hub with a card for each of recipes, beans, and grinders, each showing its count and one useful value: the most used recipe, the beans brewed last, the default grinder and its setting. A card opens that kind's own list, with "Add" in its header. Tapping Library again returns to the hub.
- Settings: account, appearance, the brew timer, the coffee scale, experiments, the version and its updates, and support. It has no Back arrow; Android Back on History, Library, or Settings returns to Brew.

Create and edit screens open above these destinations. Android Back returns to the previous screen. A brew setup with nothing chosen, or a new one left as it opened from "New brew" or "Repeat", is discarded on Back, so it neither blocks "Repeat" nor keeps a stale start time. Unsaved form edits prompt "Discard changes?" with "Keep editing" and "Discard". An active brew draft saves automatically and offers "Resume brew" on the Brew screen after navigation or an app restart. Support one active draft at a time for this version.

## First brew journey

1. Open the app to an empty Brew screen with "Record your first brew" and a short explanation of what will be saved. Skip a separate onboarding slideshow.
2. Tap "New brew" to open setup. Required rows show "Add beans", "Add recipe", and "Add grinder". Each opens its create form directly.
3. Add a grinder by name, enter its current tick setting, and optionally describe the reference point used for counting ticks. The first grinder becomes the default.
4. Add beans with a name and roaster. The user may fill in origin, variety, and expected tasting notes now or later.
5. Create a recipe with a name, dose, ratio, and pulses. A running total helps the user make the pulses match the target water amount.
6. Return to setup with the new items selected. Review the tick setting and recipe summary, then tap "Use this plan".
7. Read the brew sheet while preparing the coffee. It shows the chosen beans, grinder setting, dose, ratio, and ordered pulse instructions. Tap "Start timer" at the first pour to be guided through the pulses, or "Finish without timing".
8. Tap "Finish brew", optionally add observations, then tap "Save brew". The app opens the saved record and makes it available in History.

Creating a library item during setup returns directly to that setup without losing other choices. When there is nothing to choose from, a setup row opens the create form directly. Save is available once required fields are valid; optional metadata never blocks a brew.

## Everyday journey

Open Brew, tap "New brew", and review the remembered beans, recipe, grinder, and tick setting. Change only what differs today. Tap "Use this plan", brew from the sheet, and save with optional observations.

The grind setting starts where the recipe's last brew left it (see [Where the grind setting starts](#where-the-grind-setting-starts)). For a small grind adjustment, change "Grind setting, ticks" in setup. Saving the brew records that value and updates that grinder's last recorded setting. Discarding the draft does neither. The grinder detail screen also has an explicit "Update last recorded setting" action for adjustments made without logging a brew.

"Repeat" on a historical brew copies its saved beans, grinder, tick setting, and recipe plan into a new draft. It shows the old setting even if the grinder's current recorded setting differs. Setup displays both values in that case: the brew's setting, for example 24, with "Last recorded: 26 ticks" and "Use 26 ticks" beneath it; the button is left out when another recipe's brew left the grinder there. The user chooses the setting before continuing. Repeating never changes the original record. The last brew with these beans and recipe is the newest one, as for any brew: repeating an older brew shows the newer one's reminder, and its "Use" offer only when its ticks differ from the repeated setting.

### Where the grind setting starts

Recipes want different grinds, so a new brew starts at the setting its recipe used last, not where another recipe left the grinder. The setting is the first of these, always on the chosen grinder:

1. The newest brew with this recipe and these beans, from any batch.
2. The newest brew with this recipe and any beans.
3. The grinder's last recorded setting.

- **When it applies.** On every new brew, from "New brew" or from an item in the Library, and again when the user picks another recipe or grinder, even after they adjusted the setting. Picking other beans starts it again only while the setting is the one the brew started at, so an adjusted setting stays. Picking the same recipe or grinder keeps the setting, and so does picking other beans after setup, once the coffee is ground. "Repeat" starts at the repeated brew's setting. Editing a saved brew never moves its setting when the recipe or beans change.
- **Where it came from.** Under the number, "From your last brew with these beans and recipe, 3 Dec" or "From your last brew with this recipe, 3 Dec", with "on this grinder" added when another grinder has a newer one. It goes once the user chooses another setting. A recipe never brewed says "No brews with this recipe yet", or "No brews with this recipe on this grinder yet".
- **Last recorded setting.** It stays below as a fact, since it tells where the dial sits. When it differs from this brew's setting, "Use 26 ticks" offers it, unless the grinder's newest brew left it there with another recipe.

### The last brew with these beans and recipe

Under the Recipe card, a card shows the last brew with the chosen beans and recipe, so the journal feeds the next brew. It is the newest saved brew with both, whatever its batch or grinder, worked out from the brews each time: choosing another recipe, or deleting, editing, adding or syncing a brew, changes it. When those beans haven't been brewed with that recipe, or no recipe is chosen, it is the newest brew of the beans with any recipe.

- **What it shows.** "Last brew with these beans and recipe", then the day as the Brews rows write it ("Today", "Yesterday", "3 Dec", with the year when it isn't this one), the grinder and its ticks ("Hand grinder · 22 ticks"). For a brew with another recipe it says "Last brew with these beans" and names that recipe. Then its saved "Next time" reminder in full, as the most recent brew's card draws it. Without a reminder, the card shows only those facts.
- **Claude's notes.** Only saved notes count. While Claude's tasting notes wait on that brew, the card adds "Notes from Claude to review"; Claude's own words wait for their review. Unsaved note edits on the phone don't count.
- **Opening it.** The card opens the brew's record above setup. Back returns to setup as it was, and setup is then kept to resume rather than discarded.
- **"Use 22 ticks".** When that brew used the recipe and grinder chosen now and its setting differs from this brew's, as after an adjustment or a repeat, "Use 22 ticks" sits in its own row at the foot of the card, apart from the part that opens the record, and sets this brew's setting. Another grinder's or recipe's ticks are a fact only, since ticks carry across neither.
- **When it's hidden.** With no beans chosen, beans with no saved brew, and while setup shows "These beans were deleted."
- **Unchanged.** The app never reads the reminder's words or adjusts anything from them. There is no "done" state: the next brew with those beans and recipe brings its own reminder, or none.
- **Narrow screens and large text.** The fact line wraps. Where the reminder would get only a word or two a line beside its label, the label sits above it.
- **Screen readers.** The card is one stop, "Last brew with these beans and recipe, 3 Dec, Hand grinder, 22 ticks. Next time: Try one tick finer", with the action "Open brew". "Use 22 ticks" is its own button.

## Library forms

### Brewing from the Library

A recipe's page offers "Brew with this recipe", and active beans offer "Brew with these beans", beneath the item's summary. Either opens a new brew's setup with that item chosen and the remembered choices for the rest. Leaving that setup untouched discards it and returns to the item. While a brew is in progress, the action is unavailable, with "A brew is already in progress." and "Resume brew". Archived beans and recipes offer no brew.

### Brews with a recipe or beans

A recipe's page and a beans' page each have a "Brews" section directly under the brew action: the three most recent brews made with that item. An archived item, which has no brew action, shows it under its summary. With no brews the section is hidden. On a recipe's page, "Pours" heads the steps that follow.

- **Rows.** A row leads with what the page doesn't say: the beans on a recipe's page, the recipe on a beans' page. Under it are the day ("Today", "Yesterday", "4 Dec", with the year when it isn't this one), the grind setting, and on beans the days off roast. When the beans' brews used two or more grinders, the setting on their rows, in their full list and in a batch's list names its grinder: "Comandante 24 ticks", heard the same way. Two of the rows on the same day add their time ("5 Dec, 15:10"). The written impression follows on one line, cut with an ellipsis; "View tasting notes" when only guided fields or "Next time" are filled; "Notes from Claude to review" while Claude's notes wait; nothing for a brew without notes. A row opens its brew record. It does not swipe.
- **Ratio.** On a recipe's page and list, a row adds "Ratio 1:15" only when the ratio planned for that brew, to one decimal, differs from the recipe's ratio now. An edited recipe keeps its brews, so this marks the ones made before the change. The measured ratio and the dose are never used. Screen readers hear "Brew ratio 1 to 15".
- **See all.** With more than three brews, "See all 12" sits in the heading row, as "Bought again" does beside "Batches", and wraps under the heading with large text. Screen readers hear "See all 12 brews". It opens the full list above the item's page: "Brews" in the header, the item's name, and "12 brews" or "1 brew". The list is History's: day headings, the time, the notes line with "Add tasting notes", swipe left to delete with Undo and swipe right to repeat. Back returns to the item. Back from a record opened in the list, or from a repeat left untouched, returns to the list. After its last brew is deleted the list stays open with "No brews left." while Undo is offered.
- **A batch's brews.** When beans have two or more batches, a batch with at least one brew opens the list of its own brews, titled with the batch's name as the app writes it: "Roasted 16 Nov · 4 brews". Such a row ends in a chevron, with a hairline before its delete button; a batch with no brews keeps the same spacing, so the delete buttons line up. Screen readers hear the row's own text and "current" for the current batch ("Roasted 24 Nov, 12 days ago, bought 27 Nov, 3 brews"), with the action "Open its brews". With one batch the row is plain, and "See all" is that list.

These lists only show and open brews. They hold no statistics, and History has no filters. The only chart of past brews is a beans' [grind history](#grind-history).

### Beans

Require a name and roaster. Keep these as text fields rather than separate roaster records. Example name: "Ethiopia natural".

Offer optional origin, variety / cultivar, processing method, expected tasting notes, and general notes. Origin and variety accept free text so blends and incomplete bag labels do not need special workflows. Prompt "Country, region, or farm if known" for origin. Expected notes might read "Blueberry, cocoa"; the user's experience goes into brew observations instead.

Offer an optional roast date, chosen from a calendar that stops at today, with "Clear", then an optional bag weight: "Bag weight, g, optional", with "When full. Used for your run-out date." beneath. It takes a positive amount with up to one decimal place. Beans with a roast date or a bag weight have a batch.

#### Batches

Buying the same beans again is a new batch, not new beans: "Bought again" on the beans' page asks for the new bag's roast date and weight, starting from the last bag's weight, and "Add batch" adds it. Beans added before batches existed keep their first bag as "Original bag". Buying archived beans again unarchives them; archiving stays one switch for the beans as a whole. The bags they were archived with are marked "finished", and the next brew uses the new one. The beans' page lists batches newest first, by when they were added, the newest marked "Current", each with how long ago it was roasted, when it was bought, its weight and how many brews used it. A batch can be deleted, after asking, while another remains; brews keep the batch they used. With one batch or none, the beans form edits its roast date; with more, each batch keeps its own. The form's bag weight is the newest batch's.

A brew uses the batch chosen last for those beans, or the newest. With one batch there is nothing more to choose; with two or more, setup offers "Change batch", which starts the scale steps again if they had begun. "Repeat" on a brew whose beans were bought again since uses the newest batch and says so: "Using newest batch (Roasted 15 Jan) · Original brew used 10 Nov batch". "Edit brew" can change a record's batch.

Days off roast count calendar days on the phone: the Library and setup count to today, a record to the day it was brewed ("12 days off roast", "1 day off roast"). A roast date after that day shows no count.

Allow edits, archiving and deletion. Archived beans disappear from normal selection but remain readable in History. A repeat using archived beans identifies them and offers "Use anyway" or "Choose other beans".

"Delete beans", in red in the "More actions" menu, asks "Delete these beans?" with "Existing brew records keep their saved details. You can't undo this.", "Delete" and "Keep beans". Brew records keep the beans as they were, and the beans stop being the remembered choice for the next brew. A brew draft using deleted beans, including a repeat and beans deleted on another phone, shows "These beans were deleted." in setup and in Finish brew, with "Choose other beans" and "Discard brew", and can't continue or save until one is chosen. With no other active beans the first action reads "Add beans" and opens the beans form.

In the Library, swiping a beans row left archives it with a short swipe or deletes it with a long one, each offering "Undo" for 5 seconds instead of asking first. Once any beans are archived, "Archived beans" under the beans list opens a list of them. Opening one shows its details marked "Archived", with "Unarchive beans" in place of "Archive beans" in "More actions", beside "Delete beans". Unarchiving needs no confirmation and returns the beans to the Library list and to selection. On the archived list, a short swipe unarchives beans and a long one deletes them, each with "Undo".

#### Run-out date

Once a bag has a weight and a brew is logged, a card on Brew, above the most recent brew, says roughly when all the beans run out: "Beans run out around Wed, 16 Dec", with "At your current pace" beneath. It opens nothing. It is worked out from the bags and brews each time, so editing, deleting, adding or syncing one moves the date, and small differences never matter: a 200 g bag may log 210 g of brews.

- **Coffee left.** The weight of every bag in the Library, opened or not, less the doses brewed from it. Bags of the same beans are one amount, so it doesn't matter which of them a brew was logged to, and they never go below nothing. Brews from before batches count towards the oldest bag. Archived beans, finished bags and bags with no weight are left out.
- **Pace.** Everything brewed, of any beans, over the 14 days up to the last brew, or since the first brew when that is more recent. A day or two without coffee counts as part of the pace; a break's days are left out, and earlier days taken instead.
- **The date** is today plus the coffee left over the pace, to the nearest day. When that is today, the card says "About out of beans", with "Going by the bag weights you entered". No brew is blocked and nothing warns. Archiving the beans, or adding a bag, ends it.
- **A bag with no weight.** While the brew logged last came from one, the card says "Ethiopia natural's bag isn't counted: it has no weight". With no weight on any bag there is no card.
- **A break** is three whole days with no brew logged while there are beans left. The date goes on hold: "Looks like a break from brewing", with "No brews logged since 2 Dec. Your run-out date is on hold until the next one." Doing nothing is right for a break. The next brew brings the date back at the pace from before.
- **"Not a break"** on that card means brews weren't logged. The date comes back, with "Counting your usual pace since 2 Dec": each day until the next logged brew counts at the usual pace, off the bag brewed last, and stays counted after it. "On a break" takes the answer back. The answer belongs to the brew before the gap, so it syncs, and goes if that brew is deleted.
- **Notification.** One for each break, at 10:00 on the morning after the third day, or the next time Android lets Brewprint run, including after a restart. It says what the card says, with "Not a break? Tap to say so.", and opens Brew. It goes with the next brew or the answer. The phone plans it itself, so it needs no connection. It has its own Android channel, "Breaks from brewing", and no switch in the app. Brewprint never asks for the notification permission for it, so it shows only where notifications are already allowed. A break already seen on Brew isn't announced.
- **Claude** can read each bag's weight, and the run-out date with the grams left and grams a day behind it, worked out by the same rules. It can put a weight on beans it drafts, but can't change a bag in the Library or answer the break question.

#### Grind history

"Grind" on a beans' page, directly under "Brews", shows where each recipe's setting landed, bag by bag. It answers "where did I land with this recipe last bag?" and "how did my grind drift as this bag aged?". Recipes want different grinds, so their settings are never mixed. Archived beans show it too. A grinder is shown once it has 3 brews with these beans; with none at 3 the section is hidden, with no empty state.

- **Grinders.** Settings are ticks from each grinder's own reference, so they are never mixed either. One grinder is named beside the heading. With two or more shown, a segmented control above the card has one segment per grinder by its current name, starting on the grinder used most recently with these beans. One segment is always selected: there is no "×", and tapping it again keeps it. Grinders are matched by id, so a renamed or archived grinder keeps its history.
- **Recipes.** One row per recipe brewed with these beans on that grinder, the one brewed most recently first. A row has the recipe's name, its latest setting ("24 ticks"), and the day of that brew with where the last bag ended: "Today · last bag 25 ticks". When that brew was with an earlier bag, the row says "20 Nov · last bag". Under it, "Next time" gives that brew's own reminder, cut to one line while the row is closed. Recipes are matched by id and shown by their current name.
- **How many.** Three recipes show. With more, "See all 5 recipes" lists the rest in the card and "Show fewer" hides them again.
- **Opening a recipe.** A tap on a row opens that recipe's chart under it and closes any other; a tap on the open row closes it. The first recipe shown that has a chart starts open. A recipe has a chart once the bags it would draw hold 2 brews with a roast date. Otherwise its row ends in a right arrow and opens its latest brew, so beans with no roast date still show their settings. The card's height changes over 300 ms.
- **Chart.** 128 dp tall: grind setting in ticks up the side, the top line naming the unit ("29 ticks"), and days off roast along the bottom from "Day 0", every 5 days. Each bag starts at its own day 0, so bags overlap. The current bag is drawn in full ink with its dots joined, the bag before it as lighter dots; older bags aren't drawn. A legend above the chart names each bag by its roast date. Until the current bag has a dated brew with the recipe, the last bag is drawn alone in full ink. Brews of the recipe left out for lack of a roast date are counted under the chart: "2 brews without a roast date aren't shown." No ranges, averages, trends or suggestions.
- **Marks.** A brew with a "Next time" reminder has a ring around its dot, in red pencil in the blueprint. No other notes are marked.
- **Selecting.** A tap selects the brew nearest it: its dot gets a halo and a dashed line to the axis, and its row appears under the chart, led by its day. The row opens the brew record; Back returns to the beans with the same recipe open and brew selected. Selection changes at once, with no motion.
- **Screen readers.** A row is one stop, "Three-pulse filter, 24 ticks, Today, last bag 25 ticks", said to be expanded or collapsed when it has a chart. The chart is one stop, described bag by bag: "Grind by days off roast, Three-pulse filter. Roasted 24 Nov, 6 brews, 26 to 24 ticks. Roasted 3 Nov, 5 brews, 27 to 25 ticks." Each brew is then its own stop, naming its bag since bags overlap: "10 days off roast, Roasted 24 Nov, 25 ticks, Next time", with the action "Select brew".
- **Large text.** Recipe names wrap rather than being cut, and the chart keeps its height. Its labels grow: gridlines spread out so their labels never touch, the top one drops "ticks" when it would take more than a quarter of the width, and the day labels thin out to the first and last when every 5th would touch.

### Grinders

Require a name. Offer a last recorded setting in whole ticks from 0 through 200, inclusive, and optional reference notes, such as "Count from my usual zero mark". Keep the range visible as neutral helper text. Do not assume a shared physical zero or direction of adjustment across grinders. Do not instruct the user to force the burrs closed to establish a reference. The half-wheel dial and direct numeric entry use the same range; on the dial, the number beside the wheel is typed by tapping it. The dial has no visible increase or decrease buttons; retain accessible wheel adjustment semantics.

With one grinder, select it automatically. With several, let the user choose a default on a grinder's page; the grinder list marks it "Default". Selecting another grinder loads the recipe's last setting on it, or its own recorded setting, never the previous grinder's tick count. Require a setting in brew setup if the selected grinder has none.

Allow renaming and archiving. Archiving the default requires selecting another active grinder, or clears the default if none remain. Old brew records keep their original grinder information. Repeating an archived grinder requires choosing an active grinder before continuing.

### Recipes

Require a name, positive coffee dose in grams, and at least one pulse. Dose, water and ice accept up to one decimal place; durations use whole seconds. Show units beside every numeric field.

A recipe is "Hot" or "Iced". An iced recipe can give "Ice in server, g", the ice put in the server before brewing; a hot recipe keeps none. Optional details sit under "Details": water temperature (1 to 100 °C), a target finish time such as 2:10, counted from the first pour, the grind size in words, such as "Medium-fine", the source's web address (http or https only), and preparation notes.

The pours set the water and the ratio: total brew water is the pulses' total, rounded to 0.1 g, and the ratio is that water over the dose, shown to one decimal, such as "1:9.4" for 150 g over 16 g. An iced recipe with its ice also shows the ratio with ice, "1:13.8 with ice", and "In the cup": water and ice together. Total brew water is water added, not the beverage collected in the cup.

Each pulse editor contains:

- Optional label, such as "Bloom". Otherwise show "Pulse 1", "Pulse 2", and so on.
- Water to add in grams, required and greater than zero.
- Pour duration in seconds, required and greater than zero.
- Wait after pouring in seconds, zero or greater, for every pulse except the last.
- An optional step note, such as "Stir gently 3 times", behind "Add note". It shows on the brew sheet and the timer during that pour and its wait.

Show both the amount to add and the cumulative scale reading. For example, "Add 90 g • Pour to 150 g total". Cumulative readings assume the scale is tared before the first pour and stays untared between pulses.

"Add pulse" copies the previous pulse's water amount and pour duration into a separate editable pulse. Copy its wait when one exists; otherwise prefill zero. Labels and step notes are not copied. When the previous last pulse gains a following pulse, show its wait field with zero prefilled. The new last pulse has no wait field. Explain this behavior beside the add action so a needed wait is not overlooked.

Allow removing pulses and dragging them by a clearly labeled handle to rearrange them. Keep labeled move up and move down actions available for accessibility. Recalculate cumulative water and timing after every change. Waits belong to the pulse they follow. If a pulse becomes last, remove its wait and announce that change; if it later gains a successor, its wait starts at zero. A recipe must retain at least one pulse.

Changing the dose never scales the pulses silently: the pours stay as they are, so the ratio moves. The form says so, "Coffee dose changed from 16 g to 18 g. Pours still total 150 g, so the ratio is stronger than before.", and offers "Scale pours to keep 1:9.4", with the pours it would give beneath. Scaling works in whole tenths of a gram: each pulse scales, the last takes the rounding, and no pulse drops below 0.1 g. It scales the ice too.

A recipe's page leads with what the recipe uses, so the amount of coffee reads at a glance. Under the name, one card shows three labelled figures: "Coffee" ("16 g"), "Water" ("150 g") and "Ratio" ("1:9.4"). An iced recipe adds "+ 70 g ice" under the water, or "+ ice" when it gives no amount, and "1:13.8 with ice" under the ratio. The details the recipe gives follow in the same card, one row each with its value at the row's end: "Water temp", "Target finish" and "Grind size". A value too long for its row, such as a grind size written as a sentence, goes under its label. Screen readers hear "Coffee dose, 16 grams", "Total brew water, 150 grams, plus 70 grams of ice" and "Brew ratio 1 to 9.4, 1 to 13.8 with ice".

Then come "Brew with this recipe", "Brews" and "Pours". The pours share one card, a row each: the start time, the pulse's name, and at the row's end the scale reading to pour to ("to 100 g"). Beneath are what to add and for how long ("Add 60 g over 15 s, then wait 15 s", with no wait on the last pulse or when it is 0 s), then the step note. A row is read as one item, name first: "Pulse 2, starts 45 seconds into the brew, pour to 100 grams total. Add 60 grams over 15 seconds, then wait 15 seconds. Swirl the brewer once." Under the card, "Scheduled pours end at 1:30. Allow for drawdown." The preparation notes follow, and the page ends with "Source" and a button that opens it, named by its site ("kurasu.kyoto"). How the figures and rows adapt to long values, narrow screens and large text is in [Recipe page figures](ui-design.md#recipe-page-figures).

Allow editing, duplicating, and archiving recipes. On a Library item's screen these sit in the header, as "Edit" and a "More actions" menu, so a long recipe never hides them. A brew-specific recipe adjustment is outside the first version: duplicate or edit the recipe before using it. Existing brew records retain the recipe as it was at the time.

### Drafts from Claude

With Brewprint connected to Claude, Claude can draft beans or a recipe from a product page, a photo of a bag, or a recipe link. Drafts reach the phone when it syncs, so they need a signed-in account.

The Library's hub shows them first, in a "Drafts from Claude" card, each as its name with a "Beans" or "Recipe" tag and the roaster or "[dose] g · 1:[ratio] · [water] g" beneath. While any wait, the Brew screen shows "Review 1 draft from Claude" (or "Review 2 drafts from Claude") above the most recent brew, with the drafts' names beneath, which opens the Library.

Opening a draft shows the usual beans or recipe form, filled in and titled "Review beans" or "Review recipe", with the same validation. "Add to Library" saves it, with any edits, and opens it as a Library item. Back leaves the draft waiting; unsaved edits ask "Discard changes?" first. The header's red trash action, "Discard draft", asks "Discard this draft?" with "It won't be added to your Library.", "Discard" and "Keep draft". To have Claude fix a draft instead, ask it in the conversation; its correction replaces the draft on the next sync, including on an open review the user hasn't edited. A review whose draft was added on another phone or discarded closes.

### Notifications for drafts from Claude

With "Drafts from Claude" on in Settings, each draft Claude makes, beans, a recipe, or tasting notes, shows as an Android notification on a "Drafts from Claude" channel, separate from the brew timer's. The server tells the phone when drafts change, so it arrives while the app is closed (see [ADR 0006](adr/0006-the-server-tells-phones-when-drafts-change.md)).

- **Content.** "Review beans from Claude" with the beans' name and roaster beneath; "Review recipe from Claude" with the recipe's name and "[dose] g · 1:[ratio] · [water] g"; "Review tasting notes from Claude" with the beans' name and the brew's date and time.
- **Tapping** opens that draft's review: "Review beans", "Review recipe" or "Review tasting notes". Back from the review goes where it would have gone if the user had opened it in the app: the Library's hub for beans and recipes, the brew record for tasting notes. A draft already added or discarded, for example on another phone, opens the Library or the brew instead. A notification has no actions, so nothing is added or discarded unseen.
- **Several drafts** join one group, "[n] drafts from Claude", with their names beneath.
- **Corrections.** When Claude corrects a draft, its notification changes in place, with no sound or vibration.
- **Going away.** Adding, saving or discarding a draft, on any phone signed in to the account, removes its notification. So does deleting the brew whose notes are waiting.
- **App open.** While Brewprint is on screen, nothing is posted; the cards on Brew already show the drafts.

The switch sits in the Account card, beneath the sync status, and only while signed in: "Drafts from Claude", "Notifies you when Claude drafts something to review". It is off by default. Turning it on asks for Android's notification permission if Brewprint doesn't have it. If notifications, or the "Drafts from Claude" channel, are blocked, a "Blocked by Android" notice appears under the switch: "Notifications for Brewprint are turned off. Drafts still wait in the app.", with "Open Android settings". Signing out removes the switch and cancels any draft notifications.

The first time a draft waits on Brew while the switch is off, Brew offers "Get a notification when Claude drafts something?" with "Not now" and "Turn on": inside the card for drafts in the Library, and on its own above the card for tasting notes, so Claude's box keeps a single filled button. "Turn on" turns the switch on, as in Settings. Either choice hides the offer for good.

## Brew sheet and timing

The brew sheet presents a static schedule with elapsed start times, per-pulse amounts, cumulative amounts, pour durations, and waits. Start time zero means the start of the first pour. Each following start time equals the previous start plus its pour duration plus its wait.

An illustrative 15 g, 1:16 recipe has three pulses. Pour 60 g over 10 seconds, then wait 30 seconds. At 0:40, pour another 90 g over 20 seconds, then wait 20 seconds. At 1:20, pour the final 90 g over 20 seconds. The cumulative amounts are 60 g, 150 g, and 240 g. Scheduled pouring ends at 1:40.

Above the schedule, the plan card shows the beans, the recipe, the dose, ratio and water, and the grinder and its ticks. When the last brew with these beans and recipe has a "Next time" reminder, the card ends with it, cut at two lines with an ellipsis so the first pour stays in view. A reminder from a brew with another recipe isn't shown here. On a scale brew it stays in the plan card, above the scale steps. It isn't shown while the timer runs or on Finish brew.

These numbers demonstrate the UI and calculations; they are not a recommended recipe. Final drawdown can continue after the scheduled pours. The app does not treat the end of the last pour as the completion of the brew. The user decides when to tap "Finish brew".

### Brew timer

The brew sheet offers "Start timer" and "Finish without timing". The timer is optional; an untimed brew works as before. See the [Brew timer page](https://claude.ai/artifact/FdiWCE989aXrtCL1MLZsmw#page-timer) for appearance.

- **Recipe details.** Setup shows the recipe's grind size beside the grind setting, and its style, ice and water temperature with its numbers. The brew sheet lists the details in a line above the pours and each pour's step note. During a pour or the wait after it, the focus card shows that pulse's note. At drawdown it shows the last pulse's note, the target finish time, and the preparation notes behind "Preparation notes". Finish brew shows the target beside the total, and the record lists every detail under Preparation, with the source to open. The live notification stays as it is.
- **Steps.** A step is a pour or a wait. The timer moves through the recipe's steps on schedule. A zero wait starts the next pour immediately. After the last pour the sheet shows "Drawdown" and brew time keeps counting until "Finish brew".
- **Focus card.** It leads with the state word, "Pour", "Wait", "Paused" or "Drawdown", then the cumulative scale reading to pour to and the seconds left. A plan strip shows the whole recipe, and "Next" lists up to two upcoming rows (one while a scale guides the brew, to make room for its curve). "N done, show plan" opens the full plan, which stays open until "Back to current step", the Back arrow, or Android Back, each of which returns to the current step.
- **Skip.** The skip button is labelled by its effect, in two or three words so it fits a phone: "Pour done" during a pour, "Start pulse N" during a wait. Skipping moves every later step earlier and keeps their durations. The button ignores taps for 1 second after a step changes. "Undo" is offered for 5 seconds and restores the schedule as it was, even if a step has changed on its own in that time.
- **Pause.** "Pause" holds the schedule while brew time keeps counting. "Resume" continues the held step; "Start pulse N" ends the pause and starts the next pour. Pause is not offered during drawdown.
- **Finish.** "Finish brew" stops the clock and opens the review with "Total brew time", which can be corrected. Back from the review restores the timer as it was, including a pause.
- **A forgotten brew.** The timer stops itself 15 minutes after the last pour ends, or 15 minutes after a pause began. The Brew screen then shows when it stopped, and "Resume brew" opens the review. The total is "Not recorded" until the user enters one.
- **Closing the app.** The timer is kept as timestamps in the draft, so reopening the app shows the correct step and brew time.

### Timer settings and live notification

Settings holds the appearance choice and four brew timer switches: "Live notification" (off by default), "Vibrate at each step", "Sound at each step", and "Keep screen on while brewing" (all three on by default). The sound is a short tone at each step change, for a phone propped on the counter where a vibration goes unfelt.

An "Experimental" section near the end of Settings holds features still being tried out. Its first is "Theme": "Monochrome" (the default) or "Blueprint". The choice is saved on the phone, like appearance, and applies at once. Both themes offer the same screens, actions, and accessibility; only the look differs. See [the blueprint theme](ui-design.md#experimental-blueprint-theme).

"Version" comes next. Its card shows the app's mark, "Brewprint 0.3.0" and "Build 42", then whether an update is out, then a "Beta releases" switch (off by default, kept on the phone). The app checks GitHub Releases each time it opens (see [ADR 0005](adr/0005-the-app-updates-itself-from-github-releases.md)); there is no notification. The status line reads "Checking for updates…", "Up to date", or "Couldn't check for updates" with "Check your connection and try again."; the last two have a round "Check for updates" action. A check shows "Checking for updates…" for at least 0.8 seconds, so a quick answer doesn't flash past, and one status cross-fades into the next. When a newer release is out it reads "Brewprint 1.2.0 is available", with "Beta release" under a beta, a note, and "What's new" (the release on GitHub) beside "Update". The note says "Brewprint closes while it updates.", or "Android will ask you to allow Brewprint to install updates." until Android allows it, or "Finish your brew first." while a brew's timer runs, when "Update" is off. "Update" opens Android's "Install unknown apps" page for Brewprint the first time, and carries on once the user comes back with it allowed. It then shows "Downloading… 42%" with a bar, then "Installing…" while Android asks the user to confirm. Cancelling Android's dialog offers the update again; a failure says "Couldn't download the update. Check your connection and try again." or "Couldn't install the update. Try again." Turning "Beta releases" on or off checks again. Debug builds say "Updates are off in debug builds".

"Support" ends Settings. "Export data" opens Android's save dialog with "brewprint-export-<date>.zip" filled in. The file holds `about.txt` (the app's version, the Android version, the phone's model, and when it was exported), `data.json` (everything the app keeps on the phone: beans, grinders, recipes, brews, the brew draft, Claude's drafts and settings, or the saved file as it is if the app couldn't read it), `log.txt` (the app's recent lines from Android's log, which Android keeps only until it needs the room), and `scale-log.txt` (the app's own record of the scale's Bluetooth link: when each scale connected and dropped, the packet size and connection interval the phone and the scale settled on, and how promptly readings arrived; then when each of the server's "drafts changed" messages reached the phone, how late and at what priority; it keeps the most recent lines, about half a megabyte at most). Sign-in tokens are removed from the log. Once saved, "Export saved" shows under the button; a failure says "Couldn't export your data. Try again, or save it somewhere else." Cancelling the save dialog says nothing. "Report a problem" opens a new issue on Brewprint's GitHub page in the browser, where the export can be attached.

Turning "Live notification" on is one of three moments the Android notification permission prompt appears; the others are turning on [notifications for drafts from Claude](#notifications-for-drafts-from-claude), and the first time the Scale screen opens while a [scale widget](#scale-widget) is placed. If notifications are refused or turned off, a "Blocked by Android" notice appears under the switch with "Open Android settings". The in-app timer works the same either way.

On Android 16, the user can also turn off Live Updates for Brewprint alone. ColorOS calls this "Show Live Updates on Live Alerts". If notifications are allowed but Live Updates are off, a "Live Updates are off" notice appears under the switch instead. Its "Open Android settings" opens Brewprint's Live Updates setting, or its notification settings on phones without that page. The brew still shows as a normal notification.

With the switch on, a running timer shows one ongoing notification, requested as an Android 16 Live Update with the standard progress template. Each part has one job:

- **Icon.** It shows the state: a drop for a pour, an hourglass for a wait, a pause mark, or a stopwatch during drawdown.
- **Status-bar chip.** Beside the icon it shows only the numbers to act on: the scale target and seconds left during a pour ("145g 7s"), seconds left during a wait, "Paused", or brew time during drawdown. It is kept short because ColorOS sizes the capsule to it.
- **Title and text.** The title is the instruction in a few words, such as "Pour to 145 g" or "Wait, then 195 g". The text line gives the pulse.
- **Header clock and bar.** The system countdown shows the time left in the step, or brew time during drawdown. The bar has one segment per pulse and moves once a second. While the screen is off, the notification is redrawn only when the step or state changes.
- **Actions.** Tapping the notification opens the sheet, so there are only two short actions: "Pause" or "Resume", and the skip action, which becomes "Undo" for 5 seconds after a skip. During drawdown the action is "Finish".

The target device is ColorOS 16, which shows the Live Update as a capsule in the status bar.

## Brewing with a scale

A TIMEMORE Dot (the "Black Mirror" open protocol) can guide a timed brew. The scale is optional: without one, or with "Brew without the scale", every screen works as described above. See the [New brew](https://claude.ai/artifact/FdiWCE989aXrtCL1MLZsmw#page-newbrew) and [Brew timer](https://claude.ai/artifact/FdiWCE989aXrtCL1MLZsmw#page-timer) pages for appearance.

### Pairing and connection

- **Pairing.** The first time a brew sheet opens with no scale paired, a card offers "Brew with a scale?" with "Pair a scale" and "Not now", and says a scale can be paired later in Settings. If Android finds no compatible scale, the app says "No compatible scale found. Turn it on and try again."; any other failure says "Couldn't pair the scale. Try again."; declining or cancelling the picker says nothing. "Not now" hides the card for good. "Pair a scale" opens Android's companion device picker, listing only nearby devices named like a TIMEMORE scale that speaks the open protocol (the Dot and the Basic3 Link), then asks for Nearby devices once. Settings → "Coffee scale" lists every paired scale with "Add a scale" beneath; more than one can be paired, for example one at home and one at the office. If Nearby devices is refused, a "Blocked by Android" notice appears there with "Open Android settings", and brewing works without the scale.
- **Paired scales.** Each row shows the scale's name and its status: "In use · Battery 82%", "On · Battery 64%", or "Not connected". With more than one paired, the list is a radio group: tapping a scale that is on uses it, and one that is not connected is dimmed and can't be chosen. "More actions" (⋮) on a row offers "Rename" and "Forget". Renaming happens in the row: a "Name" field with the scale's own name beneath, a "×" to cancel and a filled check to save. A scale never renamed shows its own name. Forgetting the scale in use hands over to the first one left.
- **Which scale is used.** One paired scale is the scale in use: its readings count, and "Tare" goes to it. With one scale on, the app uses that one with no question: when the scale in use is not on and another paired scale is, that one becomes the scale in use, unless a brew's scale steps have begun. With two or more on, the app keeps the one used last, and the scale's name beside the title of the brew sheet and the Scale screen becomes a button. Tapping it grows the chip itself into "Choose a scale", a list of the paired scales with their status; choosing one closes it. On the brew sheet the list says "Switching starts the scale steps again.", since the tare and any weighed dose belong to the old scale. Once the timer runs, or while a brew is using the scale on the Scale screen, the name only reports.
- **Connection.** Brewprint connects to every paired scale that is on whenever the app is open, so a scale switched on beforehand is ready and the app knows which are on. While a scale brew's timer runs, it keeps only that brew's scale and stops looking for the others, so nothing takes radio time from the pour; Settings shows the others as "Not connected" until the brew ends. It releases them all when the app leaves the screen and no scale brew is running, so the TIMEMORE app can still use them, except that a placed [scale widget](#scale-widget) may keep the scale in use when the app leaves from the Scale screen, as its rules say. A scale brew keeps the connection with the screen off or the app in the background: the brew timer's service holds it, showing the live notification when that switch is on, or a plain ongoing "Brewing with <scale>" notification when it is off.

### Weighing without a brew

The "Scale" card on Brew opens the Scale screen, for weighing beans or anything else without starting a brew. Every other screen outside a brew, such as History, a recipe's page or Settings, has the scale pill at the top right of its header: the live reading, "Off" or "– g", which also opens it. So a recipe can stay open while its beans are weighed. The Scale screen opens over the screen it came from, and Back returns to that screen as it was, with its scroll and any unsaved edits. A brew's screens show the scale their own way and have no pill. It shows the scale's name beside the title, one large reading to 0.1 g, and "Tare" as its footer action, usable as often as needed. Nothing here is saved, and the screen stays on while it is open.

- **Taring.** The reading dims and "Taring" shows until the scale reads about 0 g. If it does not within 1.5 seconds: "The scale didn't tare" with "Tap Tare again, or press the scale's tare button."
- **Not connected.** "Turn the scale on" with "It connects by itself." "Tare" is unavailable.
- **No reading.** "No scale reading" with "Check that the scale is on, nearby, and not overloaded. Its reading comes back here." "Tare" is unavailable.
- **Blocked by Android.** If Nearby devices is refused: "Blocked by Android" with "Open Android settings".
- **A brew using the scale.** Once a brew's scale steps have begun, a tare would move its targets. The screen shows the reading with "Brew in progress" and "No tare here, so the brew's targets stay right.", and offers "Resume brew" in place of "Tare".

### Scale widget

A 2x2 home screen widget weighs without opening the app. It shows the Brewprint tile, the scale in use's name, one large reading to 0.1 g, "Tare", and, when it fits, a power button beside "Tare". Tapping the widget's body opens the Scale screen, or Brewprint when no scale is paired. See the [Scale page](https://claude.ai/artifact/FdiWCE989aXrtCL1MLZsmw#page-scale) for appearance.

- **Wake on scale.** From Android 12, while a widget is on the home screen, Android tells Brewprint when a paired scale comes on, and the widget connects to it with no tap. Android does the watching; Brewprint does not run while it waits. The widget does this only while Brewprint can show the connection notification; with notifications turned off, it offers "Connect" instead. From Android 13, Brewprint asks for the notification permission once, the first time the Scale screen opens while a widget is placed.
- **Connect.** "Not connected" with "Connect" connects on every Android version. If no paired scale is on, the widget shows "Turn the scale on" with "Cancel", and gives up after 3 minutes. As in the app, the scale in use is kept when it is on; otherwise the first paired scale that comes on becomes the scale in use.
- **Holding the scale.** While the widget holds the scale, an ongoing "Scale connection" notification shows "<scale> is connected" (for example "Dot is connected") with "Releases the scale after 3 minutes without use.", and "Turn off scale" and "Disconnect". While the widget waits for a scale, it says "Waiting for the scale" with "Turn the scale on." and "Cancel", and the widget shows no scale name, since any paired scale may come on. Tapping the notification opens the Scale screen. Opening Brewprint takes the scale from the widget, or ends its wait, and the notification goes away. Leaving Brewprint from the Scale screen hands the scale in use back to the widget, so weighing goes on, unless the widget let that scale go; leaving from anywhere else releases the scales as before.
- **Releasing the scale.** After 3 minutes without use, the widget lets the scale go and shows "Not connected". Use is a tap on the widget, or the reading moving 1 g or more from where it settled. "Disconnect" and "Cancel" let it go at once. A scale the widget let go stays on for the TIMEMORE app, and the widget takes it again, by wake on scale or from the Scale screen, only once Android has seen it go and come back, or after "Connect". Opening Brewprint connects as usual, and the widget letting go never takes the scale from the app on screen or from a brew.
- **Turning the scale off.** The power button turns "Tare" into "Turn off" (heard as "Turn off scale"), and stays beside it, filled, so tapping it again cancels. Tapping "Turn off" sends the scale's power off command, and the widget lets the scale go. Tapping the power button again, about 3 seconds passing, or the scale going, puts "Tare" back; the wait is longer when Android's accessibility timeout asks for more. A "Turn off" tap that arrives after that does nothing. The scale turning off any other way ends the hold too.
- **Taring, no reading, blocked.** As on the Scale screen: the reading dims and "Taring" shows; "The scale didn't tare" after 1.5 seconds, with "Tare" back; "No scale reading" with "Tare" unavailable and no power button when readings stop or the scale is overloaded; "Blocked by Android" with "Android settings" (heard as "Open Android settings"). "The scale didn't tare" is set in the reading's tone, at medium weight, so it reads apart from the passing notes. While "Tare" does nothing, its fill is quieter than a button that works.
- **A brew using the scale.** Once a brew's scale steps have begun, the widget shows the reading, or "No scale reading", with "Brew in progress" and "Resume brew", and no power button. A "Tare" or "Turn off" tap that arrives after a brew's scale steps begin, or for a scale no longer in use, does nothing.
- **No scale.** "No scale paired" with "Pair a scale", which opens Settings → "Coffee scale".
- **Sizes and text.** It targets 2x2, with a smallest layout of 110 by 110 dp. The full layout, with the tile at the top end and the name at the top start, needs 140 by 148 dp, so a 2x2 cell of about 154 by 155 dp gets it. Narrower than 150 dp, or with large text, the name goes and the tile stays. Shorter than 148 dp the layout is compact, with no header. Narrower than 140 dp "Tare" and the power button don't fit side by side, so the power button goes: "Turn off scale" is then in the notification only, when notifications are allowed, and the 3-minute release and the scale's own auto-off still apply. Shorter than 160 dp, in the compact layout, or with large text, the note under the reading shortens to one line: "Didn't tare", "No reading", "Brewing". The note's line is always kept, even with no note, so the reading keeps one size per cell and never moves when a note comes or goes. The reading takes the height its note leaves, up to 46 sp (28 sp in the compact layout), so the body, like every control, keeps a 48 dp touch target at the smallest size. Button labels, notes and the reading stay on one line, and titles on two, and they shrink with the largest text rather than be cut off; on a cell shorter than 160 dp "Turn the scale on" keeps to one line, and in the compact layout the note stops growing at 1.3 times. The narrowest layout always shows "Tare", even while a wider copy of the widget shows "Turn off". The reading shrinks to fit "-999.9 g".
- **Screen readers.** The widget's body is one stop that opens the Scale screen: "Scale, Dot, 15.2 grams", "Scale, Dot, minus 3.1 grams", "Scale, Dot, not connected", and so on. The power button is "Turn off scale", and "Cancel turning off scale" while "Turn off" waits. The reading changing is not announced.
- **Appearance.** The widget follows the phone's light or dark appearance, in Monochrome. The Brewprint tile is the launcher icon's print bean on #121316 in both appearances, with an edge in dark, so the widget reads as Brewprint at a glance. The reading is semibold, with the unit smaller, regular and lighter. A reading shows only while Brewprint holds the scale. When Brewprint lets the scale go, or its service ends, the widget shows "Not connected". If the user stops Brewprint from Android's list of active apps, Android gives Brewprint no chance to redraw, so the widget keeps its last view until it is tapped.

### Before the first pour

With a paired scale connected, the brew sheet shows a scale card above the plan:

1. **Brewer.** "Put the brewer on the scale" with the live reading and "Tare". An iced recipe with its ice given first says "Put 70 g ice in the server first", so the tare includes the ice.
2. **Coffee.** After the tare, the card shows only "Taring the brewer" until the scale reads about 0 g, then asks for the coffee and shows its reading, labelled "Dose ready" (and announced) once it holds steady. Choosing other beans or another recipe after the scale steps began starts them again, with the recipe's own dose. If the scale disconnects before a dose is chosen, even with the sheet closed, the card returns to "Put the brewer on the scale" with "Tare the brewer again. Take the coffee out first if you've added it." A "Tare" beside the reading zeroes the scale again without leaving the step, as often as needed, for example after rinsing the filter; until the scale reads about 0 g the card says "Taring", dims the old reading, and offers no dose. When the reading differs from the plan, a line says that using it adjusts the pours to keep the ratio. Once it holds steady above about 0 g (1 g), it offers "Use 15.2 g" and "Keep 15 g". "Use" records the weighed dose and rescales this brew's pulses to keep the recipe's ratio: 15.2 g at 1:16 becomes 243.2 g, each pulse scaled and rounded to 0.1 g, the last pulse taking the rounding. The ice stays as the recipe gives it. The Library recipe does not change. "Keep" keeps the recipe's dose. Coffee the scale can't weigh, such as grounds that went in before the tare, reads about 0 g, so tapping the weight (marked with a pencil) opens "Coffee weight", filled with the reading or the planned dose. "Use weight" works as "Use" with the typed amount, which must be positive with up to one decimal place, and the dialog says when it adjusts the pours. Either way the app then tares the scale, so the scale's own display matches the cumulative targets. If the scale does not reach about 0 g within 1.5 seconds of a tare, the card leads with "The scale didn't tare", says "Tap Tare again, or press the scale's tare button.", and offers "Tare"; the sheet does not arm until the scale reads about 0 g.
3. **Armed.** Once the scale has held steady at about 0 g since its last tare, the card reads "On scale, tared · Weighed 15.2 g" (without the weighed part after "Keep") and the footer shows "Waiting for the first pour", with "Start timer now" and "Finish without timing". Before that, the footer offers only "Finish without timing" and shows "Waiting for the scale to read 0 g" while a tare is pending, "Waiting for the scale to settle" while the reading is near 0 g but not yet steady, or "Tare the scale to 0 g" with a filled "Tare" on the card when it is off zero, and no status while the card shows a failed tare; the card adds "Weighed 15.2 g" only once tared; "Brew without the scale" is the way to a clock-only start. If readings stop, the scale overloads, or the link drops after the scale steps began, before the first pour, the card says "No scale reading" with "Check that the scale is on, nearby, and not overloaded. Its reading comes back here." and shows no weight or footer status until a reading returns. The screen stays on from here. Leaving the app disarms; on return, the card shows the reading and asks for "Tare" if it is no longer about 0 g.

"Brew without the scale" on the card makes this brew clock-only and keeps the pairing. While the brewer and coffee are weighed, the footer offers only "Finish without timing", so the card's own step leads; "Brew without the scale" is the way to a clock-only start.

### During the brew

- **Start.** A rise of at least 2 g above the tared zero, with flow sustained for about 300 ms, starts the timer, backdated to the first rising sample. "Timer started · Undo" shows for 5 seconds. Lifting and replacing the brewer does not start it.
- **Focus card.** During a pour, "Pour to" sits beside "On scale", the live reading. The bar fills by grams, and the detail line reads "12.6 g to go · 3.4 g/s" with the seconds left, or "+3 s" once the planned pour time has passed. Under the plan strip, a card shows the ratio so far and where the plan ends ("Ratio 1:8.7 → 1:16"), with a live water and flow curve. The target to pour to now (during a wait, the next pour's) is a darker dashed line and the total brew water a faint dotted line, each labelled with its grams at the right end.
- **Pour end.** A pour reaches its target at the first reading of at least the target minus 1 g, overshoot included, and stays reached. The card then shows "Wait", counting to the next pulse's scheduled start. Reaching the target before the planned pour time ends lengthens the wait and leaves the schedule alone. Short of the target, the card stays on "Pour"; once the scale reaches the target after the planned pour time, later steps move later by the overrun. "Pour done" keeps its meaning: the pour ends now and later steps move earlier. A pour held short of its target does not delay the forgotten-brew stop.
- **Early pulse.** During a wait, once flow has been about 0 for 1 second, a reading at least 5 g above that steady reading, held for 1 second, starts the next pulse through the same path as "Start pulse N", with Undo for 5 seconds. A hand pressing on the brewer lets go sooner; water stays. The pulse is recorded as starting when the reading began to rise. Water only moves from the dripper into the server during a wait, so a fall of more than 1 g from the highest reading is a hand or a swirl. A fall, Pause, Undo, and the scale returning disarm this until flow has again been about 0 for 1 second.
- **Lifting the dripper.** A drop of more than 5 g below the last steady reading pauses weight guidance, for example while swirling, and steps follow the clock. Water only builds up, so once a steady reading is no more than 3 g below that steady reading, the dripper is back and guidance resumes, even if it came off before the water it carries had settled.
- **Scale lost.** No reading for 1 second, the overload flag, or a disconnect shows "Scale disconnected · Following the clock until it is back." The card returns to the clock layout in the same positions, and a pour past its planned time ends then, moving later steps later by the overrun so far. The curve keeps a gap. On reconnecting, guidance resumes only if the reading has not dropped below the last steady reading; otherwise the brew follows the clock until "Finish brew". A scale that connects after a clock-only start never takes over that brew. Reconnecting never tares.
- **Drawdown.** The card adds "Water", the steady reading once flow stops after the last pour, and the ratio, each beside its plan. Lifting the dripper cannot change it. If the dripper came off before a steady reading, water is "Not recorded" and the lift time is still offered in the review. A dripper put back, steady within 20 g of the highest steady reading, was only swirled: the lift time is dropped, and water is recorded if it wasn't.

### Finishing

"Finish brew" stays a tap and sets the total brew time. In the review's results card, "Dose" is marked "weighed" when measured, and "Water" and "Ratio" show the measured values with the planned ones beneath. If the dripper was lifted after the last pour, the card offers "Dripper lifted at 3:24 · Use 3:24" under the total. There is no beverage weight.

The live notification is unchanged during a scale brew: its chip still shows the target and seconds left.

## Saving and reviewing a brew

"Finish brew" opens a short review with optional brew observations. In order:

1. The beans as the title, with the recipe and tick setting beneath, and "Change setup" to go back and correct setup before saving.
2. The brew date and time, prefilled when the draft starts, with "Change date" to log an earlier brew.
3. A results card. A timed brew shows "Total brew time" with "Change total"; a scale brew adds the measured "Water", "Ratio", and "Dose". Without a scale, the card shows the planned dose, water, and ratio, labelled as planned. An untimed brew without a scale has no results card.
4. "How was this cup?"

The three "Change …" actions are icon buttons with those names.

"Discard brew", a red trash icon in the header of setup and of the review, asks "Discard this brew?" with "Keep brew" and "Discard". Discarding removes the draft and saves nothing. The running sheet has no discard: "Finish brew", then "Discard brew".

A completed record stores the recipe plan, beans' details, grinder name, and tick setting as they were used, along with date/time and observations. Later library edits do not rewrite history. Planned amounts and durations remain labeled as planned. A timed brew also stores its total brew time, the time spent paused, and each pulse's actual start, shown in a "Timing" section beside the planned starts. Each pulse takes one line: its name, planned start, and how its actual start differed, as "On time", "+9 s" (late), or "−12 s" (early). Screen readers hear "9 seconds late" and "12 seconds early". An untimed brew has no Timing section. Without a scale, the app does not measure water amounts or pour durations.

A scale brew's record also shows, in "Timing and water", a measured row (dose, water, ratio), the water curve over a faint line of the plan as brewed and the total brew water, a shaded flow band along the bottom worked out from the saved readings, ending when the dripper came off and with a gap while the brewer is off the scale, and a "Reached" column with the steady reading after each pulse, or "—" when the scale gave no steady reading before the next pulse's water began. A note under the table says what "—" means. If the next pulse begins before the reading settles, after a late pour's short wait or "Start pulse N", a steady reading still counts until the reading rises 2 g above where that pulse began, or above the last pulse's target if its pour stopped up to 1 g short of it. Water stays on the scale, so a steady reading seen after a gap, within the same wait, still counts. The tasting journal stays first on the record.

The plan line follows the brew as it ran: each pulse's water rises from that pulse's actual start over its planned pour to its target, then holds until the next pulse started. A pour cut short by the next pulse, after "Pour done" or a skip, reaches its target at that start. A pulse that never started has no segment, and the line ends with the last pulse that did. So pauses and late or early pulses move the line as they moved the brew, and a gap between the curve and the line shows only pour speed and overshoot; how late each pulse started stays in the table's "Started" column and the chart's spoken summary.

"Compare", a soft button with a two-line icon under the chart, shows on a scale brew's record when another scale brew was made with the same recipe (any beans). Screen readers hear "Compare with another brew". It draws the latest such brew made before this one, or the earliest after it when there is none before, as a thin dashed line in the secondary text colour (graphite in Blueprint) behind this brew's curve, with gaps kept and no flow band; the legend gains "Compared", and the time axis and top of the chart grow to fit both. Under the chart, "Compared with" names the brew ("4 Dec 2026, 15:10", then "Kii · 300.8 g · 4:10"), with "Change" ("Change comparison") and a round × ("Stop comparing"). With large text the two buttons sit on their own row under it. When the compared brew's recipe as brewed has another number of pulses, any other pour or wait time, or another ratio to one decimal, the line "Compared brew used a different plan." follows; rescaled grams from a weighed dose don't count, and only this brew's plan is drawn. The chart's spoken summary adds "Compared with the 4 Dec 2026 brew, which ended at 300.8 grams and took 4 minutes 10 seconds", and that sentence when it applies. "Change" opens "Compare with": the recipe's name, "Other scale brews with this recipe", and those brews by day, newest first, this one left out. Each row shows the time, the beans, the grind setting with "Different plan" when it applies, and the impression if written; the brew compared now has a check and is read as selected. Rows have no chevron and no swipe: tapping one returns to the record with that brew drawn. The comparison is not saved or synced, and opening the record again starts without one. Finish brew and the live curve during a brew have no comparison.

History rows show date, beans, recipe, and tick setting. The detail screen includes the grinder name and full saved plan.

"Beans" and "Recipe" are the first two rows of a record's "Preparation", each ending in a chevron, and open that item in the Library as it is now; the record itself keeps the details as brewed, and the card under the plan is titled "Beans as brewed". Screen readers hear "Beans, Kii" and "Recipe, Three-pulse filter" with the action "Open in Library". If that item's page is already open beneath the record, the link goes back to it and closes any list of brews between them; otherwise the page opens above the record and Back returns to the record. So the same page is never open twice. Archived items still open. Beans or a recipe deleted since the brew show their name without a chevron and do not open. "Edit brew" permits explicit corrections to the record without editing library items or changing the grinder's current recorded setting. "Delete brew" removes only that record and offers "Undo" for 5 seconds, which restores it. In History, swiping a row left deletes it the same way and swiping right repeats it. A swipe acts only when let go far enough across the row, however fast it was, and a mostly vertical drag always scrolls (see [Lists and gestures](ui-design.md#lists-and-gestures)). Recipes and grinders use archive rather than deletion in this version; beans can be deleted.

If a check stops the save, for example a grinder archived since setup, retain the draft and show why, or "Couldn't save brew. Try again." Do not show a completed record or update remembered values until saving succeeds. Repeated taps on Save must create only one record.

Changes take effect at once and are written to the phone's storage in the background, so a large journal never slows the screen or the scale. If that write fails, for example because storage is full, the app says "Couldn't save your latest changes on this phone. Free up storage; they are saved again with your next change." Each write holds everything, so the next one that succeeds saves the changes the failed one missed.

## Tasting journal for each brew

Every brew has its own optional tasting journal within brew observations. Recipe notes describe preparation; bean notes describe the coffee and the roaster's expectations; the journal describes what the user actually noticed in this cup. Repeating a brew starts with an empty journal rather than copying previous impressions.

### Quick entry

After "Finish brew", show "How was this cup?" above a multiline text field with the prompt "What did you notice? Everyday words are welcome." Keep this field visible without expanding anything. It accepts tasting impressions, brewing mishaps, or any other notes.

Below it, offer "Explore the taste" for optional guided fields and "Next time" for a short reminder such as "Try one tick finer". All fields start empty. Save remains available without notes, with helper text "You can taste first and add notes later." Avoid a mandatory rating or a completion percentage.

The saved brew detail shows "Add tasting notes" when empty and "Edit tasting notes" when populated. The most recent brew on the Brew screen exposes the same action, making it easy to return while drinking. Editing notes on a saved brew has an explicit "Save notes" action. Retain unsaved note edits locally across interruption and offer to resume them. While there are unsaved edits, including resumed ones, the header shows a red trash action, "Discard changes". It asks "Discard changes?" with "Your brew keeps the notes it last saved.", "Discard" and "Keep editing"; Back with unsaved edits asks the same. Discarding preserves the last saved notes.

### Guided exploration

"Explore the taste" expands a short set of optional prompts. Each prompt has a plain-language explanation available beside its label. These are personal descriptions, not a professional scoring form.

- Aroma: "What do you smell?" Offer a text field with examples such as floral, toasted nuts, or fruit.
- Flavor: "What does it remind you of?" Offer a few selectable suggestions such as fruity, floral, chocolatey, nutty, and spicy, plus a text field for the user's own words. Multiple suggestions may be selected and tapped again to remove. Broad descriptions are enough; a specific fruit is never required.
- Sweetness: "How much sweetness do you notice?" Offer Low, Medium, and High, with optional descriptive text.
- Acidity: "How bright or tangy does it taste?" Offer Low, Medium, and High, with optional descriptive text. Explain that this records the sensation, not a measured pH or a judgment of quality.
- Bitterness: "How much bitterness do you notice?" Offer Low, Medium, and High, with optional descriptive text.
- Body: "How light or weighty does it feel in your mouth?" Offer Light, Medium, and Full.
- Mouthfeel: "What is the texture like?" Offer selectable suggestions such as silky, creamy, syrupy, and drying, plus free text. Keep this distinct from body's sense of weight.
- Finish / aftertaste: "What lingers after swallowing?" Offer a text field and an optional Short, Medium, or Long selection.

Every single-choice group starts unselected. It is one segmented control: tapping a choice selects it, and tapping it again clears it. While a choice is selected, a round "×" beside the control, named "Clear sweetness" and so on, also clears it. Blank means unrecorded, not low or absent. The suggestions for flavor and mouthfeel are separate blocks in even columns, filled when on; they are examples, not inferred answers. Selected states are given to screen readers. On a narrow screen or with large text the segments stack in one column and the blocks drop to two columns.

Keep the roaster's expected notes behind "View roaster's notes" during entry, so the user's own impressions come first. Opening them shows a separately labeled reference and never fills the journal. Include a brief reminder: "Your notes don't need to match the bag."

### Notice changes and revisit

Offer an optional text field labeled "As it cools" with the prompt "Did anything change as you kept drinking?" Keep one editable journal per brew in this version; separate timed tasting entries and temperature measurements are outside scope.

On the saved record, show the user's written impression first, followed by only the guided fields they filled in and their "Next time" reminder. Keep preparation details below the journal. The latest brew's "Next time" also shows on Brew's most recent brew card, and the newest brew of the chosen beans and recipe shows its reminder in setup and on the brew sheet. History rows may show a one-line excerpt of the written impression; an empty journal displays "Add tasting notes" without a warning or an incomplete status. While Claude's notes wait on a brew, its row shows "Notes from Claude to review" in their place.

### Tasting notes from Claude

With Brewprint connected to Claude, the user can talk through a cup with Claude, which then drafts the tasting notes for that brew from what the user said. The notes reach the phone when it syncs and wait on the brew; they never replace its notes until the user saves them.

While Claude's notes wait, they show in Claude's box: a pale clay box with a dashed line, headed "Tasting notes from Claude" with "Not saved" beside it. The box holds the start of Claude's impression, its guided choices in one line ("Light body · Fruity · Medium finish"), and "Review notes", a filled button with a spark that screen readers hear as "Review tasting notes from Claude". The action always sits inside the box, with the draft it opens.

- **Most recent brew.** On Brew, the box takes the place of the brew's notes on its card, and "Repeat" follows at full width.
- **Brew record.** The box takes the place of the brew's notes and the tasting notes action, adding the "Next time" reminder. "Repeat" follows. Claude's notes start from the brew's own, so nothing is hidden.
- **One older brew.** It gets its own card on Brew, above the most recent brew: the whole card is the box, with a spark, "Tasting notes from Claude", the beans' name and the brew's date, the start of Claude's impression, and "Review notes".
- **Several brews.** With notes waiting on two or more brews, the most recent one included, they share one such card instead, with "[n] brews to review" and the beans' names, newest brew first, in place of the date and impression. Its "Review notes" opens them as a stack (see below). The most recent brew's card still shows its own box.
- **The notifications offer.** The one-time offer of [notifications](#notifications-for-drafts-from-claude) stands alone above the card for one brew or several, so the box holds a single filled button.
- **History.** The brew's row shows "Notes from Claude to review" in place of its notes excerpt.

The review is the usual tasting notes form, titled "Review tasting notes", filled in with Claude's notes, which start from the brew's own notes, and with "Explore the taste" open when Claude filled in any guided field. Beneath the beans' name, Claude's box, without a button, says "Claude filled these in from your conversation. Check them, change anything, then save." "Save notes" saves them, with any edits, as the brew's notes, in place of any unsaved note edits. Back leaves Claude's notes waiting; unsaved edits ask "Discard changes?" first, and are not kept. The header's red trash action, "Discard draft", asks "Discard Claude's notes?" with "Your brew keeps the notes it has.", "Discard" and "Keep draft". To have Claude fix the notes instead, ask it in the conversation; its correction replaces them on the next sync, including on an open review the user hasn't edited. A review whose notes were saved or discarded on another phone closes. Deleting a brew discards Claude's notes for it.

#### Reviewing several brews' notes

The shared card opens "Notes from Claude": "[n] brews to review" beneath the title, then the notes as a stack of cards, the newest brew on top, with up to two more cards lying askew beneath it. The top card is a solid clay card with no dashed line: "Tasting notes from Claude" with the spark, the beans' name as its title, the brew's date and recipe, up to five lines of Claude's impression, each guided choice under its own label in two columns ("Flavor", "Mouthfeel", "Body", "Sweetness", "Acidity", "Bitterness", "Finish"), its "Next time" reminder, and "Review notes". "Discard" and "Save" are pinned beneath the stack.

- **Tapping** the card, or "Review notes", opens its review. Saving or discarding there, or Back, returns to the stack.
- **Swiping right**, or "Save", saves Claude's notes as they are, as the brew's notes, in place of any unsaved note edits. **Swiping left**, or "Discard", discards them; the brew keeps the notes it has. Either way the card leaves to that side, the next one comes to the top, and "Notes saved" or "Claude's notes discarded" offers "Undo" for 5 seconds, which puts the card back on top. The notes are saved or discarded only when the Undo window ends, or sooner when the next swipe starts its own, a brew or its notes are opened, or another Undo bar takes its place.
- **Screen readers** get "Save Claude's notes" and "Discard Claude's notes" as actions on the card, as well as the two buttons, so swiping is never required.
- **The last card** reviewed, by either way, returns to Brew. A correction from Claude replaces a card's notes on the next sync.

For example, the user saves a brew before tasting, returns from the Brew screen, writes "Smells like cocoa; lighter than I expected", selects Light body and silky mouthfeel, and adds "Sweeter as it cooled" later. On their next visit to that record, those observations sit beside the exact recipe and tick setting that produced the cup. The app makes no automatic diagnosis or grinder adjustment from tasting notes.

## Account and sync

Settings opens with "Account". Signed out, it explains what signing in keeps and offers "Sign in with Google", which shows Android's Google account picker. Cancelling the picker says nothing; a failure says "Couldn't sign in. Check your connection and try again."

Signed in, it shows the account's email, a sync status ("Syncing…", "Synced 5 minutes ago", or "Couldn't sync. It will try again."), the "Drafts from Claude" switch (see [Notifications for drafts from Claude](#notifications-for-drafts-from-claude)), and "Sign out". "Sign out" asks first: "Sign out?" with "Your beans, grinders, recipes and brews will be removed from this phone. They stay in your Google account.", and "Sign out" and "Cancel".

- **What syncs.** Beans, grinders, recipes, and brew records, one item at a time. The brew draft, unsaved note edits, appearance, theme, timer settings, "Beta releases", and the paired scales stay on the phone. Each sync also fetches Claude's drafts, beans, recipes and tasting notes; adding, saving or discarding one deletes it from the account.
- **When.** On sign-in, when the app opens, and a couple of seconds after each change. Offline changes wait and go up next time.
- **Signing in.** Anything made on the phone while signed out joins the account; a fresh install receives everything in the account.
- **One account's data at a time.** Accounts never merge. Signing in to a different account than the phone last synced with replaces the phone's beans, grinders, recipes, brews, and brew draft with that account's. If the earlier account still has changes waiting to upload, for example after its session ended while offline, sign-in is refused with "This phone has changes that haven't reached the Google account you used before. Sign in with that account first."
- **Conflicts.** The newest change to an item wins. A change not yet uploaded from this phone wins over the server's copy.
- **Signing out** uploads every change first, then removes the account's beans, grinders, recipes, brews, and brew draft from the phone. Settings and the paired scale stay. If changes can't be uploaded, it says "Couldn't upload your latest changes. Connect to the internet and try again." and nothing is removed.

## Android interaction details

Use numeric keyboards for quantities and durations, readable unit labels, and inline errors next to the relevant fields. Show neutral required indicators before interaction. Show field errors after meaningful editing or after the user leaves the field, and keep untouched blank fields neutral. Required validation still gates saving. Use softly filled rounded fields with subtle borders consistently in library forms, dates, and the tasting journal. Keep primary actions reachable above the keyboard. Support large text and screen readers; read cumulative water with its meaning rather than as an unlabeled number. Use text as well as color for errors and selected defaults. Pulse reordering supports dragging and labeled move actions, so dragging is never required.

## Review scenarios

- A first-time user creates all three library items from brew setup and returns with their choices intact.
- A returning user records a brew without retyping beans, recipe, or grinder.
- A user changes a dose and sees the new water target and exact pulse mismatch before saving.
- A copied pulse can be edited without changing the preceding pulse.
- A zero wait starts the next pour immediately; the last pulse never requires an inter-pulse wait.
- Switching grinders restores the recipe's last setting on the selected grinder, or that grinder's own recorded setting.
- Editing a recipe or bean description leaves completed records unchanged.
- Repeating an older brew makes a differing historical grind setting visible.
- Brewing beans A at 22 ticks with "Try one tick finer", then B at 26, then a new brew of A starts at 22, with A's last brew and its reminder in setup, and the reminder on the sheet. After adjusting to 21, "Use 22 ticks" goes back.
- After an iced brew of the same beans, choosing the hot recipe again shows that recipe's last brew and sets its ticks; a recipe new to the beans shows their last brew, naming its recipe, with no "Use" offer and no reminder on the sheet, and starts at the recipe's last ticks with other beans, or the last recorded setting when it has none.
- The last brew on another grinder shows that grinder's ticks without a "Use" offer; with Claude's notes waiting it says "Notes from Claude to review"; the first brew of new beans shows no card.
- Opening the last brew's record from setup and pressing Back returns to setup with every choice intact.
- Leaving an active draft and reopening the app offers the same draft for resumption.
- A failed save preserves the user's notes and does not create a duplicate record.
- A user saves without tasting notes and adds them later from the most recent brew or History.
- A user records only free text, only guided observations, or both without completing unrelated fields.
- Body and mouthfeel can be recorded separately, and a selected intensity can be cleared back to unrecorded.
- Viewing expected tasting notes does not populate or overwrite the user's journal.
- Repeating a brew leaves its new journal empty and preserves the original journal.
- Interrupted note edits can be resumed without losing the existing saved brew.
- A timed brew left untouched records every pulse on schedule.
- Skipping a wait 12 seconds early records that pulse 12 seconds early and moves later pulses earlier; Undo puts the schedule back.
- A 15-second pause delays later pulses by 15 seconds and adds 15 seconds to the total.
- A brew left alone stops after 15 minutes and saves with no total unless one is entered.
- With "Live notification" and "Drafts from Claude" off, no scale brew and no scale widget placed, no permission prompt appears, and no notification but the one for a [break](#run-out-date).
- With a scale widget placed on Android 12 or later and notifications on, switching the Dot on shows its reading on the widget within seconds, and 3 minutes without use shows "Not connected".
- With "Drafts from Claude" on and the app closed, a recipe Claude drafts shows as a notification within seconds, and tapping it opens "Review recipe".
- A draft added on one phone loses its notification on another phone signed in to the same account.
- Claude correcting a draft updates its notification without a sound.
- Weighing 15.2 g of coffee for a 15 g, 1:16 recipe rescales this brew to 243.2 g and leaves the Library recipe at 15 g.
- Pouring from the armed sheet starts the timer at the first pour; lifting and replacing the brewer does not.
- A pour that reaches its target early lengthens the wait; one that overruns moves later pulses later.
- A pour that overruns into a short wait still records Reached if the reading settles before the next pulse's water lands.
- Swirling the dripper during a wait neither starts the next pulse nor loses the scale.
- Lifting the dripper to swirl right after the bloom pour, before the reading settles, follows the clock until it is back and then guides by weight again.
- Lifting the dripper to swirl after the last pour and putting it back offers no lift time.
- Pressing on the brewer during a wait, or a swirl that moves the reading up before it falls, does not start the next pulse.
- Switching the scale off mid-brew follows the clock and keeps a gap in the saved curve.
- A ten-pulse record at the default text size shows each pulse's timing on one line on a 360 dp wide phone.
- A pulse that started 9 s late draws its plan rise from its actual start, so later pours don't look behind.
- "Compare" on the newest brew of a recipe draws the last scale brew made with it; a recipe with no other scale brew shows no "Compare".
- Comparing with a brew whose waits were longer says "Compared brew used a different plan.", and so does its row in "Compare with".
- Leaving a record and opening it again shows it without a comparison.
- Swiping a brew away in History and tapping Undo restores it unchanged.
- A recipe's page lists its three most recent brews; "See all" lists every one, and Back from a record opened there returns to the list.
- A brew made before a recipe's ratio was edited shows "Ratio 1:15" on that recipe's rows; the others show no ratio.
- A record opened from History opens its beans above it, and Back returns to the record. A record opened from those beans' page goes back to that page instead.
- Deleting the last brew in a batch's list leaves "No brews left." with Undo.
- Beans with 3 brews on one grinder show "Grind"; with 2 they don't.
- Beans brewed on two grinders never draw both grinders' settings in one chart, and their rows name the grinder.
- A beans' grind history keeps each recipe's settings apart: three recipes show, "See all" lists the rest, and one chart is open at a time.
- With 250 g of beans left at 15 g a day, Brew says they run out in 17 days. Three whole days without a brew put the date on hold; "Not a break" brings it back, and "On a break" holds it again.
- With the app closed, a break shows one notification, and tapping it opens Brew with "Not a break".
- Buying archived beans again counts the new bag alone, and the next brew uses it.
- After "Bought again", before any brew, the grind history marks each recipe's setting "last bag" and draws that bag alone.
- A brew from before batches is left out of its recipe's chart and counted in the note; beans with only such brews show their settings without charts.
- Renaming a grinder keeps its grind history in one segment under the new name.
- TalkBack reaches each brew in the grind history and opens its record without seeing the chart.
- After signing in, uninstalling, reinstalling, and signing in again, the library and History come back.
- A brew deleted on one phone disappears from another signed in to the same account.
- Signing out and in to a second account shows only the second account's library and History.

## Assumptions to revisit

This draft assumes whole ticks, optional bean metadata beyond name and roaster, and recipes with absolute water amounts per pulse.
