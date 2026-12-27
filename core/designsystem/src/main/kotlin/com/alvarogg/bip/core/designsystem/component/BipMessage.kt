package com.alvarogg.bip.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.alvarogg.bip.core.designsystem.icon.BipIcons
import com.alvarogg.bip.core.designsystem.theme.BipTheme

/**
 * Centred icon + title + body, with an optional action. Used for empty, error and
 * "not available" states so every screen explains itself the same way.
 *
 * @param fillsScreen True when the message is all there is: it fills [modifier]'s space and scrolls
 * if it does not fit (large text, landscape). False inside a list, which already scrolls.
 */
@Composable
fun BipMessage(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    fillsScreen: Boolean = false,
    action: (@Composable () -> Unit)? = null,
) {
    val container = if (fillsScreen) {
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    } else {
        modifier
    }
    Column(
        modifier = container.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(
                painter = icon,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(16.dp))
        }
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (action != null) {
            Spacer(Modifier.height(24.dp))
            action()
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun BipMessagePreview() {
    BipTheme {
        Surface {
            BipMessage(
                title = "No favourite stops yet",
                body = "Tap the star on a stop to keep it here, even offline.",
                icon = painterResource(BipIcons.StarOutlined),
                action = { Button(onClick = {}) { Text("Find stops") } },
            )
        }
    }
}
