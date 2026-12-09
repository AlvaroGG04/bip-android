package com.alvarogg.bip.feature.arrivals

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.alvarogg.bip.core.designsystem.component.BipMessage
import com.alvarogg.bip.core.designsystem.component.BipTopAppBar
import com.alvarogg.bip.core.designsystem.icon.BipIcons
import com.alvarogg.bip.core.designsystem.theme.BipTheme

// Placeholder screen: the real UI arrives in its roadmap step.
@Composable
internal fun ArrivalsScreen(modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        topBar = { BipTopAppBar(title = stringResource(R.string.feature_arrivals_title)) },
    ) { innerPadding ->
        BipMessage(
            title = stringResource(R.string.feature_arrivals_placeholder_title),
            body = stringResource(R.string.feature_arrivals_placeholder_body),
            icon = painterResource(BipIcons.BusOutlined),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        )
    }
}

@Preview
@Composable
private fun ArrivalsScreenPreview() {
    BipTheme {
        ArrivalsScreen()
    }
}
