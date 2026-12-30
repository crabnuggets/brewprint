package com.brewprint.data

/**
 * The brew whose grind setting a new brew starts at: the newest with [draft]'s recipe on its grinder, with the same beans
 * when there is one, else with any. Null when the recipe hasn't been brewed on that grinder, since ticks carry across
 * neither recipes nor grinders.
 */
fun AppState.startingBrew(draft: BrewDraft): BrewRecord? =
    brews.filter { it.recipe.id == draft.recipe?.id && it.grinder.id == draft.grinder?.id }
        .let { mine -> mine.filter { it.beans.id == draft.beans?.id }.ifEmpty { mine } }
        .maxByOrNull { it.startedAt }

/** [draft] at its [startingBrew]'s setting, else at its grinder's last recorded one. */
fun AppState.withStartingGrind(draft: BrewDraft): BrewDraft = draft.copy(
    setting = (startingBrew(draft)?.setting ?: grinders.find { it.id == draft.grinder?.id }?.lastSetting)
        ?.takeIf { it in MIN_GRIND_SETTING..MAX_GRIND_SETTING },
)
