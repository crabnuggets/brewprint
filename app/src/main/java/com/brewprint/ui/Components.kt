package com.brewprint.ui

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brewprint.data.Appearance
import com.brewprint.data.Theme
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.ui.unit.Constraints
import kotlinx.coroutines.launch

/** The soft fill behind secondary buttons and icon actions; no outlines on buttons. */
internal val ColorScheme.soft: Color get() = secondaryContainer
internal val ColorScheme.softPressed: Color get() = surfaceContainerHighest
/** Amber, kept for a Library row swiped past its archive point. */
internal val ColorScheme.archive: Color get() = tertiary
internal val ColorScheme.onArchive: Color get() = onTertiary

@Composable
fun BrewprintTheme(appearance: Appearance, theme: Theme = Theme.MONOCHROME, content: @Composable () -> Unit) {
    val dark = when (appearance) {
        Appearance.SYSTEM -> isSystemInDarkTheme()
        Appearance.LIGHT -> false
        Appearance.DARK -> true
    }
    val blueprint = theme == Theme.BLUEPRINT
    // Monochrome levels: titles are the darkest tone, labels a clearly lighter one (still 4.5:1 on cards).
    val colors = if (blueprint) blueprintColors(dark) else if (dark) darkColorScheme(
        primary = Color(0xFFF2F2F4), onPrimary = Color(0xFF111214),
        secondary = Color(0xFFCECED5), onSecondary = Color(0xFF161719),
        background = Color(0xFF0C0D0F), onBackground = Color(0xFFF7F7F8),
        surface = Color(0xFF16171A), onSurface = Color(0xFFF2F2F4),
        surfaceContainerLowest = Color(0xFF0C0D0F), surfaceContainerLow = Color(0xFF16171A),
        surfaceContainer = Color(0xFF1B1C20), surfaceContainerHigh = Color(0xFF24252A), surfaceContainerHighest = Color(0xFF34353B),
        surfaceTint = Color(0xFFF2F2F4),
        surfaceVariant = Color(0xFF24252A), onSurfaceVariant = Color(0xFF9EA0AA),
        outline = Color(0xFF777984), outlineVariant = Color(0xFF2C2D32),
        secondaryContainer = Color(0xFF2B2C32), onSecondaryContainer = Color(0xFFF7F7F8),
        inverseSurface = Color(0xFFE9E9EC), inverseOnSurface = Color(0xFF111214), inversePrimary = Color(0xFF111214),
        // The one accent: red, kept for deleting and discarding.
        error = Color(0xFFF2B8B5), onError = Color(0xFF601410), errorContainer = Color(0xFF4A1C1A), onErrorContainer = Color(0xFFFFDAD6),
        tertiary = Color(0xFFF0B45A), onTertiary = Color(0xFF2E1D00),
    ) else lightColorScheme(
        primary = Color(0xFF111214), onPrimary = Color.White,
        secondary = Color(0xFF4E505A), onSecondary = Color.White,
        background = Color(0xFFF6F7F9), onBackground = Color(0xFF0B0C0E),
        surface = Color.White, onSurface = Color(0xFF0E0F12),
        surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFAFAFC),
        surfaceContainer = Color(0xFFF0F0F4), surfaceContainerHigh = Color(0xFFECECF1), surfaceContainerHighest = Color(0xFFDFE0E6),
        surfaceTint = Color(0xFF121316),
        surfaceVariant = Color(0xFFF0F0F4), onSurfaceVariant = Color(0xFF686A74),
        outline = Color(0xFF898B96), outlineVariant = Color(0xFFE4E5EA),
        secondaryContainer = Color(0xFFE7E8ED), onSecondaryContainer = Color(0xFF0E0F12),
        inverseSurface = Color(0xFF2A2B30), inverseOnSurface = Color(0xFFF2F2F4), inversePrimary = Color(0xFFF2F2F4),
        error = Color(0xFFB3261E), onError = Color.White, errorContainer = Color(0xFFFADCD9), onErrorContainer = Color(0xFF8C1D18),
        tertiary = Color(0xFFE8A33D), onTertiary = Color(0xFF2E1D00),
    )
    val base = Typography()
    // The blueprint sets every style in Overpass, with headings a step heavier.
    val face: TextStyle.() -> TextStyle = { if (blueprint) copy(fontFamily = Overpass) else this }
    val heading = if (blueprint) FontWeight.Bold else FontWeight.SemiBold
    CompositionLocalProvider(LocalLook provides Look(blueprint, dark)) {
    MaterialTheme(
        colorScheme = colors,
        typography = Typography(
            headlineLarge = base.headlineLarge.copy(fontFamily = FontFamily.SansSerif, fontSize = 34.sp, letterSpacing = (-1).sp, fontWeight = heading).face(),
            headlineMedium = base.headlineMedium.copy(fontSize = 28.sp, letterSpacing = (-.6).sp, fontWeight = FontWeight.SemiBold).face(),
            headlineSmall = base.headlineSmall.copy(fontSize = 24.sp, letterSpacing = (-.4).sp, fontWeight = heading).face(),
            // Section titles are a step heavier than body text, so a title never reads as a label.
            titleLarge = base.titleLarge.copy(fontSize = 21.sp, letterSpacing = (-.4).sp, fontWeight = FontWeight.Bold).face(),
            titleMedium = base.titleMedium.copy(fontSize = 17.sp, letterSpacing = (-.1).sp, fontWeight = FontWeight.Bold).face(),
            bodyLarge = base.bodyLarge.copy(fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.sp).face(),
            bodyMedium = base.bodyMedium.copy(letterSpacing = 0.sp, lineHeight = 21.sp).face(),
            bodySmall = base.bodySmall.copy(letterSpacing = 0.sp).face(),
            labelLarge = base.labelLarge.copy(fontSize = 15.sp, letterSpacing = 0.sp, fontWeight = FontWeight.SemiBold).face(),
            labelMedium = base.labelMedium.copy(fontSize = 12.sp, letterSpacing = 0.sp).face(),
            labelSmall = base.labelSmall.copy(letterSpacing = 0.sp).face(),
        ),
        // Buttons use the small shape: softly rounded rectangles, not pills. The blueprint's corners are tighter, like cut card.
        shapes = if (blueprint) Shapes(small = RoundedCornerShape(10.dp), medium = RoundedCornerShape(6.dp), large = RoundedCornerShape(8.dp))
            else Shapes(small = RoundedCornerShape(16.dp), medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(24.dp)),
        content = content,
    )
    }
}

/** Graphite on vellum. Labels stay at least 4.5:1 on cards; the red pencil lives in [Look.accent]. */
private fun blueprintColors(dark: Boolean) = if (dark) darkColorScheme(
    primary = Color(0xFFECEEEF), onPrimary = Color(0xFF1C1F22),
    secondary = Color(0xFFC9CDD1), onSecondary = Color(0xFF1C1F22),
    background = Color(0xFF1C1F22), onBackground = Color(0xFFEEF0F1),
    surface = Color(0xFF24282C), onSurface = Color(0xFFEEF0F1),
    surfaceContainerLowest = Color(0xFF1C1F22), surfaceContainerLow = Color(0xFF24282C),
    surfaceContainer = Color(0xFF2A2E33), surfaceContainerHigh = Color(0xFF30353A), surfaceContainerHighest = Color(0xFF3D4248),
    surfaceTint = Color(0xFFECEEEF),
    surfaceVariant = Color(0xFF30353A), onSurfaceVariant = Color(0xFF99A0A7),
    outline = Color(0xFF7A8188), outlineVariant = Color(0xFF363B40),
    secondaryContainer = Color(0xFF30353A), onSecondaryContainer = Color(0xFFEEF0F1),
    inverseSurface = Color(0xFFE6E8E9), inverseOnSurface = Color(0xFF1C1F22), inversePrimary = Color(0xFF1C1F22),
    // Deleting and discarding share the red pencil, so the theme has one red.
    error = Color(0xFFEE7566), onError = Color(0xFF3A0E0A), errorContainer = Color(0xFF4A2220), onErrorContainer = Color(0xFFFFDAD5),
    tertiary = Color(0xFFF0B45A), onTertiary = Color(0xFF2E1D00),
) else lightColorScheme(
    primary = Color(0xFF26292E), onPrimary = Color(0xFFF6F7F5),
    secondary = Color(0xFF4E535A), onSecondary = Color.White,
    background = Color(0xFFF0F2EF), onBackground = Color(0xFF1F2226),
    surface = Color.White, onSurface = Color(0xFF1F2226),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFAFBFA),
    surfaceContainer = Color(0xFFECEEEC), surfaceContainerHigh = Color(0xFFE7EAE9), surfaceContainerHighest = Color(0xFFD5DADA),
    surfaceTint = Color(0xFF26292E),
    surfaceVariant = Color(0xFFECEFEE), onSurfaceVariant = Color(0xFF666C74),
    outline = Color(0xFF868D94), outlineVariant = Color(0xFFD2D7DA),
    secondaryContainer = Color(0xFFE2E6E6), onSecondaryContainer = Color(0xFF1F2226),
    inverseSurface = Color(0xFF2D3136), inverseOnSurface = Color(0xFFF0F2EF), inversePrimary = Color(0xFFF0F2EF),
    error = Color(0xFFC4372C), onError = Color.White, errorContainer = Color(0xFFF7DEDA), onErrorContainer = Color(0xFF8A2219),
    tertiary = Color(0xFFE8A33D), onTertiary = Color(0xFF2E1D00),
)

/** Whether TalkBack-style touch exploration is on, following changes while the app is open. */
@Composable
internal fun rememberTouchExploration(): Boolean {
    val context = androidx.compose.ui.platform.LocalContext.current
    val manager = remember(context) { context.getSystemService(android.view.accessibility.AccessibilityManager::class.java) }
    var on by remember(manager) { mutableStateOf(manager?.isTouchExplorationEnabled == true) }
    DisposableEffect(manager) {
        val listener = android.view.accessibility.AccessibilityManager.TouchExplorationStateChangeListener { on = it }
        manager?.addTouchExplorationStateChangeListener(listener)
        onDispose { manager?.removeTouchExplorationStateChangeListener(listener) }
    }
    return on
}

/** Tells the floating navigation whether the current page wants it shown, and how much room it takes. */
internal class Chrome {
    var navShown by mutableStateOf(true)
    var navSpace by mutableStateOf(0.dp)
    /** Height of the current page's pinned footer, so the Undo bar can sit above it. */
    var footerSpace by mutableStateOf(0.dp)
}
internal val LocalChrome = staticCompositionLocalOf { Chrome() }

/** Opens the Scale screen. Given on screens that show the scale pill in their header: every screen but Brew, a brew and the scale's own. */
internal val LocalScalePill = compositionLocalOf<(() -> Unit)?> { null }

private const val SCROLL_SLOP = 24f
/** The header's own top padding, which the scale pill rises out of when the header slides away. */
private val HEADER_TOP = 12.dp
/** Where the scale pill's 36 dp face sits while the header is away: this far below the top. */
private val PILL_FLOAT_TOP = 8.dp
/** The pill's 48 dp touch area is taller than its 36 dp face by this much on each side. */
private val PILL_INSET = 6.dp
/** The header's own bottom padding. */
private val HEADER_BOTTOM = 12.dp

@Composable
fun Page(title: String, back: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}, footer: (@Composable () -> Unit)? = null, pinHeader: Boolean = false, scrollKey: Any? = null, content: @Composable ColumnScope.() -> Unit) {
    // A new title or [scrollKey] starts the page from the top.
    val scroll = remember(title, scrollKey) { ScrollState(0) }
    val chrome = LocalChrome.current
    var headerShown by remember(title, scrollKey) { mutableStateOf(true) }
    var headerHeight by remember { mutableIntStateOf(0) }
    // The header and the navigation step aside while the content scrolls down and come back on any scroll up.
    // The header overlays the content instead of resizing it, so hiding it never moves the scroll position.
    LaunchedEffect(scroll) {
        chrome.navShown = true
        var last = scroll.value
        var travel = 0f
        snapshotFlow { scroll.value to scroll.maxValue }.collect { (value, max) ->
            val delta = value - last
            last = value
            travel = if (delta == 0 || (delta > 0) != (travel > 0)) delta.toFloat() else travel + delta
            when {
                value <= headerHeight -> headerShown = true
                travel > SCROLL_SLOP -> headerShown = false
                travel < 0 -> headerShown = true
            }
            chrome.navShown = value == 0 || value >= max || travel < 0 || (chrome.navShown && travel <= SCROLL_SLOP)
        }
    }
    val shown = headerShown || pinHeader || rememberTouchExploration()
    val offset by animateFloatAsState(if (shown) 0f else -headerHeight.toFloat(), tween(280), label = "header")
    // How far the header has slid away, from 0 to 1. The scale pill moves to the corner by the same amount.
    val away = { if (headerHeight > 0) (-offset / headerHeight).coerceIn(0f, 1f) else 0f }
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant
    val scrolledUnder by remember(scroll) { derivedStateOf { scroll.value > headerHeight } }
    var footerTop by remember { mutableFloatStateOf(0f) }
    Column(Modifier.fillMaxSize().paper().imePadding()) {
        // The header is measured first and the content's top space reads its height in the same pass,
        // so a new page's first frame already starts below the header instead of jumping down a frame later.
        Box(Modifier.fillMaxWidth().weight(1f).clipToBounds()) {
            PageHeader(title, back, LocalScalePill.current, away, { offset },
                Modifier.zIndex(1f).fillMaxWidth().layout { measurable, constraints ->
                    val header = measurable.measure(constraints)
                    headerHeight = header.height
                    layout(header.width, header.height) { header.place(0, 0) }
                }.graphicsLayer { translationY = offset }
                    .paper { offset }
                    .then(if (scrolledUnder) Modifier.drawBehind { drawLine(outlineVariant, androidx.compose.ui.geometry.Offset(0f, size.height), androidx.compose.ui.geometry.Offset(size.width, size.height), 1.dp.toPx()) } else Modifier)
                    .padding(start = if (back == null) 24.dp else 8.dp, end = 16.dp, top = HEADER_TOP, bottom = HEADER_BOTTOM),
                actions)
            Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                Spacer(Modifier.fillMaxWidth().layout { measurable, constraints ->
                    val space = measurable.measure(constraints.copy(minHeight = headerHeight, maxHeight = headerHeight))
                    layout(space.width, space.height) { space.place(0, 0) }
                })
                CompositionLocalProvider(LocalPageScroll provides scroll) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(20.dp), content = content)
                }
                Spacer(Modifier.height(chrome.navSpace))
            }
        }
        // A hairline marks where content continues under the footer, so a cut-off line reads as scrollable.
        val density = LocalDensity.current
        val bottomPadding = with(density) { 24.dp.roundToPx() }
        val moreBelow by remember(scroll, bottomPadding) { derivedStateOf { scroll.maxValue - scroll.value > bottomPadding } }
        if (footer != null && moreBelow) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        if (footer != null) Box(Modifier.fillMaxWidth().onSizeChanged { chrome.footerSpace = with(density) { it.height.toDp() } }.onPlaced { footerTop = it.positionInParent().y }.paper { footerTop }.padding(horizontal = 24.dp, vertical = 12.dp).animateContentSize(tween(300))) { footer() }
        else LaunchedEffect(Unit) { chrome.footerSpace = 0.dp }
    }
}

/**
 * A screen's header: Back, the title, the scale pill and the screen's actions. The title stays on the row while it fits
 * there on one line; otherwise it takes its own line beneath, so the pill and the actions never squeeze it into a narrow
 * column. When the row changes, the pill glides to its new place instead of jumping. While the header slides away
 * ([away] from 0 to 1, [slide] its offset in pixels) the pill stays in view and moves to the top right corner with it.
 */
@Composable
private fun PageHeader(title: String, back: (() -> Unit)?, openScale: (() -> Unit)?, away: () -> Float, slide: () -> Float, modifier: Modifier, actions: @Composable RowScope.() -> Unit) {
    // The last way to open the scale, so the pill can fade out after its screen stops offering it.
    val held = remember { arrayOfNulls<() -> Unit>(1) }
    if (openScale != null) held[0] = openScale
    val scope = rememberCoroutineScope()
    // Where the pill's end and top are, heading for where the row places them.
    val glide = remember { arrayOfNulls<Animatable<IntOffset, AnimationVector2D>>(1) }
    val titleStyle = if (back == null) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
    val leadSlot: @Composable () -> Unit = { if (back != null) IconButton(onClick = back) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back") } }
    val titleSlot: @Composable () -> Unit = { Text(title, style = titleStyle, modifier = Modifier.semantics { heading() }) }
    val pillSlot: @Composable () -> Unit = {
        AnimatedVisibility(openScale != null, enter = fadeIn(tween(250)) + expandHorizontally(tween(300), expandFrom = Alignment.End),
            exit = fadeOut(tween(200)) + shrinkHorizontally(tween(300), shrinkTowards = Alignment.End)) { held[0]?.let { HeaderScalePill(it, away) } }
    }
    val actionSlot: @Composable () -> Unit = { Row(verticalAlignment = Alignment.CenterVertically, content = actions) }
    androidx.compose.ui.layout.Layout(listOf(leadSlot, titleSlot, pillSlot, actionSlot), modifier) { (leads, titles, pills, rows), constraints ->
        val width = constraints.maxWidth
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val lead = leads.firstOrNull()?.measure(loose)
        val pill = pills.firstOrNull()?.measure(loose)
        val start = lead?.width ?: 0
        val spacing = 8.dp.roundToPx()
        // The actions give way to the pill, so a long text action with large text wraps instead of pushing the pill over Back.
        val row = rows.first().measure(loose.copy(maxWidth = (width - start - (pill?.let { it.width + spacing } ?: 0)).coerceAtLeast(0)))
        // The pill keeps the actions' own spacing from them, and from a title beside it.
        val gap = if (pill != null && row.width > 0) spacing else 0
        val room = (width - start - row.width - gap - (pill?.let { it.width + spacing } ?: 0)).coerceAtLeast(0)
        val inline = titles.first().maxIntrinsicWidth(Constraints.Infinity) <= room
        // Beneath the row, the title lines up with the content.
        val indent = if (lead != null) 16.dp.roundToPx() else 0
        val text = titles.first().measure(loose.copy(maxWidth = if (inline) room else (width - indent).coerceAtLeast(0)))
        val line = maxOf(lead?.height ?: 0, row.height, pill?.height ?: 0, if (inline) text.height else 0)
        if (pill == null) glide[0] = null
        val direction = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Ltr) 1 else -1
        val height = if (inline) line else line + text.height
        // The whole header, which slides away by its own height.
        val slid = height + HEADER_TOP.roundToPx() + HEADER_BOTTOM.roundToPx()
        layout(width, height) {
            lead?.placeRelative(0, (line - lead.height) / 2)
            text.placeRelative(if (inline) start else indent, if (inline) (line - text.height) / 2 else line)
            row.placeRelative(width - row.width, (line - row.height) / 2)
            if (pill != null) {
                val target = IntOffset(width - row.width - gap, (line - pill.height) / 2)
                val motion = glide[0] ?: Animatable(target, IntOffset.VectorConverter).also { glide[0] = it }
                if (motion.targetValue != target) scope.launch { motion.animateTo(target, tween(300, easing = FastOutSlowInEasing)) }
                val now = motion.value
                pill.placeRelativeWithLayer(now.x - pill.width, now.y) {
                    val progress = away()
                    // The header's slide is undone, so the pill leaves its place only as fast as it moves to the corner.
                    val rise = HEADER_TOP.toPx() + now.y - (PILL_FLOAT_TOP.toPx() - PILL_INSET.toPx())
                    // It moves sideways only once the actions, sliding up with the header, have cleared its top, and is
                    // back in its place before they return, so it never crosses them.
                    val clear = if (row.width == 0) 0f else (((line + row.height) / 2 - now.y) / (slid - rise)).coerceIn(0f, .9f)
                    translationX = direction * ((progress - clear) / (1f - clear)).coerceIn(0f, 1f) * (width - now.x)
                    translationY = -slide() - progress * rise
                }
            }
        }
    }
}

/** The bottom navigation's destinations, in order. */
internal val Destinations = listOf("Brew", "History", "Library", "Settings")

/**
 * [syncFailed] marks Settings with a dot, since the sync status lives there. "New brew", or "Resume brew" while
 * [inProgress], sits in the middle, with Brew and History on one side and Library and Settings on the other.
 */
@Composable
internal fun FloatingNavigation(selectedTab: String, shown: Boolean, modifier: Modifier = Modifier, syncFailed: Boolean = false, inProgress: Boolean = false, onBrew: () -> Unit = {}, onSelect: (String) -> Unit) {
    AnimatedVisibility(shown, modifier, enter = slideInVertically(tween(300)) { it } + fadeIn(tween(300)), exit = slideOutVertically(tween(260)) { it } + fadeOut(tween(200))) {
        val leaving = transition.targetState == EnterExitState.PostExit
        // On its way out the action keeps its icon, so starting a brew doesn't turn it into Resume as it slides away.
        val held = remember { booleanArrayOf(inProgress) }
        if (!leaving) held[0] = inProgress
        Surface(
            // On its way out it takes no taps, so a tab can't change the screen that is replacing it.
            modifier = Modifier.inert(leaving).navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp).testTag("bottom-navigation"),
            shape = RoundedCornerShape(LocalLook.current.navRadius),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 6.dp,
        ) {
            Row(Modifier.fillMaxWidth().height(60.dp).selectableGroup().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                // Each side takes half of what the action leaves, so the action stays in the middle whichever tab is selected.
                val side: @Composable RowScope.(List<String>) -> Unit = { destinations ->
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        destinations.forEach { NavTab(it, it == selectedTab, syncFailed && it == "Settings", Modifier.weight(1f, fill = false)) { onSelect(it) } }
                    }
                }
                side(Destinations.take(2))
                BrewAction(held[0], onBrew)
                side(Destinations.drop(2))
            }
        }
    }
}

@Composable
private fun NavTab(destination: String, selected: Boolean, alert: Boolean, modifier: Modifier, onClick: () -> Unit) {
    // Every destination shows only its icon, so the bar fits beside the brew action; the selected one sits in a soft pill
    // with a filled icon, and screen readers hear each name. Every tab is the pill's size, so selecting one moves no icon;
    // on a phone too narrow for that, the tabs on each side share their room evenly.
    Box(
        modifier
            .clip(RoundedCornerShape(LocalLook.current.pillRadius))
            .background(if (selected) MaterialTheme.colorScheme.soft else Color.Transparent)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .semantics { text = AnnotatedString(destination); if (alert) stateDescription = "Sync failed" }
            .size(width = 56.dp, height = 48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box {
            Icon(when (destination) {
                "Brew" -> if (selected) Icons.Filled.Coffee else Icons.Outlined.Coffee
                "History" -> if (selected) Icons.AutoMirrored.Filled.FormatListBulleted else Icons.AutoMirrored.Outlined.FormatListBulleted
                "Library" -> if (selected) Icons.AutoMirrored.Filled.LibraryBooks else Icons.AutoMirrored.Outlined.LibraryBooks
                else -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
            }, contentDescription = null, tint = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
            // Monochrome like the rest of the bar: a dark dot ringed in the color behind it, never red.
            if (alert) Box(Modifier.align(Alignment.TopEnd).offset(x = 3.dp, y = (-2).dp).size(10.dp)
                .background(if (selected) MaterialTheme.colorScheme.soft else MaterialTheme.colorScheme.surface, androidx.compose.foundation.shape.CircleShape).padding(2.dp)
                .background(MaterialTheme.colorScheme.onSurface, androidx.compose.foundation.shape.CircleShape).testTag("sync-failed-dot"))
        }
    }
}

/** "New brew", or "Resume brew" while a brew is in progress: a filled icon button, named for screen readers. */
@Composable
private fun BrewAction(inProgress: Boolean, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val name = if (inProgress) "Resume brew" else "New brew"
    Surface(onClick, Modifier.padding(horizontal = 4.dp).size(width = 56.dp, height = 48.dp).pressScale(source).semantics { role = Role.Button; text = AnnotatedString(name) }.testTag("brew-action"),
        shape = RoundedCornerShape(LocalLook.current.pillRadius), color = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary, interactionSource = source) {
        Box(contentAlignment = Alignment.Center) {
            AnimatedContent(inProgress, label = "brew-action", transitionSpec = { fadeIn(tween(200, delayMillis = 60)) togetherWith fadeOut(tween(120)) }) { resume ->
                Icon(if (resume) Icons.Outlined.PlayArrow else Icons.Outlined.Add, null, Modifier.size(26.dp))
            }
        }
    }
}

@Composable
internal fun softFieldColors(): TextFieldColors {
    val colors = MaterialTheme.colorScheme
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.surface,
        unfocusedContainerColor = colors.surfaceVariant.copy(alpha = .4f),
        errorContainerColor = colors.surfaceVariant.copy(alpha = .4f),
        focusedBorderColor = colors.onSurface,
        // At least 3:1 against the fill, so the field reads as a control.
        unfocusedBorderColor = colors.outline,
        errorBorderColor = colors.error.copy(alpha = .6f),
        focusedLabelColor = colors.onSurfaceVariant,
        errorLabelColor = colors.onSurfaceVariant,
    )
}

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.animateContentSize(tween(300)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

/** A button shrinks slightly while pressed, so a tap feels physical. */
@Composable
internal fun Modifier.pressScale(source: InteractionSource): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .97f else 1f, tween(140), label = "press")
    return graphicsLayer { scaleX = scale; scaleY = scale }
}

/** A soft fill; [danger] tints it red for an action that deletes or discards. */
@Composable
private fun softColors(danger: Boolean = false) = ButtonDefaults.buttonColors(
    containerColor = if (danger) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.soft,
    contentColor = if (danger) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
    disabledContainerColor = MaterialTheme.colorScheme.soft.copy(alpha = .5f), disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = .38f),
)

@Composable
fun PrimaryAction(text: String, enabled: Boolean = true, icon: ImageVector? = null, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 56.dp).pressScale(source), enabled = enabled, shape = MaterialTheme.shapes.small, interactionSource = source) {
        if (icon != null) { Icon(icon, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, modifier = Modifier.padding(vertical = 4.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
internal fun SecondaryAction(text: String, enabled: Boolean = true, icon: ImageVector? = null, onClick: () -> Unit) {
    SoftButton(onClick, Modifier.fillMaxWidth().heightIn(min = 56.dp), enabled = enabled) {
        if (icon != null) { Icon(icon, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, Modifier.padding(vertical = 4.dp))
    }
}

/** False inside a screen that is animating out, so its Back handler stands aside. */
internal val LocalScreenActive = compositionLocalOf { true }

/**
 * Footer actions side by side in equal shares when each fits its share on one line, else stacked at full width,
 * so a narrow screen or large text never leaves them staggered. A single action keeps its own width, centered.
 */
@Composable
internal fun ActionRow(content: @Composable () -> Unit) {
    androidx.compose.ui.layout.Layout(content, Modifier.fillMaxWidth()) { measurables, constraints ->
        val width = constraints.maxWidth
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        if (measurables.isEmpty()) return@Layout layout(width, 0) {}
        if (measurables.size == 1) {
            val only = measurables.single().measure(loose)
            return@Layout layout(width, only.height) { only.place((width - only.width) / 2, 0) }
        }
        val gap = 10.dp.roundToPx()
        val share = (width - gap * (measurables.size - 1)) / measurables.size
        if (measurables.all { it.maxIntrinsicWidth(constraints.maxHeight) <= share }) {
            val placeables = measurables.map { it.measure(loose.copy(minWidth = share, maxWidth = share)) }
            val height = placeables.maxOf { it.height }
            layout(width, height) { placeables.forEachIndexed { index, it -> it.place(index * (share + gap), (height - it.height) / 2) } }
        } else {
            val stackGap = 8.dp.roundToPx()
            val placeables = measurables.map { it.measure(loose.copy(minWidth = width)) }
            layout(width, placeables.sumOf { it.height } + stackGap * (placeables.size - 1)) {
                var y = 0
                placeables.forEach { it.place(0, y); y += it.height + stackGap }
            }
        }
    }
}

/** Opening a deeper screen slides it in a short way while it fades; Back reverses it. Screens at one depth cross-fade. */
internal fun screenChange(from: Int, to: Int): androidx.compose.animation.ContentTransform = when {
    to == from -> fadeIn(tween(300, delayMillis = 60)) togetherWith fadeOut(tween(160))
    to > from -> (androidx.compose.animation.slideInHorizontally(tween(340)) { it / 8 } + fadeIn(tween(300))) togetherWith (androidx.compose.animation.slideOutHorizontally(tween(340)) { -it / 16 } + fadeOut(tween(200)))
    else -> (androidx.compose.animation.slideInHorizontally(tween(340)) { -it / 16 } + fadeIn(tween(300))) togetherWith (androidx.compose.animation.slideOutHorizontally(tween(340)) { it / 8 } + fadeOut(tween(200)))
}

/** Content animating out: still drawn, but it takes no touches and is hidden from TalkBack. */
internal fun Modifier.inert(on: Boolean): Modifier = if (!on) this else clearAndSetSemantics { }.pointerInput(Unit) {
    awaitPointerEventScope { while (true) awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial).changes.forEach { it.consume() } }
}

/** A filled button sized by its caller, with the shared press feedback. */
@Composable
internal fun PrimaryButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, shape: Shape = MaterialTheme.shapes.small, content: @Composable RowScope.() -> Unit) {
    val source = remember { MutableInteractionSource() }
    Button(onClick, modifier.pressScale(source), enabled = enabled, shape = shape, interactionSource = source, content = content)
}

/** A secondary button: a soft fill instead of an outline. */
@Composable
internal fun SoftButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, shape: Shape = MaterialTheme.shapes.small, contentPadding: PaddingValues = ButtonDefaults.ContentPadding, content: @Composable RowScope.() -> Unit) {
    val source = remember { MutableInteractionSource() }
    Button(onClick, modifier.pressScale(source), enabled = enabled, shape = shape, colors = softColors(), elevation = null, contentPadding = contentPadding, interactionSource = source, content = content)
}

/** A smaller action that would otherwise be bare text; the soft fill makes it read as a button. */
@Composable
internal fun SoftTextButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, danger: Boolean = false, content: @Composable RowScope.() -> Unit) {
    val source = remember { MutableInteractionSource() }
    Button(onClick, modifier.heightIn(min = 40.dp).pressScale(source), enabled = enabled, shape = MaterialTheme.shapes.small, colors = softColors(danger), elevation = null,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), interactionSource = source, content = content)
}

/**
 * An inline "Change …" action or a header action: a round icon button whose name is spoken and shown on long press.
 * [danger] tints it red for an action that deletes or discards.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun IconAction(icon: ImageVector, label: String, modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 40.dp, danger: Boolean = false, onClick: () -> Unit) {
    TooltipBox(positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(), tooltip = { PlainTooltip { Text(label) } }, state = rememberTooltipState(), modifier = modifier) {
        val source = remember { MutableInteractionSource() }
        val colors = MaterialTheme.colorScheme
        FilledIconButton(onClick, Modifier.size(size).pressScale(source), colors = IconButtonDefaults.filledIconButtonColors(containerColor = if (danger) colors.errorContainer else colors.soft, contentColor = if (danger) colors.onErrorContainer else colors.onSecondaryContainer), interactionSource = source) {
            Icon(icon, label, Modifier.size(if (size < 40.dp) 16.dp else 18.dp))
        }
    }
}

/**
 * Swaps content with a short blur cross-fade when [key] changes: the old content blurs out, the new one
 * blurs in. Within the same key the content updates in place. Blur needs Android 12; before it, this is a fade.
 */
@OptIn(ExperimentalAnimationApi::class)
@Composable
internal fun <T, K> BlurSwap(value: T, key: (T) -> K, modifier: Modifier = Modifier, alignment: Alignment = Alignment.TopStart, content: @Composable (T) -> Unit) {
    AnimatedContent(value, modifier, contentAlignment = alignment, contentKey = key, label = "blur-swap",
        transitionSpec = { fadeIn(tween(240, delayMillis = 60)) togetherWith fadeOut(tween(150)) using SizeTransform(clip = false) { _, _ -> androidx.compose.animation.core.snap() } },
    ) { shown ->
        val blur by transition.animateFloat({ tween(if (targetState == EnterExitState.Visible) 340 else 150) }, label = "blur") { if (it == EnterExitState.Visible) 0f else 10f }
        val leaving = transition.targetState == EnterExitState.PostExit
        Box((if (leaving) Modifier.clearAndSetSemantics { } else Modifier).graphicsLayer {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blur > .05f) renderEffect = BlurEffect(blur.dp.toPx(), blur.dp.toPx(), TileMode.Decal)
        }) { content(shown) }
    }
}

/** Tabular figures, so a number that changes in place keeps its width. */
internal fun androidx.compose.ui.text.TextStyle.tabular() = copy(fontFeatureSettings = "tnum")

/** A section title: one style across screens, and a heading for TalkBack navigation. */
@Composable
internal fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
}

@Composable
internal fun DisclosureRow(label: String, expanded: Boolean, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth().semantics { stateDescription = if (expanded) "Expanded" else "Collapsed" }, shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Row(Modifier.heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Icon(if (expanded) Icons.Outlined.ExpandMore else Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun DiscardDialog(onKeep: () -> Unit, onDiscard: () -> Unit) {
    AlertDialog(onDismissRequest = onKeep, title = { Text("Discard changes?") }, confirmButton = { SoftTextButton(onClick = onDiscard) { Text("Discard") } }, dismissButton = { SoftTextButton(onClick = onKeep) { Text("Keep editing") } })
}

/** Confirms throwing away a brew in progress, from setup or the Finish brew review. */
@Composable
internal fun DiscardBrewDialog(onKeep: () -> Unit, onDiscard: () -> Unit) {
    AlertDialog(onDismissRequest = onKeep, title = { Text("Discard this brew?") }, text = { Text("It won't be saved to History.") },
        confirmButton = { SoftTextButton(onClick = onDiscard, danger = true) { Text("Discard") } }, dismissButton = { SoftTextButton(onClick = onKeep) { Text("Keep brew") } })
}
