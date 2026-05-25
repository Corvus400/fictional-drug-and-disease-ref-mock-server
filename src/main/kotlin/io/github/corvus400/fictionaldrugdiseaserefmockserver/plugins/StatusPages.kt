package io.github.corvus400.fictionaldrugdiseaserefmockserver.plugins

import io.github.corvus400.fictionaldrugdiseaserefmockserver.model.common.DomainError
import io.github.corvus400.fictionaldrugdiseaserefmockserver.model.common.DomainException
import io.github.corvus400.fictionaldrugdiseaserefmockserver.model.common.ProblemDetails
import io.github.corvus400.fictionaldrugdiseaserefmockserver.model.common.ProblemTypes
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.install
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.uri
import io.ktor.server.response.respondText
import kotlinx.coroutines.CancellationException

fun Application.configureStatusPages() {
    install(StatusPages) {
        status(HttpStatusCode.NotFound) { call, status ->
            call.respondProblem(
                ProblemDetails(
                    type = ProblemTypes.notFound,
                    title = "Resource not found",
                    status = status.value,
                    detail = "No route matched ${call.request.uri}",
                    instance = call.request.uri,
                ),
            )
        }
        status(HttpStatusCode.TooManyRequests) { call, status ->
            call.respondProblem(
                ProblemDetails(
                    type = ProblemTypes.rateLimited,
                    title = "Too Many Requests",
                    status = status.value,
                    detail = "Rate limit exceeded.",
                    instance = call.request.uri,
                ),
            )
        }
        exception<DomainException> { call, cause ->
            call.respondProblem(cause.error.toProblem(call))
        }
        exception<Throwable> { call, cause ->
            if (cause is CancellationException) throw cause
            call.application.environment.log.error("Unhandled exception", cause)
            call.respondProblem(DomainError.Unexpected(cause).toProblem(call))
        }
    }
}

suspend fun ApplicationCall.respondProblem(problem: ProblemDetails) {
    attributes.put(ProblemResponseKey, true)
    respondText(
        text = AppJson.encodeToString(problem),
        contentType = ContentType("application", "problem+json"),
        status = HttpStatusCode.fromValue(problem.status),
    )
}

fun DomainError.toProblem(call: ApplicationCall): ProblemDetails =
    when (this) {
        is DomainError.NotFound -> ProblemDetails(
            type = ProblemTypes.notFound,
            title = "Resource not found",
            status = HttpStatusCode.NotFound.value,
            detail = "$resource not found: $id",
            instance = call.request.uri,
        )
        is DomainError.Validation -> ProblemDetails(
            type = ProblemTypes.validation,
            title = "Validation failed",
            status = HttpStatusCode.UnprocessableEntity.value,
            instance = call.request.uri,
            errors = violations,
        )
        is DomainError.Conflict -> ProblemDetails(
            type = ProblemTypes.conflict,
            title = "Conflict",
            status = HttpStatusCode.Conflict.value,
            detail = detail,
            instance = call.request.uri,
        )
        DomainError.Unauthorized -> ProblemDetails(
            type = ProblemTypes.unauthorized,
            title = "Unauthorized",
            status = HttpStatusCode.Unauthorized.value,
            instance = call.request.uri,
        )
        DomainError.Forbidden -> ProblemDetails(
            type = ProblemTypes.forbidden,
            title = "Forbidden",
            status = HttpStatusCode.Forbidden.value,
            instance = call.request.uri,
        )
        is DomainError.Unexpected -> ProblemDetails(
            type = ProblemTypes.internal,
            title = "Internal server error",
            status = HttpStatusCode.InternalServerError.value,
            instance = call.request.uri,
        )
    }
