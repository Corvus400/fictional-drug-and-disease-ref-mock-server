package io.github.corvus400.fictionaldrugdiseaserefmockserver.plugins

import io.github.corvus400.fictionaldrugdiseaserefmockserver.module
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class StatusPagesIntegrationTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `unknown route returns RFC 9457 problem json without disclaimer`() = testApplication {
        application { module() }

        val response = client.get("/unknown-route")
        val body = json.parseToJsonElement(response.bodyAsText()).jsonObject
        assertEquals(
            expected = ProblemDetailsSnapshot(
                status = HttpStatusCode.NotFound,
                contentType = ContentType("application", "problem+json"),
                type = "https://github.com/Corvus400/fictional-drug-and-disease-ref/problems/not-found",
                title = "Resource not found",
                problemStatus = 404,
                detail = "No route matched /unknown-route",
                instance = "/unknown-route",
            ),
            actual = ProblemDetailsSnapshot(
                status = response.status,
                contentType = response.contentType()?.withoutParameters(),
                type = body["type"]?.jsonPrimitive?.content,
                title = body["title"]?.jsonPrimitive?.content,
                problemStatus = body["status"]?.jsonPrimitive?.int,
                detail = body["detail"]?.jsonPrimitive?.content,
                instance = body["instance"]?.jsonPrimitive?.content,
            ),
            message = "unknown route must return RFC 9457 problem+json",
        )
        assertFalse(body.containsKey("disclaimer"), "error problem body must not contain disclaimer")
        assertNull(response.headers["X-Disclaimer"], "error problem response must not contain disclaimer header")
    }

    private data class ProblemDetailsSnapshot(
        val status: HttpStatusCode,
        val contentType: ContentType?,
        val type: String?,
        val title: String?,
        val problemStatus: Int?,
        val detail: String?,
        val instance: String?,
    )
}
