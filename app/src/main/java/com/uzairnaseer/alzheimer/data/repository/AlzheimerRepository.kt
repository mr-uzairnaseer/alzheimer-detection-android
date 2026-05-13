package com.uzairnaseer.alzheimer.data.repository

import com.uzairnaseer.alzheimer.data.api.AlzheimerApi
import com.uzairnaseer.alzheimer.data.model.*
import okhttp3.MultipartBody
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlzheimerRepository @Inject constructor(
    private val api: com.uzairnaseer.alzheimer.data.api.AlzheimerApi,
    private val userDao: com.uzairnaseer.alzheimer.data.local.UserDao
) {
    suspend fun register(username: String, password: String): Response<RegisterResponse> {
        return try {
            userDao.register(com.uzairnaseer.alzheimer.data.local.UserEntity(username, password))
            Response.success(RegisterResponse(message = "Registration successful"))
        } catch (e: Exception) {
            Response.error(400, okhttp3.ResponseBody.create(null, "User already exists"))
        }
    }

    suspend fun login(username: String, password: String): Response<LoginResponse> {
        val user = userDao.login(username, password)
        return if (user != null) {
            Response.success(LoginResponse(message = "Login successful", user = UserDto(1, user.username)))
        } else {
            Response.error(401, okhttp3.ResponseBody.create(null, "Invalid credentials"))
        }
    }

    suspend fun getHistory(): Response<List<PredictionDto>> {
        return Response.success(emptyList())
    }

    suspend fun uploadImage(file: MultipartBody.Part): Response<UploadResponse> {
        return Response.success(UploadResponse(error = "Local processing only"))
    }
}
