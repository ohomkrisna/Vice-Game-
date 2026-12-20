package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.GameEngine
import com.example.game.HudSnapshot
import com.example.ui.theme.ViceAqua
import com.example.ui.theme.ViceBorder
import com.example.ui.theme.ViceCoral
import com.example.ui.theme.ViceGlass
import com.example.ui.theme.ViceGold
import com.example.ui.theme.ViceObsidian
import com.example.ui.theme.ViceSunsetOrange
import com.example.ui.theme.ViceWhite
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun TouchControlsOverlay(
    hud: HudSnapshot,
    engine: GameEngine,
    onToggleSlowMo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Camera orbit drag layer underneath buttons
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        engine.addCameraDrag(dragAmount.x, dragAmount.y)
                    }
                }
        )

        // LEFT CLUSTER
        if (hud.inVehicle) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 132.dp, bottom = 14.dp),
            ) {
                HoldButton(
                    modifier = Modifier.size(66.dp),
                    tag = "btn_steer_left",
                    description = "Steer left",
                    onStateChange = { engine.steerLeft = it },
                ) { pressed ->
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = if (pressed) ViceObsidian else ViceWhite, modifier = Modifier.size(38.dp))
                }
                HoldButton(
                    modifier = Modifier.size(66.dp),
                    tag = "btn_steer_right",
                    description = "Steer right",
                    onStateChange = { engine.steerRight = it },
                ) { pressed ->
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = if (pressed) ViceObsidian else ViceWhite, modifier = Modifier.size(38.dp))
                }
            }
        } else {
            VirtualJoystick(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 134.dp, bottom = 12.dp),
                onMove = { x, y ->
                    engine.joyX = x
                    engine.joyY = y
                },
            )
        }

        // RIGHT CLUSTER
        if (hud.inVehicle) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 14.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = if (hud.slowMoActive) ViceAqua else ViceGlass,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (hud.slowMoActive) ViceWhite else ViceAqua.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable { onToggleSlowMo() }
                            .testTag("btn_slowmo_veh"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(Icons.Filled.SlowMotionVideo, contentDescription = "Bullet time slow motion", tint = if (hud.slowMoActive) ViceObsidian else ViceAqua, modifier = Modifier.size(18.dp))
                            Text("${(hud.focusEnergy * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = if (hud.slowMoActive) ViceObsidian else ViceAqua)
                        }
                    }

                    Surface(
                        color = if (hud.dashCooldownNorm >= 0.99f) ViceGold else ViceGlass,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ViceGold.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable { engine.dashQueued = true }
                            .testTag("btn_emp_surge"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(Icons.Filled.FlashOn, contentDescription = "EMP shockwave surge", tint = if (hud.dashCooldownNorm >= 0.99f) ViceObsidian else ViceGold, modifier = Modifier.size(18.dp))
                            Text("EMP", style = MaterialTheme.typography.labelLarge, color = if (hud.dashCooldownNorm >= 0.99f) ViceObsidian else ViceWhite)
                        }
                    }

                    Surface(
                        color = ViceGlass,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ViceCoral.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable { engine.enterExitQueued = true }
                            .testTag("btn_exit_vehicle"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = ViceCoral, modifier = Modifier.size(18.dp))
                            Text("EXIT", style = MaterialTheme.typography.labelLarge, color = ViceWhite)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                    HoldButton(
                        modifier = Modifier.height(60.dp).width(68.dp),
                        activeColor = ViceGold,
                        tag = "btn_drift",
                        description = "Handbrake drift",
                        onStateChange = { engine.driftPressed = it },
                    ) { pressed ->
                        Text("DRIFT", style = MaterialTheme.typography.labelLarge, color = if (pressed) ViceObsidian else ViceGold)
                    }

                    HoldButton(
                        modifier = Modifier.height(68.dp).width(64.dp),
                        activeColor = ViceAqua,
                        tag = "btn_nos",
                        description = "Nitrous boost",
                        onStateChange = { engine.nosPressed = it },
                    ) { pressed ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = if (pressed) ViceObsidian else ViceAqua, modifier = Modifier.size(20.dp))
                            Text("NOS", style = MaterialTheme.typography.labelSmall, color = if (pressed) ViceObsidian else ViceAqua)
                        }
                    }

                    HoldButton(
                        modifier = Modifier.height(74.dp).width(60.dp),
                        activeColor = ViceCoral,
                        tag = "btn_brake",
                        description = "Brake and reverse",
                        onStateChange = { engine.brakePressed = it },
                    ) { pressed ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = if (pressed) ViceObsidian else ViceCoral)
                            Text("BRK", style = MaterialTheme.typography.labelSmall, color = if (pressed) ViceObsidian else ViceWhite)
                        }
                    }

                    HoldButton(
                        modifier = Modifier.height(98.dp).width(70.dp),
                        activeColor = ViceAqua,
                        tag = "btn_gas",
                        description = "Accelerate gas pedal",
                        onStateChange = { engine.gasPressed = it },
                    ) { pressed ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = null, tint = if (pressed) ViceObsidian else ViceAqua, modifier = Modifier.size(28.dp))
                            Text("GAS", style = MaterialTheme.typography.labelLarge, color = if (pressed) ViceObsidian else ViceWhite)
                        }
                    }
                }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 14.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (hud.nearVehicleName != null) {
                        Surface(
                            color = ViceSunsetOrange,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.5.dp, ViceGold),
                            modifier = Modifier
                                .height(48.dp)
                                .clickable { engine.enterExitQueued = true }
                                .testTag("btn_enter_vehicle"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = ViceObsidian, modifier = Modifier.size(20.dp))
                                Text("ENTER ${hud.nearVehicleName.uppercase()}", style = MaterialTheme.typography.labelLarge, color = ViceObsidian)
                            }
                        }
                    }
                    Surface(
                        color = if (hud.slowMoActive) ViceAqua else ViceGlass,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ViceAqua.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable { onToggleSlowMo() }
                            .testTag("btn_slowmo_foot"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(Icons.Filled.SlowMotionVideo, contentDescription = "Toggle Bullet-Time", tint = if (hud.slowMoActive) ViceObsidian else ViceAqua, modifier = Modifier.size(18.dp))
                            Text("FOCUS", style = MaterialTheme.typography.labelSmall, color = if (hud.slowMoActive) ViceObsidian else ViceAqua)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                    Surface(
                        color = if (hud.dashCooldownNorm >= 0.99f) ViceGold else ViceGlass,
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, ViceGold.copy(alpha = 0.8f)),
                        modifier = Modifier
                            .size(54.dp)
                            .clickable { engine.dashQueued = true }
                            .testTag("btn_dash"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("DASH", style = MaterialTheme.typography.labelSmall, color = if (hud.dashCooldownNorm >= 0.99f) ViceObsidian else ViceGold)
                        }
                    }

                    HoldButton(
                        modifier = Modifier.size(54.dp),
                        activeColor = ViceGold,
                        tag = "btn_sprint",
                        description = "Sprint run",
                        onStateChange = { engine.sprintPressed = it },
                    ) { pressed ->
                        Text("RUN", style = MaterialTheme.typography.labelSmall, color = if (pressed) ViceObsidian else ViceWhite)
                    }

                    Surface(
                        color = ViceGlass,
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, ViceBorder),
                        modifier = Modifier
                            .size(54.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { engine.jumpQueued = true }
                            .testTag("btn_jump"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("JUMP", style = MaterialTheme.typography.labelSmall, color = ViceWhite)
                        }
                    }

                    HoldButton(
                        modifier = Modifier.size(72.dp),
                        activeColor = ViceCoral,
                        tag = "btn_fire",
                        description = "Fire weapon",
                        onStateChange = { engine.firePressed = it },
                    ) { pressed ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.GpsFixed, contentDescription = null, tint = if (pressed) ViceObsidian else ViceCoral, modifier = Modifier.size(24.dp))
                            Text("FIRE", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = if (pressed) ViceObsidian else ViceWhite)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HoldButton(
    modifier: Modifier,
    tag: String,
    description: String,
    activeColor: Color = ViceAqua,
    onStateChange: (Boolean) -> Unit,
    content: @Composable (pressed: Boolean) -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (pressed) activeColor else ViceGlass)
            .border(1.5.dp, if (pressed) ViceWhite else ViceBorder, RoundedCornerShape(16.dp))
            .semantics { contentDescription = description }
            .testTag(tag)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val anyDown = event.changes.any { it.pressed }
                        if (anyDown != pressed) {
                            pressed = anyDown
                            onStateChange(anyDown)
                        }
                    }
                }
            },
    ) {
        content(pressed)
    }
}

@Composable
private fun VirtualJoystick(
    modifier: Modifier = Modifier,
    onMove: (x: Float, y: Float) -> Unit,
) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    val maxR = 44f
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(106.dp)
            .clip(CircleShape)
            .background(Color(0x66110E22))
            .border(1.5.dp, Color(0x44FFFFFF), CircleShape)
            .testTag("virtual_joystick")
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = { knob = Offset.Zero; onMove(0f, 0f) },
                    onDragCancel = { knob = Offset.Zero; onMove(0f, 0f) },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val next = knob + dragAmount
                        val d = hypot(next.x, next.y)
                        knob = if (d > maxR) next * (maxR / d) else next
                        onMove((knob.x / maxR).coerceIn(-1f, 1f), (knob.y / maxR).coerceIn(-1f, 1f))
                    }
                )
            },
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(knob.x.roundToInt(), knob.y.roundToInt()) }
                .size(44.dp)
                .clip(CircleShape)
                .background(ViceAqua.copy(alpha = 0.78f))
                .border(2.dp, ViceWhite, CircleShape)
        )
    }
}
