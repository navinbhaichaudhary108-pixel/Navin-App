package com.example.core.localization

import com.example.core.model.AgentId

data class AgentCopy(
    val title: String,
    val roleTag: String,
    val summary: String,
    val inputHint: String,
    val modes: List<String>,
    val responsibilities: List<String>,
    val pipelineSteps: List<String>,
    val outputSchemaFields: List<String>
)

fun agentCopyFor(id: AgentId, language: AppLanguage): AgentCopy = when (language) {
    AppLanguage.GU -> gujaratiAgentCopy(id)
    AppLanguage.HI -> hindiAgentCopy(id)
    AppLanguage.EN -> englishAgentCopy(id)
}

private fun gujaratiAgentCopy(id: AgentId): AgentCopy = when (id) {
    AgentId.CHIEF_ORCHESTRATOR -> AgentCopy(
        title = "ચીફ ઓર્કેસ્ટ્રેટર એજન્ટ",
        roleTag = "કેન્દ્રીય સંકલનકર્તા",
        summary = "તમારા પ્રશ્નનો હેતુ સમજીને ૧૦ માંથી યોગ્ય નિષ્ણાત એજન્ટ પસંદ કરે છે અને પરિણામોને સુસંગત રીતે જોડે છે.",
        inputHint = "ઉદા.: GPSC માટે ગુજરાતની પંચાયતી રાજ વ્યવસ્થા પર નોટ્સ અને ૧૦ MCQ બનાવો",
        modes = listOf("ઓટો રૂટ", "મલ્ટિ-સ્ટેપ", "રિવ્યુ"),
        responsibilities = listOf("વપરાશકર્તાના હેતુની ઓળખ", "એજન્ટ-ટુ-એજન્ટ કાર્ય વહેંચણી", "ભાષા અને ગુણવત્તા ચકાસણી"),
        pipelineSteps = listOf("ઇનપુટ ચકાસણી", "એજન્ટ પસંદગી", "સુરક્ષિત એક્ઝિક્યુશન (ફેઝ ૨)", "સંકલિત જવાબ"),
        outputSchemaFields = listOf("selectedAgents[]", "routingReason", "language", "finalStructuredResponse")
    )
    AgentId.RESEARCH -> AgentCopy(
        title = "રિસર્ચ એજન્ટ",
        roleTag = "સંશોધન અને નોટ્સ",
        summary = "પ્રામાણિક સ્ત્રોતો અને અભ્યાસક્રમના આધારે ઊંડાણપૂર્વક, પરીક્ષાલક્ષી નોટ્સ તૈયાર કરવાનું માળખું.",
        inputHint = "ઉદા.: ૧૮૫૭નો વિપ્લવ અને ગુજરાત",
        modes = listOf("સંક્ષિપ્ત", "વિગતવાર", "મેઇન્સ"),
        responsibilities = listOf("વિષયનું સ્પષ્ટ વર્ગીકરણ", "મહત્વના તથ્યો અને તારીખો", "સંદર્ભ સ્ત્રોત નોંધ"),
        pipelineSteps = listOf("ટોપિક વિશ્લેષણ", "મુખ્ય મુદ્દાઓની રચના", "તથ્ય ચકાસણી", "નોટ્સ ફોર્મેટ"),
        outputSchemaFields = listOf("topic", "keyPoints[]", "timeline[]", "sourceNotes[]")
    )
    AgentId.SYLLABUS -> AgentCopy(
        title = "સિલેબસ એજન્ટ",
        roleTag = "અભ્યાસક્રમ મેપિંગ",
        summary = "કોઈ પણ વિષયને GPSC અથવા UPSC ના સત્તાવાર અભ્યાસક્રમના યુનિટ અને પેટા-યુનિટ સાથે જોડે છે.",
        inputHint = "ઉદા.: DySO પ્રિલિમ્સ અને મેઇન્સ વચ્ચેના સામાન્ય વિષયો",
        modes = listOf("મેપિંગ", "વેઇટેજ", "બુકલિસ્ટ"),
        responsibilities = listOf("પેપર મુજબ યુનિટ વિભાજન", "ઓવરલેપ થતા વિષયોની યાદી", "સંદર્ભ પુસ્તક ભલામણ"),
        pipelineSteps = listOf("પરીક્ષા પસંદગી", "અભ્યાસક્રમ મેચિંગ", "પ્રાથમિકતા ક્રમ", "સ્ટ્રક્ચર્ડ આઉટપુટ"),
        outputSchemaFields = listOf("exam", "paper", "units[]", "recommendedBooks[]")
    )
    AgentId.PYQ_ANALYSIS -> AgentCopy(
        title = "PYQ વિશ્લેષણ એજન્ટ",
        roleTag = "ટ્રેન્ડ એનાલિસ્ટ",
        summary = "પાછલા વર્ષના પ્રશ્નોના આધારે વિષયનું ભારણ, પ્રશ્નની ઊંડાઈ અને વારંવાર પૂછાતા મુદ્દાઓનું વિશ્લેષણ.",
        inputHint = "ઉદા.: ૨૦૧૮–૨૦૨૫ માં GPSC ભારતીય બંધારણના ટોપિક્સ",
        modes = listOf("ટ્રેન્ડ", "વેઇટેજ", "પેટર્ન"),
        responsibilities = listOf("વર્ષવાર આવૃત્તિ ગણતરી", "મુશ્કેલી સ્તર વર્ગીકરણ", "ફોકસ વિસ્તારોની ઓળખ"),
        pipelineSteps = listOf("PYQ ફિલ્ટરિંગ", "ટોપિક ક્લસ્ટરિંગ", "આંકડાકીય સારાંશ", "રિપોર્ટ તૈયારી"),
        outputSchemaFields = listOf("yearRange", "topicFrequency[]", "difficultySplit", "focusAreas[]")
    )
    AgentId.MCQ_GENERATION -> AgentCopy(
        title = "MCQ જનરેશન એજન્ટ",
        roleTag = "પ્રશ્ન નિર્માતા",
        summary = "પરીક્ષાના સ્તરને અનુરૂપ નિવેદન-આધારિત અને સીધા MCQ પ્રશ્નો તથા વિગતવાર સમજૂતી તૈયાર કરે છે.",
        inputHint = "ઉદા.: ગુજરાતના જિલ્લાઓ અને નદીઓ પર ૧૦ MCQ",
        modes = listOf("સીધા MCQ", "નિવેદન આધારિત", "જોડકાં"),
        responsibilities = listOf("૪ સંતુલિત વિકલ્પો", "સચોટ ઉત્તર ચાવી", "સમજૂતી અને સંદર્ભ"),
        pipelineSteps = listOf("બ્લુપ્રિન્ટ પસંદગી", "પ્રશ્ન રચના", "ઉત્તર ચકાસણી", "ક્વિઝ સ્કીમા"),
        outputSchemaFields = listOf("question", "options[4]", "correctIndex", "explanation")
    )
    AgentId.CURRENT_AFFAIRS -> AgentCopy(
        title = "કરંટ અફેર્સ એજન્ટ",
        roleTag = "વર્તમાન પ્રવાહ",
        summary = "દૈનિક સમાચારો અને સરકારી યોજનાઓને GPSC/UPSC પ્રિલિમ્સ અને મેઇન્સના દ્રષ્ટિકોણથી ગોઠવે છે.",
        inputHint = "ઉદા.: ગુજરાતની નવી ઔદ્યોગિક અને શિક્ષણ યોજનાઓ",
        modes = listOf("દૈનિક", "માસિક", "યોજનાઓ"),
        responsibilities = listOf("મહત્વના સમાચારની પસંદગી", "ગુજરાત-કેન્દ્ર સંબંધ જોડાણ", "મુખ્ય પરીક્ષા પ્રશ્ન એંગલ"),
        pipelineSteps = listOf("સમાચાર વર્ગીકરણ", "સિલેબસ લિંક", "મુખ્ય મુદ્દા", "MCQs સૂચન"),
        outputSchemaFields = listOf("headline", "category", "syllabusLink", "examTakeaways[]")
    )
    AgentId.PERSONAL_TUTOR -> AgentCopy(
        title = "પર્સનલ ટ્યુટર એજન્ટ",
        roleTag = "એક-એક માર્ગદર્શક",
        summary = "અઘરા વિષયોને સરળ ગુજરાતી, ઉદાહરણો અને સ્ટેપ-બાય-સ્ટેપ સમજૂતી દ્વારા શીખવતો માર્ગદર્શક.",
        inputHint = "ઉદા.: નાણાકીય નીતિ અને મોનેટરી પોલિસી વચ્ચેનો તફાવત સમજાવો",
        modes = listOf("સરળ સમજૂતી", "ઉદાહરણ", "મેઇન્સ જવાબ"),
        responsibilities = listOf("શંકાનું સ્પષ્ટ નિરાકરણ", "સ્ટેપ-બાય-સ્ટેપ માર્ગદર્શન", "યાદ રાખવાની ટિપ્સ"),
        pipelineSteps = listOf("સ્તર ઓળખ", "સરળ સમજૂતી", "ઉદાહરણ જોડાણ", "ઝડપી તપાસ"),
        outputSchemaFields = listOf("conceptSummary", "examples[]", "commonMistakes[]", "checkQuestion")
    )
    AgentId.MOCK_TEST -> AgentCopy(
        title = "મોક ટેસ્ટ એજન્ટ",
        roleTag = "ટેસ્ટ ડિઝાઇનર",
        summary = "અધિકૃત પરીક્ષા પેટર્ન અને વિભાગીય ભારણ મુજબ સંપૂર્ણ મોક ટેસ્ટ પેપરનું માળખું બનાવે છે.",
        inputHint = "ઉદા.: PSI પ્રિલિમ્સ માટે ૫૦ પ્રશ્નોનો મિની મોક ટેસ્ટ",
        modes = listOf("મિની", "વિભાગીય", "ફુલ લેન્થ"),
        responsibilities = listOf("વિષયવાર સંતુલન", "સમય અને માર્કિંગ નિયમ", "ટેસ્ટ પછીનું વિશ્લેષણ"),
        pipelineSteps = listOf("પરીક્ષા પેટર્ન", "વિભાગીય ફાળવણી", "ટાઇમર રૂપરેખા", "મૂલ્યાંકન કી"),
        outputSchemaFields = listOf("testTitle", "durationMinutes", "markingScheme", "sections[]")
    )
    AgentId.PERFORMANCE_ANALYTICS -> AgentCopy(
        title = "પ્રદર્શન વિશ્લેષણ એજન્ટ",
        roleTag = "ડેટા કોચ",
        summary = "તમારા ટેસ્ટ સ્કોર અને સમયના આધારે મજબૂત વિષયો, નબળા મુદ્દાઓ અને ચોકસાઈ સુધારવાની સલાહ.",
        inputHint = "ઉદા.: મારા છેલ્લા ૩ મોક ટેસ્ટના ગણિત અને બંધારણના આંકડા સમીક્ષા કરો",
        modes = listOf("વિષયવાર", "સમય વ્યવસ્થાપન", "પ્રગતિ"),
        responsibilities = listOf("ચોકસાઈ vs ઝડપ વિશ્લેષણ", "નેગેટિવ માર્કિંગ ઘટાડા સૂચન", "લક્ષ્ય ગેપ રિપોર્ટ"),
        pipelineSteps = listOf("સ્કોર એકત્રીકરણ", "કમજોર વિસ્તાર ઓળખ", "સુધારણા પ્લાન", "પ્લાનર લિંક"),
        outputSchemaFields = listOf("accuracyPercent", "strongTopics[]", "weakTopics[]", "nextActions[]")
    )
    AgentId.KNOWLEDGE_BASE -> AgentCopy(
        title = "નોલેજ બેઝ એજન્ટ",
        roleTag = "દસ્તાવેજ ઇન્ડેક્સર",
        summary = "તમારી GCERT, NCERT અને ખાનગી PDF નોટ્સમાંથી સંદર્ભ આધારિત શોધ અને સારાંશ આપે છે.",
        inputHint = "ઉદા.: ધોરણ ૧૧ ઇતિહાસ PDF માંથી મુખ્ય પ્રકરણોનો સારાંશ",
        modes = listOf("PDF શોધ", "સારાંશ", "સંદર્ભ Q&A"),
        responsibilities = listOf("ખાનગી દસ્તાવેજ વિભાજન", "સચોટ પેજ સંદર્ભ", "અધિકૃત સ્ત્રોત સીમા"),
        pipelineSteps = listOf("દસ્તાવેજ ચકાસણી", "વિભાગ ઇન્ડેક્સિંગ", "સંદર્ભ શોધ", "ટાંકણ સહિત જવાબ"),
        outputSchemaFields = listOf("documentId", "matchedChunks[]", "citations[]", "groundedAnswer")
    )
    AgentId.STUDY_PLANNER -> AgentCopy(
        title = "સ્ટડી પ્લાનર એજન્ટ",
        roleTag = "સમયપત્રક નિર્માતા",
        summary = "પરીક્ષાની તારીખ અને ઉપલબ્ધ કલાકો પ્રમાણે વાસ્તવિક દૈનિક, સાપ્તાહિક અને રિવિઝન યોજના બનાવે છે.",
        inputHint = "ઉદા.: દરરોજ ૪ કલાક સાથે ૯૦ દિવસનો GPSC પ્રિલિમ્સ પ્લાન",
        modes = listOf("દૈનિક", "સાપ્તાહિક", "૯૦-દિવસ"),
        responsibilities = listOf("વાસ્તવિક કલાક ફાળવણી", "સ્પેસ્ડ રિવિઝન સ્લોટ્સ", "બાકી કામનું પુનઃઆયોજન"),
        pipelineSteps = listOf("લક્ષ્ય તારીખ", "કલાક ગણતરી", "વિષય સંતુલન", "ચેકલિસ્ટ પ્લાન"),
        outputSchemaFields = listOf("durationDays", "dailyHours", "scheduleBlocks[]", "revisionMilestones[]")
    )
}

private fun hindiAgentCopy(id: AgentId): AgentCopy = when (id) {
    AgentId.CHIEF_ORCHESTRATOR -> AgentCopy(
        title = "चीफ़ ऑर्केस्ट्रेटर एजेंट",
        roleTag = "केंद्रीय समन्वयक",
        summary = "आपके प्रश्न के उद्देश्य को समझकर 10 में से सही विशेषज्ञ एजेंट का चयन करता है और उत्तर को सुसंगत रूप से जोड़ता है।",
        inputHint = "उदा.: GPSC हेतु गुजरात पंचायती राज पर नोट्स और 10 MCQ तैयार करें",
        modes = listOf("ऑटो रूट", "मल्टी-स्टेप", "समीक्षा"),
        responsibilities = listOf("प्रश्न उद्देश्य पहचान", "एजेंट कार्य वितरण", "भाषा एवं गुणवत्ता जांच"),
        pipelineSteps = listOf("इनपुट जांच", "एजेंट चयन", "सुरक्षित निष्पादन (फ़ेज़ 2)", "समेकित उत्तर"),
        outputSchemaFields = listOf("selectedAgents[]", "routingReason", "language", "finalStructuredResponse")
    )
    AgentId.RESEARCH -> AgentCopy(
        title = "रिसर्च एजेंट",
        roleTag = "शोध और नोट्स",
        summary = "प्रामाणिक स्रोतों और पाठ्यक्रम के आधार पर गहन, परीक्षा-उपयोगी नोट्स की संरचना तैयार करता है।",
        inputHint = "उदा.: 1857 की क्रांति और गुजरात",
        modes = listOf("संक्षिप्त", "विस्तृत", "मेन्स"),
        responsibilities = listOf("स्पष्ट विषय संरचना", "महत्वपूर्ण तिथियां और तथ्य", "संदर्भ नोट्स"),
        pipelineSteps = listOf("टॉपिक विश्लेषण", "मुख्य बिंदु संकलन", "तथ्य सत्यापन", "नोट्स प्रारूप"),
        outputSchemaFields = listOf("topic", "keyPoints[]", "timeline[]", "sourceNotes[]")
    )
    AgentId.SYLLABUS -> AgentCopy(
        title = "सिलेबस एजेंट",
        roleTag = "पाठ्यक्रम मैपिंग",
        summary = "किसी भी विषय को GPSC या UPSC के आधिकारिक पाठ्यक्रम और इकाइयों से जोड़ता है।",
        inputHint = "उदा.: DySO प्रीलिम्स और मेन्स के साझा विषय",
        modes = listOf("मैपिंग", "वेटेज", "बुकलिस्ट"),
        responsibilities = listOf("पेपर-वार इकाई विभाजन", "ओवरलैपिंग विषय पहचान", "पुस्तक सुझाव"),
        pipelineSteps = listOf("परीक्षा चयन", "सिलेबस मिलान", "प्राथमिकता क्रम", "संरचित आउटपुट"),
        outputSchemaFields = listOf("exam", "paper", "units[]", "recommendedBooks[]")
    )
    AgentId.PYQ_ANALYSIS -> AgentCopy(
        title = "PYQ विश्लेषण एजेंट",
        roleTag = "ट्रेंड विश्लेषक",
        summary = "पिछले वर्षों के प्रश्नपत्रों से विषय का वेटेज, कठिनाई स्तर और बार-बार पूछे जाने वाले विषयों का विश्लेषण।",
        inputHint = "उदा.: 2018–2025 के GPSC भारतीय संविधान विषय",
        modes = listOf("ट्रेंड", "वेटेज", "पैटर्न"),
        responsibilities = listOf("वर्षवार आवृत्ति", "कठिनाई वर्गीकरण", "प्रमुख फोकस क्षेत्र"),
        pipelineSteps = listOf("PYQ फ़िल्टरिंग", "टॉपिक समूहन", "आंकड़ा सारांश", "रिपोर्ट निर्माण"),
        outputSchemaFields = listOf("yearRange", "topicFrequency[]", "difficultySplit", "focusAreas[]")
    )
    AgentId.MCQ_GENERATION -> AgentCopy(
        title = "MCQ जनरेशन एजेंट",
        roleTag = "प्रश्न निर्माता",
        summary = "परीक्षा मानकों के अनुरूप प्रत्यक्ष व कथन-आधारित MCQ और स्पष्टीकरण बनाता है।",
        inputHint = "उदा.: गुजरात की नदियों और जिलों पर 10 MCQ",
        modes = listOf("प्रत्यक्ष MCQ", "कथन आधारित", "मिलान"),
        responsibilities = listOf("4 संतुलित विकल्प", "सटीक उत्तर कुंजी", "स्पष्ट व्याख्या"),
        pipelineSteps = listOf("ब्लूप्रिंट चयन", "प्रश्न निर्माण", "उत्तर सत्यापन", "क्विज़ स्कीमा"),
        outputSchemaFields = listOf("question", "options[4]", "correctIndex", "explanation")
    )
    AgentId.CURRENT_AFFAIRS -> AgentCopy(
        title = "करंट अफेयर्स एजेंट",
        roleTag = "समसामयिकी",
        summary = "दैनिक समाचारों और सरकारी योजनाओं को प्रीलिम्स व मेन्स दृष्टिकोण से संकलित करता है।",
        inputHint = "उदा.: गुजरात की नवीन औद्योगिक एवं शिक्षा योजनाएं",
        modes = listOf("दैनिक", "मासिक", "योजनाएं"),
        responsibilities = listOf("महत्वपूर्ण घटना चयन", "राज्य-केंद्र संदर्भ", "मेन्स प्रश्न कोण"),
        pipelineSteps = listOf("समाचार वर्गीकरण", "सिलेबस लिंक", "मुख्य बिंदु", "MCQ सुझाव"),
        outputSchemaFields = listOf("headline", "category", "syllabusLink", "examTakeaways[]")
    )
    AgentId.PERSONAL_TUTOR -> AgentCopy(
        title = "पर्सनल ट्यूटर एजेंट",
        roleTag = "व्यक्तिगत मार्गदर्शक",
        summary = "कठिन विषयों को सरल भाषा, उदाहरणों और चरणबद्ध व्याख्या से समझाने वाला ट्यूटर इंटरफ़ेस।",
        inputHint = "उदा.: राजकोषीय नीति और मौद्रिक नीति में अंतर समझाएं",
        modes = listOf("सरल व्याख्या", "उदाहरण", "मेन्स उत्तर"),
        responsibilities = listOf("शंका समाधान", "चरणबद्ध मार्गदर्शन", "स्मरण सुझाव"),
        pipelineSteps = listOf("स्तर पहचान", "सरल समझ", "उदाहरण", "त्वरित जांच"),
        outputSchemaFields = listOf("conceptSummary", "examples[]", "commonMistakes[]", "checkQuestion")
    )
    AgentId.MOCK_TEST -> AgentCopy(
        title = "मॉक टेस्ट एजेंट",
        roleTag = "टेस्ट डिज़ाइनर",
        summary = "आधिकारिक परीक्षा पैटर्न और अंक विभाजन के अनुसार पूर्ण मॉक टेस्ट प्रारूप तैयार करता है।",
        inputHint = "उदा.: PSI प्रीलिम्स के लिए 50 प्रश्नों का मिनी मॉक टेस्ट",
        modes = listOf("मिनी", "विषयवार", "फुल लेंथ"),
        responsibilities = listOf("विषय संतुलन", "समय व मार्किंग नियम", "परीक्षा पश्चात समीक्षा"),
        pipelineSteps = listOf("परीक्षा पैटर्न", "अनुभाग आवंटन", "टाइमर सेटअप", "मूल्यांकन कुंजी"),
        outputSchemaFields = listOf("testTitle", "durationMinutes", "markingScheme", "sections[]")
    )
    AgentId.PERFORMANCE_ANALYTICS -> AgentCopy(
        title = "प्रदर्शन विश्लेषण एजेंट",
        roleTag = "डेटा कोच",
        summary = "टेस्ट स्कोर और समय के आधार पर मज़बूत विषयों, कमजोर बिंदुओं और सुधार की सलाह।",
        inputHint = "उदा.: पिछले 3 मॉक टेस्ट के गणित और संविधान प्रदर्शन की समीक्षा",
        modes = listOf("विषयवार", "समय प्रबंधन", "प्रगति"),
        responsibilities = listOf("सटीकता बनाम गति", "नेगेटिव मार्किंग नियंत्रण", "लक्ष्य अंतर रिपोर्ट"),
        pipelineSteps = listOf("स्कोर संकलन", "कमजोर क्षेत्र पहचान", "सुधार योजना", "प्लानर लिंक"),
        outputSchemaFields = listOf("accuracyPercent", "strongTopics[]", "weakTopics[]", "nextActions[]")
    )
    AgentId.KNOWLEDGE_BASE -> AgentCopy(
        title = "नॉलेज बेस एजेंट",
        roleTag = "दस्तावेज़ इंडेक्सर",
        summary = "आपकी GCERT, NCERT और निजी PDF नोट्स से संदर्भ-आधारित खोज और सारांश।",
        inputHint = "उदा.: कक्षा 11 इतिहास PDF से मुख्य अध्यायों का सारांश",
        modes = listOf("PDF खोज", "सारांश", "संदर्भ Q&A"),
        responsibilities = listOf("निजी दस्तावेज़ विभाजन", "सटीक पृष्ठ संदर्भ", "स्रोत सीमा पालन"),
        pipelineSteps = listOf("दस्तावेज़ जांच", "अनुभाग इंडेक्स", "संदर्भ खोज", "उद्धरण सहित उत्तर"),
        outputSchemaFields = listOf("documentId", "matchedChunks[]", "citations[]", "groundedAnswer")
    )
    AgentId.STUDY_PLANNER -> AgentCopy(
        title = "स्टडी प्लानर एजेंट",
        roleTag = "समय-सारणी निर्माता",
        summary = "परीक्षा तिथि और उपलब्ध घंटों के अनुसार व्यावहारिक दैनिक, साप्ताहिक और रिवीज़न योजना।",
        inputHint = "उदा.: प्रतिदिन 4 घंटे के साथ 90 दिन का GPSC प्रीलिम्स प्लान",
        modes = listOf("दैनिक", "साप्ताहिक", "90-दिन"),
        responsibilities = listOf("व्यावहारिक समय विभाजन", "स्पेस्ड रिवीज़न स्लॉट", "बकाया विषय समायोजन"),
        pipelineSteps = listOf("लक्ष्य तिथि", "घंटे गणना", "विषय संतुलन", "चेकलिस्ट प्लान"),
        outputSchemaFields = listOf("durationDays", "dailyHours", "scheduleBlocks[]", "revisionMilestones[]")
    )
}

private fun englishAgentCopy(id: AgentId): AgentCopy = when (id) {
    AgentId.CHIEF_ORCHESTRATOR -> AgentCopy(
        title = "Chief Orchestrator Agent",
        roleTag = "Central Coordinator",
        summary = "Interprets user intent, routes tasks across the 10 specialist agents, and composes a unified, language-matched response.",
        inputHint = "e.g., Build notes and 10 MCQs on Panchayati Raj in Gujarat for GPSC",
        modes = listOf("Auto Route", "Multi-Step", "Review"),
        responsibilities = listOf("Intent classification & triage", "Specialist agent task delegation", "Language & quality verification"),
        pipelineSteps = listOf("Input Validation", "Agent Routing", "Secure Execution (Phase 2)", "Unified Response"),
        outputSchemaFields = listOf("selectedAgents[]", "routingReason", "language", "finalStructuredResponse")
    )
    AgentId.RESEARCH -> AgentCopy(
        title = "Research Agent",
        roleTag = "Research & Notes",
        summary = "Synthesizes syllabus-aligned, structured revision notes grounded in authoritative reference frameworks.",
        inputHint = "e.g., Revolt of 1857 and its impact in Gujarat",
        modes = listOf("Concise", "Detailed", "Mains"),
        responsibilities = listOf("Structured topic breakdowns", "Key dates & factual anchors", "Source citation tracking"),
        pipelineSteps = listOf("Topic Decomposition", "Core Synthesis", "Fact Verification", "Notes Schema"),
        outputSchemaFields = listOf("topic", "keyPoints[]", "timeline[]", "sourceNotes[]")
    )
    AgentId.SYLLABUS -> AgentCopy(
        title = "Syllabus Agent",
        roleTag = "Curriculum Mapping",
        summary = "Maps any study topic to official GPSC and UPSC syllabus papers, units, and standard reference books.",
        inputHint = "e.g., Overlapping units between DySO Prelims and Mains",
        modes = listOf("Mapping", "Weightage", "Booklist"),
        responsibilities = listOf("Unit-level classification", "Cross-exam overlap detection", "Booklist alignment"),
        pipelineSteps = listOf("Exam Selection", "Syllabus Matching", "Priority Ordering", "Structured Output"),
        outputSchemaFields = listOf("exam", "paper", "units[]", "recommendedBooks[]")
    )
    AgentId.PYQ_ANALYSIS -> AgentCopy(
        title = "PYQ Analysis Agent",
        roleTag = "Trend Analyst",
        summary = "Examines previous year question archives to surface weightage trends, recurring sub-topics, and difficulty shifts.",
        inputHint = "e.g., GPSC Indian Polity question trends (2018–2025)",
        modes = listOf("Trends", "Weightage", "Patterns"),
        responsibilities = listOf("Year-wise frequency analysis", "Difficulty tiering", "High-yield focus detection"),
        pipelineSteps = listOf("PYQ Filtering", "Topic Clustering", "Statistical Summary", "Insight Report"),
        outputSchemaFields = listOf("yearRange", "topicFrequency[]", "difficultySplit", "focusAreas[]")
    )
    AgentId.MCQ_GENERATION -> AgentCopy(
        title = "MCQ Generation Agent",
        roleTag = "Question Author",
        summary = "Creates exam-calibrated direct, statement-based, and match-the-column MCQs with structured explanations.",
        inputHint = "e.g., 10 MCQs on rivers and districts of Gujarat",
        modes = listOf("Direct MCQ", "Statement", "Match Pair"),
        responsibilities = listOf("4 balanced distractors", "Verified answer key", "Conceptual explanation"),
        pipelineSteps = listOf("Blueprint Selection", "Item Drafting", "Key Verification", "Quiz Schema"),
        outputSchemaFields = listOf("question", "options[4]", "correctIndex", "explanation")
    )
    AgentId.CURRENT_AFFAIRS -> AgentCopy(
        title = "Current Affairs Agent",
        roleTag = "News & Schemes",
        summary = "Structures daily news, Gujarat state schemes, and national updates into Prelims and Mains revision briefs.",
        inputHint = "e.g., Recent industrial and education policies in Gujarat",
        modes = listOf("Daily", "Monthly", "Schemes"),
        responsibilities = listOf("High-signal news curation", "Gujarat-India policy linkage", "Exam question framing"),
        pipelineSteps = listOf("News Classification", "Syllabus Link", "Key Takeaways", "MCQ Prompts"),
        outputSchemaFields = listOf("headline", "category", "syllabusLink", "examTakeaways[]")
    )
    AgentId.PERSONAL_TUTOR -> AgentCopy(
        title = "Personal Tutor Agent",
        roleTag = "1-on-1 Mentor",
        summary = "Breaks down complex concepts step by step using clear analogies, bilingual terminology, and comprehension checks.",
        inputHint = "e.g., Explain fiscal policy vs monetary policy simply",
        modes = listOf("Simple Guide", "Examples", "Mains Answer"),
        responsibilities = listOf("Adaptive doubt clearing", "Step-by-step scaffolding", "Common mistake alerts"),
        pipelineSteps = listOf("Level Detection", "Concept Breakdown", "Analogy Mapping", "Quick Check"),
        outputSchemaFields = listOf("conceptSummary", "examples[]", "commonMistakes[]", "checkQuestion")
    )
    AgentId.MOCK_TEST -> AgentCopy(
        title = "Mock Test Agent",
        roleTag = "Exam Designer",
        summary = "Assembles realistic timed mock test blueprints respecting official paper weightage and marking rules.",
        inputHint = "e.g., 50-question mini mock test for PSI Prelims",
        modes = listOf("Mini", "Sectional", "Full Length"),
        responsibilities = listOf("Balanced section quotas", "Timer & marking scheme rules", "Post-test review handoff"),
        pipelineSteps = listOf("Pattern Lookup", "Section Allocation", "Timer Config", "Scoring Rubric"),
        outputSchemaFields = listOf("testTitle", "durationMinutes", "markingScheme", "sections[]")
    )
    AgentId.PERFORMANCE_ANALYTICS -> AgentCopy(
        title = "Performance Analytics Agent",
        roleTag = "Data Coach",
        summary = "Analyzes test accuracy, pacing, and negative marks to surface concrete improvement priorities.",
        inputHint = "e.g., Review my accuracy across the last 3 mock tests",
        modes = listOf("By Subject", "Pacing", "Mastery"),
        responsibilities = listOf("Accuracy vs speed breakdown", "Negative-marking diagnostics", "Priority gap report"),
        pipelineSteps = listOf("Score Aggregation", "Gap Detection", "Action Plan", "Planner Sync"),
        outputSchemaFields = listOf("accuracyPercent", "strongTopics[]", "weakTopics[]", "nextActions[]")
    )
    AgentId.KNOWLEDGE_BASE -> AgentCopy(
        title = "Knowledge Base Agent",
        roleTag = "Document Indexer",
        summary = "Retrieves grounded passages and citations from your private GCERT, NCERT, and uploaded PDF library.",
        inputHint = "e.g., Summarize key chapters from Class 11 History PDF",
        modes = listOf("PDF Search", "Summarize", "Cited Q&A"),
        responsibilities = listOf("Auth-scoped document chunking", "Page-level citations", "Source boundary enforcement"),
        pipelineSteps = listOf("Access Check", "Chunk Indexing", "Passage Retrieval", "Cited Output"),
        outputSchemaFields = listOf("documentId", "matchedChunks[]", "citations[]", "groundedAnswer")
    )
    AgentId.STUDY_PLANNER -> AgentCopy(
        title = "Study Planner Agent",
        roleTag = "Schedule Architect",
        summary = "Generates realistic daily, weekly, and countdown study plans integrating spaced revision slots.",
        inputHint = "e.g., 90-day GPSC Prelims plan with 4 hours per day",
        modes = listOf("Daily", "Weekly", "90-Day"),
        responsibilities = listOf("Realistic hour allocation", "Spaced repetition blocks", "Backlog rebalancing"),
        pipelineSteps = listOf("Target Date", "Capacity Budget", "Subject Balance", "Checklist Plan"),
        outputSchemaFields = listOf("durationDays", "dailyHours", "scheduleBlocks[]", "revisionMilestones[]")
    )
}
