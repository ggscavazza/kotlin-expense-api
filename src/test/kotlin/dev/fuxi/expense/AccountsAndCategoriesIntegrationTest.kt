package dev.fuxi.expense

import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put

class AccountsAndCategoriesIntegrationTest : PostgresIntegrationTest() {
    private fun createAccount(
        token: String,
        name: String,
        openingBalance: String = "1000.00",
    ): String {
        val body =
            mockMvc
                .post("/api/v1/accounts") {
                    header("Authorization", "Bearer $token")
                    contentType = MediaType.APPLICATION_JSON
                    content =
                        toJson(
                            mapOf(
                                "name" to name,
                                "type" to "CHECKING",
                                "currency" to "BRL",
                                "openingBalance" to openingBalance,
                            ),
                        )
                }.andExpect { status { isCreated() } }
                .andReturn()
                .response.contentAsString
        return readJson(body)["id"].asText()
    }

    @Test
    fun `account CRUD sets current balance from opening balance and supports update and delete`() {
        val session = registerUser()
        val id = createAccount(session.accessToken, "Nubank")

        mockMvc
            .get("/api/v1/accounts/$id") { header("Authorization", "Bearer ${session.accessToken}") }
            .andExpect {
                status { isOk() }
                jsonPath("$.currentBalance") { value(1000.0) }
            }

        mockMvc
            .put("/api/v1/accounts/$id") {
                header("Authorization", "Bearer ${session.accessToken}")
                contentType = MediaType.APPLICATION_JSON
                content = toJson(mapOf("name" to "Nubank Gold", "type" to "SAVINGS", "currency" to "EUR"))
            }.andExpect {
                status { isOk() }
                jsonPath("$.name") { value("Nubank Gold") }
                jsonPath("$.currency") { value("EUR") }
            }

        mockMvc
            .delete("/api/v1/accounts/$id") { header("Authorization", "Bearer ${session.accessToken}") }
            .andExpect { status { isNoContent() } }
    }

    @Test
    fun `duplicate account name for same user returns 409`() {
        val session = registerUser()
        createAccount(session.accessToken, "Wallet")

        mockMvc
            .post("/api/v1/accounts") {
                header("Authorization", "Bearer ${session.accessToken}")
                contentType = MediaType.APPLICATION_JSON
                content = toJson(mapOf("name" to "wallet", "type" to "CASH", "currency" to "BRL"))
            }.andExpect { status { isConflict() } }
    }

    @Test
    fun `users cannot read, update, or delete another user's account`() {
        val owner = registerUser()
        val intruder = registerUser()
        val id = createAccount(owner.accessToken, "Private")

        mockMvc
            .get("/api/v1/accounts/$id") { header("Authorization", "Bearer ${intruder.accessToken}") }
            .andExpect { status { isNotFound() } }

        mockMvc
            .put("/api/v1/accounts/$id") {
                header("Authorization", "Bearer ${intruder.accessToken}")
                contentType = MediaType.APPLICATION_JSON
                content = toJson(mapOf("name" to "Hacked", "type" to "CASH", "currency" to "USD"))
            }.andExpect { status { isNotFound() } }

        mockMvc
            .delete("/api/v1/accounts/$id") { header("Authorization", "Bearer ${intruder.accessToken}") }
            .andExpect { status { isNotFound() } }

        mockMvc
            .get("/api/v1/accounts") { header("Authorization", "Bearer ${intruder.accessToken}") }
            .andExpect { jsonPath("$.length()") { value(0) } }
    }

    @Test
    fun `category CRUD rejects duplicates and isolates users`() {
        val owner = registerUser()
        val intruder = registerUser()

        val body =
            mockMvc
                .post("/api/v1/categories") {
                    header("Authorization", "Bearer ${owner.accessToken}")
                    contentType = MediaType.APPLICATION_JSON
                    content = toJson(mapOf("name" to "Education"))
                }.andExpect { status { isCreated() } }
                .andReturn()
                .response.contentAsString
        val id = readJson(body)["id"].asText()

        mockMvc
            .post("/api/v1/categories") {
                header("Authorization", "Bearer ${owner.accessToken}")
                contentType = MediaType.APPLICATION_JSON
                content = toJson(mapOf("name" to "food"))
            }.andExpect { status { isConflict() } }

        mockMvc
            .put("/api/v1/categories/$id") {
                header("Authorization", "Bearer ${intruder.accessToken}")
                contentType = MediaType.APPLICATION_JSON
                content = toJson(mapOf("name" to "Stolen"))
            }.andExpect { status { isNotFound() } }

        mockMvc
            .delete("/api/v1/categories/$id") { header("Authorization", "Bearer ${owner.accessToken}") }
            .andExpect { status { isNoContent() } }
    }

    @Test
    fun `malformed UUID path returns 400 problem detail`() {
        val session = registerUser()

        mockMvc
            .get("/api/v1/accounts/not-a-uuid") { header("Authorization", "Bearer ${session.accessToken}") }
            .andExpect {
                status { isBadRequest() }
                content { contentType("application/problem+json") }
            }
    }
}
