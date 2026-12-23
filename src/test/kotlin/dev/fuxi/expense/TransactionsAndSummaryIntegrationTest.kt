package dev.fuxi.expense

import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put

class TransactionsAndSummaryIntegrationTest : PostgresIntegrationTest() {
    private data class Fixture(
        val token: String,
        val accountId: String,
        val foodId: String,
        val salaryId: String,
    )

    private fun fixture(): Fixture {
        val session = registerUser()
        val accountBody =
            mockMvc
                .post("/api/v1/accounts") {
                    header("Authorization", "Bearer ${session.accessToken}")
                    contentType = MediaType.APPLICATION_JSON
                    content =
                        toJson(mapOf("name" to "Main", "type" to "CHECKING", "currency" to "BRL", "openingBalance" to "1000.00"))
                }.andReturn()
                .response.contentAsString
        val categoriesBody =
            mockMvc
                .get("/api/v1/categories") { header("Authorization", "Bearer ${session.accessToken}") }
                .andReturn()
                .response.contentAsString
        val categories = readJson(categoriesBody).associate { it["name"].asText() to it["id"].asText() }
        return Fixture(
            token = session.accessToken,
            accountId = readJson(accountBody)["id"].asText(),
            foodId = categories.getValue("Food"),
            salaryId = categories.getValue("Salary"),
        )
    }

    private fun addTransaction(
        f: Fixture,
        categoryId: String,
        type: String,
        amount: String,
        date: String,
    ): String {
        val body =
            mockMvc
                .post("/api/v1/transactions") {
                    header("Authorization", "Bearer ${f.token}")
                    contentType = MediaType.APPLICATION_JSON
                    content =
                        toJson(
                            mapOf(
                                "accountId" to f.accountId,
                                "categoryId" to categoryId,
                                "type" to type,
                                "amount" to amount,
                                "description" to "$type $amount",
                                "occurredOn" to date,
                            ),
                        )
                }.andExpect { status { isCreated() } }
                .andReturn()
                .response.contentAsString
        return readJson(body)["id"].asText()
    }

    private fun assertBalance(
        f: Fixture,
        expected: Double,
    ) {
        mockMvc
            .get("/api/v1/accounts/${f.accountId}") { header("Authorization", "Bearer ${f.token}") }
            .andExpect { jsonPath("$.currentBalance") { value(expected) } }
    }

    @Test
    fun `transactions update account balance and deleting reverts it`() {
        val f = fixture()
        addTransaction(f, f.salaryId, "INCOME", "500.50", "2026-12-01")
        val expenseId = addTransaction(f, f.foodId, "EXPENSE", "200.25", "2026-12-05")
        assertBalance(f, 1300.25)

        mockMvc
            .delete("/api/v1/transactions/$expenseId") { header("Authorization", "Bearer ${f.token}") }
            .andExpect { status { isNoContent() } }
        assertBalance(f, 1500.5)
    }

    @Test
    fun `list supports pagination and filters by type, category, and date range`() {
        val f = fixture()
        addTransaction(f, f.salaryId, "INCOME", "3000.00", "2026-12-01")
        addTransaction(f, f.foodId, "EXPENSE", "40.00", "2026-12-03")
        addTransaction(f, f.foodId, "EXPENSE", "60.00", "2026-12-10")
        addTransaction(f, f.foodId, "EXPENSE", "80.00", "2026-11-20")

        mockMvc
            .get("/api/v1/transactions?page=0&size=2") { header("Authorization", "Bearer ${f.token}") }
            .andExpect {
                jsonPath("$.content.length()") { value(2) }
                jsonPath("$.totalElements") { value(4) }
                jsonPath("$.totalPages") { value(2) }
            }

        mockMvc
            .get("/api/v1/transactions?type=EXPENSE&categoryId=${f.foodId}&from=2026-12-01&to=2026-12-31") {
                header("Authorization", "Bearer ${f.token}")
            }.andExpect {
                jsonPath("$.totalElements") { value(2) }
                jsonPath("$.content[0].occurredOn") { value("2026-12-10") }
            }
    }

    @Test
    fun `non-positive amount returns 400 and cross-user references return 404`() {
        val f = fixture()
        val intruder = registerUser()

        mockMvc
            .post("/api/v1/transactions") {
                header("Authorization", "Bearer ${f.token}")
                contentType = MediaType.APPLICATION_JSON
                content =
                    toJson(
                        mapOf(
                            "accountId" to f.accountId,
                            "categoryId" to f.foodId,
                            "type" to "EXPENSE",
                            "amount" to "0",
                            "description" to "Zero",
                            "occurredOn" to "2026-12-01",
                        ),
                    )
            }.andExpect {
                status { isBadRequest() }
                jsonPath("$.errors.amount") { exists() }
            }

        mockMvc
            .post("/api/v1/transactions") {
                header("Authorization", "Bearer ${intruder.accessToken}")
                contentType = MediaType.APPLICATION_JSON
                content =
                    toJson(
                        mapOf(
                            "accountId" to f.accountId,
                            "categoryId" to f.foodId,
                            "type" to "EXPENSE",
                            "amount" to "10.00",
                            "description" to "Steal",
                            "occurredOn" to "2026-12-01",
                        ),
                    )
            }.andExpect { status { isNotFound() } }
        assertBalance(f, 1000.0)
    }

    @Test
    fun `account and category with transactions cannot be deleted`() {
        val f = fixture()
        addTransaction(f, f.foodId, "EXPENSE", "15.00", "2026-12-02")

        mockMvc
            .delete("/api/v1/accounts/${f.accountId}") { header("Authorization", "Bearer ${f.token}") }
            .andExpect { status { isConflict() } }
        mockMvc
            .delete("/api/v1/categories/${f.foodId}") { header("Authorization", "Bearer ${f.token}") }
            .andExpect { status { isConflict() } }
    }

    @Test
    fun `monthly goal upsert and summary report exact totals and exceeded flag`() {
        val f = fixture()
        addTransaction(f, f.salaryId, "INCOME", "5000.00", "2026-12-01")
        addTransaction(f, f.foodId, "EXPENSE", "350.00", "2026-12-05")
        addTransaction(f, f.foodId, "EXPENSE", "200.00", "2026-12-15")
        addTransaction(f, f.foodId, "EXPENSE", "999.00", "2026-11-28")

        mockMvc
            .put("/api/v1/goals") {
                header("Authorization", "Bearer ${f.token}")
                contentType = MediaType.APPLICATION_JSON
                content = toJson(mapOf("categoryId" to f.foodId, "month" to "2026-12", "limitAmount" to "400.00"))
            }.andExpect { status { isOk() } }

        mockMvc
            .put("/api/v1/goals") {
                header("Authorization", "Bearer ${f.token}")
                contentType = MediaType.APPLICATION_JSON
                content = toJson(mapOf("categoryId" to f.foodId, "month" to "2026-12", "limitAmount" to "500.00"))
            }.andExpect { status { isOk() } }

        mockMvc
            .get("/api/v1/goals?month=2026-12") { header("Authorization", "Bearer ${f.token}") }
            .andExpect {
                jsonPath("$.length()") { value(1) }
                jsonPath("$[0].limitAmount") { value(500.0) }
            }

        mockMvc
            .get("/api/v1/summary?month=2026-12") { header("Authorization", "Bearer ${f.token}") }
            .andExpect {
                status { isOk() }
                jsonPath("$.totalIncome") { value(5000.0) }
                jsonPath("$.totalExpenses") { value(550.0) }
                jsonPath("$.netCashFlow") { value(4450.0) }
                jsonPath("$.goals[0].categoryName") { value("Food") }
                jsonPath("$.goals[0].spent") { value(550.0) }
                jsonPath("$.goals[0].remaining") { value(-50.0) }
                jsonPath("$.goals[0].percentUsed") { value(110.0) }
                jsonPath("$.goals[0].exceeded") { value(true) }
            }
    }

    @Test
    fun `invalid summary month returns 400 problem detail`() {
        val f = fixture()

        mockMvc
            .get("/api/v1/summary?month=12-2026") { header("Authorization", "Bearer ${f.token}") }
            .andExpect {
                status { isBadRequest() }
                content { contentType("application/problem+json") }
            }
    }
}
