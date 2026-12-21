// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.input.touch

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.tanzir71.khela.contracts.SystemId
import io.github.tanzir71.khela.contracts.TouchElement
import io.github.tanzir71.khela.contracts.TouchLayout
import io.github.tanzir71.khela.contracts.TouchLayoutStore
import io.github.tanzir71.khela.data.input.DataStoreTouchLayoutStore
import io.github.tanzir71.khela.data.prefs.KhelaPreferences
import io.github.tanzir71.khela.designsystem.KhelaButton
import io.github.tanzir71.khela.designsystem.KhelaButtonType
import io.github.tanzir71.khela.designsystem.KhelaColors
import io.github.tanzir71.khela.designsystem.KhelaIcons
import io.github.tanzir71.khela.designsystem.KhelaRadius
import io.github.tanzir71.khela.designsystem.KhelaSlider
import io.github.tanzir71.khela.designsystem.KhelaSpace
import io.github.tanzir71.khela.designsystem.KhelaTheme
import io.github.tanzir71.khela.designsystem.KhelaToggle
import io.github.tanzir71.khela.designsystem.KhelaType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.roundToInt

@HiltViewModel
class TouchEditorViewModel @Inject constructor(
    private val touchLayoutStore: TouchLayoutStore,
    private val preferences: KhelaPreferences,
) : ViewModel() {

    private val _layout = MutableStateFlow(DataStoreTouchLayoutStore.defaultTouchLayout(SystemId.SNES))
    val layout: StateFlow<TouchLayout> = _layout.asStateFlow()

    private val _selectedElementId = MutableStateFlow("dpad")
    val selectedElementId: StateFlow<String> = _selectedElementId.asStateFlow()

    fun load(system: SystemId) {
        viewModelScope.launch {
            val loaded = touchLayoutStore.layout(system).first()
            val prefHide = preferences.settings.first().hideTouchWithPad
            _layout.value = loaded.copy(hideWithPad = prefHide)
            _selectedElementId.value = loaded.elements.firstOrNull { it.id == "dpad" }?.id
                ?: loaded.elements.firstOrNull()?.id.orEmpty()
        }
    }

    fun selectElement(id: String) {
        _selectedElementId.value = id
    }

    fun moveElement(id: String, deltaNormX: Float, deltaNormY: Float) {
        _layout.update { current ->
            current.copy(
                elements = current.elements.map { el ->
                    if (el.id == id) {
                        el.copy(
                            cx = (el.cx + deltaNormX).coerceIn(0.04f, 0.96f),
                            cy = (el.cy + deltaNormY).coerceIn(0.06f, 0.95f),
                        )
                    } else {
                        el
                    }
                },
            )
        }
    }

    fun scaleSelected(scale: Float) {
        val targetId = _selectedElementId.value
        val clamped = scale.coerceIn(TouchElementSpec.MIN_ELEMENT_SCALE, TouchElementSpec.MAX_ELEMENT_SCALE)
        _layout.update { current ->
            current.copy(
                elements = current.elements.map { el ->
                    if (el.id == targetId) el.copy(scale = clamped) else el
                },
            )
        }
    }

    fun multiplySelectedScale(zoom: Float) {
        val targetId = _selectedElementId.value
        val currentScale = _layout.value.elements.firstOrNull { it.id == targetId }?.scale ?: 1f
        scaleSelected(currentScale * zoom)
    }

    fun setOpacity(opacity: Float) {
        _layout.update { it.copy(opacity = opacity.coerceIn(0f, 1f)) }
    }

    fun setStickyDpad(enabled: Boolean) {
        _layout.update { it.copy(stickyDpad = enabled) }
    }

    fun setSlideBetween(enabled: Boolean) {
        _layout.update { it.copy(slideBetween = enabled) }
    }

    fun setHaptics(enabled: Boolean) {
        _layout.update { it.copy(haptics = enabled) }
    }

    fun setHideWithPad(enabled: Boolean) {
        _layout.update { it.copy(hideWithPad = enabled) }
    }

    fun reset() {
        val sys = _layout.value.system
        _layout.value = DataStoreTouchLayoutStore.defaultTouchLayout(sys)
    }

    fun saveAndExit(onDone: () -> Unit) {
        val toSave = _layout.value
        viewModelScope.launch {
            touchLayoutStore.save(toSave)
            preferences.setHideTouchWithPad(toSave.hideWithPad)
            onDone()
        }
    }
}

@Composable
fun TouchEditorRoute(
    system: SystemId,
    onDone: () -> Unit,
    viewModel: TouchEditorViewModel = hiltViewModel(),
) {
    LaunchedEffect(system) {
        viewModel.load(system)
    }
    val layout by viewModel.layout.collectAsStateWithLifecycle()
    val selectedId by viewModel.selectedElementId.collectAsStateWithLifecycle()

    TouchEditorScreen(
        layout = layout,
        selectedElementId = selectedId,
        onSelectElement = viewModel::selectElement,
        onMoveElement = viewModel::moveElement,
        onPinchScale = viewModel::multiplySelectedScale,
        onSizeChange = viewModel::scaleSelected,
        onOpacityChange = viewModel::setOpacity,
        onToggleStickyDpad = viewModel::setStickyDpad,
        onToggleSlideBetween = viewModel::setSlideBetween,
        onToggleHaptics = viewModel::setHaptics,
        onToggleHideWithPad = viewModel::setHideWithPad,
        onReset = viewModel::reset,
        onDone = { viewModel.saveAndExit(onDone) },
    )
}

/**
 * S07 Touch Layout Editor (INPUT.md §6, SCREENS.md S07).
 */
@Composable
fun TouchEditorScreen(
    layout: TouchLayout,
    selectedElementId: String,
    onSelectElement: (String) -> Unit,
    onMoveElement: (id: String, deltaNormX: Float, deltaNormY: Float) -> Unit,
    onPinchScale: (zoom: Float) -> Unit,
    onSizeChange: (Float) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onToggleStickyDpad: (Boolean) -> Unit,
    onToggleSlideBetween: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleHideWithPad: (Boolean) -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val selectedElement = layout.elements.firstOrNull { it.id == selectedElementId }
        ?: layout.elements.firstOrNull()
    val selectedMeta = selectedElement?.let { TouchElementSpec.metaFor(layout.system, it.id) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(KhelaColors.BgSunken)
            .pointerInput(selectedElementId) {
                detectTransformGestures { _, _, zoom, _ ->
                    if (zoom != 1f) {
                        onPinchScale(zoom)
                    }
                }
            },
    ) {
        val containerW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val containerH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        // Dimmed 4:3 game frame backdrop at 25% opacity (S07)
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxHeight()
                .aspectRatio(4f / 3f)
                .background(KhelaColors.Surface1.copy(alpha = 0.25f)),
        )

        // Editable touch elements
        for (el in layout.elements) {
            val meta = TouchElementSpec.metaFor(layout.system, el.id)
            val isSelected = el.id == selectedElement?.id
            val drawW = meta.baseWidth * el.scale
            val drawH = meta.baseHeight * el.scale
            val padDp = if (isSelected) 8.dp else 0.dp
            val totalW = drawW + padDp * 2
            val totalH = drawH + padDp * 2
            val totalWPx = with(density) { totalW.toPx() }
            val totalHPx = with(density) { totalH.toPx() }
            val cxPx = el.cx * containerW
            val cyPx = el.cy * containerH

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (cxPx - totalWPx / 2f).roundToInt(),
                            y = (cyPx - totalHPx / 2f).roundToInt(),
                        )
                    }
                    .size(totalW, totalH)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelectElement(el.id) },
                    )
                    .pointerInput(el.id, containerW, containerH) {
                        detectDragGestures(
                            onDragStart = { onSelectElement(el.id) },
                        ) { change, dragAmount ->
                            change.consume()
                            onMoveElement(
                                el.id,
                                dragAmount.x / containerW,
                                dragAmount.y / containerH,
                            )
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                TouchElementVisual(
                    meta = meta,
                    scale = el.scale,
                    opacity = layout.opacity.coerceAtLeast(0.20f),
                    pressed = false,
                )
                if (isSelected) {
                    SelectionDashedBox(width = totalW, height = totalH)
                }
            }
        }

        // Top-left header (24, 24)
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = KhelaSpace.s24, top = KhelaSpace.s24),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "TOUCH LAYOUT · ${layout.system.displayName.uppercase()}",
                style = KhelaType.meta,
                color = KhelaColors.TextTertiary,
            )
            Text(
                text = "Drag to move, pinch to resize",
                style = KhelaType.label,
                color = KhelaColors.TextPrimary,
            )
        }

        // Top-right Reset / Done actions
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = KhelaSpace.s24, top = KhelaSpace.s24),
            horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KhelaButton(
                text = "Reset",
                onClick = onReset,
                type = KhelaButtonType.Ghost,
                icon = KhelaIcons.RefreshCw,
            )
            KhelaButton(
                text = "Done",
                onClick = onDone,
                type = KhelaButtonType.Primary,
                icon = KhelaIcons.Check,
            )
        }

        // Bottom-centred floating Inspector panel (300 dp wide, 24 dp from bottom)
        val inspectorShape = RoundedCornerShape(KhelaRadius.r16)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = KhelaSpace.s24)
                .width(300.dp)
                .clip(inspectorShape)
                .background(KhelaColors.BgRaised.copy(alpha = 0.94f))
                .border(1.dp, KhelaColors.LineSubtle, inspectorShape)
                .padding(horizontal = KhelaSpace.s16, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
        ) {
            Text(
                text = selectedMeta?.inspectorName ?: "Control",
                style = KhelaType.heading,
                color = KhelaColors.TextPrimary,
            )
            val currentScale = selectedElement?.scale ?: 1f
            KhelaSlider(
                label = "Size",
                valueText = "${(currentScale * 100f).roundToInt()}%",
                value = currentScale,
                onValueChange = onSizeChange,
                valueRange = TouchElementSpec.MIN_ELEMENT_SCALE..TouchElementSpec.MAX_ELEMENT_SCALE,
            )
            KhelaSlider(
                label = "Opacity",
                valueText = "${(layout.opacity * 100f).roundToInt()}%",
                value = layout.opacity,
                onValueChange = onOpacityChange,
                valueRange = 0f..1f,
            )
            InspectorToggleRow(
                label = "Sticky D-pad",
                checked = layout.stickyDpad,
                onCheckedChange = onToggleStickyDpad,
            )
            InspectorToggleRow(
                label = "Slide between buttons",
                checked = layout.slideBetween,
                onCheckedChange = onToggleSlideBetween,
            )
            InspectorToggleRow(
                label = "Haptics",
                checked = layout.haptics,
                onCheckedChange = onToggleHaptics,
            )
            InspectorToggleRow(
                label = "Hide when a gamepad connects",
                checked = layout.hideWithPad,
                onCheckedChange = onToggleHideWithPad,
            )
        }
    }
}

@Composable
private fun InspectorToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onCheckedChange(!checked) },
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = KhelaType.label,
            color = KhelaColors.TextPrimary,
        )
        KhelaToggle(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun SelectionDashedBox(width: Dp, height: Dp) {
    Canvas(modifier = Modifier.size(width, height)) {
        val strokePx = 1.5.dp.toPx()
        val radiusPx = 14.dp.toPx()
        val handleSize = 10.dp.toPx()
        val handleRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        val halfHandle = handleSize / 2f

        drawRoundRect(
            color = KhelaColors.Accent,
            topLeft = Offset(halfHandle, halfHandle),
            size = Size(size.width - handleSize, size.height - handleSize),
            cornerRadius = CornerRadius(radiusPx, radiusPx),
            style = Stroke(
                width = strokePx,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
            ),
        )

        val corners = listOf(
            Offset(0f, 0f),
            Offset(size.width - handleSize, 0f),
            Offset(0f, size.height - handleSize),
            Offset(size.width - handleSize, size.height - handleSize),
        )
        for (c in corners) {
            drawRoundRect(
                color = KhelaColors.Accent,
                topLeft = c,
                size = Size(handleSize, handleSize),
                cornerRadius = handleRadius,
            )
        }
    }
}

@Preview(name = "S07-controls-editor-landscape", widthDp = 960, heightDp = 540, showBackground = true)
@Composable
fun S07ControlsEditorLandscapePreview() {
    val base = DataStoreTouchLayoutStore.defaultTouchLayout(SystemId.SNES)
    val previewLayout = base.copy(
        elements = base.elements
            .filterNot { it.id == "menu" || it.id == "ff" || it.id == "select" || it.id == "start" }
            .map { el ->
                when (el.id) {
                    "l" -> el.copy(cy = 0.21f)
                    "r" -> el.copy(cy = 0.21f)
                    "dpad" -> el.copy(cx = 0.125f, cy = 0.77f, scale = 1.12f)
                    else -> el
                }
            },
        opacity = 0.60f,
    )
    var selected by remember { mutableStateOf("dpad") }
    KhelaTheme {
        TouchEditorScreen(
            layout = previewLayout,
            selectedElementId = selected,
            onSelectElement = { selected = it },
            onMoveElement = { _, _, _ -> },
            onPinchScale = {},
            onSizeChange = {},
            onOpacityChange = {},
            onToggleStickyDpad = {},
            onToggleSlideBetween = {},
            onToggleHaptics = {},
            onToggleHideWithPad = {},
            onReset = {},
            onDone = {},
        )
    }
}
