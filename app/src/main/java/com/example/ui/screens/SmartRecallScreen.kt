package com.example.ui.screens

import androidx.compose.runtime.Composable
import com.example.core.localization.AppLanguage
import com.example.core.model.ExamTrack
import com.example.core.recall.RecallUiState
import com.example.core.recall.RecallViewModel
import com.example.ui.recall.RecallHubScreen

/**
 * Primary entry screen for Navin App's Smart Recall, Focus Timer & Analytics Hub.
 * Hosts 4 tabs: Today, Topics, Focus, and Stats.
 */
@Composable
fun SmartRecallScreen(
    recallState: RecallUiState,
    recallViewModel: RecallViewModel,
    userId: String?,
    examTrack: ExamTrack,
    language: AppLanguage,
    preferredModelId: String,
    onBack: () -> Unit,
    onOpenLanguageSheet: () -> Unit,
    onNavigateToSignIn: (String) -> Unit
) {
    RecallHubScreen(
        recallState = recallState,
        recallViewModel = recallViewModel,
        userId = userId,
        examTrack = examTrack,
        language = language,
        preferredModelId = preferredModelId,
        onBack = onBack,
        onOpenLanguageSheet = onOpenLanguageSheet,
        onNavigateToSignIn = onNavigateToSignIn
    )
}
