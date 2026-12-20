package com.example.core.specialists

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream

data class ExtractedPageChunk(
    val pageNumber: Int,
    val chunkIndex: Int,
    val text: String,
    val tokenEstimate: Int
)

sealed interface PdfExtractionResult {
    data class Success(
        val fileName: String,
        val fileSizeBytes: Long,
        val pageCount: Int,
        val fullTextPreview: String,
        val chunks: List<ExtractedPageChunk>,
        val contentHash: String
    ) : PdfExtractionResult

    data class NoTextRequiresOcr(
        val fileName: String,
        val fileSizeBytes: Long,
        val pageCount: Int
    ) : PdfExtractionResult

    data class Failure(
        val fileName: String,
        val errorMessage: String
    ) : PdfExtractionResult
}

/**
 * Real on-device PDF text extractor powered by pdfbox-android.
 * Uses Android Storage Access Framework URIs (zero broad storage permissions).
 * Never claims a PDF is processed if extraction fails or yields no selectable text.
 */
object PdfTextExtractor {

    @Volatile
    private var initialized = false

    private const val MAX_CHUNK_CHARS = 1400
    private const val CHUNK_OVERLAP_CHARS = 150
    private const val MAX_PAGES_TO_EXTRACT = 120
    private const val MAX_FILE_SIZE_BYTES = 25L * 1024L * 1024L // 25 MB safety limit

    fun ensureInitialized(context: Context) {
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    PDFBoxResourceLoader.init(context.applicationContext)
                    initialized = true
                }
            }
        }
    }

    suspend fun extractFromUri(context: Context, uri: Uri): PdfExtractionResult = withContext(Dispatchers.IO) {
        val (fileName, fileSize) = queryMetadata(context, uri)
        if (fileSize > MAX_FILE_SIZE_BYTES) {
            return@withContext PdfExtractionResult.Failure(
                fileName = fileName,
                errorMessage = "PDF exceeds 25 MB limit (${fileSize / (1024 * 1024)} MB)."
            )
        }
        try {
            ensureInitialized(context)
            val stream = context.contentResolver.openInputStream(uri)
                ?: return@withContext PdfExtractionResult.Failure(fileName, "Could not open selected PDF stream.")
            stream.use { input ->
                extractFromStream(input, fileName, fileSize)
            }
        } catch (e: Exception) {
            PdfExtractionResult.Failure(
                fileName = fileName,
                errorMessage = e.message ?: "Failed to read PDF document."
            )
        }
    }

    fun extractFromStream(
        inputStream: InputStream,
        fileName: String,
        fileSizeBytes: Long = 0L
    ): PdfExtractionResult {
        return try {
            PDDocument.load(inputStream).use { document ->
                val pageCount = document.numberOfPages
                if (pageCount <= 0) {
                    return PdfExtractionResult.Failure(fileName, "PDF has zero pages.")
                }

                val pagesToRead = pageCount.coerceAtMost(MAX_PAGES_TO_EXTRACT)
                val stripper = PDFTextStripper()
                val chunks = mutableListOf<ExtractedPageChunk>()
                val previewBuilder = StringBuilder()
                val hashInputBuilder = StringBuilder()
                var globalChunkIdx = 0

                for (page in 1..pagesToRead) {
                    stripper.startPage = page
                    stripper.endPage = page
                    val rawPageText = stripper.getText(document).orEmpty()
                        .replace(Regex("[ \\t]+"), " ")
                        .replace(Regex("\\n{3,}"), "\n\n")
                        .trim()

                    if (rawPageText.isNotEmpty()) {
                        if (previewBuilder.length < 1500) {
                            previewBuilder.append("[p.$page] ").append(rawPageText.take(400)).append("\n")
                        }
                        hashInputBuilder.append(rawPageText.take(200))

                        chunkText(rawPageText, page, globalChunkIdx).let { pageChunks ->
                            chunks.addAll(pageChunks)
                            globalChunkIdx += pageChunks.size
                        }
                    }
                }

                if (chunks.isEmpty()) {
                    return PdfExtractionResult.NoTextRequiresOcr(
                        fileName = fileName,
                        fileSizeBytes = fileSizeBytes,
                        pageCount = pageCount
                    )
                }

                PdfExtractionResult.Success(
                    fileName = fileName,
                    fileSizeBytes = fileSizeBytes,
                    pageCount = pageCount,
                    fullTextPreview = previewBuilder.toString().trim(),
                    chunks = chunks,
                    contentHash = DeduplicationHash.sha256("$fileName|${pageCount}|$hashInputBuilder")
                )
            }
        } catch (e: Exception) {
            PdfExtractionResult.Failure(
                fileName = fileName,
                errorMessage = e.message ?: "PDF parsing failed."
            )
        }
    }

    /**
     * Pure Kotlin chunker reusable in unit tests and on-device extraction.
     */
    fun chunkText(pageText: String, pageNumber: Int, startingChunkIndex: Int = 0): List<ExtractedPageChunk> {
        val cleaned = pageText.trim()
        if (cleaned.isEmpty()) return emptyList()
        if (cleaned.length <= MAX_CHUNK_CHARS) {
            return listOf(
                ExtractedPageChunk(
                    pageNumber = pageNumber,
                    chunkIndex = startingChunkIndex,
                    text = cleaned,
                    tokenEstimate = (cleaned.length / 4).coerceAtLeast(1)
                )
            )
        }
        val out = mutableListOf<ExtractedPageChunk>()
        var start = 0
        var localIdx = 0
        while (start < cleaned.length) {
            val end = (start + MAX_CHUNK_CHARS).coerceAtMost(cleaned.length)
            val slice = cleaned.substring(start, end).trim()
            if (slice.isNotEmpty()) {
                out.add(
                    ExtractedPageChunk(
                        pageNumber = pageNumber,
                        chunkIndex = startingChunkIndex + localIdx,
                        text = slice,
                        tokenEstimate = (slice.length / 4).coerceAtLeast(1)
                    )
                )
                localIdx++
            }
            if (end == cleaned.length) break
            start = (end - CHUNK_OVERLAP_CHARS).coerceAtLeast(start + 1)
        }
        return out
    }

    private fun queryMetadata(context: Context, uri: Uri): Pair<String, Long> {
        var name = "document.pdf"
        var size = 0L
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0 && !cursor.isNull(nameIdx)) name = cursor.getString(nameIdx)
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                    }
                }
        }
        return name to size
    }
}
