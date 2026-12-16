package com.example.applemaps.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.applemaps.R
import com.example.applemaps.settings.AppSettings
import com.example.applemaps.settings.ThemeMode
import com.example.applemaps.ui.theme.LocalAppleColors

/** Map styles offered by Settings; values match the Choose-Map picker and ConsumerMapController. */
val SETTINGS_MAP_STYLES = listOf("Standard", "Transit", "Satellite", "Hybrid")

/** Appearance labels offered by Settings, mapped 1:1 onto [ThemeMode]. */
val SETTINGS_THEME_LABELS = listOf("System", "Light", "Dark")

private fun ThemeMode.label(): String = when (this) {
    ThemeMode.SYSTEM -> "System"
    ThemeMode.LIGHT -> "Light"
    ThemeMode.DARK -> "Dark"
}

private fun themeFromLabel(label: String): ThemeMode = when (label) {
    "Light" -> ThemeMode.LIGHT
    "Dark" -> ThemeMode.DARK
    else -> ThemeMode.SYSTEM
}

/**
 * Full-width settings sheet in the same visual language as the Choose Map modal:
 * grouped white cards over the traced #F2F2F2 tray, segmented selectors for enumerated
 * choices and switches for booleans. Every edit is emitted as a whole [AppSettings]
 * snapshot so persistence stays in [com.example.applemaps.settings.SettingsStore].
 */
@Composable
fun SettingsSheet(
    settings: AppSettings,
    onUpdate: (AppSettings) -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalAppleColors.current
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
            .background(Color(0xFFF2F2F2))
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 28.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Settings", color = c.glyphDefault, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Box(
                Modifier.size(30.dp).clip(CircleShape).background(Color(0x24000000)).clickable { onClose() },
                contentAlignment = Alignment.Center,
            ) {
                Image(painterResource(R.drawable.ic_xmark), "Close", Modifier.size(12.dp), colorFilter = ColorFilter.tint(c.glyphMuted))
            }
        }
        Spacer(Modifier.height(20.dp))
        SectionLabel("Map Style")
        SegmentedRow(SETTINGS_MAP_STYLES, settings.mapStyle) { onUpdate(settings.copy(mapStyle = it)) }
        Spacer(Modifier.height(16.dp))
        SectionLabel("Appearance")
        SegmentedRow(SETTINGS_THEME_LABELS, settings.theme.label()) { onUpdate(settings.copy(theme = themeFromLabel(it))) }
        Spacer(Modifier.height(16.dp))
        ToggleRow("Traffic", "Show live traffic conditions", settings.traffic) { onUpdate(settings.copy(traffic = it)) }
        Spacer(Modifier.height(10.dp))
        ToggleRow("3D Buildings", "Extruded building shapes on the map", settings.buildings3D) { onUpdate(settings.copy(buildings3D = it)) }
        Spacer(Modifier.height(10.dp))
        ToggleRow("Voice Guidance", "Spoken turn-by-turn directions", settings.voiceGuidance) { onUpdate(settings.copy(voiceGuidance = it)) }
        Spacer(Modifier.height(16.dp))
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White)
                .clickable { onReset() }.padding(16.dp),
        ) {
            Text("Reset to Defaults", color = Color(0xFF007CFF), fontSize = 15.sp)
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        color = LocalAppleColors.current.glyphMuted,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
    )
}

@Composable
private fun SegmentedRow(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0x14000000)).padding(3.dp)) {
        options.forEach { option ->
            val sel = option == selected
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                    .then(if (sel) Modifier.background(Color.White) else Modifier)
                    .clickable { onSelect(option) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    option,
                    color = if (sel) Color(0xFF1D1D1F) else Color(0xFF6E6E73),
                    fontSize = 13.sp,
                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color(0xFF1D1D1F), fontSize = 15.sp)
            Text(subtitle, color = Color(0xFF6E6E73), fontSize = 12.sp)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
