package com.alvarogg.bip.feature.favorites

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.alvarogg.bip.core.designsystem.theme.BipTheme
import com.alvarogg.bip.core.model.FavoriteStop
import com.alvarogg.bip.core.model.Stop

private val successState = FavoritesUiState(
    content = FavoritesContent.Success(
        listOf(
            FavoriteStop(Stop("72", "Cibeles-Casa de América"), savedAtMillis = 1),
            FavoriteStop(Stop("161", "Puerta de Alcalá"), savedAtMillis = 2),
        ),
    ),
)

@Composable
private fun FavoritesPreview(uiState: FavoritesUiState) {
    BipTheme {
        FavoritesScreen(
            uiState = uiState,
            onStopClick = {},
            onRemove = {},
            onUndoRemove = {},
            onRemovedShown = {},
            onRetry = {},
        )
    }
}

@Preview(name = "Success")
@Composable
private fun FavoritesSuccessPreview() = FavoritesPreview(successState)

@Preview(name = "Success, dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun FavoritesSuccessDarkPreview() = FavoritesPreview(successState)

@Preview(name = "Empty, Spanish", locale = "es")
@Composable
private fun FavoritesEmptyPreview() = FavoritesPreview(FavoritesUiState(content = FavoritesContent.Empty))

@Preview(name = "Error")
@Composable
private fun FavoritesErrorPreview() = FavoritesPreview(FavoritesUiState(content = FavoritesContent.Error))
