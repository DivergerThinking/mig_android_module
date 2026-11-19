// UploadImageService.kt
package com.diverger.mig_android_sdk.data

import com.diverger.mig_android_sdk.network.MigHttp

import android.graphics.Bitmap
import com.diverger.mig_android_sdk.support.EnvironmentManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import java.io.ByteArrayOutputStream

class UploadImageService {
    private val api by lazy {
        Retrofit.Builder()
            .baseUrl(EnvironmentManager.getFilesBaseUrl())
            .client(MigHttp.client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(UploadApiService::class.java)
    }

    suspend fun uploadQrBitmap(qrBitmap: Bitmap, fileName: String): String {
        val byteArrayOutputStream = ByteArrayOutputStream()
        qrBitmap.compress(Bitmap.CompressFormat.JPEG, 100, byteArrayOutputStream)
        val imageBytes = byteArrayOutputStream.toByteArray()

        return uploadImageSuspend(imageBytes, fileName)
    }

    /**
     * Sube el array de bytes de la imagen y devuelve el ID generado por Directus.
     */
    suspend fun uploadImageSuspend(imageBytes: ByteArray, fileName: String): String =
        withContext(Dispatchers.IO) {
            val requestFile = imageBytes
                .toRequestBody("image/jpeg".toMediaType())
            val bodyPart = MultipartBody.Part
                .createFormData("file", fileName, requestFile)

            val response: Response<UploadResponse> = api.uploadFile(bodyPart)

            if (response.isSuccessful) {
                response.body()?.data?.id
                    ?: throw Exception("No se devolvió ID de imagen")
            } else {
                throw retrofit2.HttpException(response)
            }
        }

    private interface UploadApiService {
        @Multipart
        @POST("files")
        suspend fun uploadFile(
            @Part file: MultipartBody.Part
        ): Response<UploadResponse>
    }

    private data class UploadResponse(val data: UploadData)
    private data class UploadData(val id: String)
}
