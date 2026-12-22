package com.example.core.localization

import com.example.core.model.DashboardModuleId

data class ModuleCopy(
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val description: String,
    val filterTabs: List<String>,
    val plannedFeatures: List<String>,
    val actionLabel: String
)

fun moduleCopyFor(id: DashboardModuleId, language: AppLanguage): ModuleCopy = when (language) {
    AppLanguage.GU -> gujaratiModuleCopy(id)
    AppLanguage.HI -> hindiModuleCopy(id)
    AppLanguage.EN -> englishModuleCopy(id)
}

private fun gujaratiModuleCopy(id: DashboardModuleId): ModuleCopy = when (id) {
    DashboardModuleId.STUDY_ASSISTANT -> ModuleCopy(
        title = "AI અભ્યાસ સહાયક",
        shortTitle = "AI સહાયક",
        subtitle = "બહુ-એજન્ટ પ્રશ્ન માર્ગદર્શન",
        description = "તમારા પ્રશ્નને ચીફ ઓર્કેસ્ટ્રેટર દ્વારા યોગ્ય નિષ્ણાત એજન્ટ તરફ મોકલીને ચોક્કસ અભ્યાસ માર્ગદર્શન મેળવવા માટેનું મુખ્ય ઇન્ટરફેસ.",
        filterTabs = listOf("સંવાદ", "વિષય સ્પષ્ટતા", "જવાબ લેખન"),
        plannedFeatures = listOf("ગુજરાતી, હિન્દી અને અંગ્રેજીમાં પ્રશ્ન-જવાબ", "ચીફ ઓર્કેસ્ટ્રેટર ઓટો-રૂટિંગ", "અભ્યાસક્રમ આધારિત સંદર્ભ"),
        actionLabel = "ચીફ ઓર્કેસ્ટ્રેટર ખોલો"
    )
    DashboardModuleId.STUDY_NOTES -> ModuleCopy(
        title = "અભ્યાસ નોટ્સ",
        shortTitle = "અભ્યાસ નોટ્સ",
        subtitle = "વિષયવાર સંક્ષિપ્ત સામગ્રી",
        description = "ગુજરાતનો ઇતિહાસ, ભૂગોળ, બંધારણ, અર્થતંત્ર અને સાંસ્કૃતિક વારસાની સુવ્યવસ્થિત નોટ્સ.",
        filterTabs = listOf("બંધારણ", "ઇતિહાસ", "ભૂગોળ", "અર્થતંત્ર"),
        plannedFeatures = listOf("એજન્ટ-સંશોધિત સારાંશ નોટ્સ", "રિવિઝન બુલેટ પોઇન્ટ્સ", "ઓફલાઇન વાંચન માટે બુકમાર્ક"),
        actionLabel = "રિસર્ચ એજન્ટ ખોલો"
    )
    DashboardModuleId.MCQ_PRACTICE -> ModuleCopy(
        title = "MCQ પ્રેક્ટિસ",
        shortTitle = "MCQ પ્રેક્ટિસ",
        subtitle = "વિષયવાર બહુવિકલ્પી પ્રશ્નો",
        description = "GPSC અને વર્ગ-૩ પરીક્ષાના સ્તર મુજબના વિકલ્પ આધારિત પ્રશ્નોનો અભ્યાસ અને સ્પષ્ટીકરણ.",
        filterTabs = listOf("દૈનિક સેટ", "વિષયવાર", "કઠિન સ્તર"),
        plannedFeatures = listOf("વિગતવાર ઉત્તર સ્પષ્ટીકરણ", "નેગેટિવ માર્કિંગ પ્રેક્ટિસ", "ભૂલ થયેલા પ્રશ્નોનું પુનરાવર્તન"),
        actionLabel = "MCQ એજન્ટ ખોલો"
    )
    DashboardModuleId.PYQ -> ModuleCopy(
        title = "પાછલા વર્ષના પ્રશ્નો",
        shortTitle = "PYQ પ્રશ્નો",
        subtitle = "ટ્રેન્ડ અને વેઇટેજ વિશ્લેષણ",
        description = "GPSC, DySO, PSI અને UPSC ના અગાઉના વર્ષના પ્રશ્નપત્રો અને વિષયવાર પૂછાયેલ ટ્રેન્ડ.",
        filterTabs = listOf("GPSC", "DySO / STI", "વર્ગ-૩", "UPSC"),
        plannedFeatures = listOf("વર્ષવાર અને વિષયવાર ફિલ્ટર", "વારંવાર પૂછાતા ટોપિક્સ", "પ્રશ્ન પેટર્ન રિપોર્ટ"),
        actionLabel = "PYQ એજન્ટ ખોલો"
    )
    DashboardModuleId.MOCK_TEST -> ModuleCopy(
        title = "મોક ટેસ્ટ",
        shortTitle = "મોક ટેસ્ટ",
        subtitle = "સમયબદ્ધ પરીક્ષા અભ્યાસ",
        description = "વાસ્તવિક પરીક્ષા જેવા ટાઇમર, વિભાગીય માર્કિંગ અને પ્રદર્શન સમીક્ષા સાથેના મોક ટેસ્ટ.",
        filterTabs = listOf("ફુલ લેન્થ", "વિભાગીય", "મિની ટેસ્ટ"),
        plannedFeatures = listOf("સમયબદ્ધ ટેસ્ટ ઇન્ટરફેસ", "ગુણ અને ચોકસાઈ વિશ્લેષણ", "કમજોર વિષયોની ઓળખ"),
        actionLabel = "મોક ટેસ્ટ એજન્ટ ખોલો"
    )
    DashboardModuleId.CURRENT_AFFAIRS -> ModuleCopy(
        title = "કરંટ અફેર્સ",
        shortTitle = "કરંટ અફેર્સ",
        subtitle = "ગુજરાત, ભારત અને વિશ્વ",
        description = "દૈનિક અને માસિક વર્તમાન પ્રવાહો, સરકારી યોજનાઓ, PIB અપડેટ્સ અને પરીક્ષા લક્ષી મુદ્દાઓ.",
        filterTabs = listOf("ગુજરાત", "રાષ્ટ્રીય", "યોજનાઓ", "માસિક"),
        plannedFeatures = listOf("તારીખવાર દૈનિક સારાંશ", "MCQ અને મુખ્ય પરીક્ષા એંગલ", "સરકારી યોજનાઓના મુદ્દા"),
        actionLabel = "કરંટ અફેર્સ એજન્ટ ખોલો"
    )
    DashboardModuleId.SYLLABUS -> ModuleCopy(
        title = "અભ્યાસક્રમ",
        shortTitle = "અભ્યાસક્રમ",
        subtitle = "સત્તાવાર વિષય માળખું",
        description = "પ્રાથમિક અને મુખ્ય પરીક્ષાના દરેક ટોપિક અને પેટા-ટોપિકની પ્રગતિ ટ્રેકિંગ.",
        filterTabs = listOf("પ્રિલિમ્સ", "મેઇન્સ", "ભાષા પેપર"),
        plannedFeatures = listOf("ટોપિક મુજબ ટિક-માર્ક ટ્રેકિંગ", "સંદર્ભ પુસ્તક સૂચિ", "નોટ્સ અને PYQ સાથે જોડાણ"),
        actionLabel = "સિલેબસ એજન્ટ ખોલો"
    )
    DashboardModuleId.PDF_KNOWLEDGE_BASE -> ModuleCopy(
        title = "PDF જ્ઞાન ભંડાર",
        shortTitle = "PDF ભંડાર",
        subtitle = "તમારા દસ્તાવેજો અને GCERT/NCERT",
        description = "અભ્યાસ સામગ્રી, પાઠ્યપુસ્તકો અને ખાનગી PDF દસ્તાવેજોને સુરક્ષિત રીતે શોધવા અને વાંચવા માટેનું કેન્દ્ર.",
        filterTabs = listOf("GCERT", "NCERT", "મારી PDFs"),
        plannedFeatures = listOf("સુરક્ષિત વપરાશકર્તા-આધારિત અપલોડ", "દસ્તાવેજમાંથી ઝડપી સારાંશ", "સંદર્ભ સહિત પ્રશ્ન-જવાબ"),
        actionLabel = "નોલેજ બેઝ એજન્ટ ખોલો"
    )
    DashboardModuleId.STUDY_PLANNER -> ModuleCopy(
        title = "અભ્યાસ આયોજક",
        shortTitle = "અભ્યાસ આયોજક",
        subtitle = "દૈનિક અને સાપ્તાહિક સમયપત્રક",
        description = "તમારી પરીક્ષાની તારીખ અને ઉપલબ્ધ કલાકો મુજબ સંતુલિત અભ્યાસ અને રિવિઝન યોજના.",
        filterTabs = listOf("આજનો પ્લાન", "સાપ્તાહિક", "રિવિઝન"),
        plannedFeatures = listOf("સ્માર્ટ ટાઇમ-બ્લોકિંગ", "રિવિઝન રિમાઇન્ડર", "બાકી રહેલા ટોપિકનું ઓટો-એડજસ્ટમેન્ટ"),
        actionLabel = "પ્લાનર એજન્ટ ખોલો"
    )
    DashboardModuleId.PERFORMANCE_ANALYTICS -> ModuleCopy(
        title = "પ્રદર્શન વિશ્લેષણ",
        shortTitle = "વિશ્લેષણ",
        subtitle = "ચોકસાઈ, ઝડપ અને પ્રગતિ",
        description = "મોક ટેસ્ટ અને પ્રેક્ટિસના આધારે વિષયવાર મજબૂતી, કમજોરી અને સુધારણાનું ચિત્ર.",
        filterTabs = listOf("વિષયવાર", "ચોકસાઈ", "સમય"),
        plannedFeatures = listOf("સાપ્તાહિક પ્રગતિ ચાર્ટ", "મજબૂત vs કમજોર વિષયો", "સુધારણા ભલામણો"),
        actionLabel = "એનાલિટિક્સ એજન્ટ ખોલો"
    )
    DashboardModuleId.SAVED_QUESTIONS -> ModuleCopy(
        title = "સાચવેલા પ્રશ્નો",
        shortTitle = "સાચવેલા પ્રશ્નો",
        subtitle = "પુનરાવર્તન માટે બુકમાર્ક",
        description = "અગત્યના MCQs, PYQs અને મુશ્કેલ મુદ્દાઓનો ઝડપી રિવિઝન સંગ્રહ.",
        filterTabs = listOf("બધા", "MCQ", "PYQ", "નોટ્સ"),
        plannedFeatures = listOf("વિષયવાર ટેગિંગ", "ખાસ રિવિઝન ક્વિઝ", "વ્યક્તિગત સુરક્ષિત સિંક"),
        actionLabel = "પર્સનલ ટ્યુટર ખોલો"
    )
    DashboardModuleId.PROFILE_SETTINGS -> ModuleCopy(
        title = "પ્રોફાઇલ અને સેટિંગ્સ",
        shortTitle = "સેટિંગ્સ",
        subtitle = "ભાષા, થીમ અને સુરક્ષા",
        description = "એપની ભાષા, લાઇટ/ડાર્ક મોડ, અક્ષરનું કદ, લક્ષ્ય પરીક્ષા અને સુરક્ષા નિયમોનું સંચાલન.",
        filterTabs = listOf("સામાન્ય", "દેખાવ", "સુરક્ષા"),
        plannedFeatures = listOf("ગુજરાતી, હિન્દી, અંગ્રેજી સ્વિચ", "લાઇટ/ડાર્ક/સિસ્ટમ થીમ", "એક્સેસિબિલિટી ફોન્ટ સ્કેલ"),
        actionLabel = "સેટિંગ્સ ખોલો"
    )
}

private fun hindiModuleCopy(id: DashboardModuleId): ModuleCopy = when (id) {
    DashboardModuleId.STUDY_ASSISTANT -> ModuleCopy(
        title = "AI अध्ययन सहायक",
        shortTitle = "अध्ययन सहायक",
        subtitle = "मल्टी-एजेंट प्रश्न मार्गदर्शन",
        description = "आपके प्रश्न को चीफ़ ऑर्केस्ट्रेटर के ज़रिए सही विशेषज्ञ एजेंट तक पहुंचाने का प्रमुख इंटरफ़ेस।",
        filterTabs = listOf("संवाद", "अवधारणा", "उत्तर लेखन"),
        plannedFeatures = listOf("गुजराती, हिंदी और अंग्रेज़ी में सहायता", "चीफ़ ऑर्केस्ट्रेटर ऑटो-रूटिंग", "पाठ्यक्रम आधारित संदर्भ"),
        actionLabel = "चीफ़ ऑर्केस्ट्रेटर खोलें"
    )
    DashboardModuleId.STUDY_NOTES -> ModuleCopy(
        title = "अध्ययन नोट्स",
        shortTitle = "स्टडी नोट्स",
        subtitle = "विषयवार संक्षिप्त सामग्री",
        description = "गुजरात और भारत का इतिहास, भूगोल, संविधान, अर्थव्यवस्था और संस्कृति के व्यवस्थित नोट्स।",
        filterTabs = listOf("संविधान", "इतिहास", "भूगोल", "अर्थव्यवस्था"),
        plannedFeatures = listOf("एजेंट-शोधित सारांश", "त्वरित रिवीज़न बिंदु", "बुकमार्क और टैगिंग"),
        actionLabel = "रिसर्च एजेंट खोलें"
    )
    DashboardModuleId.MCQ_PRACTICE -> ModuleCopy(
        title = "MCQ अभ्यास",
        shortTitle = "MCQ अभ्यास",
        subtitle = "विषयवार बहुविकल्पीय प्रश्न",
        description = "GPSC और UPSC स्तर के बहुविकल्पीय प्रश्नों का अभ्यास और स्पष्टीकरण।",
        filterTabs = listOf("दैनिक सेट", "विषयवार", "कठिन स्तर"),
        plannedFeatures = listOf("विस्तृत उत्तर व्याख्या", "नेगेटिव मार्किंग अभ्यास", "गलत प्रश्नों का दोहराव"),
        actionLabel = "MCQ एजेंट खोलें"
    )
    DashboardModuleId.PYQ -> ModuleCopy(
        title = "पिछले वर्षों के प्रश्न",
        shortTitle = "PYQ बैंक",
        subtitle = "ट्रेंड और वेटेज विश्लेषण",
        description = "GPSC, DySO, PSI और UPSC के पूर्व प्रश्नपत्र एवं विषयवार प्रवृत्ति।",
        filterTabs = listOf("GPSC", "DySO / STI", "वर्ग-3", "UPSC"),
        plannedFeatures = listOf("वर्षवार व विषयवार फ़िल्टर", "महत्वपूर्ण दोहराए जाने वाले विषय", "प्रश्न पैटर्न विश्लेषण"),
        actionLabel = "PYQ एजेंट खोलें"
    )
    DashboardModuleId.MOCK_TEST -> ModuleCopy(
        title = "मॉक टेस्ट",
        shortTitle = "मॉक टेस्ट",
        subtitle = "समयबद्ध परीक्षा अभ्यास",
        description = "टाइमर, अंक योजना और विस्तृत समीक्षा सहित वास्तविक परीक्षा जैसा अनुभव।",
        filterTabs = listOf("फुल लेंथ", "विषयवार", "मिनी टेस्ट"),
        plannedFeatures = listOf("समयबद्ध टेस्ट इंटरफ़ेस", "सटीकता एवं स्कोर रिपोर्ट", "कमजोर क्षेत्रों की पहचान"),
        actionLabel = "मॉक टेस्ट एजेंट खोलें"
    )
    DashboardModuleId.CURRENT_AFFAIRS -> ModuleCopy(
        title = "करंट अफेयर्स",
        shortTitle = "करंट अफेयर्स",
        subtitle = "गुजरात, राष्ट्रीय और वैश्विक",
        description = "दैनिक और मासिक समसामयिकी, सरकारी योजनाएं और परीक्षा-उपयोगी बिंदु।",
        filterTabs = listOf("गुजरात", "राष्ट्रीय", "योजनाएं", "मासिक"),
        plannedFeatures = listOf("तिथिवार दैनिक सारांश", "प्रीलिम्स व मेन्स दृष्टिकोण", "सरकारी योजनाओं का संकलन"),
        actionLabel = "करंट अफेयर्स एजेंट खोलें"
    )
    DashboardModuleId.SYLLABUS -> ModuleCopy(
        title = "पाठ्यक्रम",
        shortTitle = "सिलेबस",
        subtitle = "आधिकारिक विषय संरचना",
        description = "प्रारंभिक और मुख्य परीक्षा के प्रत्येक विषय की प्रगति ट्रैकिंग।",
        filterTabs = listOf("प्रीलिम्स", "मेन्स", "भाषा पेपर"),
        plannedFeatures = listOf("टॉपिक-वार प्रगति चिन्ह", "संदर्भ पुस्तक सूची", "PYQ और नोट्स से लिंक"),
        actionLabel = "सिलेबस एजेंट खोलें"
    )
    DashboardModuleId.PDF_KNOWLEDGE_BASE -> ModuleCopy(
        title = "PDF ज्ञान भंडार",
        shortTitle = "PDF लाइब्रेरी",
        subtitle = "आपके दस्तावेज़ और GCERT/NCERT",
        description = "पाठ्यपुस्तकों और निजी PDF नोट्स को सुरक्षित रूप से खोजने व अध्ययन करने का स्थान।",
        filterTabs = listOf("GCERT", "NCERT", "मेरी PDFs"),
        plannedFeatures = listOf("उपयोगकर्ता-सुरक्षित अपलोड", "दस्तावेज़ सारांश", "संदर्भ सहित प्रश्नोत्तर"),
        actionLabel = "नॉलेज बेस एजेंट खोलें"
    )
    DashboardModuleId.STUDY_PLANNER -> ModuleCopy(
        title = "अध्ययन योजनाकार",
        shortTitle = "स्टडी प्लानर",
        subtitle = "दैनिक एवं साप्ताहिक समय-सारणी",
        description = "परीक्षा तिथि और उपलब्ध समय के अनुसार संतुलित अध्ययन व रिवीज़न प्लान।",
        filterTabs = listOf("आज का प्लान", "साप्ताहिक", "रिवीज़न"),
        plannedFeatures = listOf("स्मार्ट टाइम-ब्लॉकिंग", "रिवीज़न रिमाइंडर", "बचे हुए टॉपिक्स का समायोजन"),
        actionLabel = "प्लानर एजेंट खोलें"
    )
    DashboardModuleId.PERFORMANCE_ANALYTICS -> ModuleCopy(
        title = "प्रदर्शन विश्लेषण",
        shortTitle = "एनालिटिक्स",
        subtitle = "सटीकता, गति और प्रगति",
        description = "अभ्यास और मॉक टेस्ट के आधार पर विषयवार मज़बूती व सुधार के सुझाव।",
        filterTabs = listOf("विषयवार", "सटीकता", "समय"),
        plannedFeatures = listOf("साप्ताहिक प्रगति ग्राफ़", "मज़बूत बनाम कमजोर विषय", "व्यक्तिगत सुधार योजना"),
        actionLabel = "एनालिटिक्स एजेंट खोलें"
    )
    DashboardModuleId.SAVED_QUESTIONS -> ModuleCopy(
        title = "सहेजे गए प्रश्न",
        shortTitle = "सहेजे गए",
        subtitle = "रिवीज़न बुकमार्क",
        description = "महत्वपूर्ण MCQs, PYQs और कठिन बिंदुओं का त्वरित पुनरावलोकन संग्रह।",
        filterTabs = listOf("सभी", "MCQ", "PYQ", "नोट्स"),
        plannedFeatures = listOf("विषयवार टैगिंग", "रिवीज़न क्विज़ निर्माण", "सुरक्षित व्यक्तिगत सिंक"),
        actionLabel = "पर्सनल ट्यूटर खोलें"
    )
    DashboardModuleId.PROFILE_SETTINGS -> ModuleCopy(
        title = "प्रोफ़ाइल और सेटिंग्स",
        shortTitle = "सेटिंग्स",
        subtitle = "भाषा, थीम और सुरक्षा",
        description = "भाषा चयन, लाइट/डार्क मोड, फ़ॉन्ट आकार, लक्ष्य परीक्षा और सुरक्षा सेटिंग्स।",
        filterTabs = listOf("सामान्य", "दिखावट", "सुरक्षा"),
        plannedFeatures = listOf("गुजराती, हिंदी, अंग्रेज़ी स्विच", "लाइट/डार्क/सिस्टम थीम", "सुगम्य फ़ॉन्ट स्केल"),
        actionLabel = "सेटिंग्स खोलें"
    )
}

private fun englishModuleCopy(id: DashboardModuleId): ModuleCopy = when (id) {
    DashboardModuleId.STUDY_ASSISTANT -> ModuleCopy(
        title = "AI Study Assistant",
        shortTitle = "Study Assistant",
        subtitle = "Multi-agent query guidance",
        description = "Unified interface that routes your exam questions through the Chief Orchestrator to the right specialist agent.",
        filterTabs = listOf("Dialogue", "Concept Clarity", "Answer Writing"),
        plannedFeatures = listOf("Gujarati, Hindi, and English support", "Chief Orchestrator auto-routing", "Syllabus-grounded citations"),
        actionLabel = "Open Chief Orchestrator"
    )
    DashboardModuleId.STUDY_NOTES -> ModuleCopy(
        title = "Study Notes",
        shortTitle = "Study Notes",
        subtitle = "Structured subject summaries",
        description = "Organized notes covering Gujarat history, geography, polity, economy, art & culture, and UPSC core papers.",
        filterTabs = listOf("Polity", "History", "Geography", "Economy"),
        plannedFeatures = listOf("Agent-researched summary cards", "Quick revision bullets", "Bookmark & personal tagging"),
        actionLabel = "Open Research Agent"
    )
    DashboardModuleId.MCQ_PRACTICE -> ModuleCopy(
        title = "MCQ Practice",
        shortTitle = "MCQ Practice",
        subtitle = "Topic-wise objective drills",
        description = "Practice multiple-choice questions calibrated to GPSC, Class 3, and UPSC examination standards.",
        filterTabs = listOf("Daily Set", "Topic-wise", "Challenge"),
        plannedFeatures = listOf("Detailed rationale for each option", "Negative-marking simulation", "Wrong-answer review queue"),
        actionLabel = "Open MCQ Agent"
    )
    DashboardModuleId.PYQ -> ModuleCopy(
        title = "Previous Year Questions",
        shortTitle = "PYQ Bank",
        subtitle = "Trend & weightage analysis",
        description = "Curated archive and pattern insights across GPSC, DySO, PSI, and UPSC previous question papers.",
        filterTabs = listOf("GPSC", "DySO / STI", "Class 3", "UPSC"),
        plannedFeatures = listOf("Year and topic filters", "High-frequency theme detector", "Exam weightage breakdown"),
        actionLabel = "Open PYQ Agent"
    )
    DashboardModuleId.MOCK_TEST -> ModuleCopy(
        title = "Mock Test",
        shortTitle = "Mock Test",
        subtitle = "Timed exam simulation",
        description = "Full-length and sectional mock exams with realistic timers, scoring breakdowns, and structured review.",
        filterTabs = listOf("Full Length", "Sectional", "Mini Test"),
        plannedFeatures = listOf("Timed exam environment", "Accuracy & pacing analysis", "Weak-area handoff to planner"),
        actionLabel = "Open Mock Test Agent"
    )
    DashboardModuleId.CURRENT_AFFAIRS -> ModuleCopy(
        title = "Current Affairs",
        shortTitle = "Current Affairs",
        subtitle = "Gujarat, national & global",
        description = "Daily and monthly exam-focused digests covering Gujarat state updates, government schemes, and national news.",
        filterTabs = listOf("Gujarat", "National", "Schemes", "Monthly"),
        plannedFeatures = listOf("Date-indexed brief digests", "Prelims & Mains angles", "Government scheme tracker"),
        actionLabel = "Open Current Affairs Agent"
    )
    DashboardModuleId.SYLLABUS -> ModuleCopy(
        title = "Syllabus",
        shortTitle = "Syllabus",
        subtitle = "Official topic hierarchy",
        description = "Track every paper, unit, and sub-topic across Prelims and Mains with direct links to notes and PYQs.",
        filterTabs = listOf("Prelims", "Mains", "Language Papers"),
        plannedFeatures = listOf("Unit completion checkboxes", "Standard booklist mapping", "Cross-linked PYQ weightage"),
        actionLabel = "Open Syllabus Agent"
    )
    DashboardModuleId.PDF_KNOWLEDGE_BASE -> ModuleCopy(
        title = "PDF Knowledge Base",
        shortTitle = "PDF Library",
        subtitle = "Your notes & GCERT/NCERT",
        description = "Private, access-controlled library for reference textbooks, circulars, and uploaded study PDFs.",
        filterTabs = listOf("GCERT", "NCERT", "My PDFs"),
        plannedFeatures = listOf("Auth-scoped document uploads", "Section summarization", "Citation-backed Q&A"),
        actionLabel = "Open Knowledge Base Agent"
    )
    DashboardModuleId.STUDY_PLANNER -> ModuleCopy(
        title = "Study Planner",
        shortTitle = "Study Planner",
        subtitle = "Daily & weekly schedules",
        description = "Adaptive timetables aligned to your exam date, available study hours, and spaced revision cycles.",
        filterTabs = listOf("Today", "Weekly", "Revision"),
        plannedFeatures = listOf("Structured time-blocking", "Spaced repetition slots", "Backlog auto-rebalancing"),
        actionLabel = "Open Planner Agent"
    )
    DashboardModuleId.PERFORMANCE_ANALYTICS -> ModuleCopy(
        title = "Performance Analytics",
        shortTitle = "Analytics",
        subtitle = "Accuracy, pace & mastery",
        description = "Visual insights into subject-wise strengths, time spent per question, and readiness progression.",
        filterTabs = listOf("By Subject", "Accuracy", "Pacing"),
        plannedFeatures = listOf("Weekly trend charts", "Strength vs gap matrix", "Actionable study recommendations"),
        actionLabel = "Open Analytics Agent"
    )
    DashboardModuleId.SAVED_QUESTIONS -> ModuleCopy(
        title = "Saved Questions",
        shortTitle = "Saved",
        subtitle = "Revision bookmarks",
        description = "Personal vault for bookmarked MCQs, tricky PYQs, and high-yield note excerpts for quick review.",
        filterTabs = listOf("All", "MCQ", "PYQ", "Notes"),
        plannedFeatures = listOf("Subject tagging", "Quick revision quiz mode", "Private user-scoped sync"),
        actionLabel = "Open Personal Tutor"
    )
    DashboardModuleId.PROFILE_SETTINGS -> ModuleCopy(
        title = "Profile & Settings",
        shortTitle = "Settings",
        subtitle = "Language, theme & security",
        description = "Configure language preference, Light/Dark mode, font scale, target exam track, and security status.",
        filterTabs = listOf("General", "Appearance", "Security"),
        plannedFeatures = listOf("Gujarati, Hindi & English switch", "Light / Dark / System theme", "Accessible font scaling"),
        actionLabel = "Open Settings"
    )
}
