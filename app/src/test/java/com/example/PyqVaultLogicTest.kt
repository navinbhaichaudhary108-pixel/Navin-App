package com.example

import com.example.core.localization.AppLanguage
import com.example.core.pyq.PyqAiExtractor
import com.example.core.pyq.PyqDifficulty
import com.example.core.pyq.PyqRecord
import com.example.core.pyq.PyqSourceType
import com.example.core.pyq.computeLocalTrendAnalytics
import com.example.core.pyq.matchesPyqExamFilter
import com.example.core.pyq.parseBulkPyqText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PyqVaultLogicTest {

    @Test
    fun parseBulkPyqText_splitsGujaratiAndEnglishQuestionsWithOptionsAndAnswer() {
        val raw = """
            1. ભારતીય બંધારણનું આમુખ કોના દ્વારા રજૂ કરવામાં આવ્યું હતું?
            A) જવાહરલાલ નેહરુ
            B) ડૉ. આંબેડકર
            C) રાજેન્દ્ર પ્રસાદ
            D) સરદાર પટેલ
            જવાબ: A

            Q2. Which article deals with Right to Equality in India? (2023)
            A) Article 14
            B) Article 19
            C) Article 21
            D) Article 32
            Ans: A
        """.trimIndent()

        val parsed = parseBulkPyqText(
            rawText = raw,
            defaultExam = "PSI",
            defaultYear = 2024,
            defaultSubject = "બંધારણ",
            defaultTopic = "આમુખ"
        )

        assertEquals(2, parsed.size)
        assertEquals("A", parsed[0].correctOption)
        assertEquals(4, parsed[0].options.size)
        assertEquals(2024, parsed[0].year)
        assertEquals(2023, parsed[1].year)
        assertEquals("A", parsed[1].correctOption)
    }

    @Test
    fun parsePyqsJson_parsesAiStructuredJsonAndDeduplicates() {
        val json = """
            {
              "questions": [
                {
                  "examName": "GPSC Class 1-2",
                  "year": 2024,
                  "subject": "Polity",
                  "topic": "Preamble",
                  "questionText": "The Preamble was amended by which Constitutional Amendment?",
                  "options": ["42nd", "44th", "52nd", "73rd"],
                  "correctOption": "A",
                  "difficulty": "easy",
                  "explanation": "42nd Amendment 1976"
                },
                {
                  "examName": "GPSC Class 1-2",
                  "year": 2024,
                  "subject": "Polity",
                  "topic": "Preamble",
                  "questionText": "The Preamble was amended by which Constitutional Amendment?",
                  "options": ["42nd", "44th", "52nd", "73rd"],
                  "correctOption": "A",
                  "difficulty": "easy",
                  "explanation": ""
                }
              ]
            }
        """.trimIndent()

        val list = PyqAiExtractor.parsePyqsJson(json, "PSI", 2023, PyqSourceType.PDF)
        assertEquals(1, list.size)
        assertEquals("GPSC Class 1-2", list[0].examName)
        assertEquals(PyqDifficulty.EASY, list[0].difficulty)
        assertEquals("A", list[0].correctOption)
    }

    @Test
    fun computeLocalTrendAnalytics_emptyListReturnsHonestZeroAndDashes() {
        val analytics = computeLocalTrendAnalytics(emptyList(), "આમુખ", AppLanguage.GU)
        assertTrue(analytics.isEmpty)
        assertEquals(0, analytics.totalMatching)
        assertEquals("---", analytics.trendLabel)
        assertTrue(analytics.rankedTopics.isEmpty())
        assertTrue(analytics.keyInsights.isEmpty())
    }

    @Test
    fun computeLocalTrendAnalytics_computesRealCountsAndRisingTrend() {
        val records = listOf(
            PyqRecord(examName = "PSI", year = 2024, subject = "બંધારણ", topic = "આમુખ", questionText = "Q1 on Preamble in 2024", correctOption = "A"),
            PyqRecord(examName = "PSI", year = 2024, subject = "બંધારણ", topic = "આમુખ", questionText = "Q2 on Preamble in 2024", correctOption = "B"),
            PyqRecord(examName = "PSI", year = 2023, subject = "બંધારણ", topic = "આમુખ", questionText = "Q3 on Preamble in 2023"),
            PyqRecord(examName = "PSI", year = 2023, subject = "ઇતિહાસ", topic = "ગુજરાતનો ઇતિહાસ", questionText = "Q4 on History in 2023")
        )
        val analytics = computeLocalTrendAnalytics(records, "", AppLanguage.GU)
        assertFalse(analytics.isEmpty)
        assertEquals(4, analytics.totalMatching)
        assertEquals("આમુખ", analytics.rankedTopics.first().topic)
        assertEquals(3, analytics.rankedTopics.first().count)
        assertEquals(75, analytics.rankedTopics.first().percent)
        assertTrue(analytics.trendLabel.contains("2024"))
        assertTrue(matchesPyqExamFilter("GPSC Class 1-2 Prelims", "GPSC Class 1-2"))
    }
}
