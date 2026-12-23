package dev.fuxi.expense.api

import dev.fuxi.expense.domain.CategoryId
import dev.fuxi.expense.domain.DomainException
import dev.fuxi.expense.security.UserPrincipal
import dev.fuxi.expense.service.GoalAndSummaryService
import jakarta.validation.Valid
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.YearMonth
import java.time.format.DateTimeParseException

@RestController
@RequestMapping("/api/v1")
class GoalAndSummaryController(
    private val service: GoalAndSummaryService,
) {
    @PutMapping("/goals")
    fun upsertGoal(
        @AuthenticationPrincipal principal: UserPrincipal,
        @Valid @RequestBody body: GoalRequest,
    ): GoalResponse =
        service
            .upsertGoal(principal.userId, CategoryId(body.categoryId), parseMonth(body.month), body.limitAmount)
            .toResponse()

    @GetMapping("/goals")
    fun listGoals(
        @AuthenticationPrincipal principal: UserPrincipal,
        @RequestParam month: String,
    ): List<GoalResponse> = service.listGoals(principal.userId, parseMonth(month)).map { it.toResponse() }

    @GetMapping("/summary")
    fun summary(
        @AuthenticationPrincipal principal: UserPrincipal,
        @RequestParam month: String,
    ): SummaryResponse = service.getSummary(principal.userId, parseMonth(month)).toResponse()

    private fun parseMonth(raw: String): YearMonth =
        try {
            YearMonth.parse(raw.trim())
        } catch (_: DateTimeParseException) {
            throw DomainException.Validation("Invalid month '$raw'. Expected format YYYY-MM.")
        }
}
