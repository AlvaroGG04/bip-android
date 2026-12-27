package com.alvarogg.bip.core.designsystem.component

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.alvarogg.bip.core.designsystem.R
import com.alvarogg.bip.core.designsystem.icon.BipIcons
import com.alvarogg.bip.core.designsystem.theme.BipTheme

/** With [onBack] it shows the back arrow: for the screens that are not a tab. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BipTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    TopAppBar(
        title = { Text(text = title, modifier = Modifier.semantics { heading() }) },
        modifier = modifier,
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(
                        painter = painterResource(BipIcons.ArrowBack),
                        contentDescription = stringResource(R.string.core_designsystem_back),
                    )
                }
            }
        },
        actions = actions,
        scrollBehavior = scrollBehavior,
    )
}

@Preview
@Composable
private fun BipTopAppBarPreview() {
    BipTheme {
        BipTopAppBar(title = "Bip", onBack = {})
    }
}
