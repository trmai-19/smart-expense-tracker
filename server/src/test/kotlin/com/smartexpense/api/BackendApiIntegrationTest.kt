package com.smartexpense.api

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.smartexpense.api.application.dto.request.*
import com.smartexpense.api.application.port.`in`.FileUseCase
import com.smartexpense.api.application.usecase.auth.AuthUseCaseImpl
import com.smartexpense.api.application.usecase.expense.ExpenseUseCaseImpl
import com.smartexpense.api.application.usecase.notification.NotificationUseCaseImpl
import com.smartexpense.api.application.usecase.user.ProfileUseCaseImpl
import com.smartexpense.api.domain.model.Expense
import com.smartexpense.api.domain.model.Notification
import com.smartexpense.api.domain.model.User
import com.smartexpense.api.domain.repository.ExpenseRepository
import com.smartexpense.api.domain.repository.NotificationRepository
import com.smartexpense.api.domain.repository.UserRepository
import com.smartexpense.api.infrastructure.ai.GeminiClient
import com.smartexpense.api.infrastructure.security.JwtTokenAdapter
import com.smartexpense.api.infrastructure.security.PasswordEncoderAdapter
import com.smartexpense.api.presentation.controller.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.test.util.ReflectionTestUtils
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.web.multipart.MultipartFile
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

class BackendApiIntegrationTest {

    private lateinit var mockMvc: MockMvc
    private lateinit var objectMapper: ObjectMapper

    private val users = mutableMapOf<UUID, User>()
    private val expenses = mutableMapOf<UUID, Expense>()
    private val notifications = mutableMapOf<UUID, Notification>()

    private lateinit var userRepository: UserRepository
    private lateinit var expenseRepository: ExpenseRepository
    private lateinit var notificationRepository: NotificationRepository

    @BeforeEach
    fun setUp() {
        users.clear()
        expenses.clear()
        notifications.clear()

        objectMapper = jacksonObjectMapper().registerModule(JavaTimeModule())

        userRepository = object : UserRepository {
            override fun findById(id: UUID): User? = users[id]
            override fun findByEmail(email: String): User? = users.values.find { it.email == email }
            override fun existsByEmail(email: String): Boolean = users.values.any { it.email == email }
            override fun save(user: User): User {
                val id = user.id ?: UUID.randomUUID()
                val saved = user.copy(id = id)
                users[id] = saved
                return saved
            }
        }

        expenseRepository = object : ExpenseRepository {
            override fun findAllByUserIdOrderByExpenseDateDesc(userId: UUID): List<Expense> =
                expenses.values.filter { it.userId == userId }.sortedByDescending { it.expenseDate }

            override fun findByIdAndUserId(id: UUID, userId: UUID): Expense? =
                expenses[id]?.takeIf { it.userId == userId }

            override fun save(expense: Expense): Expense {
                val id = expense.id ?: UUID.randomUUID()
                val saved = expense.copy(id = id)
                expenses[id] = saved
                return saved
            }

            override fun deleteByIdAndUserId(id: UUID, userId: UUID) {
                val target = expenses[id]
                if (target?.userId == userId) expenses.remove(id)
            }
        }

        notificationRepository = object : NotificationRepository {
            override fun findAllByUserIdOrderByCreatedAtDesc(userId: UUID): List<Notification> =
                notifications.values.filter { it.userId == userId }.sortedByDescending { it.createdAt }

            override fun findByIdAndUserId(id: UUID, userId: UUID): Notification? =
                notifications[id]?.takeIf { it.userId == userId }

            override fun save(notification: Notification): Notification {
                val id = notification.id ?: UUID.randomUUID()
                val saved = notification.copy(id = id, createdAt = notification.createdAt ?: LocalDateTime.now())
                notifications[id] = saved
                return saved
            }

            override fun markAllAsReadByUserId(userId: UUID) {
                notifications.values.filter { it.userId == userId }.forEach {
                    notifications[it.id!!] = it.copy(isRead = true)
                }
            }
        }

        val passwordEncoderPort = PasswordEncoderAdapter(BCryptPasswordEncoder())
        val jwtTokenPort = JwtTokenAdapter().apply {
            ReflectionTestUtils.setField(this, "jwtSecret", "smartExpenseTrackerSuperSecretKeyForJwtAuthentication2026Secure")
            ReflectionTestUtils.setField(this, "jwtExpirationMs", 86400000)
            ReflectionTestUtils.setField(this, "jwtRefreshExpirationMs", 2592000000L)
        }

        val fileUseCase = object : FileUseCase {
            override fun uploadFile(file: MultipartFile): String = "/uploads/test.jpg"
            override fun deleteFile(fileUrl: String) {}
        }

        val authUseCase = AuthUseCaseImpl(userRepository, passwordEncoderPort, jwtTokenPort)
        val profileUseCase = ProfileUseCaseImpl(userRepository)
        val notificationUseCase = NotificationUseCaseImpl(notificationRepository, userRepository)
        val expenseUseCase = ExpenseUseCaseImpl(
            expenseRepository,
            userRepository,
            notificationRepository,
            fileUseCase,
            GeminiClient(""),
            objectMapper
        )

        mockMvc = MockMvcBuilders.standaloneSetup(
            AuthController(authUseCase),
            UserController(profileUseCase),
            ExpenseController(expenseUseCase),
            NotificationController(notificationUseCase)
        ).build()
    }

    @Test
    fun `test full backend API flow - Auth, Budget Sync, Streak Calculation, and Budget Alerts`() {
        val email = "dev@smartexpense.app"
        val authPrincipal = UsernamePasswordAuthenticationToken(email, null, emptyList())

        // 1. Test POST /api/auth/register
        val registerReq = RegisterRequestDto(
            email = email,
            password = "password123",
            displayName = "Dev Tester"
        )
        val regResult = mockMvc.perform(
            post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerReq))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.email").value(email))
            .andExpect(jsonPath("$.displayName").value("Dev Tester"))
            .andExpect(jsonPath("$.token").isNotEmpty)
            .andExpect(jsonPath("$.refreshToken").isNotEmpty)
            .andReturn()

        val regJson = objectMapper.readTree(regResult.response.contentAsString)
        val refreshToken = regJson.get("refreshToken").asText()
        println("[PASS] 1. POST /api/auth/register -> Token & RefreshToken issued")

        // 2. Test POST /api/auth/login & POST /api/auth/refresh
        mockMvc.perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(LoginRequestDto(email, "password123")))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.token").isNotEmpty)

        mockMvc.perform(
            post("/api/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(RefreshTokenRequestDto(refreshToken)))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.token").isNotEmpty)
        println("[PASS] 2. POST /api/auth/login & POST /api/auth/refresh -> Working")

        // 3. Test PUT /api/users/me (Sync Monthly Budget = 3,000,000 VND) & GET /api/users/me
        val updateProfileReq = UpdateProfileRequestDto(
            displayName = "Dev Updated",
            monthlyBudget = BigDecimal.valueOf(3000000)
        )
        mockMvc.perform(
            put("/api/users/me")
                .principal(authPrincipal)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateProfileReq))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.displayName").value("Dev Updated"))
            .andExpect(jsonPath("$.monthlyBudget").value(3000000))

        mockMvc.perform(get("/api/users/me").principal(authPrincipal))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.monthlyBudget").value(3000000))
            .andExpect(jsonPath("$.streakDays").value(0))
        println("[PASS] 3. PUT & GET /api/users/me -> Monthly budget synced (3,000,000 VND)")

        // 4. Test POST /api/expenses & Streak Days Calculation
        // Day 1 (3 days ago): First expense -> streakDays = 1
        val baseDate = LocalDate.of(2026, 11, 10)
        val expDay1 = ExpenseRequestDto(
            amount = BigDecimal.valueOf(50000),
            category = "Ăn uống",
            photoUrl = "/uploads/1.jpg",
            caption = "Ăn sáng",
            expenseDate = baseDate.atTime(8, 0)
        )
        mockMvc.perform(
            post("/api/expenses")
                .principal(authPrincipal)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(expDay1))
        ).andExpect(status().isOk)

        assertEquals(1, userRepository.findByEmail(email)!!.streakDays)

        // Day 2 (Next consecutive day - yesterday relative to Day 2): streakDays += 1 -> 2
        val expDay2 = expDay1.copy(expenseDate = baseDate.plusDays(1).atTime(9, 0))
        mockMvc.perform(
            post("/api/expenses")
                .principal(authPrincipal)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(expDay2))
        ).andExpect(status().isOk)

        assertEquals(2, userRepository.findByEmail(email)!!.streakDays)

        // Same Day 2 (Another expense on the same day): streakDays unchanged -> 2
        val expDay2Second = expDay1.copy(expenseDate = baseDate.plusDays(1).atTime(12, 30))
        mockMvc.perform(
            post("/api/expenses")
                .principal(authPrincipal)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(expDay2Second))
        ).andExpect(status().isOk)

        assertEquals(2, userRepository.findByEmail(email)!!.streakDays)

        // Skip Day 3, add on Day 4 (Previous expense was before yesterday): streakDays resets -> 1
        // Also spend 2,600,000 VND on Day 4 (2026-11-13, 30 days in Nov -> dailyBudget = 100,000 VND)
        // Today total = 2,600,000 > 100,000 -> triggers Daily Budget Alert (BUDGET_ALERT)
        // Monthly total = 2,750,000 > 80% of 3,000,000 (2,400,000), remaining = 250,000 / 17 days = 14,705 < 100,000 -> triggers Monthly 80% Budget Alert (BUDGET_WARNING)
        val expDay4Big = expDay1.copy(
            amount = BigDecimal.valueOf(2600000),
            caption = "Mua đồ lớn",
            expenseDate = baseDate.plusDays(3).atTime(15, 0)
        )
        mockMvc.perform(
            post("/api/expenses")
                .principal(authPrincipal)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(expDay4Big))
        ).andExpect(status().isOk)

        assertEquals(1, userRepository.findByEmail(email)!!.streakDays)
        println("[PASS] 4. POST /api/expenses -> Streak logic (0 -> 1 -> 2 -> 2 -> reset 1) verified")

        // 5. Test GET /api/notifications (Verify Daily Budget Alert & Monthly 80% Budget Alert were generated)
        val notifResult = mockMvc.perform(get("/api/notifications").principal(authPrincipal))
            .andExpect(status().isOk)
            .andReturn()
        val notifArray = objectMapper.readTree(notifResult.response.contentAsString)
        assertTrue(notifArray.size() >= 2, "Expected both Daily Budget Alert and Monthly 80% Budget Alert")
        val types = notifArray.map { it.get("type").asText() }
        assertTrue(types.contains("BUDGET_ALERT"), "Should contain BUDGET_ALERT")
        assertTrue(types.contains("BUDGET_WARNING"), "Should contain BUDGET_WARNING")
        println("[PASS] 5. Budget Alerts -> Generated BUDGET_ALERT & BUDGET_WARNING notifications automatically")

        // 6. Test POST /api/notifications (Daily Reminder sync), PATCH /{id}/read, PATCH /read-all
        val createNotifResult = mockMvc.perform(
            post("/api/notifications")
                .principal(authPrincipal)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(CreateNotificationRequestDto("REMINDER", "Nhắc nhở ghi chép chi tiêu!")))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.type").value("REMINDER"))
            .andExpect(jsonPath("$.isRead").value(false))
            .andReturn()

        val createdNotifId = objectMapper.readTree(createNotifResult.response.contentAsString).get("id").asText()

        mockMvc.perform(patch("/api/notifications/$createdNotifId/read").principal(authPrincipal))
            .andExpect(status().isOk)

        mockMvc.perform(patch("/api/notifications/read-all").principal(authPrincipal))
            .andExpect(status().isOk)

        val allReadNotifs = notificationRepository.findAllByUserIdOrderByCreatedAtDesc(userRepository.findByEmail(email)!!.id!!)
        assertTrue(allReadNotifs.all { it.isRead })
        println("[PASS] 6. POST /api/notifications, PATCH /{id}/read, PATCH /read-all -> All working")

        // 7. Test GET /api/expenses & GET /api/expenses/statistics
        mockMvc.perform(get("/api/expenses").principal(authPrincipal))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(4))

        mockMvc.perform(get("/api/expenses/statistics").param("period", "YEAR").principal(authPrincipal))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.totalAmount").value(2750000.0))
        println("[PASS] 7. GET /api/expenses & GET /api/expenses/statistics -> Verified")
    }
}
