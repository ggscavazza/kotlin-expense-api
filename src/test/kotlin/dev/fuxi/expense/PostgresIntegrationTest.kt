package dev.fuxi.expense

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post
import org.testcontainers.containers.PostgreSQLContainer
import java.util.UUID

@SpringBootTest
@AutoConfigureMockMvc
abstract class PostgresIntegrationTest {
    @Autowired
    protected lateinit var mockMvc: MockMvc

    @Autowired
    protected lateinit var objectMapper: ObjectMapper

    protected data class TestSession(
        val accessToken: String,
        val refreshToken: String,
        val email: String,
    )

    protected fun registerUser(email: String = "user-${UUID.randomUUID()}@test.dev"): TestSession {
        val body =
            mockMvc
                .post("/api/v1/auth/register") {
                    contentType = MediaType.APPLICATION_JSON
                    content =
                        objectMapper.writeValueAsString(
                            mapOf("email" to email, "password" to "S3cure-Passw0rd", "fullName" to "Test User"),
                        )
                }.andReturn()
                .response.contentAsString
        val json = objectMapper.readTree(body)
        return TestSession(json["accessToken"].asText(), json["refreshToken"].asText(), email)
    }

    protected fun readJson(raw: String): JsonNode = objectMapper.readTree(raw)

    protected fun toJson(value: Any): String = objectMapper.writeValueAsString(value)

    companion object {
        @ServiceConnection
        @JvmStatic
        val postgres: PostgreSQLContainer<*> =
            PostgreSQLContainer("postgres:16-alpine").apply { start() }
    }
}
