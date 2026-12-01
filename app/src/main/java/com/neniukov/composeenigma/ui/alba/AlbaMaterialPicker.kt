package com.neniukov.composeenigma.ui.alba

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neniukov.composeenigma.R
import com.neniukov.composeenigma.ui.theme.AlbaColors as C

@Composable
internal fun AlbaMaterialPicker(
    selected: AlbaMaterial,
    fabric: AlbaFabric,
    onSelect: (AlbaMaterial) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.alba_material_heading),
            color = C.Ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AlbaMaterial.entries.forEach { material ->
                val isSelected = material == selected
                val fill = animateColorAsState(if (isSelected) C.Sand else C.Paper, label = "Material card fill")
                val shape = RoundedCornerShape(14.dp)
                Column(
                    Modifier.weight(1f)
                        .heightIn(min = 66.dp)
                        .clip(shape)
                        .drawBehind { drawRect(fill.value) }
                        .border(1.dp, if (isSelected) C.Moss else C.Line, shape)
                        .selectable(selected = isSelected, role = Role.RadioButton) {
                            if (!isSelected) {
                                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                onSelect(material)
                            }
                        }
                        .padding(horizontal = 5.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AlbaFabricTexture(fabric, material, Modifier.size(28.dp).clip(RoundedCornerShape(7.dp)))
                    Text(
                        stringResource(material.label),
                        color = C.Ink,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
