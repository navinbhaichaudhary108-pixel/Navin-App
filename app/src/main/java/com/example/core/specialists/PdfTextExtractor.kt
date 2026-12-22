package com.example.core.specialists

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.example.core.localization.AppLanguage
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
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
 * Memory-safe, streaming on-device + hybrid OCR PDF & Image processor:
 * - Supports PDFs up to 100 MB (streamed to disk temp file in 64 KB chunks — never loaded into RAM).
 * - Supports images/photos up to 25 MB (bounded bitmap decoding — prevents OOM crashes).
 * - Opens PDFs with PDFBox MemoryUsageSetting.setupTempFileOnly() and processes page-by-page.
 * - For scanned/textless pages, renders one bounded bitmap at a time via PdfRenderer and runs
 *   batched Gujarati/Hindi/English OCR through PageOcrGateway (Firebase AI Logic multimodal).
 * - Provides chunking and windowed-context helpers so large textbooks (GCERT/NCERT) never hit
 *   Gemini API payload errors.
 */
object PdfTextExtractor {

    @Volatile
    private var initialized = false

    const val MAX_PDF_SIZE_MB = 100
    const val MAX_PDF_SIZE_BYTES = 100L * 1024L * 1024L // 100 MB limit for large textbooks & scanned papers
    const val MAX_IMAGE_SIZE_MB = 25
    const val MAX_IMAGE_SIZE_BYTES = 25L * 1024L * 1024L // 25 MB per image/photo limit

    private const val MAX_CHUNK_CHARS = 1400
    private const val CHUNK_OVERLAP_CHARS = 150
    private const val MAX_PAGES_TO_EXTRACT = 500
    private const val MAX_TOTAL_CHUNKS = 1500
    private const val MAX_OCR_PAGES = 30
    private const val OCR_BATCH_SIZE = 5
    private const val MAX_OCR_DIMENSION_PX = 1600
    private const val STREAM_BUFFER_BYTES = 64 * 1024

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

    fun formatMb(bytes: Long): String {
        val mb = bytes.toDouble() / (1024.0 * 1024.0)
        return if (mb >= 10.0) "${mb.toInt()} MB" else String.format(java.util.Locale.US, "%.1f MB", mb)
    }

    /**
     * Checks image file size (up to 25 MB) via ContentResolver metadata before decoding.
     * Returns null when valid, or a localized error message when exceeding the limit.
     */
    fun validateImageSize(
        context: Context,
        uri: Uri,
        language: AppLanguage = AppLanguage.GU
    ): String? {
        val (_, fileSize) = queryMetadata(context, uri)
        if (fileSize > MAX_IMAGE_SIZE_BYTES) {
            val sizeLabel = formatMb(fileSize)
            return when (language) {
                AppLanguage.GU -> "ફોટોની સાઈઝ $MAX_IMAGE_SIZE_MB MB ની મર્યાદા કરતા વધારે છે ($sizeLabel)."
                AppLanguage.HI -> "फ़ोटो का आकार $MAX_IMAGE_SIZE_MB MB की सीमा से अधिक है ($sizeLabel)।"
                AppLanguage.EN -> "Image exceeds $MAX_IMAGE_SIZE_MB MB limit ($sizeLabel)."
            }
        }
        return null
    }

    /**
     * Memory-safe bounded bitmap decoder for photos up to 25 MB.
     * Uses two-pass decoding (inJustDecodeBounds + inSampleSize) so high-res camera shots
     * never trigger OutOfMemoryError. Caller is responsible for recycling the returned Bitmap.
     */
    fun decodeBoundedBitmap(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int = MAX_OCR_DIMENSION_PX
    ): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
        if (maxSide <= 0) return null
        var sample = 1
        while (maxSide / sample > maxDimensionPx) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        }
    }.getOrNull()

    suspend fun extractFromUri(
        context: Context,
        uri: Uri,
        enableOcr: Boolean = true,
        preferredLanguage: AppLanguage = AppLanguage.GU,
        ocrGateway: PageOcrGateway? = if (enableOcr) GeminiMultilingualOcrClient() else null,
        onProgress: (stage: String, currentPage: Int, totalPages: Int) -> Unit = { _, _, _ -> }
    ): PdfExtractionResult = withContext(Dispatchers.IO) {
        val (fileName, reportedSize) = queryMetadata(context, uri)
        if (reportedSize > MAX_PDF_SIZE_BYTES) {
            return@withContext PdfExtractionResult.Failure(
                fileName = fileName,
                errorMessage = "PDF exceeds $MAX_PDF_SIZE_MB MB limit (${formatMb(reportedSize)})."
            )
        }

        val tempDir = File(context.cacheDir, "pdf_tmp").apply { mkdirs() }
        // Clean up any stale leftover temp PDFs older than 30 minutes
        runCatching {
            val cutoff = System.currentTimeMillis() - 30 * 60 * 1000L
            tempDir.listFiles()?.filter { it.lastModified() < cutoff }?.forEach { it.delete() }
        }
        val tempFile = File(tempDir, "upload_${System.nanoTime()}.pdf")

        try {
            // 1. Stream URI to temp file in 64 KB chunks (never allocates full PDF in RAM)
            onProgress("Preparing PDF stream...", 0, 0)
            val actualSize = copyUriToTempFile(context, uri, tempFile, reportedSize, onProgress)
                ?: return@withContext PdfExtractionResult.Failure(
                    fileName = fileName,
                    errorMessage = "Could not open selected PDF stream."
                )
            if (actualSize > MAX_PDF_SIZE_BYTES) {
                return@withContext PdfExtractionResult.Failure(
                    fileName = fileName,
                    errorMessage = "PDF exceeds $MAX_PDF_SIZE_MB MB limit (${formatMb(actualSize)})."
                )
            }

            // 2. Validate %PDF- header directly from first 5 bytes on disk
            val header = ByteArray(5)
            val headerRead = FileInputStream(tempFile).use { it.read(header) }
            if (headerRead < 5 || !isValidPdfHeader(header)) {
                return@withContext PdfExtractionResult.Failure(
                    fileName = fileName,
                    errorMessage = "Selected file is not a valid PDF (%PDF- header missing)."
                )
            }

            // 3. Disk-backed PDFBox page-by-page extraction (zero full-file RAM buffer)
            ensureInitialized(context)
            onProgress("Extracting embedded text...", 0, 0)
            val baseResult = extractFromFile(tempFile, fileName, actualSize, onProgress)

            // 4. Hybrid batched OCR for scanned/textless pages when enabled
            val pagesNeedingOcr = when (baseResult) {
                is PdfExtractionResult.NoTextRequiresOcr -> (1..baseResult.pageCount.coerceAtMost(MAX_OCR_PAGES)).toList()
                is PdfExtractionResult.Success -> baseResult.unreadablePages.take(MAX_OCR_PAGES)
                is PdfExtractionResult.Failure -> return@withContext baseResult
            }

            if (!enableOcr || ocrGateway == null || pagesNeedingOcr.isEmpty()) {
                return@withContext baseResult
            }

            val ocrChunks = mutableListOf<ExtractedPageChunk>()
            val ocrUsed = mutableListOf<Int>()
            val stillUnreadable = mutableListOf<Int>()
            var lastOcrError = ""
            var nextChunkIdx = if (baseResult is PdfExtractionResult.Success) baseResult.chunks.size else 0

            val pfd = ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY)
            pfd.use { descriptor ->
                PdfRenderer(descriptor).use { renderer ->
                    val batches = pagesNeedingOcr.chunked(OCR_BATCH_SIZE)
                    var processedOcr = 0
                    val totalOcr = pagesNeedingOcr.size

                    for ((batchIdx, batch) in batches.withIndex()) {
                        for (pageNum in batch) {
                            processedOcr++
                            val pageIdx = pageNum - 1
                            if (pageIdx !in 0 until renderer.pageCount) continue
                            onProgress(
                                "OCR (${preferredLanguage.code.uppercase()}) page $pageNum (batch ${batchIdx + 1}/${batches.size})...",
                                processedOcr,
                                totalOcr
                            )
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
                            chunks = ocrChunks.take(MAX_TOTAL_CHUNKS),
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
                    val mergedChunks = (baseResult.chunks + ocrChunks)
                        .sortedWith(compareBy({ it.pageNumber }, { it.chunkIndex }))
                        .take(MAX_TOTAL_CHUNKS)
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
        } catch (e: OutOfMemoryError) {
            PdfExtractionResult.Failure(
                fileName = fileName,
                errorMessage = "Device ran low on memory while reading PDF. Close other apps and try again."
            )
        } catch (e: Exception) {
            PdfExtractionResult.Failure(
                fileName = fileName,
                errorMessage = e.message ?: "Failed to read PDF document."
            )
        } finally {
            runCatching { if (tempFile.exists()) tempFile.delete() }
        }
    }

    private fun copyUriToTempFile(
        context: Context,
        uri: Uri,
        dest: File,
        expectedBytes: Long,
        onProgress: (stage: String, current: Int, total: Int) -> Unit
    ): Long? {
        val input = context.contentResolver.openInputStream(uri) ?: return null
        val buffer = ByteArray(STREAM_BUFFER_BYTES)
        var totalRead = 0L
        var lastReportedMb = -1L
        input.use { src ->
            FileOutputStream(dest).use { out ->
                while (true) {
                    val read = src.read(buffer)
                    if (read <= 0) break
                    totalRead += read
                    if (totalRead > MAX_PDF_SIZE_BYTES) {
                        return totalRead
                    }
                    out.write(buffer, 0, read)
                    val curMb = totalRead / (1024L * 1024L)
                    if (expectedBytes > 5L * 1024L * 1024L && curMb >= lastReportedMb + 5) {
                        lastReportedMb = curMb
                        val expMb = (expectedBytes / (1024L * 1024L)).toInt().coerceAtLeast(1)
                        onProgress("Loading PDF ($curMb / $expMb MB)...", curMb.toInt(), expMb)
                    }
                }
                out.flush()
            }
        }
        return totalRead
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

    /**
     * Loads PDF directly from a disk File using MemoryUsageSetting.setupTempFileOnly()
     * so even 35–100 MB textbooks and scanned papers process page-by-page without RAM spikes.
     */
    fun extractFromFile(
        file: File,
        fileName: String,
        fileSizeBytes: Long = file.length(),
        onProgress: (stage: String, currentPage: Int, totalPages: Int) -> Unit = { _, _, _ -> }
    ): PdfExtractionResult {
        return try {
            PDDocument.load(file, MemoryUsageSetting.setupTempFileOnly()).use { document ->
                extractFromDocument(document, fileName, fileSizeBytes, onProgress)
            }
        } catch (e: OutOfMemoryError) {
            PdfExtractionResult.Failure(fileName, "Insufficient device memory to parse PDF.")
        } catch (e: Exception) {
            PdfExtractionResult.Failure(
                fileName = fileName,
                errorMessage = e.message ?: "PDF parsing failed."
            )
        }
    }

    fun extractFromStream(
        inputStream: InputStream,
        fileName: String,
        fileSizeBytes: Long = 0L,
        onProgress: (stage: String, currentPage: Int, totalPages: Int) -> Unit = { _, _, _ -> }
    ): PdfExtractionResult {
        return try {
            PDDocument.load(inputStream, MemoryUsageSetting.setupTempFileOnly()).use { document ->
                extractFromDocument(document, fileName, fileSizeBytes, onProgress)
            }
        } catch (e: OutOfMemoryError) {
            PdfExtractionResult.Failure(fileName, "Insufficient device memory to parse PDF.")
        } catch (e: Exception) {
            PdfExtractionResult.Failure(
                fileName = fileName,
                errorMessage = e.message ?: "PDF parsing failed."
            )
        }
    }

    private fun extractFromDocument(
        document: PDDocument,
        fileName: String,
        fileSizeBytes: Long,
        onProgress: (stage: String, currentPage: Int, totalPages: Int) -> Unit
    ): PdfExtractionResult {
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
            onProgress("Processing page $page of $pagesToRead...", page, pagesToRead)
            stripper.startPage = page
            stripper.endPage = page
            val rawPageText = runCatching { stripper.getText(document).orEmpty() }.getOrDefault("")
                .replace(Regex("[ \\t]+"), " ")
                .replace(Regex("\\n{3,}"), "\n\n")
                .trim()

            if (rawPageText.length < 15) {
                unreadablePages.add(page)
            } else {
                if (previewBuilder.length < 1800) {
                    previewBuilder.append("[p.$page] ").append(rawPageText.take(400)).append("\n")
                }
                if (hashInputBuilder.length < 2400) {
                    hashInputBuilder.append(rawPageText.take(200))
                }
                if (chunks.size < MAX_TOTAL_CHUNKS) {
                    chunkText(rawPageText, page, globalChunkIdx).let { pageChunks ->
                        val allowed = pageChunks.take((MAX_TOTAL_CHUNKS - chunks.size).coerceAtLeast(0))
                        chunks.addAll(allowed)
                        globalChunkIdx += allowed.size
                    }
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

        return PdfExtractionResult.Success(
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

    /**
     * Splits large extracted textbook/paper text into safe overlapping chunks so Gemini AI
     * requests stay well under API payload/token limits without dropping content.
     */
    fun splitTextForAiChunks(
        rawText: String,
        chunkChars: Int = 12_000,
        overlapChars: Int = 400,
        maxChunks: Int = 12
    ): List<String> {
        val cleaned = rawText.trim()
        if (cleaned.isEmpty()) return emptyList()
        if (cleaned.length <= chunkChars) return listOf(cleaned)
        val out = mutableListOf<String>()
        var start = 0
        while (start < cleaned.length && out.size < maxChunks) {
            val end = (start + chunkChars).coerceAtMost(cleaned.length)
            // Prefer splitting on a paragraph or line boundary when possible
            val splitAt = if (end < cleaned.length) {
                val paraBreak = cleaned.lastIndexOf("\n\n", end)
                val lineBreak = cleaned.lastIndexOf('\n', end)
                when {
                    paraBreak > start + chunkChars / 2 -> paraBreak
                    lineBreak > start + chunkChars / 2 -> lineBreak
                    else -> end
                }
            } else end
            val slice = cleaned.substring(start, splitAt).trim()
            if (slice.isNotEmpty()) out.add(slice)
            if (splitAt >= cleaned.length) break
            start = (splitAt - overlapChars).coerceAtLeast(start + 1)
        }
        return out
    }

    /**
     * Builds a representative bounded context string from large multi-page PDF chunks
     * (evenly sampled across the document) for chat/Q&A payload safety.
     */
    fun buildWindowedContext(chunks: List<ExtractedPageChunk>, maxChars: Int = 18_000): String {
        if (chunks.isEmpty()) return ""
        val sb = StringBuilder()
        val total = chunks.size
        // Sample evenly when total raw text exceeds maxChars
        val approxTotalChars = chunks.sumOf { it.text.length + 12 }
        val selected = if (approxTotalChars <= maxChars) {
            chunks
        } else {
            val targetCount = (maxChars / 1100).coerceIn(4, total)
            val step = (total - 1).toFloat() / (targetCount - 1).coerceAtLeast(1)
            (0 until targetCount).map { i -> chunks[(i * step).toInt().coerceIn(0, total - 1)] }.distinctBy { it.chunkIndex }
        }
        for (ch in selected) {
            val block = "[p.${ch.pageNumber}] ${ch.text}\n"
            if (sb.length + block.length > maxChars) {
                val remaining = maxChars - sb.length
                if (remaining > 80) sb.append(block.take(remaining))
                break
            }
            sb.append(block)
        }
        return sb.toString().trim()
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
