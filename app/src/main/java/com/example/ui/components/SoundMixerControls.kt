package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AmbientMixLevels
import com.example.model.EqProfile
import com.example.model.MixerPreset

@Composable
fun SoundMixerStudioContent(
    eqProfile: EqProfile,
    mixLevels: AmbientMixLevels,
    onSelectEq: (EqProfile) -> Unit,
    onUpdateMixLevels: (AmbientMixLevels) -> Unit,
    onApplyPreset: (MixerPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Quick Atmosphere Presets
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "พรีเซ็ตบรรยากาศสำเร็จรูป",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(MixerPreset.entries) { preset ->
                val isMatch = preset.levels == mixLevels
                FilterChip(
                    selected = isMatch,
                    onClick = { onApplyPreset(preset) },
                    label = { Text(preset.labelTh) },
                    modifier = Modifier.testTag("mixer_preset_${preset.name}"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondary,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    border = null
                )
            }
        }

        // EQ Profile
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = stringResource(R.string.eq_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(EqProfile.entries) { profile ->
                val selected = profile == eqProfile
                FilterChip(
                    selected = selected,
                    onClick = { onSelectEq(profile) },
                    label = { Text(profile.labelTh) },
                    modifier = Modifier.testTag("eq_profile_${profile.name}"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    border = null
                )
            }
        }

        // Multi-Layer Sliders
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = stringResource(R.string.ambient_mixer_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        MixerChannelSlider(
            icon = Icons.Rounded.MusicNote,
            label = "เสียงดนตรีหลัก",
            value = mixLevels.musicVolume,
            accentColor = MaterialTheme.colorScheme.primary,
            onValueChange = { onUpdateMixLevels(mixLevels.copy(musicVolume = it)) },
            testTag = "mixer_slider_music"
        )
        MixerChannelSlider(
            icon = Icons.Rounded.WaterDrop,
            label = "ฝนตกปรอย ๆ",
            value = mixLevels.rainVolume,
            accentColor = MaterialTheme.colorScheme.tertiary,
            onValueChange = { onUpdateMixLevels(mixLevels.copy(rainVolume = it)) },
            testTag = "mixer_slider_rain"
        )
        MixerChannelSlider(
            icon = Icons.Rounded.Album,
            label = "เสียงแผ่นไวนิล",
            value = mixLevels.vinylVolume,
            accentColor = MaterialTheme.colorScheme.secondary,
            onValueChange = { onUpdateMixLevels(mixLevels.copy(vinylVolume = it)) },
            testTag = "mixer_slider_vinyl"
        )
        MixerChannelSlider(
            icon = Icons.Rounded.Waves,
            label = "คลื่นทะเล",
            value = mixLevels.oceanVolume,
            accentColor = MaterialTheme.colorScheme.tertiary,
            onValueChange = { onUpdateMixLevels(mixLevels.copy(oceanVolume = it)) },
            testTag = "mixer_slider_ocean"
        )
        MixerChannelSlider(
            icon = Icons.Rounded.LocalFireDepartment,
            label = "กองไฟยามค่ำ",
            value = mixLevels.fireplaceVolume,
            accentColor = MaterialTheme.colorScheme.secondary,
            onValueChange = { onUpdateMixLevels(mixLevels.copy(fireplaceVolume = it)) },
            testTag = "mixer_slider_fire"
        )

        // Focus Alpha Pulse Switch
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Psychology,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "คลื่นสมาธิ Alpha (10 Hz)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "เพิ่มความนุ่มลึกช่วยดึงสมาธิระหว่างอ่านหนังสือ",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = mixLevels.alphaFocusPulse,
                    onCheckedChange = { enabled ->
                        onUpdateMixLevels(mixLevels.copy(alphaFocusPulse = enabled))
                    },
                    modifier = Modifier.testTag("mixer_alpha_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
        }
    }
}

@Composable
private fun MixerChannelSlider(
    icon: ImageVector,
    label: String,
    value: Float,
    accentColor: Color,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (value > 0.02f) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "${(value * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = if (value > 0.02f) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Slider(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.testTag(testTag),
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        )
    }
}
