package dev.derston.zuegedex.data.catalog

import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class CatalogLoaderTest {
    @Test
    fun inheritsAndOverridesLiveryFields() {
        val rawJson = """
            {
              "${'$'}schema": "../schemas/catalog.schema.json",
              "schemaVersion": 1,
              "series": [
                {
                  "id": "test-series",
                  "code": "BR 999",
                  "name": "Testzug",
                  "categories": ["REGIONAL", "S_BAHN"],
                  "drives": ["ELECTRIC"],
                  "maxSpeedKmh": 160,
                  "regions": ["DE"],
                  "serviceStatus": "RETIRING",
                  "liveries": [
                    {
                      "id": "test-inherited",
                      "name": { "de": "Standard" },
                      "operator": "Test AG",
                      "rarity": "COMMON",
                      "isSpecial": false
                    },
                    {
                      "id": "test-override",
                      "name": { "de": "Museum", "en": "Museum" },
                      "operator": "Museum e.V.",
                      "categories": ["LONG_DISTANCE"],
                      "rarity": "LEGENDARY",
                      "isSpecial": true,
                      "regions": ["DE-BY"],
                      "serviceStatus": "HISTORICAL"
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val catalog = CatalogLoader.parse(rawJson)

        val inherited = catalog.liveryById.getValue("test-inherited")
        assertEquals(listOf(TrainCategory.REGIONAL, TrainCategory.S_BAHN), inherited.categories)
        assertEquals(listOf("DE"), inherited.regions)
        assertEquals(ServiceStatus.RETIRING, inherited.serviceStatus)

        val overridden = catalog.liveryById.getValue("test-override")
        assertEquals(listOf(TrainCategory.LONG_DISTANCE), overridden.categories)
        assertEquals(listOf("DE-BY"), overridden.regions)
        assertEquals(ServiceStatus.HISTORICAL, overridden.serviceStatus)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnsupportedSchemaVersion() {
        CatalogLoader.parse("""{"schemaVersion": 2, "series": []}""")
    }

    @Test(expected = SerializationException::class)
    fun rejectsUnknownJsonKey() {
        CatalogLoader.parse("""{"schemaVersion": 1, "unknownField": true}""")
    }

    @Test
    fun localizedFallbackChainAndEmptyMap() {
        val full = mapOf("de" to "Deutsch", "de-AT" to "Österreich", "en" to "English")
        assertEquals("Österreich", full.localized(Locale.forLanguageTag("de-AT")))
        assertEquals("Deutsch", full.localized(Locale.forLanguageTag("de-CH")))
        assertEquals("Deutsch", full.localized(Locale.forLanguageTag("fr-FR")))

        val englishOnly = mapOf("en" to "English")
        assertEquals("English", englishOnly.localized(Locale.forLanguageTag("fr-FR")))

        val otherOnly = mapOf("nl" to "Nederlands")
        assertEquals("Nederlands", otherOnly.localized(Locale.forLanguageTag("fr-FR")))

        assertEquals("", emptyMap<String, String>().localized(Locale.GERMAN))
    }
}
