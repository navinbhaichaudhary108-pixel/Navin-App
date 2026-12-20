package com.example.core.specialists

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.example.core.localization.AppLanguage
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream

data class ExtractedPageChunk(
    val pageNumber: Int,
    val chunkIndex: Int,
    val text: String,
    val tokenEstimate: Int
)

data class PdfMetadataInfo(
    val title: String = "",
    val author: String = "",
    val subject: String = "",
    val creator: String = ""
)

sealed interface PdfExtractionResult {
    data class Success(
        val fileName: String,
        val fileSizeBytes: Long,
        val pageCount: Int,
        val fullTextPreview: String,
        val chunks: List<ExtractedPageChunk>,
        val contentHash: String,
        val metadata: PdfMetadataInfo = PdfMetadataInfo(),
        val ocrPagesUsed: List<Int> = emptyList(),
        val unreadablePages: List<Int> = emptyList()
    ) : PdfExtractionResult

    data class NoTextRequiresOcr(
        val fileName: String,
        val fileSizeBytes: Long,
        val pageCount: Int,
        val unreadablePages: List<Int> = emptyList(),
        val reason: String = "No selectable text found. Scanned/image PDFs require OCR before Q&A."
    ) : PdfExtractionResult

    data class Failure(
        val fileName: String,
        val errorMessage: String
    ) : PdfExtractionResult
}

/**
 * Advanced on-device + hybrid OCR PDF processor:
 * - Validates PDF header (%PDF-), 25 MB size cap, encryption, and page count.
 * - Extracts embedded PDF text via pdfbox-android plus document metadata.
 * - For scanned/textless pages, renders bounded bitmaps via Android PdfRenderer and runs
 *   Gujarati/Hindi/English OCR through PageOcrGateway (Firebase AI Logic multimodal).
 * - Reports exact progress, OCR pages used, and unreadable pages.
 * - Never claims unsuccessful extraction is processed.
 */
object PdfTextExtractor {

    @Volatile
    private var initialized = false

    private const val MAX_CHUNK_CHARS = 1400
    private const val CHUNK_OVERLAP_CHARS = 150
    private const val MAX_PAGES_TO_EXTRACT = 120
    private const val MAX_OCR_PAGES = 12
    private const val MAX_OCR_DIMENSION_PX = 1600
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

    fun isValidPdfHeader(bytes: ByteArray): Boolean =
        bytes.size >= 5 &&
            bytes[0] == '%'.code.toByte() &&
            bytes[1] == 'P'.code.toByte() &&
            bytes[2] == 'D'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[4] == '-'.code.toByte()

    suspend fun extractFromUri(
        context: Context,
        uri: Uri,
        enableOcr: Boolean = true,
        preferredLanguage: AppLanguage = AppLanguage.GU,
        ocrGateway: PageOcrGateway? = if (enableOcr) GeminiMultilingualOcrClient() else null,
        onProgress: (stage: String, currentPage: Int, totalPages: Int) -> Unit = { _, _, _ -> }
    ): PdfExtractionResult = withContext(Dispatchers.IO) {
        val (fileName, fileSize) = queryMetadata(context, uri)
        if (fileSize > MAX_FILE_SIZE_BYTES) {
            return@withContext PdfExtractionResult.Failure(
                fileName = fileName,
                errorMessage = "PDF exceeds 25 MB limit (${fileSize / (1024 * 1024)} MB)."
            )
        }
        try {
            // Validate PDF magic bytes before heavy parsing
            val header = ByteArray(5)
            val headerRead = context.contentResolver.openInputStream(uri)?.use { it.read(header) } ?: -1
            if (headerRead < 5 || !isValidPdfHeader(header)) {
                return@withContext PdfExtractionResult.Failure(
                    fileName = fileName,
                    errorMessage = "Selected file is not a valid PDF (%PDF- header missing)."
                )
            }

            ensureInitialized(context)
            onProgress("Extracting embedded text...", 0, 0)
            val baseResult = context.contentResolver.openInputStream(uri)?.use { input ->
                extractFromStream(input, fileName, fileSize, onProgress)
            } ?: return@withContext PdfExtractionResult.Failure(fileName, "Could not open selected PDF stream.")

            // Run hybrid OCR for scanned PDFs or textless pages when enabled
            val pagesNeedingOcr = when (baseResult) {
                is PdfExtractionResult.NoTextRequiresOcr -> (1..baseResult.pageCount.coerceAtMost(MAX_OCR_PAGES)).toList()
                is PdfExtractionResult.Success -> baseResult.unreadablePages.take(MAX_OCR_PAGES)
                is PdfExtractionResult.Failure -> return@withContext baseResult
            }

            if (!enableOcr || ocrGateway == null || pagesNeedingOcr.isEmpty()) {
                return@withContext baseResult
            }

            val pfd = context.contentResolver.openFileDescriptor(uri, "r")
                ?: return@withContext baseResult

            val ocrChunks = mutableListOf<ExtractedPageChunk>()
            val ocrUsed = mutableListOf<Int>()
            val stillUnreadable = mutableListOf<Int>()
            var lastOcrError = ""
            var nextChunkIdx = if (baseResult is PdfExtractionResult.Success) baseResult.chunks.size else 0

            pfd.use { descriptor ->
                PdfRenderer(descriptor).use { renderer ->
                    pagesNeedingOcr.forEachIndexed { idx, pageNum ->
                        val pageIdx = pageNum - 1
                        if (pageIdx !in 0 until renderer.pageCount) return@forEachIndexed
                        onProgress("Running OCR (${preferredLanguage.code.uppercase()}) on page $pageNum...", idx + 1, pagesNeedingOcr.size)
                        val bitmap = renderPageBitmap(renderer, pageIdx)
                        if (bitmap == null) {
                            stillUnreadable.add(pageNum)
                        } else {
                            try {
                                val ocrRes = ocrGateway.recognizePageText(bitmap, pageNum, preferredLanguage)
                                if (ocrRes.unreadable || ocrRes.text.isBlank()) {
                                    stillUnreadable.add(pageNum)
                                    if (ocrRes.errorMessage.isNotBlank()) lastOcrError = ocrRes.errorMessage
                                } else {
                                    val formatted = "[OCR] ${ocrRes.text}"
                                    val pageChunks = chunkText(formatted, pageNum, nextChunkIdx)
                                    ocrChunks.addAll(pageChunks)
                                    nextChunkIdx += pageChunks.size
                                    ocrUsed.add(pageNum)
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                stillUnreadable.add(pageNum)
                                lastOcrError = e.message ?: "OCR error"
                            } finally {
                                bitmap.recycle()
                            }
                        }
                    }
                }
            }

            when (baseResult) {
                is PdfExtractionResult.NoTextRequiresOcr -> {
                    if (ocrChunks.isEmpty()) {
                        val extra = if (lastOcrError.isNotBlank()) " Last OCR error: $lastOcrError" else ""
                        PdfExtractionResult.NoTextRequiresOcr(
                            fileName = baseResult.fileName,
                            fileSizeBytes = baseResult.fileSizeBytes,
                            pageCount = baseResult.pageCount,
                            unreadablePages = stillUnreadable,
                            reason = "OCR could not extract readable text.$extra"
                        )
                    } else {
                        val preview = ocrChunks.take(4).joinToString("\n") { "[p.${it.pageNumber}] ${it.text.take(350)}" }
                        PdfExtractionResult.Success(
                            fileName = baseResult.fileName,
                            fileSizeBytes = baseResult.fileSizeBytes,
                            pageCount = baseResult.pageCount,
                            fullTextPreview = preview,
                            chunks = ocrChunks,
                            contentHash = DeduplicationHash.sha256("${baseResult.fileName}|${baseResult.pageCount}|${preview.take(400)}"),
                            ocrPagesUsed = ocrUsed,
                            unreadablePages = stillUnreadable
                        )
                    }
                }
                is PdfExtractionResult.Success -> {
                    val remainingUnreadable = baseResult.unreadablePages
                        .filter { it !in ocrUsed }
                        .distinct()
                        .sorted()
                    val mergedChunks = (baseResult.chunks + ocrChunks).sortedWith(compareBy({ it.pageNumber }, { it.chunkIndex }))
                    baseResult.copy(
                        chunks = mergedChunks,
                        ocrPagesUsed = ocrUsed.sorted(),
                        unreadablePages = remainingUnreadable
                    )
                }
                is PdfExtractionResult.Failure -> baseResult
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            PdfExtractionResult.Failure(
                fileName = fileName,
                errorMessage = e.message ?: "Failed to read PDF document."
            )
        }
    }

    private fun renderPageBitmap(renderer: PdfRenderer, pageIndex: Int): Bitmap? = runCatching {
        renderer.openPage(pageIndex).use { page ->
            val scale = (MAX_OCR_DIMENSION_PX.toFloat() / maxOf(page.width, page.height).coerceAtLeast(1)).coerceIn(1.0f, 2.5f)
            val width = (page.width * scale).toInt().coerceIn(300, MAX_OCR_DIMENSION_PX)
            val height = (page.height * scale).toInt().coerceIn(300, MAX_OCR_DIMENSION_PX)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(Color.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            bitmap
        }
    }.getOrNull()

    fun extractFromStream(
        inputStream: InputStream,
        fileName: String,
        fileSizeBytes: Long = 0L,
        onProgress: (stage: String, currentPage: Int, totalPages: Int) -> Unit = { _, _, _ -> }
    ): PdfExtractionResult {
        return try {
            PDDocument.load(inputStream).use { document ->
                if (document.isEncrypted) {
                    return PdfExtractionResult.Failure(fileName, "PDF is password-protected/encrypted. Unlock it before uploading.")
                }
                val pageCount = document.numberOfPages
                if (pageCount <= 0) {
                    return PdfExtractionResult.Failure(fileName, "PDF has zero pages.")
                }

                val info = document.documentInformation
                val metadata = PdfMetadataInfo(
                    title = info?.title?.trim().orEmpty(),
                    author = info?.author?.trim().orEmpty(),
                    subject = info?.subject?.trim().orEmpty(),
                    creator = info?.creator?.trim().orEmpty()
                )

                val pagesToRead = pageCount.coerceAtMost(MAX_PAGES_TO_EXTRACT)
                val stripper = PDFTextStripper()
                val chunks = mutableListOf<ExtractedPageChunk>()
                val unreadablePages = mutableListOf<Int>()
                val previewBuilder = StringBuilder()
                val hashInputBuilder = StringBuilder()
                var globalChunkIdx = 0

                for (page in 1..pagesToRead) {
                    onProgress("Reading PDF page $page / $pagesToRead...", page, pagesToRead)
                    stripper.startPage = page
                    stripper.endPage = page
                    val rawPageText = stripper.getText(document).orEmpty()
                        .replace(Regex("[ \\t]+"), " ")
                        .replace(Regex("\\n{3,}"), "\n\n")
                        .trim()

                    if (rawPageText.length < 15) {
                        unreadablePages.add(page)
                    } else {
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
                        pageCount = pageCount,
                        unreadablePages = unreadablePages
                    )
                }

                PdfExtractionResult.Success(
                    fileName = fileName,
                    fileSizeBytes = fileSizeBytes,
                    pageCount = pageCount,
                    fullTextPreview = previewBuilder.toString().trim(),
                    chunks = chunks,
                    contentHash = DeduplicationHash.sha256("$fileName|${pageCount}|$hashInputBuilder"),
                    metadata = metadata,
                    unreadablePages = unreadablePages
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
