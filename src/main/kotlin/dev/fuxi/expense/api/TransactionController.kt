package dev.fuxi.expense.api

import dev.fuxi.expense.domain.AccountId
import dev.fuxi.expense.domain.CategoryId
import dev.fuxi.expense.domain.TransactionId
import dev.fuxi.expense.domain.TransactionType
import dev.fuxi.expense.security.UserPrincipal
import dev.fuxi.expense.service.TransactionService
import jakarta.validation.Valid
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate
import java.util.UUID

@RestController
@RequestMapping("/api/v1/transactions")
class TransactionController(
    private val transactionService: TransactionService,
) {
    @GetMapping
    fun list(
        @AuthenticationPrincipal principal: UserPrincipal,
        @RequestParam(required = false) accountId: UUID?,
        @RequestParam(required = false) categoryId: UUID?,
        @RequestParam(required = false) type: TransactionType?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) from: LocalDate?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) to: LocalDate?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): PageResponse<TransactionResponse> {
        val safeSize = size.coerceIn(1, MAX_PAGE_SIZE)
        val pageable =
            PageRequest.of(
                page.coerceAtLeast(0),
                safeSize,
                Sort.by(Sort.Order.desc("occurredOn"), Sort.Order.desc("createdAt")),
            )
        val result =
            transactionService.list(
                userId = principal.userId,
                accountId = accountId?.let { AccountId(it) },
                categoryId = categoryId?.let { CategoryId(it) },
                type = type,
                from = from,
                to = to,
                pageable = pageable,
            )
        return PageResponse(
            content = result.content.map { it.toResponse() },
            page = result.number,
            size = result.size,
            totalElements = result.totalElements,
            totalPages = result.totalPages,
        )
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @AuthenticationPrincipal principal: UserPrincipal,
        @Valid @RequestBody body: TransactionRequest,
    ): TransactionResponse =
        transactionService
            .create(
                userId = principal.userId,
                accountId = AccountId(body.accountId),
                categoryId = CategoryId(body.categoryId),
                type = body.type,
                amount = body.amount,
                description = body.description,
                occurredOn = body.occurredOn,
            ).toResponse()

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(
        @AuthenticationPrincipal principal: UserPrincipal,
        @PathVariable id: UUID,
    ) {
        transactionService.delete(principal.userId, TransactionId(id))
    }

    private companion object {
        const val MAX_PAGE_SIZE = 100
    }
}
