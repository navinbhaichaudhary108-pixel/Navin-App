package com.example.core.localization

import com.example.core.model.AgentCategory
import com.example.core.model.ExamTrack
import com.example.core.model.FontScaleOption
import com.example.core.model.ThemeMode

data class AppCopy(
    val appName: String,
    val subtitle: String,
    val heroGreeting: String,
    val heroTitle: String,
    val heroSubtitle: String,
    val targetExamLabel: String,
    val phase1Badge: String,
    val dashboardSectionTitle: String,
    val dashboardSectionHint: String,
    val orchestratorSpotlightTitle: String,
    val orchestratorSpotlightBody: String,
    val openOrchestratorCta: String,
    val searchModulesHint: String,
    val navHome: String,
    val navAgents: String,
    val navStudyHub: String,
    val navProfile: String,
    val agentsHubTitle: String,
    val agentsHubSubtitle: String,
    val specialistsSectionTitle: String,
    val filterAll: String,
    val studyHubTitle: String,
    val studyHubSubtitle: String,
    val groupLearning: String,
    val groupPractice: String,
    val groupPlanning: String,
    val profileTitle: String,
    val profileSubtitle: String,
    val languageSectionTitle: String,
    val themeSectionTitle: String,
    val fontSizeSectionTitle: String,
    val examTrackSectionTitle: String,
    val architectureSectionTitle: String,
    val securityRuleNoFakeAi: String,
    val securityRuleNoExposedKeys: String,
    val securityRuleProtectedDb: String,
    val securityRuleModularUi: String,
    val phase1NoticeTitle: String,
    val phase1NoticeBody: String,
    val phase1StatusChip: String,
    val connectedAgentLabel: String,
    val openAgentWorkspaceCta: String,
    val linkedModuleLabel: String,
    val openModuleCta: String,
    val inputLabel: String,
    val difficultyLabel: String,
    val modeLabel: String,
    val countLabel: String,
    val validateConfigCta: String,
    val configValidatedPrefix: String,
    val backendPendingTitle: String,
    val backendPendingBody: String,
    val outputSchemaTitle: String,
    val pipelineTitle: String,
    val responsibilitiesTitle: String,
    val noResultsTitle: String,
    val noResultsBody: String,
    val difficultyOptions: List<String>,
    val emptyWorkspaceTitle: String,
    val emptyWorkspaceBody: String,
    val setupChecklistTitle: String,
    val themeLightLabel: String,
    val themeDarkLabel: String,
    val themeSystemLabel: String,
    val fontCompactLabel: String,
    val fontStandardLabel: String,
    val fontLargeLabel: String,
    val fontXLargeLabel: String,
    val languageSheetTitle: String,
    val themeSheetTitle: String,
    val doneLabel: String,
    val orchestratorBadge: String,
    val specialistBadgePrefix: String,
    val quickStatsModules: String,
    val quickStatsAgents: String,
    val quickStatsLanguages: String,
    val quickStatsMode: String
)

fun appCopyFor(language: AppLanguage): AppCopy = when (language) {
    AppLanguage.GU -> AppCopy(
        appName = "Navin App",
        subtitle = "ગુજરાત સરકારી પરીક્ષાઓ અને UPSC પ્લેટફોર્મ",
        heroGreeting = "શુભ તૈયારી",
        heroTitle = "તમારું મલ્ટિ-એજન્ટ અભ્યાસ કેન્દ્ર",
        heroSubtitle = "GPSC, DySO, PSI, તલાટી, બિન સચિવાલય અને UPSC માટે સુરક્ષિત, સ્માર્ટ ફાઉન્ડેશન.",
        targetExamLabel = "લક્ષ્ય પરીક્ષા",
        phase1Badge = "ફેઝ ૧ • ફ્રન્ટએન્ડ તૈયાર",
        dashboardSectionTitle = "મુખ્ય ડેશબોર્ડ મોડ્યુલ્સ",
        dashboardSectionHint = "બધા ૧૨ વિભાગો",
        orchestratorSpotlightTitle = "ચીફ ઓર્કેસ્ટ્રેટર એજન્ટ",
        orchestratorSpotlightBody = "તમામ ૧૦ નિષ્ણાત એજન્ટ્સનું સંકલન કરતું કેન્દ્રીય નિયંત્રણ માળખું.",
        openOrchestratorCta = "હબ ખોલો",
        searchModulesHint = "મોડ્યુલ અથવા વિષય શોધો...",
        navHome = "ડેશબોર્ડ",
        navAgents = "એજન્ટ્સ",
        navStudyHub = "અભ્યાસ",
        navProfile = "સેટિંગ્સ",
        agentsHubTitle = "મલ્ટિ-એજન્ટ આર્કિટેક્ચર",
        agentsHubSubtitle = "૧ ચીફ ઓર્કેસ્ટ્રેટર + ૧૦ નિષ્ણાત એજન્ટ મોડ્યુલ્સ",
        specialistsSectionTitle = "નિષ્ણાત એજન્ટ્સ (૦૧–૧૦)",
        filterAll = "બધા",
        studyHubTitle = "અભ્યાસ વર્કસ્પેસ",
        studyHubSubtitle = "શીખવું, પ્રેક્ટિસ અને આયોજન માટે ગોઠવાયેલા મોડ્યુલ્સ",
        groupLearning = "અભ્યાસ અને જ્ઞાન",
        groupPractice = "પ્રેક્ટિસ અને મૂલ્યાંકન",
        groupPlanning = "આયોજન અને વિશ્લેષણ",
        profileTitle = "પ્રોફાઇલ અને સેટિંગ્સ",
        profileSubtitle = "ભાષા, થીમ, ફોન્ટ સાઇઝ અને સુરક્ષા તૈયારી",
        languageSectionTitle = "ભાષા પસંદ કરો (ડિફોલ્ટ: ગુજરાતી)",
        themeSectionTitle = "થીમ પસંદગી",
        fontSizeSectionTitle = "અક્ષરનું કદ (સુલભતા)",
        examTrackSectionTitle = "લક્ષ્ય પરીક્ષા ટ્રેક",
        architectureSectionTitle = "સુરક્ષા અને આર્કિટેક્ચર તપાસ",
        securityRuleNoFakeAi = "કોઈ નકલી AI જવાબો નથી — ફેઝ ૨ માં સુરક્ષિત Gemini જોડાણ",
        securityRuleNoExposedKeys = "કોઈ API કી એપમાં ખુલ્લી રાખેલ નથી",
        securityRuleProtectedDb = "સાર્વજનિક અનિયંત્રિત ડેટાબેઝ ઍક્સેસ બંધ — ઓથેન્ટિકેશન આધારિત માળખું",
        securityRuleModularUi = "મોડ્યુલર અને વિસ્તૃત કરી શકાય તેવા Compose ઘટકો",
        phase1NoticeTitle = "ફેઝ ૧ • ફ્રન્ટએન્ડ ફાઉન્ડેશન",
        phase1NoticeBody = "આ સંસ્કરણમાં તમામ ૧૨ મોડ્યુલ્સ અને ૧૧ એજન્ટ ઇન્ટરફેસ તૈયાર છે. બેકએન્ડ અને AI કનેક્શન ફેઝ ૨ માં સુરક્ષિત રીતે જોડાશે.",
        phase1StatusChip = "ફેઝ ૨ માટે તૈયાર",
        connectedAgentLabel = "જોડાયેલ નિષ્ણાત એજન્ટ",
        openAgentWorkspaceCta = "એજન્ટ વર્કસ્પેસ ખોલો",
        linkedModuleLabel = "જોડાયેલ ડેશબોર્ડ મોડ્યુલ",
        openModuleCta = "મોડ્યુલ ખોલો",
        inputLabel = "તમારો પ્રશ્ન અથવા વિષય (ડ્રાફ્ટ)",
        difficultyLabel = "કઠિનતા સ્તર",
        modeLabel = "કાર્ય મોડ",
        countLabel = "લક્ષિત સંખ્યા",
        validateConfigCta = "વિનંતી સ્ટ્રક્ચર તપાસો",
        configValidatedPrefix = "સ્થાનિક ડ્રાફ્ટ ચકાસાયેલ",
        backendPendingTitle = "બેકએન્ડ જોડાણ બાકી છે (ફેઝ ૨)",
        backendPendingBody = "અમે કોઈ નકલી AI પરિણામ બતાવતા નથી. જ્યારે તમે ફેઝ ૨ મંજૂર કરશો ત્યારે Firebase અને સુરક્ષિત Gemini સર્વર પાઇપલાઇન જોડાશે.",
        outputSchemaTitle = "અપેક્ષિત આઉટપુટ સ્ટ્રક્ચર (સ્કીમા)",
        pipelineTitle = "એજન્ટ વર્કફ્લો પાઇપલાઇન",
        responsibilitiesTitle = "મુખ્ય જવાબદારીઓ",
        noResultsTitle = "કોઈ પરિણામ મળ્યું નથી",
        noResultsBody = "અન્ય કીવર્ડ અથવા ફિલ્ટર અજમાવી જુઓ.",
        difficultyOptions = listOf("મૂળભૂત", "મધ્યમ", "અદ્યતન"),
        emptyWorkspaceTitle = "ફેઝ ૧ વર્કસ્પેસ તૈયાર",
        emptyWorkspaceBody = "ડેટા સ્ટોરેજ અને લાઇવ AI સેવાઓ ફેઝ ૨ માં સુરક્ષિત રીતે સક્રિય થશે. અત્યારે તમે નીચેના નિયંત્રણો અને એજન્ટ કનેક્શન ચકાસી શકો છો.",
        setupChecklistTitle = "આ મોડ્યુલમાં શું સામેલ હશે",
        themeLightLabel = "લાઇટ",
        themeDarkLabel = "ડાર્ક",
        themeSystemLabel = "સિસ્ટમ",
        fontCompactLabel = "નાનું",
        fontStandardLabel = "સામાન્ય",
        fontLargeLabel = "મોટું",
        fontXLargeLabel = "ખૂબ મોટું",
        languageSheetTitle = "એપ ભાષા પસંદ કરો",
        themeSheetTitle = "દેખાવ થીમ પસંદ કરો",
        doneLabel = "બંધ કરો",
        orchestratorBadge = "કેન્દ્રીય",
        specialistBadgePrefix = "એજન્ટ",
        quickStatsModules = "મોડ્યુલ્સ",
        quickStatsAgents = "એજન્ટ્સ",
        quickStatsLanguages = "ભાષાઓ",
        quickStatsMode = "ફેઝ"
    )
    AppLanguage.HI -> AppCopy(
        appName = "Navin App",
        subtitle = "गुजरात सरकारी परीक्षा और UPSC प्लेटफ़ॉर्म",
        heroGreeting = "शुभ तैयारी",
        heroTitle = "आपका मल्टी-एजेंट अध्ययन केंद्र",
        heroSubtitle = "GPSC, DySO, PSI, तलाटी, बिन सचिवालय और UPSC के लिए सुरक्षित, स्मार्ट फ़ाउंडेशन।",
        targetExamLabel = "लक्ष्य परीक्षा",
        phase1Badge = "फ़ेज़ 1 • फ़्रंटएंड तैयार",
        dashboardSectionTitle = "मुख्य डैशबोर्ड मॉड्यूल",
        dashboardSectionHint = "सभी 12 अनुभाग",
        orchestratorSpotlightTitle = "चीफ़ ऑर्केस्ट्रेटर एजेंट",
        orchestratorSpotlightBody = "सभी 10 विशेषज्ञ एजेंटों का समन्वय करने वाली केंद्रीय नियंत्रण प्रणाली।",
        openOrchestratorCta = "हब खोलें",
        searchModulesHint = "मॉड्यूल या विषय खोजें...",
        navHome = "डैशबोर्ड",
        navAgents = "एजेंट्स",
        navStudyHub = "अध्ययन",
        navProfile = "सेटिंग्स",
        agentsHubTitle = "मल्टी-एजेंट आर्किटेक्चर",
        agentsHubSubtitle = "1 चीफ़ ऑर्केस्ट्रेटर + 10 विशेषज्ञ एजेंट मॉड्यूल",
        specialistsSectionTitle = "विशेषज्ञ एजेंट्स (01–10)",
        filterAll = "सभी",
        studyHubTitle = "अध्ययन वर्कस्पेस",
        studyHubSubtitle = "सीखने, अभ्यास और योजना के लिए व्यवस्थित मॉड्यूल",
        groupLearning = "अध्ययन और ज्ञान",
        groupPractice = "अभ्यास और मूल्यांकन",
        groupPlanning = "योजना और विश्लेषण",
        profileTitle = "प्रोफ़ाइल और सेटिंग्स",
        profileSubtitle = "भाषा, थीम, फ़ॉन्ट आकार और सुरक्षा तैयारी",
        languageSectionTitle = "भाषा चुनें (डिफ़ॉल्ट: गुजराती)",
        themeSectionTitle = "थीम चयन",
        fontSizeSectionTitle = "फ़ॉन्ट आकार (सुगम्यता)",
        examTrackSectionTitle = "लक्ष्य परीक्षा ट्रैक",
        architectureSectionTitle = "सुरक्षा और आर्किटेक्चर जांच",
        securityRuleNoFakeAi = "कोई नकली AI उत्तर नहीं — फ़ेज़ 2 में सुरक्षित Gemini कनेक्शन",
        securityRuleNoExposedKeys = "ऐप में कोई API कुंजी उजागर नहीं की गई",
        securityRuleProtectedDb = "सार्वजनिक अनियंत्रित डेटाबेस एक्सेस बंद — ऑथेंटिकेशन आधारित ढांचा",
        securityRuleModularUi = "मॉड्यूलर और स्केलेबल Compose घटक",
        phase1NoticeTitle = "फ़ेज़ 1 • फ़्रंटएंड फ़ाउंडेशन",
        phase1NoticeBody = "इस संस्करण में सभी 12 मॉड्यूल और 11 एजेंट इंटरफ़ेस तैयार हैं। बैकएंड और AI सेवाएं फ़ेज़ 2 में सुरक्षित रूप से जुड़ेंगी।",
        phase1StatusChip = "फ़ेज़ 2 हेतु तैयार",
        connectedAgentLabel = "संबद्ध विशेषज्ञ एजेंट",
        openAgentWorkspaceCta = "एजेंट वर्कस्पेस खोलें",
        linkedModuleLabel = "संबद्ध डैशबोर्ड मॉड्यूल",
        openModuleCta = "मॉड्यूल खोलें",
        inputLabel = "आपका प्रश्न या विषय (ड्राफ्ट)",
        difficultyLabel = "कठिनाई स्तर",
        modeLabel = "कार्य मोड",
        countLabel = "लक्षित संख्या",
        validateConfigCta = "अनुरोध संरचना जांचें",
        configValidatedPrefix = "स्थानीय ड्राफ्ट सत्यापित",
        backendPendingTitle = "बैकएंड कनेक्शन प्रतीक्षित (फ़ेज़ 2)",
        backendPendingBody = "हम कोई नकली AI परिणाम नहीं दिखाते। फ़ेज़ 2 की स्वीकृति के बाद Firebase और सुरक्षित Gemini पाइपलाइन जोड़ी जाएगी।",
        outputSchemaTitle = "अपेक्षित आउटपुट संरचना (स्कीमा)",
        pipelineTitle = "एजेंट वर्कफ़्लो पाइपलाइन",
        responsibilitiesTitle = "मुख्य ज़िम्मेदारियां",
        noResultsTitle = "कोई परिणाम नहीं मिला",
        noResultsBody = "कोई दूसरा कीवर्ड या फ़िल्टर आज़माएं।",
        difficultyOptions = listOf("बुनियादी", "मध्यम", "उन्नत"),
        emptyWorkspaceTitle = "फ़ेज़ 1 वर्कस्पेस तैयार",
        emptyWorkspaceBody = "डेटा संग्रहण और लाइव AI सेवाएं फ़ेज़ 2 में सुरक्षित रूप से सक्रिय होंगी। अभी आप नीचे के विकल्प और एजेंट लिंक देख सकते हैं।",
        setupChecklistTitle = "इस मॉड्यूल में शामिल होने वाली सुविधाएं",
        themeLightLabel = "लाइट",
        themeDarkLabel = "डार्क",
        themeSystemLabel = "सिस्टम",
        fontCompactLabel = "छोटा",
        fontStandardLabel = "सामान्य",
        fontLargeLabel = "बड़ा",
        fontXLargeLabel = "अति बड़ा",
        languageSheetTitle = "ऐप भाषा चुनें",
        themeSheetTitle = "रंग थीम चुनें",
        doneLabel = "बंद करें",
        orchestratorBadge = "केंद्रीय",
        specialistBadgePrefix = "एजेंट",
        quickStatsModules = "मॉड्यूल",
        quickStatsAgents = "एजेंट्स",
        quickStatsLanguages = "भाषाएं",
        quickStatsMode = "फ़ेज़"
    )
    AppLanguage.EN -> AppCopy(
        appName = "Navin App",
        subtitle = "Gujarat Govt Exams & UPSC Platform",
        heroGreeting = "Ready to excel",
        heroTitle = "Multi-Agent Exam Command Center",
        heroSubtitle = "A secure, structured foundation for GPSC, DySO, PSI, Talati, Bin Sachivalay, and UPSC.",
        targetExamLabel = "Target Exam",
        phase1Badge = "Phase 1 • Frontend Ready",
        dashboardSectionTitle = "Main Dashboard Modules",
        dashboardSectionHint = "All 12 modules",
        orchestratorSpotlightTitle = "Chief Orchestrator Agent",
        orchestratorSpotlightBody = "Central routing hub coordinating all ten specialist exam preparation agents.",
        openOrchestratorCta = "Open Hub",
        searchModulesHint = "Search modules or subjects...",
        navHome = "Dashboard",
        navAgents = "Agents",
        navStudyHub = "Study Hub",
        navProfile = "Settings",
        agentsHubTitle = "Multi-Agent Architecture",
        agentsHubSubtitle = "1 Chief Orchestrator + 10 specialist agent modules",
        specialistsSectionTitle = "Specialist Agents (01–10)",
        filterAll = "All",
        studyHubTitle = "Study Workspace",
        studyHubSubtitle = "Modules organized by learning, practice, and strategy",
        groupLearning = "Learning & Knowledge",
        groupPractice = "Practice & Assessment",
        groupPlanning = "Planning & Insights",
        profileTitle = "Profile & Settings",
        profileSubtitle = "Language, theme, typography scale, and security readiness",
        languageSectionTitle = "Select Language (Default: Gujarati)",
        themeSectionTitle = "Appearance Theme",
        fontSizeSectionTitle = "Font Size (Accessibility)",
        examTrackSectionTitle = "Target Exam Track",
        architectureSectionTitle = "Security & Architecture Checklist",
        securityRuleNoFakeAi = "Zero fake AI output — secure Gemini wiring planned for Phase 2",
        securityRuleNoExposedKeys = "No API keys bundled or exposed in client code",
        securityRuleProtectedDb = "No unrestricted public database access — auth-gated architecture ready",
        securityRuleModularUi = "Modular, scalable Jetpack Compose components",
        phase1NoticeTitle = "Phase 1 • Frontend Foundation",
        phase1NoticeBody = "All 12 dashboard modules and 11 agent interfaces are ready. Backend database and live Gemini execution will connect securely in Phase 2.",
        phase1StatusChip = "Ready for Phase 2",
        connectedAgentLabel = "Connected Specialist Agent",
        openAgentWorkspaceCta = "Open Agent Workspace",
        linkedModuleLabel = "Linked Dashboard Module",
        openModuleCta = "Open Module",
        inputLabel = "Your Topic or Query (Draft)",
        difficultyLabel = "Difficulty Level",
        modeLabel = "Execution Mode",
        countLabel = "Target Count",
        validateConfigCta = "Validate Request Structure",
        configValidatedPrefix = "Local draft validated",
        backendPendingTitle = "Backend Connection Pending (Phase 2)",
        backendPendingBody = "No simulated AI results are shown here. Once you approve Phase 2, secure Firebase storage and server-side Gemini routing will be connected.",
        outputSchemaTitle = "Expected Output Schema",
        pipelineTitle = "Agent Workflow Pipeline",
        responsibilitiesTitle = "Core Responsibilities",
        noResultsTitle = "No matching modules",
        noResultsBody = "Try a different keyword or filter.",
        difficultyOptions = listOf("Foundation", "Intermediate", "Advanced"),
        emptyWorkspaceTitle = "Phase 1 Workspace Ready",
        emptyWorkspaceBody = "Live data storage and AI execution connect securely in Phase 2. Explore the interface controls and linked agent below.",
        setupChecklistTitle = "Planned Capabilities in This Module",
        themeLightLabel = "Light",
        themeDarkLabel = "Dark",
        themeSystemLabel = "System",
        fontCompactLabel = "Compact",
        fontStandardLabel = "Standard",
        fontLargeLabel = "Large",
        fontXLargeLabel = "X-Large",
        languageSheetTitle = "Choose App Language",
        themeSheetTitle = "Choose Color Theme",
        doneLabel = "Done",
        orchestratorBadge = "CORE",
        specialistBadgePrefix = "Agent",
        quickStatsModules = "Modules",
        quickStatsAgents = "Agents",
        quickStatsLanguages = "Languages",
        quickStatsMode = "Phase"
    )
}

fun themeModeLabel(mode: ThemeMode, copy: AppCopy): String = when (mode) {
    ThemeMode.LIGHT -> copy.themeLightLabel
    ThemeMode.DARK -> copy.themeDarkLabel
    ThemeMode.SYSTEM -> copy.themeSystemLabel
}

fun fontScaleLabel(option: FontScaleOption, copy: AppCopy): String = when (option) {
    FontScaleOption.COMPACT -> copy.fontCompactLabel
    FontScaleOption.STANDARD -> copy.fontStandardLabel
    FontScaleOption.LARGE -> copy.fontLargeLabel
    FontScaleOption.XLARGE -> copy.fontXLargeLabel
}

fun agentCategoryLabel(category: AgentCategory, language: AppLanguage): String = when (language) {
    AppLanguage.GU -> when (category) {
        AgentCategory.ORCHESTRATION -> "ઓર્કેસ્ટ્રેશન"
        AgentCategory.CONTENT -> "અભ્યાસ સામગ્રી"
        AgentCategory.ASSESSMENT -> "મૂલ્યાંકન"
        AgentCategory.COACHING -> "માર્ગદર્શન"
    }
    AppLanguage.HI -> when (category) {
        AgentCategory.ORCHESTRATION -> "ऑर्केस्ट्रेशन"
        AgentCategory.CONTENT -> "अध्ययन सामग्री"
        AgentCategory.ASSESSMENT -> "मूल्यांकन"
        AgentCategory.COACHING -> "मार्गदर्शन"
    }
    AppLanguage.EN -> when (category) {
        AgentCategory.ORCHESTRATION -> "Orchestration"
        AgentCategory.CONTENT -> "Content"
        AgentCategory.ASSESSMENT -> "Assessment"
        AgentCategory.COACHING -> "Coaching"
    }
}

fun examTrackDisplayName(track: ExamTrack, language: AppLanguage): String = when (track) {
    ExamTrack.GPSC_1_2 -> when (language) {
        AppLanguage.GU -> "GPSC વર્ગ ૧–૨"
        AppLanguage.HI -> "GPSC वर्ग 1–2"
        AppLanguage.EN -> "GPSC Class 1–2"
    }
    ExamTrack.DYSO -> "DySO / Nayab Mamlatdar"
    ExamTrack.PSI -> when (language) {
        AppLanguage.GU -> "PSI / કોન્સ્ટેબલ"
        AppLanguage.HI -> "PSI / कॉन्स्टेबल"
        AppLanguage.EN -> "PSI / Constable"
    }
    ExamTrack.TALATI -> when (language) {
        AppLanguage.GU -> "તલાટી કમ મંત્રી"
        AppLanguage.HI -> "तलाटी कम मंत्री"
        AppLanguage.EN -> "Talati cum Mantri"
    }
    ExamTrack.BIN_SACHIVALAY -> when (language) {
        AppLanguage.GU -> "બિન સચિવાલય ક્લાર્ક"
        AppLanguage.HI -> "बिन सचिवालय क्लर्क"
        AppLanguage.EN -> "Bin Sachivalay Clerk"
    }
    ExamTrack.UPSC_CSE -> "UPSC Civil Services"
}
