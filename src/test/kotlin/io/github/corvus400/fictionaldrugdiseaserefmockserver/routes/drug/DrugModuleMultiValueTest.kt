package io.github.corvus400.fictionaldrugdiseaserefmockserver.routes.drug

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

class DrugModuleMultiValueTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `regulatory_class OR returns union of poison and narcotic`() = testApplication {
        application { module() }

        val poisonIds = client.fetchDrugIds(urlString = "/v1/drugs?regulatory_class=poison&page_size=100")
        val narcoticIds = client.fetchDrugIds(urlString = "/v1/drugs?regulatory_class=narcotic&page_size=100")
        val combinedIds = client.fetchDrugIds(
            urlString = "/v1/drugs?regulatory_class=poison&regulatory_class=narcotic&page_size=100",
        )

        assertTrue(
            actual = (poisonIds + narcoticIds).isNotEmpty(),
            message = "fixture must contain at least one poison/narcotic drug",
        )
        assertEquals(expected = poisonIds + narcoticIds, actual = combinedIds)
    }

    @Test
    fun `dosage_form OR returns union of tablet and capsule`() = testApplication {
        application { module() }

        val tabletIds = client.fetchDrugIds(urlString = "/v1/drugs?dosage_form=tablet&page_size=100")
        val capsuleIds = client.fetchDrugIds(urlString = "/v1/drugs?dosage_form=capsule&page_size=100")
        val combinedIds = client.fetchDrugIds(
            urlString = "/v1/drugs?dosage_form=tablet&dosage_form=capsule&page_size=100",
        )

        assertTrue(
            actual = (tabletIds + capsuleIds).isNotEmpty(),
            message = "fixture must contain at least one tablet/capsule drug",
        )
        assertEquals(expected = tabletIds + capsuleIds, actual = combinedIds)
    }

    @Test
    fun `route OR returns union of oral and injection`() = testApplication {
        application { module() }

        val oralIds = client.fetchDrugIds(urlString = "/v1/drugs?route=oral&page_size=100")
        val injectionIds = client.fetchDrugIds(urlString = "/v1/drugs?route=injection_route&page_size=100")
        val combinedIds = client.fetchDrugIds(
            urlString = "/v1/drugs?route=oral&route=injection_route&page_size=100",
        )

        assertTrue(
            actual = (oralIds + injectionIds).isNotEmpty(),
            message = "fixture must contain at least one oral/injection drug",
        )
        assertEquals(expected = oralIds + injectionIds, actual = combinedIds)
    }

    private suspend fun HttpClient.fetchDrugIds(urlString: String): Set<String> {
        val body = json.parseToJsonElement(string = get(urlString = urlString).bodyAsText()).jsonObject
        val items = body["items"]?.jsonArray ?: error("response must include items array")
        return items
            .mapNotNull { item -> item.jsonObject["id"]?.jsonPrimitive?.content }
            .toSet()
    }
}
