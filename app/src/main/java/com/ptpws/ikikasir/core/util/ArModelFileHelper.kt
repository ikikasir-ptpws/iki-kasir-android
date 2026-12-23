package com.ptpws.ikikasir.core.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

object ArModelFileHelper {
    const val MAX_AR_MODEL_SIZE_MB = 15
    const val MAX_AR_MODEL_SIZE_BYTES = MAX_AR_MODEL_SIZE_MB * 1024L * 1024L

    data class CopiedArModel(
        val file: File,
        val uriString: String,
        val displayName: String,
        val sizeBytes: Long
    )

    fun formatSizeMb(sizeBytes: Long): String {
        if (sizeBytes <= 0L) return "0 MB"
        val mb = sizeBytes.toDouble() / (1024.0 * 1024.0)
        return if (mb < 0.1) {
            val kb = (sizeBytes / 1024.0).coerceAtLeast(1.0)
            String.format(Locale.US, "%.0f KB", kb)
        } else {
            String.format(Locale.US, "%.2f MB", mb)
        }
    }

    fun getDisplayName(context: Context, uri: Uri): String {
        var name: String? = null
        if (uri.scheme == "content") {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        name = cursor.getString(idx)
                    }
                }
            }
        }
        if (name.isNullOrBlank()) {
            name = uri.lastPathSegment?.substringAfterLast('/')
        }
        return name?.trim().orEmpty().ifBlank { "model_3d.glb" }
    }

    fun getFileSize(context: Context, uri: Uri): Long {
        if (uri.scheme == "content") {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !cursor.isNull(idx)) {
                        return cursor.getLong(idx)
                    }
                }
            }
        } else if (uri.scheme == "file") {
            val path = uri.path
            if (!path.isNullOrBlank()) {
                return File(path).takeIf { it.exists() }?.length() ?: -1L
            }
        }
        return -1L
    }

    suspend fun copyGlbToInternalStorage(
        context: Context,
        sourceUri: Uri
    ): Result<CopiedArModel> = withContext(Dispatchers.IO) {
        runCatching {
            val displayName = getDisplayName(context, sourceUri)
            require(displayName.lowercase(Locale.ROOT).endsWith(".glb")) {
                "Format file tidak didukung. Gunakan file model 3D berformat .glb (hasil export Blender)."
            }

            val reportedSize = getFileSize(context, sourceUri)
            if (reportedSize > MAX_AR_MODEL_SIZE_BYTES) {
                throw IllegalArgumentException(
                    "Ukuran file (${formatSizeMb(reportedSize)}) melebihi batas maksimal $MAX_AR_MODEL_SIZE_MB MB."
                )
            }

            val dir = File(context.filesDir, "ar_models").apply { mkdirs() }
            val safeName = "${UUID.randomUUID()}.glb"
            val targetFile = File(dir, safeName)

            val inputStream = context.contentResolver.openInputStream(sourceUri)
                ?: throw IllegalStateException("Tidak dapat membuka file yang dipilih.")

            var totalBytes = 0L
            inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var read = input.read(buffer)
                    while (read >= 0) {
                        totalBytes += read
                        if (totalBytes > MAX_AR_MODEL_SIZE_BYTES) {
                            output.close()
                            targetFile.delete()
                            throw IllegalArgumentException(
                                "Ukuran file melebihi batas maksimal $MAX_AR_MODEL_SIZE_MB MB."
                            )
                        }
                        output.write(buffer, 0, read)
                        read = input.read(buffer)
                    }
                }
            }

            if (totalBytes <= 0L) {
                targetFile.delete()
                throw IllegalArgumentException("File .glb kosong atau rusak.")
            }

            CopiedArModel(
                file = targetFile,
                uriString = Uri.fromFile(targetFile).toString(),
                displayName = displayName,
                sizeBytes = totalBytes
            )
        }
    }

    suspend fun resolveModelFile(
        context: Context,
        modelReference: String,
        onProgress: ((Float) -> Unit)? = null
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = modelReference.trim()
            require(clean.isNotBlank()) { "Model 3D (.glb) tidak tersedia untuk produk ini." }

            val uri = Uri.parse(clean)
            when (uri.scheme?.lowercase(Locale.ROOT)) {
                "file" -> {
                    val path = uri.path ?: throw IllegalArgumentException("Path file lokal tidak valid.")
                    val file = File(path)
                    require(file.exists() && file.length() > 0L) {
                        "File model 3D lokal tidak ditemukan di perangkat."
                    }
                    file
                }
                "http", "https" -> {
                    val cacheDir = File(context.cacheDir, "ar_models").apply { mkdirs() }
                    val cachedFile = File(cacheDir, "${sha256(clean)}.glb")
                    if (cachedFile.exists() && cachedFile.length() > 0L) {
                        onProgress?.invoke(1f)
                        return@runCatching cachedFile
                    }

                    val tempFile = File(cacheDir, "${sha256(clean)}.tmp")
                    val client = OkHttpClient()
                    val request = Request.Builder().url(clean).build()
                    client.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) {
                            throw IllegalStateException("Gagal mengunduh model 3D (HTTP ${response.code}).")
                        }
                        val body = response.body
                            ?: throw IllegalStateException("Respons unduhan model 3D kosong.")
                        val contentLength = body.contentLength()
                        var downloaded = 0L
                        body.byteStream().use { input ->
                            FileOutputStream(tempFile).use { output ->
                                val buffer = ByteArray(16 * 1024)
                                var read = input.read(buffer)
                                while (read >= 0) {
                                    output.write(buffer, 0, read)
                                    downloaded += read
                                    if (contentLength > 0L) {
                                        onProgress?.invoke(
                                            (downloaded.toFloat() / contentLength.toFloat()).coerceIn(0f, 1f)
                                        )
                                    }
                                    read = input.read(buffer)
                                }
                            }
                        }
                    }

                    if (!tempFile.renameTo(cachedFile)) {
                        tempFile.copyTo(cachedFile, overwrite = true)
                        tempFile.delete()
                    }
                    onProgress?.invoke(1f)
                    cachedFile
                }
                null -> {
                    val file = File(clean)
                    require(file.exists() && file.length() > 0L) {
                        "File model 3D lokal tidak ditemukan."
                    }
                    file
                }
                else -> throw IllegalArgumentException("Sumber file model 3D tidak didukung.")
            }
        }
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }
}
