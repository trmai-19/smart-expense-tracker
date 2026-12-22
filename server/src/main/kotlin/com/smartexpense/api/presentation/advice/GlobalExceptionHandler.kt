package com.smartexpense.api.presentation.advice

import com.smartexpense.api.domain.exception.AuthException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

/**
 * Chuyển exception thành phản hồi JSON {"message": "..."} với mã HTTP phù hợp,
 * để client (app Android, web admin) hiển thị được lỗi rõ ràng thay vì lỗi 500 chung chung.
 */
@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(AuthException::class)
    fun handleAuth(e: AuthException) = error(HttpStatus.UNAUTHORIZED, e.message)

    @ExceptionHandler(NoSuchElementException::class)
    fun handleNotFound(e: NoSuchElementException) = error(HttpStatus.NOT_FOUND, e.message)

    @ExceptionHandler(IllegalArgumentException::class, IllegalStateException::class)
    fun handleBadRequest(e: RuntimeException) = error(HttpStatus.BAD_REQUEST, e.message)

    private fun error(status: HttpStatus, message: String?) =
        ResponseEntity.status(status).body(mapOf("message" to (message ?: status.reasonPhrase)))
}
