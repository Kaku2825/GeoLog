package com.geolog.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.geolog.app.data.FieldDefinition
import com.geolog.app.data.FieldType
import com.geolog.app.ui.theme.GeoColors
import com.geolog.app.ui.theme.MonoStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DynamicFieldInput(
    field: FieldDefinition,
    value: String,
    staffList: List<String>,
    onValueChange: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(bottom = 4.dp)
        ) {
            Text(
                text = field.label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = GeoColors.Ink
            )
            if (field.required) {
                Text("*", fontSize = 12.sp, color = GeoColors.Accent, fontWeight = FontWeight.Bold)
            }
            if (field.isLiveEnabled()) {
                Text("●", fontSize = 8.sp, color = GeoColors.Accent)
            }
            if (field.unit.isNotBlank()) {
                Text(
                    text = "(${field.unit})",
                    fontSize = 11.sp,
                    color = GeoColors.InkMuted
                )
            }
        }

        when (field.type) {
            FieldType.TEXT, FieldType.AUTO_NUMBER, FieldType.DATETIME,
            FieldType.LOCATION, FieldType.AZIMUTH, FieldType.CONTACT, FieldType.NOTE_TAG -> {
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = MonoStyle.copy(fontSize = 13.sp, color = GeoColors.Ink),
                    colors = fieldTextColors(),
                    shape = RoundedCornerShape(6.dp)
                )
            }

            FieldType.LONG_TEXT -> {
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = MonoStyle.copy(fontSize = 13.sp, color = GeoColors.Ink),
                    colors = fieldTextColors(),
                    shape = RoundedCornerShape(6.dp)
                )
            }

            FieldType.NUMBER -> {
                val num = value.toDoubleOrNull() ?: 0.0
                val prec = field.precision.coerceIn(0, 4)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, GeoColors.Border),
                        color = GeoColors.Canvas
                    ) {
                        IconButton(
                            onClick = { onValueChange(formatNumber(num - field.step, prec)) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "减", tint = GeoColors.Ink)
                        }
                    }
                    OutlinedTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        textStyle = MonoStyle.copy(fontSize = 13.sp, color = GeoColors.Ink),
                        colors = fieldTextColors(),
                        shape = RoundedCornerShape(6.dp)
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, GeoColors.Border),
                        color = GeoColors.Canvas
                    ) {
                        IconButton(
                            onClick = { onValueChange(formatNumber(num + field.step, prec)) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "加", tint = GeoColors.Ink)
                        }
                    }
                }
            }

            FieldType.SINGLE_SELECT -> {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    field.options.forEach { opt ->
                        val selected = value == opt
                        val pillColor = GeoColors.parseHexColor(field.optionColors[opt], GeoColors.Ink)
                        FilterChip(
                            selected = selected,
                            onClick = { onValueChange(if (selected) "" else opt) },
                            leadingIcon = if (!selected) {
                                {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(pillColor)
                                    )
                                }
                            } else null,
                            label = { Text(opt, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = pillColor,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }

            FieldType.MULTI_SELECT -> {
                val chosen = value.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    field.options.forEach { opt ->
                        val selected = chosen.contains(opt)
                        val pillColor = GeoColors.parseHexColor(field.optionColors[opt], GeoColors.Accent)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                val next = if (selected) chosen - opt else chosen + opt
                                onValueChange(next.joinToString(", "))
                            },
                            leadingIcon = if (!selected) {
                                {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(pillColor)
                                    )
                                }
                            } else null,
                            label = { Text(opt, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = pillColor,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }

            FieldType.PERSON -> {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    staffList.forEach { person ->
                        val selected = value == person
                        FilterChip(
                            selected = selected,
                            onClick = { onValueChange(person) },
                            label = { Text(person, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GeoColors.Ink,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }

            FieldType.CHECKBOX -> {
                val checked = value == "true" || value == "是"
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GeoColors.Canvas, RoundedCornerShape(6.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(if (checked) "是" else "否", fontSize = 13.sp, color = GeoColors.Ink)
                    Switch(
                        checked = checked,
                        onCheckedChange = { onValueChange(if (it) "是" else "否") },
                        colors = SwitchDefaults.colors(checkedTrackColor = GeoColors.Accent)
                    )
                }
            }

            FieldType.RATING -> {
                val maxStars = field.maxRating.coerceIn(3, 10)
                val score = value.toIntOrNull() ?: 0
                val starSize = if (maxStars > 5) 24.dp else 30.dp
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        (1..maxStars).forEach { idx ->
                            Icon(
                                imageVector = if (idx <= score) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = "$idx",
                                tint = if (idx <= score) GeoColors.Accent else GeoColors.InkMuted,
                                modifier = Modifier
                                    .size(starSize)
                                    .clickable { onValueChange(idx.toString()) }
                                    .padding(2.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "$score / $maxStars",
                        style = MonoStyle.copy(fontSize = 12.sp, color = GeoColors.InkMuted)
                    )
                }
            }

            FieldType.PROGRESS -> {
                val pct = (value.replace("%", "").toFloatOrNull() ?: 0f).coerceIn(0f, 100f)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Slider(
                        value = pct,
                        onValueChange = { onValueChange("${it.toInt()}%") },
                        valueRange = 0f..100f,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = GeoColors.Accent,
                            activeTrackColor = GeoColors.Accent
                        )
                    )
                    Text(
                        text = "${pct.toInt()}%",
                        style = MonoStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.width(42.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun fieldTextColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = GeoColors.Ink,
    unfocusedBorderColor = GeoColors.Border,
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White
)

private fun formatNumber(v: Double, precision: Int): String {
    return if (precision <= 0 && v % 1.0 == 0.0) {
        v.toLong().toString()
    } else {
        String.format(Locale.US, "%.${precision.coerceAtLeast(0)}f", v)
    }
}
