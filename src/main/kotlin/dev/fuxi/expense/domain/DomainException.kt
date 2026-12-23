package dev.fuxi.expense.domain

import org.springframework.http.HttpStatus

sealed class DomainException(
    val typeSlug: String,
    val title: String,
    val status: HttpStatus,
    message: String,
) : RuntimeException(message) {
    class NotFound(
        message: String,
    ) : DomainException("not-found", "Resource Not Found", HttpStatus.NOT_FOUND, message)

    class Conflict(
        message: String,
    ) : DomainException("conflict", "Conflict", HttpStatus.CONFLICT, message)

    class Unauthorized(
        message: String,
    ) : DomainException("unauthorized", "Unauthorized", HttpStatus.UNAUTHORIZED, message)

    class Validation(
        message: String,
    ) : DomainException("validation-error", "Validation Error", HttpStatus.BAD_REQUEST, message)
}
