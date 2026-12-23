package dev.fuxi.expense.api

import dev.fuxi.expense.domain.AccountId
import dev.fuxi.expense.security.UserPrincipal
import dev.fuxi.expense.service.AccountService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/accounts")
class AccountController(
    private val accountService: AccountService,
) {
    @GetMapping
    fun list(
        @AuthenticationPrincipal principal: UserPrincipal,
    ): List<AccountResponse> = accountService.list(principal.userId).map { it.toResponse() }

    @GetMapping("/{id}")
    fun get(
        @AuthenticationPrincipal principal: UserPrincipal,
        @PathVariable id: UUID,
    ): AccountResponse = accountService.get(principal.userId, AccountId(id)).toResponse()

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @AuthenticationPrincipal principal: UserPrincipal,
        @Valid @RequestBody body: AccountRequest,
    ): AccountResponse =
        accountService
            .create(principal.userId, body.name, body.type, body.currency, body.openingBalance)
            .toResponse()

    @PutMapping("/{id}")
    fun update(
        @AuthenticationPrincipal principal: UserPrincipal,
        @PathVariable id: UUID,
        @Valid @RequestBody body: AccountRequest,
    ): AccountResponse =
        accountService
            .update(principal.userId, AccountId(id), body.name, body.type, body.currency)
            .toResponse()

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(
        @AuthenticationPrincipal principal: UserPrincipal,
        @PathVariable id: UUID,
    ) {
        accountService.delete(principal.userId, AccountId(id))
    }
}
