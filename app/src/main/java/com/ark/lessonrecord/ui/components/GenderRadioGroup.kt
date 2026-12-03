package com.ark.lessonrecord.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

const val MALE = "男"
const val FEMALE = "女"

@Composable
fun GenderRadioGroup(
    selectedGender: String,
    onGenderChange: (String) -> Unit,
    isError: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text("性别*", style = MaterialTheme.typography.bodyMedium)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .height(56.dp)
                    .selectable(
                        selected = selectedGender == MALE,
                        onClick = { onGenderChange(MALE) },
                        role = Role.RadioButton
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = selectedGender == MALE,
                    onClick = null
                )
                Text(MALE, modifier = Modifier.padding(start = 4.dp))
            }

            Spacer(modifier = Modifier.width(24.dp))

            Row(
                modifier = Modifier
                    .height(56.dp)
                    .selectable(
                        selected = selectedGender == FEMALE,
                        onClick = { onGenderChange(FEMALE) },
                        role = Role.RadioButton
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = selectedGender == FEMALE,
                    onClick = null
                )
                Text(FEMALE, modifier = Modifier.padding(start = 4.dp))
            }
        }
    }
}