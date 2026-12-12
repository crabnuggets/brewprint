package com.brewprint.ui

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.brewprint.R
import com.brewprint.data.DialFinish
import com.brewprint.data.MAX_GRIND_SETTING
import com.brewprint.data.MIN_GRIND_SETTING
import com.brewprint.data.parseGrindSetting
import kotlin.math.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GrinderDial(value: Int?, lastSetting: Int?, finish: DialFinish, onValue: (Int?) -> Unit, onFinish: (DialFinish) -> Unit, onDismiss: () -> Unit) {
    val view = LocalView.current
    var pendingValue by remember(value) { mutableStateOf(value) }
    // Tapping the number beside the wheel types it in place; nothing else in the dial takes text.
    var editing by remember { mutableStateOf(false) }
    var typed by remember { mutableStateOf(TextFieldValue()) }
    val currentChange by rememberUpdatedState(onValue)
    val setValue: (Int) -> Boolean = { requested ->
        val next = requested.coerceIn(MIN_GRIND_SETTING, MAX_GRIND_SETTING)
        // Turning the wheel ends typing, even at the end of the range where the setting cannot change.
        editing = false
        if (next == pendingValue) false else {
            pendingValue = next
            currentChange(next)
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            true
        }
    }
    val tick: (Int) -> Boolean = { direction ->
        val previous = (pendingValue ?: MIN_GRIND_SETTING).coerceIn(MIN_GRIND_SETTING, MAX_GRIND_SETTING)
        val next = (previous + direction).coerceIn(MIN_GRIND_SETTING, MAX_GRIND_SETTING)
        if (next == previous) { editing = false; false } else setValue(next)
    }
    // Invalid text shows its error while it is typed; the brew keeps its last valid setting, and leaving the number shows that setting again.
    val problem = if (editing && parseGrindSetting(typed.text) == null && (typed.text.isNotEmpty() || pendingValue != null))
        "Enter whole ticks from $MIN_GRIND_SETTING to $MAX_GRIND_SETTING." + (pendingValue?.let { " This brew uses $it ticks." } ?: "") else null
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            Modifier.fillMaxWidth().padding(12.dp).heightIn(max = 720.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 16.dp,
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Grind setting, ticks", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    SoftTextButton(onClick = onDismiss) { Text("Close") }
                }
                BoxWithConstraints(Modifier.fillMaxWidth().padding(start = 20.dp)) {
                    val stacked = maxWidth < 300.dp || LocalDensity.current.fontScale > 1.3f
                    val readout: @Composable () -> Unit = {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val number = MaterialTheme.typography.displayMedium.copy(fontSize = 52.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                            if (editing) {
                                val focus = remember { FocusRequester() }
                                var focused by remember { mutableStateOf(false) }
                                val line = if (problem != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                                Row(Modifier.heightIn(min = 56.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    BasicTextField(
                                        typed,
                                        { next -> typed = next; parseGrindSetting(next.text)?.takeIf { it != pendingValue }?.let { pendingValue = it; onValue(it) } },
                                        Modifier.alignByBaseline().weight(1f, fill = false).width(IntrinsicSize.Min).widthIn(min = 24.dp).focusRequester(focus)
                                            .onFocusChanged { if (it.isFocused) focused = true else if (focused) editing = false }
                                            .drawBehind { drawLine(line, Offset(0f, size.height), Offset(size.width, size.height), 2.dp.toPx()) }
                                            .semantics { contentDescription = "Grind setting, ticks"; if (problem != null) error(problem) },
                                        textStyle = number,
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = { editing = false }),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
                                    )
                                    Text("ticks", Modifier.alignByBaseline(), maxLines = 1, softWrap = false, style = MaterialTheme.typography.bodyLarge)
                                }
                                LaunchedEffect(Unit) { focus.requestFocus() }
                            } else {
                                Row(
                                    Modifier.heightIn(min = 56.dp).clip(MaterialTheme.shapes.small).clickable(onClickLabel = "Type a value", role = Role.Button) {
                                        val text = pendingValue?.toString().orEmpty()
                                        typed = TextFieldValue(text, TextRange(text.length))
                                        editing = true
                                    },
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(pendingValue?.toString() ?: "\u2014", Modifier.alignByBaseline(), style = number)
                                    Text("ticks", Modifier.alignByBaseline(), style = MaterialTheme.typography.bodyLarge)
                                    // The pencil marks a number that can be typed, as on the brew sheet's coffee weight.
                                    Icon(Icons.Outlined.Edit, null, Modifier.padding(start = 2.dp).size(18.dp).align(Alignment.CenterVertically), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (problem != null) Text(problem, Modifier.padding(end = 8.dp), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                            else Text("$MIN_GRIND_SETTING\u2013$MAX_GRIND_SETTING", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (stacked) {
                        Column(Modifier.fillMaxWidth()) {
                            readout()
                            GrinderWheel(pendingValue, finish, tick, setValue, Modifier.fillMaxWidth(.75f).align(Alignment.End).height(260.dp))
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f)) { readout() }
                            GrinderWheel(pendingValue, finish, tick, setValue, Modifier.weight(1.2f).height(260.dp))
                        }
                    }
                }
                Text("Last recorded setting: ${lastSetting?.let { "$it ticks" } ?: "Not recorded"}", Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                Text("Wheel finish", Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.labelLarge)
                FlowRow(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DialFinish.entries.forEach { material ->
                        // The selected fill is subtle in both themes, so a check marks the choice too.
                        FilterChip(selected = finish == material, onClick = { onFinish(material) }, label = {
                            Text(when (material) {
                                DialFinish.METAL -> "Brushed metal"
                                DialFinish.MATTE -> "Matte black"
                                DialFinish.GLASS -> "Frosted glass"
                            })
                        }, leadingIcon = if (finish == material) ({ Icon(Icons.Outlined.Check, null, Modifier.size(18.dp)) }) else null)
                    }
                }
            }
        }
    }
}

@Composable
private fun GrinderWheel(value: Int?, finish: DialFinish, onTick: (Int) -> Boolean, onSet: (Int) -> Boolean, modifier: Modifier) {
    val currentTick by rememberUpdatedState(onTick)
    val pointer = MaterialTheme.colorScheme.onSurface
    val body = ImageBitmap.imageResource(when (finish) {
        DialFinish.METAL -> R.drawable.wheel_metal_body
        DialFinish.MATTE -> R.drawable.wheel_matte_body
        DialFinish.GLASS -> R.drawable.wheel_glass_body
    })
    val marks = ImageBitmap.imageResource(if (finish == DialFinish.METAL) R.drawable.wheel_ring_dark else R.drawable.wheel_ring_light)
    Canvas(modifier.clipToBounds().semantics {
        contentDescription = "Grinder adjustment wheel. Turn to change whole ticks."
        stateDescription = value?.let { "$it ticks" } ?: "Not set"
        progressBarRangeInfo = ProgressBarRangeInfo((value ?: MIN_GRIND_SETTING).coerceIn(MIN_GRIND_SETTING, MAX_GRIND_SETTING).toFloat(), MIN_GRIND_SETTING.toFloat()..MAX_GRIND_SETTING.toFloat(), MAX_GRIND_SETTING - MIN_GRIND_SETTING - 1)
        setProgress { requested -> requested.isFinite() && onSet(requested.roundToInt()) }
        customActions = listOf(
            CustomAccessibilityAction("Increase grind setting") { onTick(1) },
            CustomAccessibilityAction("Decrease grind setting") { onTick(-1) },
        )
    }.onKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown) false else when (event.key) {
            Key.DirectionUp, Key.DirectionRight -> { onTick(1); true }
            Key.DirectionDown, Key.DirectionLeft -> { onTick(-1); true }
            Key.MoveHome -> { onSet(MIN_GRIND_SETTING); true }
            Key.MoveEnd -> { onSet(MAX_GRIND_SETTING); true }
            else -> false
        }
    }.focusable().pointerInput(Unit) {
        var previousAngle = 0.0
        var remainder = 0.0
        fun angle(position: Offset) = atan2((position.y - size.height / 2f).toDouble(), (position.x - (size.width - 2.dp.toPx())).toDouble())
        detectDragGestures(
            onDragStart = { previousAngle = angle(it); remainder = 0.0 },
            onDragEnd = { remainder = 0.0 },
            onDragCancel = { remainder = 0.0 },
        ) { change, _ ->
            change.consume()
            val next = angle(change.position)
            var delta = next - previousAngle
            if (delta > PI) delta -= 2 * PI
            if (delta < -PI) delta += 2 * PI
            previousAngle = next
            remainder += delta
            val interval = PI / 60
            while (abs(remainder) >= interval) {
                val direction = if (remainder > 0) 1 else -1
                currentTick(direction)
                remainder -= interval * direction
            }
        }
    }) {
        drawGrinderWheel(value ?: MIN_GRIND_SETTING, finish, pointer, body, marks)
    }
}

// The wheel is two rendered layers (tools/grinder-wheel). The body never turns: everything on it repeats
// every tick, so it is right at every setting and its highlights stay where the light is. The marks turn.
private fun DrawScope.drawGrinderWheel(value: Int, finish: DialFinish, pointer: Color, body: ImageBitmap, marks: ImageBitmap) {
    val center = Offset(size.width - 2.dp.toPx(), size.height / 2)
    val radius = min(size.width * .9f, size.height / 2 - 18.dp.toPx())
    val glass = finish == DialFinish.GLASS
    // On a dark dialog, metal at full brightness glares. Glass lets the dialog through, so it darkens by itself.
    val dim = if (!glass && pointer.luminance() > .5f) ColorFilter.tint(Color(0xFFE6E6E6), BlendMode.Modulate) else null
    fun layer(image: ImageBitmap, left: Float, top: Float, width: Float, height: Float, filter: ColorFilter?) = drawImage(
        image,
        dstOffset = IntOffset((center.x + left * radius).roundToInt(), (center.y + top * radius).roundToInt()),
        dstSize = IntSize((width * radius).roundToInt(), (height * radius).roundToInt()),
        colorFilter = filter, filterQuality = FilterQuality.Medium,
    )
    layer(body, -1.2f, -1.2f, 1.25f, 2.4f, dim)
    rotate(value * 3f, center) {
        // Marks on glass take the text colour, so they show whichever dialog is behind it.
        layer(marks, -.93f, -.93f, 1.86f, 1.86f, if (glass) ColorFilter.tint(pointer, BlendMode.SrcIn) else dim)
    }
    // The pointer sits outside the rim, so it shows against every finish.
    val edge = center.x - radius
    drawLine(pointer, Offset(edge - 12.5.dp.toPx(), center.y), Offset(edge - 4.5.dp.toPx(), center.y), 3.dp.toPx(), StrokeCap.Round)
}
