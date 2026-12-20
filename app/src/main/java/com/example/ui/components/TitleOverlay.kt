package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.TimeOfDay
import com.example.game.WeatherType
import com.example.ui.theme.ViceAqua
import com.example.ui.theme.ViceBorder
import com.example.ui.theme.ViceCoral
import com.example.ui.theme.ViceGlass
import com.example.ui.theme.ViceGold
import com.example.ui.theme.ViceObsidian
import com.example.ui.theme.ViceSunsetOrange
import com.example.ui.theme.ViceWhite

@Composable
fun TitleOverlay(
    currentTime: TimeOfDay,
    currentWeather: WeatherType,
    radioOn: Boolean,
    cash: Int,
    onPlay: () -> Unit,
    onSelectTime: (TimeOfDay) -> Unit,
    onCycleWeather: () -> Unit,
    onToggleRadio: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0x280B0A16), Color(0x060B0A16), Color(0x990B0A16))
                )
            )
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 18.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = ViceGlass,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, ViceBorder),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(modifier = Modifier.size(8.dp).background(ViceAqua, RoundedCornerShape(4.dp)))
                    Text("BANK $$cash", style = MaterialTheme.typography.labelSmall, color = ViceGold)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = ViceGlass,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, ViceAqua.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .clickable { onCycleWeather() }
                        .testTag("title_weather_toggle"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = when (currentWeather) {
                                WeatherType.CLEAR -> Icons.Filled.WbSunny
                                WeatherType.COASTAL_FOG -> Icons.Filled.Cloud
                                WeatherType.TROPICAL_RAIN -> Icons.Filled.WaterDrop
                                WeatherType.THUNDERSTORM -> Icons.Filled.Thunderstorm
                            },
                            contentDescription = "Cycle weather",
                            tint = ViceAqua,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(currentWeather.displayName.uppercase(), style = MaterialTheme.typography.labelSmall, color = ViceWhite)
                    }
                }

                IconButton(
                    onClick = onToggleRadio,
                    modifier = Modifier
                        .background(ViceGlass, RoundedCornerShape(50))
                        .testTag("title_radio_toggle"),
                ) {
                    Icon(
                        imageVector = if (radioOn) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
                        contentDescription = "Toggle radio audio",
                        tint = if (radioOn) ViceAqua else ViceWhite.copy(alpha = 0.6f),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(),
        ) {
            Text(
                text = "NEXT-GEN OPEN WORLD • OCEAN DRIVE & MARINA",
                style = MaterialTheme.typography.labelLarge,
                color = ViceAqua,
                letterSpacing = 2.6.sp,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "VICE HORIZON",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 54.sp,
                    lineHeight = 52.sp,
                    brush = Brush.linearGradient(listOf(ViceWhite, ViceGold, ViceCoral)),
                ),
                modifier = Modifier.shadow(12.dp),
            )
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onPlay,
                    colors = ButtonDefaults.buttonColors(containerColor = ViceCoral, contentColor = ViceObsidian),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(56.dp)
                        .testTag("play_button"),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("PLAY NOW", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TimeOfDay.entries.forEach { tod ->
                        val selected = tod == currentTime
                        Surface(
                            color = if (selected) ViceSunsetOrange.copy(alpha = 0.92f) else ViceGlass,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (selected) ViceGold else ViceBorder),
                            modifier = Modifier
                                .clickable { onSelectTime(tod) }
                                .testTag("tod_${tod.name.lowercase()}"),
                        ) {
                            Text(
                                text = tod.displayName.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) ViceObsidian else ViceWhite,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
