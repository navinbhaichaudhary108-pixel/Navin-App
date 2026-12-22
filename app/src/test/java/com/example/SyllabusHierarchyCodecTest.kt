package com.example

import com.example.core.syllabus.SyllabusAiParser
import com.example.core.syllabus.SyllabusHierarchyCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SyllabusHierarchyCodecTest {

    @Test
    fun `encode and decode topics JSON preserves 4-level Gujarati hierarchy`() {
        val nano1 = SyllabusHierarchyCodec.makeUniformNano("અનુચ્છેદ ૧૪–૧૮")
        val nano2 = SyllabusHierarchyCodec.makeUniformNano("અનુચ્છેદ ૧૯–૨૨")
        val micro = SyllabusHierarchyCodec.makeUniformMicro("મૂળભૂત અધિકારો", listOf(nano1, nano2))
        val topic = SyllabusHierarchyCodec.makeUniformTopic("બંધારણીય માળખું", listOf(micro))

        val encoded = SyllabusHierarchyCodec.encodeTopicsJson(listOf(topic))
        val decoded = SyllabusHierarchyCodec.decodeTopicsJson(encoded)

        assertEquals(1, decoded.size)
        assertEquals("બંધારણીય માળખું", decoded[0].gu)
        assertEquals(1, decoded[0].microTopics.size)
        assertEquals(2, decoded[0].microTopics[0].nanoTopics.size)
        assertEquals("અનુચ્છેદ ૧૪–૧૮", decoded[0].microTopics[0].nanoTopics[0].gu)
    }

    @Test
    fun `parseBulkText splits Gujarati bullets into structured hierarchy`() {
        val raw = """
            વિષય: ગુજરાતનો ઇતિહાસ
            સિંધુ ખીણની સંસ્કૃતિ:
            - ધોળાવીરા નગર આયોજન
            - લોથલ બંદર અને વેપાર
        """.trimIndent()

        val result = SyllabusHierarchyCodec.parseBulkText("", raw)
        assertEquals(1, result.size)
        assertEquals("ગુજરાતનો ઇતિહાસ", result[0].gu)
        assertEquals(1, result[0].topics.size)
        val (_, _, nanoCount) = SyllabusHierarchyCodec.countNodes(result)
        assertEquals(2, nanoCount)
    }

    @Test
    fun `parseSubjectsJson parses Gemini structured output safely`() {
        val json = """
            {
              "subjects": [
                {
                  "title": "પંચાયતી રાજ",
                  "topics": [
                    {
                      "title": "૭૩મો સુધારો",
                      "microTopics": [
                        {
                          "title": "ગ્રામસભા અને સમિતિઓ",
                          "nanoTopics": ["બળવંતરાય મહેતા સમિતિ", "ગુજરાત પંચાયત અધિનિયમ ૧૯૯૩"]
                        }
                      ]
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val parsed = SyllabusAiParser.parseSubjectsJson(json)
        assertEquals(1, parsed.size)
        assertEquals("પંચાયતી રાજ", parsed[0].gu)
        assertEquals(2, parsed[0].allNanoIds().size)
        assertTrue(SyllabusAiParser.parseSubjectsJson("").isEmpty())
    }
}
