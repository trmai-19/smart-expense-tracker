package com.smartexpense.android.data.remote.dto.request

import com.google.gson.annotations.SerializedName

/** Gửi access token nhận từ Facebook SDK lên server để đổi lấy JWT của SET. */
data class FacebookLoginRequestDto(
    @SerializedName("accessToken") val accessToken: String
)
