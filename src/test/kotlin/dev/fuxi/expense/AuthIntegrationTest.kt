package dev.fuxi.expense

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.util.UUID

class AuthIntegrationTest : PostgresIntegrationTest() {
    @Test
    fun `register returns tokens and seeds six default categories`() {
        val session = registerUser()

        val body =
            mockMvc
                .get("/api/v1/categories") { header("Authorization", "Bearer ${session.accessToken}") }
                .andExpect { status { isOk() } }
                .andReturn()
                .response.contentAsString

        val names = readJson(body).map { it["name"].asText() }.toSet()
        assertEquals(setOf("Salary", "Food", "Housing", "Transport", "Health", "General"), names)
    }

    @Test
    fun `duplicate email returns 409 problem detail`() {
        val email = "dup-${UUID.randomUUID()}@test.dev"
        registerUser(email)

        mockMvc
            .post("/api/v1/auth/register") {
                contentType = MediaType.APPLICATION_JSON
                content = toJson(mapOf("email" to email, "password" to "S3cure-Passw0rd", "fullName" to "Other"))
            }.andExpect {
                status { isConflict() }
                content { contentType("application/problem+json") }
                jsonPath("$.status") { value(409) }
            }
    }

    @Test
    fun `invalid registration payload returns 400 with field errors`() {
        mockMvc
            .post("/api/v1/auth/register") {
                contentType = MediaType.APPLICATION_JSON
                content = toJson(mapOf("email" to "not-an-email", "password" to "short", "fullName" to ""))
            }.andExpect {
                status { isBadRequest() }
                jsonPath("$.errors.email") { exists() }
                jsonPath("$.errors.password") { exists() }
            }
    }

    @Test
    fun `login with wrong password returns 401`() {
        val session = registerUser()

        mockMvc
            .post("/api/v1/auth/login") {
                contentType = MediaType.APPLICATION_JSON
                content = toJson(mapOf("email" to session.email, "password" to "wrong-password"))
            }.andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `refresh rotates token and reusing the old token revokes the whole session family`() {
        val session = registerUser()

        val rotatedBody =
            mockMvc
                .post("/api/v1/auth/refresh") {
                    contentType = MediaType.APPLICATION_JSON
                    content = toJson(mapOf("refreshToken" to session.refreshToken))
                }.andExpect { status { isOk() } }
                .andReturn()
                .response.contentAsString
        val rotatedRefresh = readJson(rotatedBody)["refreshToken"].asText()
        assertNotEquals(session.refreshToken, rotatedRefresh)

        mockMvc
            .post("/api/v1/auth/refresh") {
                contentType = MediaType.APPLICATION_JSON
                content = toJson(mapOf("refreshToken" to session.refreshToken))
            }.andExpect { status { isUnauthorized() } }

        mockMvc
            .post("/api/v1/auth/refresh") {
                contentType = MediaType.APPLICATION_JSON
                content = toJson(mapOf("refreshToken" to rotatedRefresh))
            }.andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `logout revokes refresh token`() {
        val session = registerUser()

        mockMvc
            .post("/api/v1/auth/logout") {
                contentType = MediaType.APPLICATION_JSON
                content = toJson(mapOf("refreshToken" to session.refreshToken))
            }.andExpect { status { isNoContent() } }

        mockMvc
            .post("/api/v1/auth/refresh") {
                contentType = MediaType.APPLICATION_JSON
                content = toJson(mapOf("refreshToken" to session.refreshToken))
            }.andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `tampered access token is rejected`() {
        val session = registerUser()

        mockMvc
            .get("/api/v1/accounts") { header("Authorization", "Bearer ${session.accessToken}x") }
            .andExpect { status { isUnauthorized() } }
    }
}
