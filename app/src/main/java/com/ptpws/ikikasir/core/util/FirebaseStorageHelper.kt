package com.ptpws.ikikasir.core.util

import android.net.Uri
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.storageMetadata
import kotlinx.coroutines.tasks.await
import java.io.File
import java.util.UUID

object FirebaseStorageHelper {

    suspend fun uploadLocalArModel(
        modelReference: String,
        folderName: String = "product_ar_models",
        onProgress: ((Float, String) -> Unit)? = null
    ): String {
        val value = modelReference.trim()
        if (value.isBlank()) return value

        val uri = Uri.parse(value)
        val localUri = when (uri.scheme?.lowercase()) {
            "file", "content" -> uri
            "http", "https", "gs" -> return value
            null -> {
                val file = File(value)
                require(file.isFile) { "File model 3D (.glb) lokal tidak ditemukan: $value" }
                Uri.fromFile(file)
            }
            else -> return value
        }

        onProgress?.invoke(0.15f, "Mengunggah model 3D (.glb) ke Firebase Storage...")

        val filename = "${UUID.randomUUID()}_${System.currentTimeMillis()}.glb"
        val storageRef = FirebaseStorage.getInstance().reference.child("$folderName/$filename")
        val metadata = storageMetadata {
            contentType = "model/gltf-binary"
        }

        val uploadTask = storageRef.putFile(localUri, metadata)
        uploadTask.addOnProgressListener { taskSnapshot ->
            val bytesTransferred = taskSnapshot.bytesTransferred
            val totalBytes = taskSnapshot.totalByteCount
            if (totalBytes > 0) {
                val progress = 0.15f + (bytesTransferred.toFloat() / totalBytes.toFloat()) * 0.75f
                val transferredMb = bytesTransferred / (1024f * 1024f)
                val totalMb = totalBytes / (1024f * 1024f)
                onProgress?.invoke(
                    progress,
                    String.format("Mengunggah model 3D (%.2f MB / %.2f MB)...", transferredMb, totalMb)
                )
            }
        }.await()

        onProgress?.invoke(0.95f, "Mendapatkan link model 3D...")
        val downloadUrl = storageRef.downloadUrl.await().toString()
        onProgress?.invoke(1.0f, "Upload model 3D berhasil!")

        return downloadUrl
    }

    suspend fun uploadLocalImage(
        imageReference: String,
        folderName: String,
        fileExtension: String = "jpg"
    ): String {
        val value = imageReference.trim()
        if (value.isBlank()) return value

        val uri = Uri.parse(value)
        val localUri = when (uri.scheme?.lowercase()) {
            "file", "content" -> uri
            "http", "https", "gs", "data" -> return value
            null -> {
                val file = File(value)
                require(file.isFile) { "File gambar lokal tidak ditemukan: $value" }
                Uri.fromFile(file)
            }
            else -> return value
        }

        return uploadImageToStorage(
            fileUri = localUri,
            folderName = folderName,
            fileExtension = fileExtension
        )
    }

    suspend fun uploadImageToStorage(
        fileUri: Uri,
        folderName: String = "financial_record_payment_proofs",
        fileExtension: String = "jpg",
        onProgress: ((Float, String) -> Unit)? = null
    ): String {
        onProgress?.invoke(0.2f, "Mengunggah gambar ke Firebase Storage...")
        
        val filename = "${UUID.randomUUID()}_${System.currentTimeMillis()}.$fileExtension"
        val storageRef = FirebaseStorage.getInstance().reference.child("$folderName/$filename")
        
        val uploadTask = storageRef.putFile(fileUri)
        uploadTask.addOnProgressListener { taskSnapshot ->
            val bytesTransferred = taskSnapshot.bytesTransferred
            val totalBytes = taskSnapshot.totalByteCount
            if (totalBytes > 0) {
                val progress = 0.2f + (bytesTransferred.toFloat() / totalBytes.toFloat()) * 0.7f
                onProgress?.invoke(progress, "Mengunggah gambar (${(bytesTransferred / 1024)} KB / ${(totalBytes / 1024)} KB)...")
            }
        }.await()

        onProgress?.invoke(0.95f, "Mendapatkan link gambar...")
        val downloadUrl = storageRef.downloadUrl.await().toString()
        onProgress?.invoke(1.0f, "Upload berhasil!")
        
        return downloadUrl
    }
}
