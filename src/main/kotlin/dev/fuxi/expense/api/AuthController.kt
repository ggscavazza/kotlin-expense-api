package dev.fuxi.expense.api

import dev.fuxi.expense.service.AuthService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/auth")
class AuthController(
    private val authService: AuthService,
) {
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    fun register(
        @Valid @RequestBody body: RegisterRequest,
    ): AuthResponse = authService.register(body.email, body.password, body.fullName).toResponse()

    @PostMapping("/login")
    fun login(
        @Valid @RequestBody body: LoginRequest,
    ): AuthResponse = authService.login(body.email, body.password).toResponse()

    @PostMapping("/refresh")
    fun refresh(
        @Valid @RequestBody body: RefreshRequest,
    ): AuthResponse = authService.refresh(body.refreshToken).toResponse()

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun logout(
        @Valid @RequestBody body: RefreshRequest,
    ) {
        authService.logout(body.refreshToken)
    }
}
