package dev.derston.zuegedex.data.catalog

import com.networknt.schema.InputFormat
import com.networknt.schema.SchemaRegistry
import com.networknt.schema.SpecificationVersion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CatalogValidationTest {
    private fun catalogFile(): File =
        listOf(
            File("src/main/assets/catalog.json"),
            File("app/src/main/assets/catalog.json")
        ).firstOrNull { it.isFile }
            ?: error("Could not find catalog.json from ${File(".").absolutePath}")

    private fun schemaFile(): File =
        listOf(
            File("../schemas/catalog.schema.json"),
            File("schemas/catalog.schema.json")
        ).firstOrNull { it.isFile }
            ?: error("Could not find catalog.schema.json from ${File(".").absolutePath}")

    @Test
    fun catalogJsonMatchesSchema() {
        val registry = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
        val schema = registry.getSchema(schemaFile().readText(), InputFormat.JSON)
        val errors = schema.validate(catalogFile().readText(), InputFormat.JSON)

        assertTrue(
            "catalog.json failed schema validation:\n${errors.joinToString("\n")}",
            errors.isEmpty()
        )
    }

    @Test
    fun catalogParsesWithCatalogLoader() {
        val catalog = CatalogLoader.parse(catalogFile().readText())

        assertEquals(1, catalog.schemaVersion)
        assertTrue(catalog.series.isNotEmpty())
        assertTrue(catalog.liveryById.isNotEmpty())
        assertTrue(catalog.sets.isNotEmpty())
        assertTrue(catalog.liveryById.values.all { it.categories.isNotEmpty() })
        assertTrue(catalog.liveryById.values.all { it.regions.isNotEmpty() })
    }

    @Test
    fun catalogHasUniqueIdsValidReferencesAndValidYears() {
        val catalog = CatalogLoader.parse(catalogFile().readText())

        val seriesIds = catalog.series.map { it.id }
        assertEquals(
            "Duplicate series IDs: ${seriesIds.duplicates()}",
            seriesIds.size,
            seriesIds.toSet().size
        )

        val liveryIds = catalog.series.flatMap { it.liveries }.map { it.id }
        assertEquals(
            "Duplicate livery IDs: ${liveryIds.duplicates()}",
            liveryIds.size,
            liveryIds.toSet().size
        )

        val setIds = catalog.sets.map { it.id }
        assertEquals(
            "Duplicate set IDs: ${setIds.duplicates()}",
            setIds.size,
            setIds.toSet().size
        )

        val missingRefs = catalog.sets.flatMap { set ->
            set.liveryIds
                .filter { it !in catalog.liveryById }
                .map { "${set.id} -> $it" }
        }
        assertTrue("Unknown liveryIds in sets: $missingRefs", missingRefs.isEmpty())

        val invalidYears = catalog.series
            .filter { it.builtFrom != null && it.builtTo != null && it.builtTo < it.builtFrom }
            .map { "${it.id}: ${it.builtFrom}..${it.builtTo}" }
        assertTrue("Invalid builtFrom/builtTo ranges: $invalidYears", invalidYears.isEmpty())
    }

    private fun List<String>.duplicates(): List<String> =
        groupingBy { it }.eachCount().filterValues { it > 1 }.keys.toList()
}
