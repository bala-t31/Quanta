package app.quanta.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.quanta.R
import app.quanta.service.Notifications
import app.quanta.ui.components.AppIconBadge
import app.quanta.ui.components.glassSurface
import app.quanta.ui.components.pressable
import app.quanta.ui.theme.Q
import app.quanta.ui.theme.QType
import app.quanta.update.AppUpdate
import app.quanta.util.rememberHaptics

/** Glass pop-up shown when the app opens and a new version is available. */
@Composable
fun UpdateDialog(update: AppUpdate, onUpdate: () -> Unit, onLater: () -> Unit) {
    val c = Q.colors
    val haptics = rememberHaptics()
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onLater),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .padding(28.dp)
                .fillMaxWidth()
                .glassSurface(RoundedCornerShape(32.dp))
                .background(c.card.copy(alpha = 0.6f))
                .clickable(remember { MutableInteractionSource() }, indication = null) { }
                .padding(26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppIconBadge(72.dp)
            Spacer(Modifier.height(18.dp))
            Text("Quanta ${update.version} is here", style = QType.title, color = c.textPrimary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(
                Notifications.releaseSummary(update),
                style = QType.caption, color = c.textSecondary, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(22.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .pressable(onPress = { haptics.confirm() }, onClick = onUpdate)
                    .clip(CircleShape)
                    .background(c.accent)
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Update now", style = QType.bodyStrong, color = c.onAccent)
            }
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .pressable(onPress = { haptics.tick() }, onClick = onLater)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Later", style = QType.bodyStrong, color = c.textSecondary)
            }
        }
    }
}
