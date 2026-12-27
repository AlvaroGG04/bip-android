package com.alvarogg.bip.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alvarogg.bip.R
import com.alvarogg.bip.core.designsystem.icon.BipIcons

/** "More options" in the top bar of every tab: what is not about buses. */
@Composable
internal fun BipOverflowMenu(onOpenNfc: () -> Unit) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    Box {
        IconButton(onClick = { isOpen = true }) {
            Icon(
                painter = painterResource(BipIcons.MoreVert),
                contentDescription = stringResource(R.string.menu_more),
            )
        }
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            DropdownMenuItem(
                text = {
                    Column(Modifier.padding(vertical = 8.dp)) {
                        Text(stringResource(R.string.menu_nfc))
                        Text(
                            text = stringResource(R.string.menu_nfc_description),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                leadingIcon = { Icon(painterResource(BipIcons.Nfc), contentDescription = null) },
                onClick = {
                    isOpen = false
                    onOpenNfc()
                },
            )
        }
    }
}
