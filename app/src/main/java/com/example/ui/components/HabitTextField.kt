package com.example.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MonoBlack
import com.example.ui.theme.MonoBorder
import com.example.ui.theme.MonoBorderStrong
import com.example.ui.theme.MonoGrayLight
import com.example.ui.theme.MonoGrayMedium
import com.example.ui.theme.MonoWhite

/**
 * Consistent, accessible monochrome OutlinedTextField for all Settings forms and dialogs.
 * Ensures floating labels have crisp contrast, never clip vertically or horizontally,
 * and supporting descriptions wrap naturally within container bounds.
 */
@Composable
fun HabitOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String? = null,
    placeholder: String? = null,
    supportingText: String? = null,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 6,
    testTagName: String? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = if (label != null) 4.dp else 0.dp)
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            readOnly = readOnly,
            label = label?.let {
                {
                    Text(
                        text = it,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            placeholder = placeholder?.let {
                {
                    Text(
                        text = it,
                        fontSize = 13.sp,
                        color = MonoGrayLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            supportingText = supportingText?.let {
                {
                    Text(
                        text = it,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = MonoGrayMedium
                    )
                }
            },
            textStyle = TextStyle(
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = MonoBlack
            ),
            singleLine = singleLine,
            maxLines = maxLines,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MonoBlack,
                unfocusedBorderColor = MonoBorderStrong,
                focusedLabelColor = MonoBlack,
                unfocusedLabelColor = MonoGrayMedium,
                focusedTextColor = MonoBlack,
                unfocusedTextColor = MonoBlack,
                focusedPlaceholderColor = MonoGrayLight,
                unfocusedPlaceholderColor = MonoGrayLight,
                focusedSupportingTextColor = MonoGrayMedium,
                unfocusedSupportingTextColor = MonoGrayMedium,
                focusedContainerColor = MonoWhite,
                unfocusedContainerColor = MonoWhite,
                disabledContainerColor = MonoWhite,
                cursorColor = MonoBlack
            )
        )
    }
}
