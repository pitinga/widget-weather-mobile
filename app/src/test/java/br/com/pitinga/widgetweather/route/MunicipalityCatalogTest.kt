package br.com.pitinga.widgetweather.route

import br.com.pitinga.widgetweather.model.City
import br.com.pitinga.widgetweather.model.RouteConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class MunicipalityCatalogTest {

    private lateinit var municipalities: List<br.com.pitinga.widgetweather.model.Municipality>

    @Before
    fun setUp() {
        val candidates = listOf(
            File("src/main/assets/br_municipalities.csv"),
            File("app/src/main/assets/br_municipalities.csv")
        )
        val csvFile = candidates.firstOrNull { it.exists() }
            ?: error("Could not locate br_municipalities.csv from ${File(".").absolutePath}")
        municipalities = MunicipalityCatalog.parseCsv(csvFile.readText(Charsets.UTF_8))
    }

    @Test
    fun parseCsv_loadsFullBrazilianCatalog() {
        assertTrue("Expected > 5500 municipalities, got ${municipalities.size}", municipalities.size > 5500)
        assertNotNull(MunicipalityCatalog.findByNameAndUf(municipalities, "Porto Alegre", "RS"))
        assertNotNull(MunicipalityCatalog.findByNameAndUf(municipalities, "São Francisco de Paula", "RS"))
    }

    @Test
    fun search_isAccentInsensitiveAndMatchesUf() {
        val results = MunicipalityCatalog.search(municipalities, "sao francisco paula rs")
        assertTrue(results.any { it.name == "São Francisco de Paula" && it.uf == "RS" })
    }

    @Test
    fun selectCandidatesInRegion_serraGaucha_findsStopsAndExcludesBlocked() {
        val poa = MunicipalityCatalog.findByNameAndUf(municipalities, "Porto Alegre", "RS")!!
        val caxias = MunicipalityCatalog.findByNameAndUf(municipalities, "Caxias do Sul", "RS")!!
        val saoChico = MunicipalityCatalog.findByNameAndUf(municipalities, "São Francisco de Paula", "RS")!!
        val montenegro = MunicipalityCatalog.findByNameAndUf(municipalities, "Montenegro", "RS")!!
        val gravatai = MunicipalityCatalog.findByNameAndUf(municipalities, "Gravataí", "RS")!!

        val config = RouteConfig(
            regionAnchors = listOf(poa, saoChico, caxias, montenegro),
            origin = poa,
            destination = poa,
            blockedIbgeIds = setOf(gravatai.ibgeId)
        )
        val saved = listOf(
            City(1, "Gramado", -29.3746, -50.8764, cptecId = 2169),
            City(2, "Canela", -29.3612, -50.8124, cptecId = 1138)
        )

        val (hull, selected) = MunicipalityCatalog.selectCandidatesInRegion(municipalities, config, saved, maxCandidates = 35)
        assertEquals(4, hull.size)
        assertTrue(selected.size in 4..35)
        assertTrue(selected.any { it.ibgeId == poa.ibgeId })
        assertTrue(selected.any { it.name == "Gramado" && it.cptecId == 2169 })
        assertTrue(selected.any { it.name == "Canela" && it.cptecId == 1138 })
        assertFalse("Blocked city Gravataí must be excluded", selected.any { it.ibgeId == gravatai.ibgeId })
    }

    @Test
    fun selectCandidatesInRegion_hugeRegion_capsAtMaxCandidates() {
        val north = MunicipalityCatalog.findByNameAndUf(municipalities, "Erechim", "RS")!!
        val west = MunicipalityCatalog.findByNameAndUf(municipalities, "Uruguaiana", "RS")!!
        val south = MunicipalityCatalog.findByNameAndUf(municipalities, "Rio Grande", "RS")!!
        val east = MunicipalityCatalog.findByNameAndUf(municipalities, "Torres", "RS")!!
        val poa = MunicipalityCatalog.findByNameAndUf(municipalities, "Porto Alegre", "RS")!!

        val config = RouteConfig(
            regionAnchors = listOf(north, west, south, east),
            origin = poa,
            destination = poa
        )
        val (_, selected) = MunicipalityCatalog.selectCandidatesInRegion(municipalities, config, maxCandidates = 35)
        assertEquals(35, selected.size)
        assertTrue(selected.any { it.ibgeId == poa.ibgeId })
    }
}
