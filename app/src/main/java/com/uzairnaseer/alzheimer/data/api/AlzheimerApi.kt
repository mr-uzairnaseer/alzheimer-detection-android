package com.uzairnaseer.alzheimer.data.api

import com.uzairnaseer.alzheimer.data.model.*
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.*

interface AlzheimerApi {
    @POST("api/register")
    suspend fun register(@Body body: Map<String, String>): Response<RegisterResponse>

    @POST("api/login")
    suspend fun login(@Body body: Map<String, String>): Response<LoginResponse>

    @GET("api/history")
    suspend fun getHistory(): Response<List<PredictionDto>>

    @Multipart
    @POST("api/upload")
    suspend fun uploadImage(@Part file: MultipartBody.Part): Response<UploadResponse>
}
