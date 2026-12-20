package com.example.core.data

import com.example.core.localization.AppLanguage

data class SyllabusNanoTopic(val id: String, val gu: String, val hi: String, val en: String) {
    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.GU -> gu
        AppLanguage.HI -> hi
        AppLanguage.EN -> en
    }
}

data class SyllabusMicroTopic(
    val id: String,
    val gu: String,
    val hi: String,
    val en: String,
    val nanoTopics: List<SyllabusNanoTopic>
) {
    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.GU -> gu
        AppLanguage.HI -> hi
        AppLanguage.EN -> en
    }
}

data class SyllabusTopic(
    val id: String,
    val gu: String,
    val hi: String,
    val en: String,
    val microTopics: List<SyllabusMicroTopic>
) {
    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.GU -> gu
        AppLanguage.HI -> hi
        AppLanguage.EN -> en
    }
}

data class SyllabusSubject(
    val id: String,
    val gu: String,
    val hi: String,
    val en: String,
    val topics: List<SyllabusTopic>
) {
    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.GU -> gu
        AppLanguage.HI -> hi
        AppLanguage.EN -> en
    }

    fun allNanoIds(): List<String> = topics.flatMap { t ->
        t.microTopics.flatMap { m -> m.nanoTopics.map { it.id } }
    }
}

object SyllabusData {
    val subjects: List<SyllabusSubject> = listOf(
        SyllabusSubject(
            id = "polity",
            gu = "ભારતીય બંધારણ અને રાજવ્યવસ્થા",
            hi = "भारतीय संविधान एवं राजव्यवस्था",
            en = "Indian Polity & Governance",
            topics = listOf(
                SyllabusTopic(
                    id = "polity_const",
                    gu = "બંધારણીય માળખું",
                    hi = "संवैधानिक ढांचा",
                    en = "Constitutional Framework",
                    microTopics = listOf(
                        SyllabusMicroTopic(
                            id = "polity_fr",
                            gu = "મૂળભૂત અધિકારો અને ફરજો",
                            hi = "मौलिक अधिकार एवं कर्तव्य",
                            en = "Fundamental Rights & Duties",
                            nanoTopics = listOf(
                                SyllabusNanoTopic("n_pol_1", "અનુચ્છેદ ૧૪–૧૮: સમાનતાનો અધિકાર", "अनुच्छेद 14–18: समानता का अधिकार", "Articles 14–18: Right to Equality"),
                                SyllabusNanoTopic("n_pol_2", "અનુચ્છેદ ૧૯–૨૨: સ્વતંત્રતાનો અધિકાર", "अनुच्छेद 19–22: स्वतंत्रता का अधिकार", "Articles 19–22: Right to Freedom"),
                                SyllabusNanoTopic("n_pol_3", "અનુચ્છેદ ૩૨: બંધારણીય ઇલાજોનો અધિકાર", "अनुच्छेद 32: संवैधानिक उपचारों का अधिकार", "Article 32: Constitutional Remedies")
                            )
                        ),
                        SyllabusMicroTopic(
                            id = "polity_dpsp",
                            gu = "રાજ્યનીતિના માર્ગદર્શક સિદ્ધાંતો",
                            hi = "राज्य नीति के निर्देशक तत्व",
                            en = "Directive Principles (DPSP)",
                            nanoTopics = listOf(
                                SyllabusNanoTopic("n_pol_4", "સમાજવાદી અને ગાંધીવાદી સિદ્ધાંતો", "समाजवादी व गांधीवादी सिद्धांत", "Socialistic & Gandhian Principles"),
                                SyllabusNanoTopic("n_pol_5", "અનુચ્છેદ ૪૪: સમાન નાગરિક સંહિતા", "अनुच्छेद 44: समान नागरिक संहिता", "Article 44: Uniform Civil Code")
                            )
                        )
                    )
                ),
                SyllabusTopic(
                    id = "polity_panchayat",
                    gu = "પંચાયતી રાજ (ગુજરાત સંદર્ભ)",
                    hi = "पंचायती राज (गुजरात संदर्भ)",
                    en = "Panchayati Raj (Gujarat Focus)",
                    microTopics = listOf(
                        SyllabusMicroTopic(
                            id = "polity_73",
                            gu = "૭૩મો અને ૭૪મો સુધારો",
                            hi = "73वां और 74वां संशोधन",
                            en = "73rd & 74th Amendments",
                            nanoTopics = listOf(
                                SyllabusNanoTopic("n_pol_6", "બળવંતરાય મહેતા સમિતિ ભલામણો", "बलवंतराय मेहता समिति सिफारिशें", "Balwantrai Mehta Committee"),
                                SyllabusNanoTopic("n_pol_7", "ગુજરાત પંચાયત અધિનિયમ, ૧૯૯૩", "गुजरात पंचायत अधिनियम, 1993", "Gujarat Panchayats Act, 1993")
                            )
                        )
                    )
                )
            )
        ),
        SyllabusSubject(
            id = "gujarat_history",
            gu = "ગુજરાત અને ભારતનો ઇતિહાસ",
            hi = "गुजरात और भारत का इतिहास",
            en = "History of Gujarat & India",
            topics = listOf(
                SyllabusTopic(
                    id = "hist_ancient",
                    gu = "સિંધુ ખીણની સંસ્કૃતિ",
                    hi = "सिंधु घाटी सभ्यता",
                    en = "Indus Valley Civilization",
                    microTopics = listOf(
                        SyllabusMicroTopic(
                            id = "hist_ivc_guj",
                            gu = "ગુજરાતના મુખ્ય હડપ્પીય સ્થળો",
                            hi = "गुजरात के प्रमुख हड़प्पा स्थल",
                            en = "Key Harappan Sites in Gujarat",
                            nanoTopics = listOf(
                                SyllabusNanoTopic("n_his_1", "ધોળાવીરા: નગર આયોજન અને જળસંચય", "धोलावीरा: नगर नियोजन व जल संचय", "Dholavira: Planning & Water Management"),
                                SyllabusNanoTopic("n_his_2", "લોથલ: પ્રાચીન બંદર અને વેપાર", "लोथल: प्राचीन बंदरगाह एवं व्यापार", "Lothal: Dockyard & Maritime Trade")
                            )
                        )
                    )
                ),
                SyllabusTopic(
                    id = "hist_modern",
                    gu = "સ્વતંત્રતા ચળવળ",
                    hi = "स्वतंत्रता आंदोलन",
                    en = "Freedom Movement",
                    microTopics = listOf(
                        SyllabusMicroTopic(
                            id = "hist_gandhi",
                            gu = "ગાંધીયુગ અને સત્યાગ્રહો",
                            hi = "गांधी युग और सत्याग्रह",
                            en = "Gandhian Era & Satyagrahas",
                            nanoTopics = listOf(
                                SyllabusNanoTopic("n_his_3", "ખેડા અને બારડોલી સત્યાગ્રહ", "खेड़ा और बारडोली सत्याग्रह", "Kheda & Bardoli Satyagraha"),
                                SyllabusNanoTopic("n_his_4", "દાંડી કૂચ (૧૯૩૦)", "दांडी मार्च (1930)", "Dandi Salt March (1930)")
                            )
                        )
                    )
                )
            )
        ),
        SyllabusSubject(
            id = "geography",
            gu = "ગુજરાત અને ભારતની ભૂગોળ",
            hi = "गुजरात और भारत का भूगोल",
            en = "Geography of Gujarat & India",
            topics = listOf(
                SyllabusTopic(
                    id = "geo_phys",
                    gu = "ભૌતિક ભૂગોળ",
                    hi = "भौतिक भूगोल",
                    en = "Physical Geography",
                    microTopics = listOf(
                        SyllabusMicroTopic(
                            id = "geo_rivers",
                            gu = "નદી પ્રણાલી અને સિંચાઈ",
                            hi = "नदी प्रणाली और सिंचाई",
                            en = "River Systems & Irrigation",
                            nanoTopics = listOf(
                                SyllabusNanoTopic("n_geo_1", "નર્મદા, તાપી અને મહી નદીઓ", "नर्मदा, तापी और माही नदियां", "Narmada, Tapi & Mahi Basins"),
                                SyllabusNanoTopic("n_geo_2", "કચ્છનું રણ અને દરિયાકિનારો", "कच्छ का रण और तटीय रेखा", "Rann of Kutch & Coastline")
                            )
                        )
                    )
                )
            )
        ),
        SyllabusSubject(
            id = "economy",
            gu = "ભારતીય અને ગુજરાત અર્થતંત્ર",
            hi = "भारतीय एवं गुजरात अर्थव्यवस्था",
            en = "Indian & Gujarat Economy",
            topics = listOf(
                SyllabusTopic(
                    id = "eco_macro",
                    gu = "નાણાકીય અને રાજકોષીય નીતિ",
                    hi = "मौद्रिक एवं राजकोषीय नीति",
                    en = "Monetary & Fiscal Policy",
                    microTopics = listOf(
                        SyllabusMicroTopic(
                            id = "eco_rbi",
                            gu = "RBI અને બેન્કિંગ માળખું",
                            hi = "RBI और बैंकिंग प्रणाली",
                            en = "RBI & Banking Structure",
                            nanoTopics = listOf(
                                SyllabusNanoTopic("n_eco_1", "રેપો રેટ, CRR અને SLR", "रेपो रेट, CRR और SLR", "Repo Rate, CRR & SLR"),
                                SyllabusNanoTopic("n_eco_2", "ગુજરાત બજેટ અને GSDP માળખું", "गुजरात बजट एवं GSDP संरचना", "Gujarat Budget & GSDP Structure")
                            )
                        )
                    )
                )
            )
        )
    )

    val totalNanoTopics: Int by lazy { subjects.sumOf { it.allNanoIds().size } }
}
