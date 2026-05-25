package io.github.corvus400.fictionaldrugdiseaserefmockserver.model.common

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class ProblemDetails(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val type: String = ProblemTypes.aboutBlank,
    val title: String,
    val status: Int,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val detail: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val instance: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val errors: List<FieldViolation>? = null,
)

object ProblemTypes {
    private const val BASE = "https://github.com/Corvus400/fictional-drug-and-disease-ref/problems"

    const val aboutBlank = "about:blank"
    const val notFound = "$BASE/not-found"
    const val validation = "$BASE/validation"
    const val conflict = "$BASE/conflict"
    const val unauthorized = "$BASE/unauthorized"
    const val forbidden = "$BASE/forbidden"
    const val rateLimited = "$BASE/rate-limited"
    const val internal = "$BASE/internal"
}
