package dev.fuxi.expense

import org.junit.jupiter.api.Test
import org.springframework.test.web.servlet.get

class BootstrapIntegrationTest : PostgresIntegrationTest() {
    @Test
    fun `actuator health and openapi docs respond 200 with Flyway PostgreSQL schema ready`() {
        mockMvc.get("/actuator/health").andExpect {
            status { isOk() }
            jsonPath("$.status") { value("UP") }
        }

        mockMvc.get("/v3/api-docs").andExpect {
            status { isOk() }
            jsonPath("$.openapi") { exists() }
        }
    }

    @Test
    fun `unauthenticated request to protected endpoint returns 401 RFC 7807 ProblemDetail`() {
        mockMvc.get("/api/v1/accounts").andExpect {
            status { isUnauthorized() }
            content { contentType("application/problem+json") }
            jsonPath("$.status") { value(401) }
            jsonPath("$.title") { value("Unauthorized") }
            jsonPath("$.detail") { exists() }
        }
    }
}
