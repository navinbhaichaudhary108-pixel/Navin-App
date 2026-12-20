package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.core.model.AgentId
import com.example.core.model.DashboardModuleId

fun moduleIcon(id: DashboardModuleId): ImageVector = when (id) {
    DashboardModuleId.STUDY_ASSISTANT -> Icons.Rounded.AutoAwesome
    DashboardModuleId.STUDY_NOTES -> Icons.AutoMirrored.Rounded.MenuBook
    DashboardModuleId.MCQ_PRACTICE -> Icons.Rounded.Quiz
    DashboardModuleId.PYQ -> Icons.Rounded.HistoryEdu
    DashboardModuleId.MOCK_TEST -> Icons.Rounded.Timer
    DashboardModuleId.CURRENT_AFFAIRS -> Icons.Rounded.Newspaper
    DashboardModuleId.SYLLABUS -> Icons.Rounded.Checklist
    DashboardModuleId.PDF_KNOWLEDGE_BASE -> Icons.Rounded.PictureAsPdf
    DashboardModuleId.STUDY_PLANNER -> Icons.Rounded.CalendarMonth
    DashboardModuleId.PERFORMANCE_ANALYTICS -> Icons.Rounded.Analytics
    DashboardModuleId.SAVED_QUESTIONS -> Icons.Rounded.Bookmark
    DashboardModuleId.PROFILE_SETTINGS -> Icons.Rounded.Settings
}

fun agentIcon(id: AgentId): ImageVector = when (id) {
    AgentId.CHIEF_ORCHESTRATOR -> Icons.Rounded.Hub
    AgentId.RESEARCH -> Icons.Rounded.TravelExplore
    AgentId.SYLLABUS -> Icons.Rounded.Checklist
    AgentId.PYQ_ANALYSIS -> Icons.Rounded.HistoryEdu
    AgentId.MCQ_GENERATION -> Icons.AutoMirrored.Rounded.FactCheck
    AgentId.CURRENT_AFFAIRS -> Icons.Rounded.Newspaper
    AgentId.PERSONAL_TUTOR -> Icons.Rounded.School
    AgentId.MOCK_TEST -> Icons.Rounded.Timer
    AgentId.PERFORMANCE_ANALYTICS -> Icons.Rounded.Insights
    AgentId.KNOWLEDGE_BASE -> Icons.Rounded.Description
    AgentId.STUDY_PLANNER -> Icons.Rounded.CalendarMonth
}

fun moduleIconAccentFallback(): ImageVector = Icons.Rounded.AccountBalance
fun assistantSecondaryIcon(): ImageVector = Icons.Rounded.Forum
fun tutorIcon(): ImageVector = Icons.Rounded.Psychology
