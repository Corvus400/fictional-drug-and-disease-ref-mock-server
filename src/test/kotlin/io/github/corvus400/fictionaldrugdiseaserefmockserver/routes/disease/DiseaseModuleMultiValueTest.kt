package io.github.corvus400.fictionaldrugdiseaserefmockserver.routes.disease

import io.github.corvus400.fictionaldrugdiseaserefmockserver.module
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DiseaseModuleMultiValueTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `icd10_chapter OR returns union of chapter_i and chapter_ii`() = testApplication {
        application { module() }

        val chapterIIds = client.fetchDiseaseIds(urlString = "/v1/diseases?icd10_chapter=chapter_i&page_size=100")
        val chapterIIIds = client.fetchDiseaseIds(urlString = "/v1/diseases?icd10_chapter=chapter_ii&page_size=100")
        val combinedIds = client.fetchDiseaseIds(
            urlString = "/v1/diseases?icd10_chapter=chapter_i&icd10_chapter=chapter_ii&page_size=100",
        )

        assertTrue(
            actual = (chapterIIds + chapterIIIds).isNotEmpty(),
            message = "fixture must contain at least one chapter_i/chapter_ii disease",
        )
        assertEquals(expected = chapterIIds + chapterIIIds, actual = combinedIds)
    }

    @Test
    fun `department OR returns union of internal_medicine and cardiology`() = testApplication {
        application { module() }

        val internalIds = client.fetchDiseaseIds(urlString = "/v1/diseases?department=internal_medicine&page_size=100")
        val cardiologyIds = client.fetchDiseaseIds(urlString = "/v1/diseases?department=cardiology&page_size=100")
        val combinedIds = client.fetchDiseaseIds(
            urlString = "/v1/diseases?department=internal_medicine&department=cardiology&page_size=100",
        )

        assertTrue(
            actual = (internalIds + cardiologyIds).isNotEmpty(),
            message = "fixture must contain at least one internal_medicine/cardiology disease",
        )
        assertEquals(expected = internalIds + cardiologyIds, actual = combinedIds)
    }

    @Test
    fun `chronicity OR returns union of acute and subacute`() = testApplication {
        application { module() }

        val acuteIds = client.fetchDiseaseIds(urlString = "/v1/diseases?chronicity=acute&page_size=100")
        val subacuteIds = client.fetchDiseaseIds(urlString = "/v1/diseases?chronicity=subacute&page_size=100")
        val combinedIds = client.fetchDiseaseIds(
            urlString = "/v1/diseases?chronicity=acute&chronicity=subacute&page_size=100",
        )

        assertTrue(
            actual = (acuteIds + subacuteIds).isNotEmpty(),
            message = "fixture must contain at least one acute/subacute disease",
        )
        assertEquals(expected = acuteIds + subacuteIds, actual = combinedIds)
    }

    private suspend fun HttpClient.fetchDiseaseIds(urlString: String): Set<String> {
        val body = json.parseToJsonElement(string = get(urlString = urlString).bodyAsText()).jsonObject
        val items = body["items"]?.jsonArray ?: error("response must include items array")
        return items
            .mapNotNull { item -> item.jsonObject["id"]?.jsonPrimitive?.content }
            .toSet()
    }
}
