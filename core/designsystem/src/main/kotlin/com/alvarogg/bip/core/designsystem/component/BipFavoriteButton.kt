package com.alvarogg.bip.core.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.alvarogg.bip.core.designsystem.R
import com.alvarogg.bip.core.designsystem.icon.BipIcons
import com.alvarogg.bip.core.designsystem.theme.BipTheme

/** The star that saves a stop: filled when it is a favourite. */
@Composable
fun BipFavoriteButton(
    isFavorite: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconToggleButton(
        checked = isFavorite,
        onCheckedChange = { onToggle() },
        modifier = modifier,
        colors = IconButtonDefaults.iconToggleButtonColors(checkedContentColor = MaterialTheme.colorScheme.primary),
    ) {
        Icon(
            painter = painterResource(if (isFavorite) BipIcons.Star else BipIcons.StarOutlined),
            contentDescription = favoriteActionLabel(isFavorite),
        )
    }
}

/** What the star does now, for screen readers. */
@Composable
fun favoriteActionLabel(isFavorite: Boolean): String = stringResource(
    if (isFavorite) R.string.core_designsystem_favorite_remove else R.string.core_designsystem_favorite_add,
)

@Preview(showBackground = true)
@Composable
private fun BipFavoriteButtonPreview() {
    BipTheme {
        Row {
            BipFavoriteButton(isFavorite = false, onToggle = {})
            BipFavoriteButton(isFavorite = true, onToggle = {})
        }
    }
}
