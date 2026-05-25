package io.github.corvus400.fictionaldrugdiseaserefmockserver.model.common

import kotlinx.serialization.Serializable

sealed interface DomainError {
    data class NotFound(val resource: String, val id: String) : DomainError
    data class Validation(val violations: List<FieldViolation>) : DomainError
    data class Conflict(val detail: String) : DomainError
    data object Unauthorized : DomainError
    data object Forbidden : DomainError
    data class Unexpected(val cause: Throwable) : DomainError
}

@Serializable
data class FieldViolation(
    val field: String,
    val reason: String,
)

class DomainException(val error: DomainError) : Exception()
