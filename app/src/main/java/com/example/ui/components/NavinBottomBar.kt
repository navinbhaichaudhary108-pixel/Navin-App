package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NavinTheme

data class BottomNavItemSpec(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val isProminentCenter: Boolean = false
)

/**
 * Custom 5-item bottom bar with a prominent elevated center icon (Navin AI in Study Mode).
 * Properly respects WindowInsets.navigationBars and guarantees >= 48.dp touch targets.
 */
@Composable
fun NavinBottomBar(
    items: List<BottomNavItemSpec>,
    currentRoute: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val navinColors = NavinTheme.colors

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
        ) {
            Column {
                HorizontalDivider(color = navinColors.cardBorder.copy(alpha = 0.7f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(66.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    items.forEach { spec ->
                        val selected = currentRoute == spec.route
                        if (spec.isProminentCenter) {
                            // Reserve balanced center slot; elevated button renders cleanly in overlay Box below
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(66.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { onSelect(spec.route) }
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Spacer(modifier = Modifier.weight(1f))
                                Text(
                                    text = spec.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (selected) navinColors.goldAccentStrong else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(bottom = 7.dp)
                                )
                            }
                        } else {
                            val pillColor by animateColorAsState(
                                targetValue = if (selected) navinColors.goldContainer else Color.Transparent,
                                animationSpec = spring(),
                                label = "navPill"
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(66.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = ripple(bounded = true),
                                        onClick = { onSelect(spec.route) }
                                    )
                                    .testTag("nav_tab_${spec.route}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = pillColor
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .width(48.dp)
                                            .height(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (selected) spec.selectedIcon else spec.unselectedIcon,
                                            contentDescription = spec.label,
                                            tint = if (selected) navinColors.onGoldContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = spec.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Elevated center circular button (Navin AI) floating crisply above top divider
        val centerItem = items.firstOrNull { it.isProminentCenter }
        if (centerItem != null) {
            val selected = currentRoute == centerItem.route
            val circleColor by animateColorAsState(
                targetValue = if (selected) navinColors.goldAccent else navinColors.navyBanner,
                animationSpec = spring(),
                label = "centerCircle"
            )
            val iconColor by animateColorAsState(
                targetValue = if (selected) navinColors.navyBanner else navinColors.goldAccent,
                animationSpec = spring(),
                label = "centerIcon"
            )
            Surface(
                onClick = { onSelect(centerItem.route) },
                shape = CircleShape,
                color = circleColor,
                shadowElevation = if (selected) 10.dp else 7.dp,
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.5.dp,
                    color = if (selected) navinColors.navyBanner else navinColors.goldAccent
                ),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-14).dp)
                    .size(54.dp)
                    .testTag("nav_tab_${centerItem.route}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (selected) centerItem.selectedIcon else centerItem.unselectedIcon,
                        contentDescription = centerItem.label,
                        tint = iconColor,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}
