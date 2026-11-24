package com.smartexpense.android.data.remote.api

import com.google.gson.annotations.SerializedName
import com.smartexpense.android.data.remote.dto.response.NotificationResponseDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

data class CreateNotificationRequestDto(
    @SerializedName("type") val type: String,
    @SerializedName("content") val content: String
)

interface NotificationApi {
    @GET("api/notifications")
    suspend fun getNotifications(): List<NotificationResponseDto>

    @POST("api/notifications")
    suspend fun createNotification(@Body request: CreateNotificationRequestDto): NotificationResponseDto

    @PATCH("api/notifications/{id}/read")
    suspend fun markAsRead(@Path("id") id: String)

    @PATCH("api/notifications/read-all")
    suspend fun markAllAsRead()
}
