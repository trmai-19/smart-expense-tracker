package com.smartexpense.api.infrastructure.persistence.repository

import java.time.LocalDateTime

import com.smartexpense.api.infrastructure.persistence.entity.UserEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
interface UserJpaRepository : JpaRepository<UserEntity, UUID> {
    fun findByEmail(email: String): UserEntity?
    fun existsByEmail(email: String): Boolean
    fun countByCreatedAtAfter(since: LocalDateTime): Long
}
