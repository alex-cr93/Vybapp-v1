package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.CountryDialCode
import com.example.core.CountryPhoneHelper
import com.example.ui.theme.LocalVybColors
import com.example.ui.theme.VybMonoTabularStyle

@Composable
fun InternationalPhoneInputField(
    selectedCountry: CountryDialCode,
    localDigits: String,
    onSelectCountry: (CountryDialCode) -> Unit,
    onLocalDigitsChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    inputTestTag: String = "phone_input",
    pickerTestTag: String = "country_code_picker_button",
    optional: Boolean = false,
    imeAction: ImeAction = ImeAction.Done,
    onImeDone: () -> Unit = {}
) {
    val vybColors = LocalVybColors.current
    val crMask = remember { CostaRicaPhoneVisualTransformation() }
    var showCountryDialog by remember { mutableStateOf(false) }

    val isEmpty = localDigits.isEmpty()
    val isValid = if (optional && isEmpty) {
        true
    } else {
        CountryPhoneHelper.buildE164(selectedCountry, localDigits) != null
    }
    val showError = !isEmpty && !isValid

    val rangeHint = if (selectedCountry.minLocalDigits == selectedCountry.maxLocalDigits) {
        "${selectedCountry.minLocalDigits} dígitos"
    } else {
        "${selectedCountry.minLocalDigits} a ${selectedCountry.maxLocalDigits} dígitos"
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Country code selector pill (48.dp+ touch target)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = vybColors.glassSurface,
                border = BorderStroke(1.dp, vybColors.hairlineBorder),
                modifier = Modifier
                    .padding(top = 8.dp)
                    .height(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showCountryDialog = true }
                    .testTag(pickerTestTag)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = selectedCountry.flag,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = selectedCountry.dialCode,
                        style = VybMonoTabularStyle,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Cambiar código de país",
                        tint = vybColors.secondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            OutlinedTextField(
                value = localDigits,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() }.take(selectedCountry.maxLocalDigits)
                    onLocalDigitsChange(filtered)
                },
                label = {
                    Text(
                        text = label,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                placeholder = {
                    Text(
                        text = selectedCountry.placeholder,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(Icons.Filled.PhoneAndroid, contentDescription = "Teléfono")
                },
                visualTransformation = if (selectedCountry.iso == "CR") crMask else VisualTransformation.None,
                isError = showError,
                supportingText = {
                    Text(
                        text = when {
                            showError -> "${selectedCountry.name} (${selectedCountry.dialCode}): ingresa $rangeHint"
                            optional -> "${selectedCountry.name} (${selectedCountry.dialCode}) · $rangeHint"
                            else -> "${selectedCountry.name} (${selectedCountry.dialCode}) · $rangeHint"
                        },
                        color = if (showError) MaterialTheme.colorScheme.error else vybColors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = imeAction
                ),
                keyboardActions = KeyboardActions(onDone = { onImeDone() }),
                singleLine = true,
                textStyle = VybMonoTabularStyle,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag(inputTestTag)
            )
        }
    }

    if (showCountryDialog) {
        var searchQuery by remember { mutableStateOf("") }
        val filteredCountries = remember(searchQuery) {
            val q = normalizeSearchText(searchQuery)
            if (q.isEmpty()) {
                CountryPhoneHelper.COUNTRIES
            } else {
                CountryPhoneHelper.COUNTRIES.filter { c ->
                    normalizeSearchText(c.name).contains(q) ||
                        c.dialCode.contains(q) ||
                        c.iso.lowercase().contains(q)
                }
            }
        }

        VybGlassAlertDialog(
            onDismissRequest = { showCountryDialog = false },
            title = { Text("Código de país") },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it.take(40) },
                        placeholder = { Text("Buscar país o código (+506, +52...)") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("country_picker_search_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(filteredCountries, key = { it.iso }) { country ->
                            val isSelected = country.iso == selectedCountry.iso
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.01f)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onSelectCountry(country)
                                        showCountryDialog = false
                                    }
                                    .testTag("country_option_${country.iso}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = country.flag,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = country.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = country.dialCode,
                                        style = VybMonoTabularStyle,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else vybColors.secondaryText
                                    )
                                    if (isSelected) {
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "Seleccionado",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCountryDialog = false }) {
                    Text("Cerrar")
                }
            }
        )
    }
}

private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")

private fun normalizeSearchText(raw: String): String {
    val decomposed = java.text.Normalizer.normalize(raw.trim(), java.text.Normalizer.Form.NFD)
    return DIACRITICS_REGEX.replace(decomposed, "").lowercase()
}

