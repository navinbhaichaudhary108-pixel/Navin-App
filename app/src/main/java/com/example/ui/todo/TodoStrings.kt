package com.example.ui.todo

import com.example.core.localization.AppLanguage
import com.example.core.todo.TodoEnergyLevel
import com.example.core.todo.TodoHorizon
import com.example.core.todo.TodoPriority
import com.example.core.todo.TodoRepeatRule
import com.example.core.todo.TodoTimeSlot

data class TodoCopy(
    val screenTitle: String,
    val tabDaily: String,
    val tabWeekly: String,
    val tabMonthly: String,
    val tabYearly: String,
    val completedSuffix: String,
    val topThreeTitle: String,
    val topThreeSubtitle: String,
    val listViewLabel: String,
    val timelineViewLabel: String,
    val aiAutoPlanButton: String,
    val aiAutoPlanTitle: String,
    val aiAutoPlanLoading: String,
    val aiBreakdownButton: String,
    val aiBreakdownTitle: String,
    val aiBreakdownApply: String,
    val focusButton: String,
    val reflectionCardTitle: String,
    val reflectionPromptHint: String,
    val carryOverButton: String,
    val saveReflectionButton: String,
    val postCompleteTitle: String,
    val addToRecallButton: String,
    val quickMcqButton: String,
    val addTaskTitle: String,
    val editTaskTitle: String,
    val templatesLabel: String,
    val emptyTitle: String,
    val emptyBody: String,
    val deleteConfirmTitle: String,
    val deleteConfirmBody: String,
    val allFilter: String,
    val highFocusLabel: String,
    val lightEnergyLabel: String,
    val saveLabel: String,
    val cancelLabel: String,
    val closeLabel: String,
    val deleteLabel: String,
    val signInPrompt: String
)

fun todoCopyFor(lang: AppLanguage): TodoCopy = when (lang) {
    AppLanguage.GU -> TodoCopy(
        screenTitle = "ટાસ્ક અને ટાર્ગેટ (To-Do)",
        tabDaily = "દૈનિક",
        tabWeekly = "સાપ્તાહિક",
        tabMonthly = "માસિક",
        tabYearly = "વાર્ષિક",
        completedSuffix = "પૂર્ણ",
        topThreeTitle = "આજના મુખ્ય ૩ ટાર્ગેટ",
        topThreeSubtitle = "દિવસના સૌથી મહત્વના કામ — પહેલા આ પૂર્ણ કરો.",
        listViewLabel = "યાદી",
        timelineViewLabel = "ટાઈમલાઈન",
        aiAutoPlanButton = "✨ આજનો પ્લાન બનાવો",
        aiAutoPlanTitle = "AI દૈનિક અભ્યાસ પ્લાન",
        aiAutoPlanLoading = "Study Planner Agent તમારો આજનો પ્લાન બનાવી રહ્યો છે...",
        aiBreakdownButton = "✨ નાના ટાર્ગેટ બનાવો",
        aiBreakdownTitle = "AI ગોલ બ્રેકડાઉન",
        aiBreakdownApply = "દૈનિક ટાસ્કમાં ઉમેરો",
        focusButton = "Focus",
        reflectionCardTitle = "દિવસનો અંત: સમીક્ષા અને શીખ",
        reflectionPromptHint = "આજે શું શીખ્યું? ટૂંકી નોંધ લખો...",
        carryOverButton = "આવતીકાલે ખસેડો",
        saveReflectionButton = "નોંધ સાચવો",
        postCompleteTitle = "શાબાશ! ટાસ્ક પૂર્ણ થયો — આગળ શું?",
        addToRecallButton = "+ Smart Recall (R1–R5)",
        quickMcqButton = "✨ Quick 3-MCQ Test",
        addTaskTitle = "નવો ટાસ્ક / ટાર્ગેટ ઉમેરો",
        editTaskTitle = "ટાસ્ક સુધારો",
        templatesLabel = "ઝડપી રૂટીન ટેમ્પલેટ્સ",
        emptyTitle = "બધા ટાસ્ક પૂર્ણ! શાંત મન રાખો.",
        emptyBody = "નવો ટાર્ગેટ ઉમેરવા '+' દબાવો અથવા રૂટીન ટેમ્પલેટ પસંદ કરો.",
        deleteConfirmTitle = "ટાસ્ક કાઢી નાખવો છે?",
        deleteConfirmBody = "આ ટાસ્ક કાયમ માટે દૂર થઈ જશે.",
        allFilter = "બધા",
        highFocusLabel = "High Focus",
        lightEnergyLabel = "Light",
        saveLabel = "સાચવો",
        cancelLabel = "રદ કરો",
        closeLabel = "બંધ કરો",
        deleteLabel = "કાઢી નાખો",
        signInPrompt = "લાઈવ AI પ્લાનિંગ અને MCQ ટેસ્ટ માટે Google થી સાઈન-ઈન કરો."
    )
    AppLanguage.HI -> TodoCopy(
        screenTitle = "टास्क और टारगेट (To-Do)",
        tabDaily = "दैनिक",
        tabWeekly = "साप्ताहिक",
        tabMonthly = "मासिक",
        tabYearly = "वार्षिक",
        completedSuffix = "पूर्ण",
        topThreeTitle = "आज के मुख्य 3 टारगेट",
        topThreeSubtitle = "सबसे ज़रूरी कार्य — पहले इन्हें पूरा करें।",
        listViewLabel = "सूची",
        timelineViewLabel = "टाइमलाइन",
        aiAutoPlanButton = "✨ आज का प्लान बनाएं",
        aiAutoPlanTitle = "AI दैनिक अध्ययन प्लान",
        aiAutoPlanLoading = "Study Planner Agent आपका प्लान बना रहा है...",
        aiBreakdownButton = "✨ छोटे लक्ष्य बनाएं",
        aiBreakdownTitle = "AI गोल ब्रेकडाउन",
        aiBreakdownApply = "दैनिक टास्क में जोड़ें",
        focusButton = "Focus",
        reflectionCardTitle = "दिन का अंत: समीक्षा और सीख",
        reflectionPromptHint = "आज क्या सीखा? संक्षिप्त नोट लिखें...",
        carryOverButton = "कल के लिए खिसकाएं",
        saveReflectionButton = "नोट सहेजें",
        postCompleteTitle = "शाबाश! टास्क पूरा हुआ — आगे क्या?",
        addToRecallButton = "+ Smart Recall (R1–R5)",
        quickMcqButton = "✨ Quick 3-MCQ Test",
        addTaskTitle = "नया टास्क / लक्ष्य जोड़ें",
        editTaskTitle = "टास्क संपादित करें",
        templatesLabel = "त्वरित रूटीन टेम्प्लेट",
        emptyTitle = "सभी टास्क पूरे! बेहतरीन अनुशासन।",
        emptyBody = "नया लक्ष्य जोड़ने के लिए '+' दबाएं।",
        deleteConfirmTitle = "टास्क हटाएं?",
        deleteConfirmBody = "यह टास्क स्थायी रूप से हटा दिया जाएगा।",
        allFilter = "सभी",
        highFocusLabel = "High Focus",
        lightEnergyLabel = "Light",
        saveLabel = "सहेजें",
        cancelLabel = "रद्द करें",
        closeLabel = "बंद करें",
        deleteLabel = "हटाएं",
        signInPrompt = "लाइव AI प्लानिंग और MCQ टेस्ट के लिए Google से साइन-इन करें।"
    )
    AppLanguage.EN -> TodoCopy(
        screenTitle = "To-Do & Study Planner",
        tabDaily = "Daily",
        tabWeekly = "Weekly",
        tabMonthly = "Monthly",
        tabYearly = "Yearly",
        completedSuffix = "done",
        topThreeTitle = "Today's Top 3 Targets",
        topThreeSubtitle = "Your 3 must-do exam priorities — finish these first.",
        listViewLabel = "List",
        timelineViewLabel = "Timeline",
        aiAutoPlanButton = "✨ Auto-Plan My Day",
        aiAutoPlanTitle = "AI Daily Study Plan",
        aiAutoPlanLoading = "Study Planner Agent is organizing your day...",
        aiBreakdownButton = "✨ Break Down Goal",
        aiBreakdownTitle = "AI Goal Breakdown",
        aiBreakdownApply = "Add as Daily Tasks",
        focusButton = "Focus",
        reflectionCardTitle = "End-of-Day Reflection & Carry-Over",
        reflectionPromptHint = "What did you learn today?",
        carryOverButton = "Move to Tomorrow",
        saveReflectionButton = "Save Note",
        postCompleteTitle = "Great job! What's next?",
        addToRecallButton = "+ Smart Recall (R1–R5)",
        quickMcqButton = "✨ Quick 3-MCQ Test",
        addTaskTitle = "Add Task / Target",
        editTaskTitle = "Edit Task",
        templatesLabel = "Quick Routine Templates",
        emptyTitle = "All caught up! Calm focus wins exams.",
        emptyBody = "Tap '+' to add a target or pick a routine template.",
        deleteConfirmTitle = "Delete this task?",
        deleteConfirmBody = "This task will be permanently removed.",
        allFilter = "All",
        highFocusLabel = "High Focus",
        lightEnergyLabel = "Light",
        saveLabel = "Save",
        cancelLabel = "Cancel",
        closeLabel = "Close",
        deleteLabel = "Delete",
        signInPrompt = "Sign in with Google for live AI planning & MCQ checks."
    )
}

fun horizonLabel(h: TodoHorizon, copy: TodoCopy): String = when (h) {
    TodoHorizon.DAILY -> copy.tabDaily
    TodoHorizon.WEEKLY -> copy.tabWeekly
    TodoHorizon.MONTHLY -> copy.tabMonthly
    TodoHorizon.YEARLY -> copy.tabYearly
}

fun timeSlotLabel(slot: TodoTimeSlot, lang: AppLanguage): String = when (lang) {
    AppLanguage.GU -> when (slot) {
        TodoTimeSlot.MORNING -> "સવાર (Morning)"
        TodoTimeSlot.AFTERNOON -> "બપોર (Afternoon)"
        TodoTimeSlot.EVENING -> "સાંજ (Evening)"
        TodoTimeSlot.NIGHT -> "રાત (Night)"
        TodoTimeSlot.ANYTIME -> "કોઈપણ સમયે"
    }
    AppLanguage.HI -> when (slot) {
        TodoTimeSlot.MORNING -> "सुबह (Morning)"
        TodoTimeSlot.AFTERNOON -> "दोपहर (Afternoon)"
        TodoTimeSlot.EVENING -> "शाम (Evening)"
        TodoTimeSlot.NIGHT -> "रात (Night)"
        TodoTimeSlot.ANYTIME -> "किसी भी समय"
    }
    AppLanguage.EN -> when (slot) {
        TodoTimeSlot.MORNING -> "Morning"
        TodoTimeSlot.AFTERNOON -> "Afternoon"
        TodoTimeSlot.EVENING -> "Evening"
        TodoTimeSlot.NIGHT -> "Night"
        TodoTimeSlot.ANYTIME -> "Anytime"
    }
}

fun priorityLabel(p: TodoPriority): String = when (p) {
    TodoPriority.HIGH -> "High"
    TodoPriority.MEDIUM -> "Medium"
    TodoPriority.LOW -> "Low"
}

fun repeatLabel(r: TodoRepeatRule): String = when (r) {
    TodoRepeatRule.NONE -> "None"
    TodoRepeatRule.DAILY -> "Daily"
    TodoRepeatRule.WEEKLY -> "Weekly"
    TodoRepeatRule.MONTHLY -> "Monthly"
}

fun energyLabel(e: TodoEnergyLevel, copy: TodoCopy): String = when (e) {
    TodoEnergyLevel.HIGH_FOCUS -> copy.highFocusLabel
    TodoEnergyLevel.LIGHT -> copy.lightEnergyLabel
}
