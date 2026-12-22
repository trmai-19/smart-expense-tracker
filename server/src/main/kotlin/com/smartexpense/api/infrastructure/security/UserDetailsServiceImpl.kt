package com.smartexpense.api.infrastructure.security

import org.springframework.security.core.authority.SimpleGrantedAuthority

import com.smartexpense.api.domain.repository.UserRepository
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.stereotype.Service

@Service
class UserDetailsServiceImpl(
    private val userRepository: UserRepository
) : UserDetailsService {

    override fun loadUserByUsername(email: String): UserDetails {
        val user = userRepository.findByEmail(email)
            ?: throw UsernameNotFoundException("User Not Found with email: $email")

        // Quyền "ROLE_USER" / "ROLE_ADMIN" để SecurityConfig phân quyền bằng hasRole(...)
        return org.springframework.security.core.userdetails.User
            .withUsername(user.email)
            .password(user.passwordHash)
            .authorities(SimpleGrantedAuthority("ROLE_${user.role}"))
            .accountLocked(user.locked)
            .build()
    }
}
