package com.smartexpense.android.data.google

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.smartexpense.android.R

/**
 * Lấy Google ID token bằng Credential Manager (API đăng nhập Google mới của Android).
 *
 * Luồng: hiện hộp chọn tài khoản Google -> người dùng chọn -> Google trả về ID token (JWT do Google ký).
 * Token này được gửi lên server SET (POST /api/auth/google) để server xác thực và cấp JWT của SET.
 *
 * Context truyền vào phải là Activity context (để hệ thống hiện được hộp chọn tài khoản).
 */
object GoogleSignInHelper {

    suspend fun getIdToken(activityContext: Context): Result<String> {
        val webClientId = activityContext.getString(R.string.google_web_client_id)
        if (webClientId.isBlank()) {
            return Result.failure(
                IllegalStateException("Chưa cấu hình Google Web Client ID (res/values/google_auth.xml).")
            )
        }

        // serverClientId là WEB client ID: Google sẽ cấp ID token có "aud" = client ID này,
        // server dùng đúng giá trị đó để kiểm tra token có phải cấp cho ứng dụng SET hay không.
        val googleOption = GetSignInWithGoogleOption.Builder(webClientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleOption)
            .build()

        return try {
            val result = CredentialManager.create(activityContext).getCredential(activityContext, request)
            val credential = result.credential
            if (credential is CustomCredential) {
                Result.success(GoogleIdTokenCredential.createFrom(credential.data).idToken)
            } else {
                Result.failure(IllegalStateException("Không nhận được thông tin tài khoản Google."))
            }
        } catch (e: GetCredentialCancellationException) {
            Result.failure(IllegalStateException("Đã huỷ đăng nhập Google."))
        } catch (e: NoCredentialException) {
            Result.failure(IllegalStateException("Thiết bị chưa có tài khoản Google. Hãy thêm tài khoản trong Cài đặt."))
        } catch (e: GetCredentialException) {
            Result.failure(IllegalStateException("Đăng nhập Google thất bại: ${e.message}"))
        } catch (e: GoogleIdTokenParsingException) {
            Result.failure(IllegalStateException("Dữ liệu Google trả về không hợp lệ."))
        }
    }
}
