package com.smartexpense.api.presentation.controller

import com.smartexpense.api.application.dto.response.ExpenseResponseDto
import com.smartexpense.api.application.dto.response.admin.AdminStatsResponseDto
import com.smartexpense.api.application.dto.response.admin.AdminUserDto
import com.smartexpense.api.application.dto.response.admin.LockUserRequestDto
import com.smartexpense.api.application.port.`in`.AdminUseCase
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*
import java.util.UUID

/**
 * API dành riêng cho quản trị viên.
 * SecurityConfig chặn mọi đường dẫn bắt đầu bằng /api/admin nếu token không có quyền ROLE_ADMIN.
 */
@RestController
@RequestMapping("/api/admin")
class AdminController(
    private val adminUseCase: AdminUseCase
) {

    @GetMapping("/stats")
    fun getStats(): ResponseEntity<AdminStatsResponseDto> =
        ResponseEntity.ok(adminUseCase.getStats())

    @GetMapping("/users")
    fun getUsers(): ResponseEntity<List<AdminUserDto>> =
        ResponseEntity.ok(adminUseCase.getUsers())

    @GetMapping("/users/{id}/expenses")
    fun getUserExpenses(@PathVariable id: UUID): ResponseEntity<List<ExpenseResponseDto>> =
        ResponseEntity.ok(adminUseCase.getUserExpenses(id))

    @PatchMapping("/users/{id}/lock")
    fun setLocked(
        authentication: Authentication,
        @PathVariable id: UUID,
        @RequestBody request: LockUserRequestDto
    ): ResponseEntity<AdminUserDto> =
        ResponseEntity.ok(adminUseCase.setUserLocked(authentication.name, id, request.locked))
}
