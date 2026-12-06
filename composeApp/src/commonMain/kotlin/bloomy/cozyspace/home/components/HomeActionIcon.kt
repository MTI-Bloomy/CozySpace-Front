package bloomy.cozyspace.home.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bloomy.cozyspace.theme.DarkGreen
import bloomy.cozyspace.theme.RewardBadgeGreen
import bloomy.cozyspace.theme.RewardBadgeGreenHighlight
import bloomy.cozyspace.theme.WhiteBackground

@Composable
fun HomeActionIcon(
    painter: androidx.compose.ui.graphics.painter.Painter,
    contentDescription: String,
    count: Int,
    isBlinking: Boolean,
) {
    val badgeColor by animateColorAsState(
        targetValue = if (isBlinking) RewardBadgeGreenHighlight else RewardBadgeGreen,
        label = "Notification badge color",
    )

    Box(
        modifier = Modifier.size(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painter,
            contentDescription = contentDescription,
            tint = WhiteBackground,
        )
        if (count > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 9.dp, y = (-8).dp)
                    .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                    .background(badgeColor, CircleShape)
                    .padding(horizontal = 4.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (count > 99) "99+" else count.toString(),
                    color = DarkGreen,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}
