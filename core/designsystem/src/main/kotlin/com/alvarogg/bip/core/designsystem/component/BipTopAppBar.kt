package com.alvarogg.bip.core.designsystem.component

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.alvarogg.bip.core.designsystem.theme.BipTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BipTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    TopAppBar(
        title = { Text(text = title, modifier = Modifier.semantics { heading() }) },
        modifier = modifier,
        scrollBehavior = scrollBehavior,
    )
}

@Preview
@Composable
private fun BipTopAppBarPreview() {
    BipTheme {
        BipTopAppBar(title = "Bip")
    }
}
