package com.example.sproutly.utils

import android.content.Context
import android.net.Uri
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream

object FileUtils {

    /**
     * Cria MultipartBody.Part a partir de um Uri (Gallery/Files)
     * Ex: paramName = "photo"
     */
    fun getMultipartFromUri(context: Context, uri: Uri, paramName: String): MultipartBody.Part? {
        return try {
            val contentResolver = context.contentResolver

            // Nome único para evitar sobrescrever e bugs
            val tempFile = File(context.cacheDir, "upload_${System.currentTimeMillis()}.jpg")

            val inputStream = contentResolver.openInputStream(uri)
            val outputStream = FileOutputStream(tempFile)

            inputStream?.use { input ->
                outputStream.use { output ->
                    input.copyTo(output)
                }
            }

            val reqFile = tempFile.asRequestBody("image/jpeg".toMediaTypeOrNull())
            MultipartBody.Part.createFormData(paramName, tempFile.name, reqFile)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * (Opcional) Se em algum sítio precisares mesmo do File.
     * Converte Uri -> File (cache).
     */
    fun uriToFile(context: Context, uri: Uri): File {
        val tempFile = File(context.cacheDir, "upload_${System.currentTimeMillis()}")
        val inputStream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("Não foi possível abrir o Uri")

        FileOutputStream(tempFile).use { output ->
            inputStream.use { input ->
                input.copyTo(output)
            }
        }
        return tempFile
    }
}
