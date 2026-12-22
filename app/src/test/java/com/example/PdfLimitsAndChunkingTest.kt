package com.example

import com.example.core.specialists.ExtractedPageChunk
import com.example.core.specialists.PdfTextExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfLimitsAndChunkingTest {

    @Test
    fun fileSizeLimits_areRaisedTo100MbPdfAnd25MbImage() {
        assertEquals(100, PdfTextExtractor.MAX_PDF_SIZE_MB)
        assertEquals(100L * 1024L * 1024L, PdfTextExtractor.MAX_PDF_SIZE_BYTES)
        assertEquals(25, PdfTextExtractor.MAX_IMAGE_SIZE_MB)
        assertEquals(25L * 1024L * 1024L, PdfTextExtractor.MAX_IMAGE_SIZE_BYTES)
        assertTrue(35L * 1024L * 1024L <= PdfTextExtractor.MAX_PDF_SIZE_BYTES)
        assertEquals("35 MB", PdfTextExtractor.formatMb(35L * 1024L * 1024L))
    }

    @Test
    fun splitTextForAiChunks_splitsLargeTextbookTextSafelyWithOverlap() {
        val large = buildString {
            repeat(80) { i ->
                append("Paragraph $i: Gujarat competitive exam textbook note on Indian Polity and History.\n\n")
            }
        }
        val chunks = PdfTextExtractor.splitTextForAiChunks(large, chunkChars = 1500, overlapChars = 150, maxChunks = 10)
        assertTrue(chunks.size >= 4)
        assertTrue(chunks.all { it.length <= 1500 })
        assertTrue(chunks.first().contains("Paragraph 0"))
    }

    @Test
    fun buildWindowedContext_samplesEvenlyAndRespectsMaxChars() {
        val chunks = (1..40).map { p ->
            ExtractedPageChunk(
                pageNumber = p,
                chunkIndex = p - 1,
                text = "Page $p content " + "X".repeat(900),
                tokenEstimate = 230
            )
        }
        val ctx = PdfTextExtractor.buildWindowedContext(chunks, maxChars = 6000)
        assertTrue(ctx.length <= 6000)
        assertTrue(ctx.contains("[p.1]"))
        assertTrue(ctx.contains("[p.40]"))
    }
}
