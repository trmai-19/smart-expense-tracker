package com.smartexpense.android.presentation.auth.login

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.facebook.CallbackManager
import com.facebook.FacebookCallback
import com.facebook.FacebookException
import com.facebook.FacebookSdk
import com.facebook.login.LoginManager
import com.facebook.login.LoginResult
import com.smartexpense.android.R
import com.smartexpense.android.ui.theme.OnSurface
import com.smartexpense.android.ui.theme.OnSurfaceDim

/**
 * Nút "Tiếp tục với Facebook".
 *  B1: Facebook SDK mở ứng dụng Facebook (hoặc trình duyệt) để người dùng đồng ý, trả về access token
 *  B2: onAccessToken gửi token lên server (POST /api/auth/facebook) để đổi lấy JWT của SET
 *
 * Khi chưa điền facebook_app_id / facebook_client_token (res/values/facebook_auth.xml), SDK không khởi tạo được:
 * nút vẫn hiện nhưng chỉ báo lỗi cấu hình, không gọi tới LoginManager để tránh crash ứng dụng.
 */
@Composable
fun FacebookLoginButton(
    enabled: Boolean,
    onBeforeLogin: () -> Unit,
    onAccessToken: (String) -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    val configured = remember { isFacebookConfigured(context) }

    // Gán onClick trong từng nhánh (không dùng if làm biểu thức) để lambda cuối
    // không bị Kotlin hiểu nhầm là trailing lambda của DisposableEffect.
    val onClick: () -> Unit
    if (configured) {
        val callbackManager = remember { CallbackManager.Factory.create() }
        val contract = remember(callbackManager) {
            LoginManager.getInstance().createLogInActivityResultContract(callbackManager, null)
        }
        val launcher = rememberLauncherForActivityResult(contract) { /* Kết quả được CallbackManager chuyển cho FacebookCallback bên dưới */ }

        // Đặt tên khác để không nhầm với hàm onError(FacebookException) của FacebookCallback
        val reportError = onError
        val sendToken = onAccessToken
        DisposableEffect(callbackManager) {
            val loginManager = LoginManager.getInstance()
            loginManager.registerCallback(callbackManager, object : FacebookCallback<LoginResult> {
                override fun onSuccess(result: LoginResult) {
                    sendToken(result.accessToken.token)
                }

                override fun onCancel() {
                    reportError("Đã huỷ đăng nhập Facebook.")
                }

                override fun onError(error: FacebookException) {
                    reportError("Đăng nhập Facebook thất bại: ${error.message ?: "lỗi không xác định"}")
                }
            })
            onDispose { loginManager.unregisterCallback(callbackManager) }
        }
        onClick = {
            onBeforeLogin()
            launcher.launch(listOf("public_profile", "email"))
        }
    } else {
        onClick = { onError("Chưa cấu hình Facebook App ID (res/values/facebook_auth.xml).") }
    }

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = MaterialTheme.shapes.extraLarge,
        border = BorderStroke(1.dp, OnSurfaceDim.copy(alpha = 0.5f))
    ) {
        Text(
            text = "f",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = FacebookBlue
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = "Tiếp tục với Facebook",
            style = MaterialTheme.typography.titleMedium,
            color = OnSurface
        )
    }
}

private val FacebookBlue = Color(0xFF1877F2)

private fun isFacebookConfigured(context: Context): Boolean {
    val appId = context.getString(R.string.facebook_app_id)
    val clientToken = context.getString(R.string.facebook_client_token)
    if (appId.isBlank() || clientToken.isBlank()) return false
    return try {
        FacebookSdk.isInitialized()
    } catch (e: Exception) {
        false
    }
}
