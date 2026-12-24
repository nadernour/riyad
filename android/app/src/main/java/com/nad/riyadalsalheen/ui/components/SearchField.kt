package com.nad.riyadalsalheen.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.intl.LocaleList
import com.nad.riyadalsalheen.R

/** A box to type a search in, with an X that empties it. It starts with [text], the cursor after it. */
@Composable
fun SearchField(text: String, hint: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    var field by remember { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }
    fun change(new: TextFieldValue) {
        val typed = new.text != field.text
        field = new
        if (typed) onChange(new.text)
    }
    OutlinedTextField(
        value = field,
        onValueChange = ::change,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(hint, style = MaterialTheme.typography.bodyLarge, maxLines = 1) },
        leadingIcon = {
            Icon(ImageVector.vectorResource(R.drawable.ic_search_24), contentDescription = null)
        },
        trailingIcon = {
            if (field.text.isNotEmpty()) {
                IconButton(onClick = { change(TextFieldValue()) }) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_clear_24),
                        contentDescription = stringResource(R.string.common_clear)
                    )
                }
            }
        },
        singleLine = true,
        shape = CircleShape,
        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant),
        textStyle = MaterialTheme.typography.bodyLarge,
        keyboardOptions = KeyboardOptions(hintLocales = LocaleList("ar"))
    )
}
