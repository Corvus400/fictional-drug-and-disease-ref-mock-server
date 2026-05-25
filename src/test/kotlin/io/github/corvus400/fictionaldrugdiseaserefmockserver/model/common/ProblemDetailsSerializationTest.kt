package io.github.corvus400.fictionaldrugdiseaserefmockserver.model.common

import io.github.corvus400.fictionaldrugdiseaserefmockserver.plugins.AppJson
import kotlin.test.Test
import kotlin.test.assertEquals

class ProblemDetailsSerializationTest {
    @Test
    fun `ProblemDetails serializes RFC 9457 fields without disclaimer`() {
        val problem = ProblemDetails(
            type = ProblemTypes.validation,
            title = "Validation failed",
            status = 422,
            detail = "Invalid query parameter",
            instance = "/v1/drugs?therapeutic_category=BOGUS",
            errors = listOf(
                FieldViolation(field = "therapeutic_category", reason = "Unknown therapeutic_category: BOGUS")
            ),
        )

        val json = AppJson.encodeToString(problem)

        assertEquals(
            """{"type":"https://github.com/Corvus400/fictional-drug-and-disease-ref/problems/validation",""" +
                """"title":"Validation failed","status":422,"detail":"Invalid query parameter",""" +
                """"instance":"/v1/drugs?therapeutic_category=BOGUS",""" +
                """"errors":[{"field":"therapeutic_category","reason":"Unknown therapeutic_category: BOGUS"}]}""",
            json,
        )
    }

    @Test
    fun `ProblemDetails omits default about blank type and null extension fields`() {
        val problem = ProblemDetails(title = "Resource not found", status = 404)

        val json = AppJson.encodeToString(problem)

        assertEquals("""{"title":"Resource not found","status":404}""", json)
    }
}
