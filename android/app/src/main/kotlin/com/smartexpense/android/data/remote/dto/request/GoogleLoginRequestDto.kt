package com.smartexpense.android.data.remote.dto.request

import com.google.gson.annotations.SerializedName

/** Gửi ID token nhận từ Google lên server để đổi lấy JWT của SET. */
data class GoogleLoginRequestDto(
    @SerializedName("idToken") val idToken: String
)
