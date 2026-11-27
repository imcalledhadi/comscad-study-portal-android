package com.comscad.portal.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.comscad.portal.ui.theme.Blue

data class PickerOption(val value: String, val label: String, val sublabel: String = "", val aliases: List<String> = emptyList())

/** Website: SearchableSelect.jsx – tap to open a searchable list. */
@Composable
fun PickerField(
    label: String,
    placeholder: String,
    options: List<PickerOption>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }
    val current = options.firstOrNull { it.value == selected }
    Box(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = current?.label ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            placeholder = { Text(placeholder, fontSize = 13.sp) },
            supportingText = if (current != null && current.sublabel.isNotBlank()) {
                { Text(current.sublabel, fontSize = 11.sp) }
            } else null,
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, null) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        // Transparent click catcher over the read-only field
        Box(Modifier.matchParentSize().clickable { showDialog = true })
    }
    if (showDialog) {
        SearchPickerDialog(title = label, placeholder = placeholder, options = options, selected = selected, onDismiss = { showDialog = false }) {
            onSelect(it)
            showDialog = false
        }
    }
}

@Composable
fun SearchPickerDialog(
    title: String,
    placeholder: String,
    options: List<PickerOption>,
    selected: String?,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit
) {
    var q by remember { mutableStateOf("") }
    val needle = q.trim().lowercase()
    val filtered = remember(options, needle) {
        if (needle.isEmpty()) options else options.filter {
            it.label.lowercase().contains(needle) || it.sublabel.lowercase().contains(needle) ||
                it.aliases.any { a -> a.lowercase().contains(needle) }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                SearchInput(q, { q = it }, placeholder)
                LazyColumn(Modifier.heightIn(max = 420.dp).padding(top = 8.dp)) {
                    if (filtered.isEmpty()) item(contentType = "empty") { Text("No matches", modifier = Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    items(filtered, key = { it.value }, contentType = { "picker_option" }) { o ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onPick(o.value) }.padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(o.label, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                if (o.sublabel.isNotBlank()) Text(o.sublabel, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (o.value == selected) Icon(Icons.Filled.Check, null, tint = Blue)
                        }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

/** Simple read-only dropdown (HTML <select>). Options are (value, label). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DropdownField(
    label: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }, modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = options.firstOrNull { it.first == selected }?.second ?: selected,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (value, text) ->
                DropdownMenuItem(text = { Text(text) }, onClick = { onSelect(value); expanded = false })
            }
        }
    }
}
