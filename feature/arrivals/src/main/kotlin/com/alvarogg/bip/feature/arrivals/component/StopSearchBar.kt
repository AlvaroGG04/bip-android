package com.alvarogg.bip.feature.arrivals.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.alvarogg.bip.feature.arrivals.R

/**
 * Stop number field and search button. The text being typed lives here (and survives rotation);
 * only a submitted search reaches the ViewModel, so typing never waits for a state round trip.
 */
@Composable
internal fun StopSearchBar(
    initialQuery: String,
    onSearch: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable(initialQuery) { mutableStateOf(initialQuery) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val submit = {
        if (query.isNotEmpty()) {
            onSearch(query)
            keyboardController?.hide()
            focusManager.clearFocus()
        }
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = query,
            // EMT stop numbers are digits only.
            onValueChange = { input -> query = input.filter(Char::isDigit).take(MAX_STOP_ID_LENGTH) },
            modifier = Modifier.weight(1f),
            label = { Text(stringResource(R.string.feature_arrivals_search_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { submit() }),
        )
        Button(onClick = submit, enabled = query.isNotEmpty()) {
            Text(stringResource(R.string.feature_arrivals_search_action))
        }
    }
}

private const val MAX_STOP_ID_LENGTH = 5
