package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.localization.agentCategoryLabel
import com.example.core.localization.appCopyFor
import com.example.core.model.AgentCategory
import com.example.core.model.AgentId
import com.example.core.model.NavinUiState
import com.example.ui.components.AgentListCard
import com.example.ui.components.AgentStatusLegendCard
import com.example.ui.components.NavinBrandTopBar
import com.example.ui.components.Phase1HonestyBanner
import com.example.ui.theme.NavinTheme

@Composable
fun AgentsHubScreen(
    state: NavinUiState,
    onOpenLanguageSheet: () -> Unit,
    onCycleTheme: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenMenu: () -> Unit,
    onSelectCategory: (AgentCategory?) -> Unit,
    onOpenAgent: (AgentId) -> Unit,
    onOpenSmartRecall: () -> Unit = {}
) {
    val copy = appCopyFor(state.language)
    val navinColors = NavinTheme.colors

    val specialists = remember(state.selectedAgentCategory) {
        if (state.selectedAgentCategory == null) {
            AgentId.specialists
        } else {
            AgentId.specialists.filter { it.category == state.selectedAgentCategory }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        NavinBrandTopBar(
            language = state.language,
            themeMode = state.themeMode,
            subtitle = copy.agentsHubSubtitle,
            onLanguageClick = onOpenLanguageSheet,
            onThemeToggleClick = onCycleTheme,
            onNotificationClick = onOpenNotifications,
            onMenuClick = onOpenMenu
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 820.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Visual Constellation Banner
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = navinColors.navyBanner),
                        border = BorderStroke(1.2.dp, navinColors.goldAccent.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_orchestrator_hub_1797761438427),
                                contentDescription = stringResource(R.string.cd_orchestrator_diagram),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .matchParentSize()
                                    .clip(RoundedCornerShape(22.dp))
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                navinColors.navyBanner.copy(alpha = 0.25f),
                                                navinColors.navyBanner.copy(alpha = 0.9f)
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(16.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = navinColors.goldAccent.copy(alpha = 0.25f),
                                    border = BorderStroke(0.8.dp, navinColors.goldAccent)
                                ) {
                                    Text(
                                        text = "1 CORE + 10 SPECIALISTS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = navinColors.goldAccent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = copy.agentsHubTitle,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White
                                )
                                Text(
                                    text = copy.agentsHubSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.84f)
                                )
                            }
                        }
                    }
                }

                // Chief Orchestrator card
                item {
                    AgentListCard(
                        agentId = AgentId.CHIEF_ORCHESTRATOR,
                        language = state.language,
                        onClick = { onOpenAgent(AgentId.CHIEF_ORCHESTRATOR) }
                    )
                }

                // One-tap Smart Recall (રિવિઝન હબ) shortcut
                item {
                    Card(
                        onClick = onOpenSmartRecall,
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = navinColors.goldContainer.copy(alpha = 0.7f)),
                        border = BorderStroke(1.2.dp, navinColors.goldAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_hub_smart_recall_shortcut")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Smart Recall",
                                tint = navinColors.onGoldContainer,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Smart Recall (રિવિઝન હબ)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = navinColors.onGoldContainer
                                )
                                Text(
                                    text = "Today • Topics • Focus Timer • Stats",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = navinColors.onGoldContainer.copy(alpha = 0.85f)
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Open Smart Recall",
                                tint = navinColors.onGoldContainer
                            )
                        }
                    }
                }

                // Category filter strip
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = copy.specialistsSectionTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = state.selectedAgentCategory == null,
                                onClick = { onSelectCategory(null) },
                                label = { Text(copy.filterAll) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = navinColors.goldContainer,
                                    selectedLabelColor = navinColors.onGoldContainer
                                ),
                                modifier = Modifier.testTag("agent_filter_all")
                            )
                            listOf(
                                AgentCategory.CONTENT,
                                AgentCategory.ASSESSMENT,
                                AgentCategory.COACHING
                            ).forEach { cat ->
                                FilterChip(
                                    selected = state.selectedAgentCategory == cat,
                                    onClick = { onSelectCategory(cat) },
                                    label = { Text(agentCategoryLabel(cat, state.language)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = navinColors.goldContainer,
                                        selectedLabelColor = navinColors.onGoldContainer
                                    ),
                                    modifier = Modifier.testTag("agent_filter_${cat.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                items(specialists, key = { it.routeKey }) { agentId ->
                    AgentListCard(
                        agentId = agentId,
                        language = state.language,
                        onClick = { onOpenAgent(agentId) }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    AgentStatusLegendCard(appLanguage = state.language)
                }

                item { Spacer(modifier = Modifier.height(10.dp)) }
            }
        }
    }
}
