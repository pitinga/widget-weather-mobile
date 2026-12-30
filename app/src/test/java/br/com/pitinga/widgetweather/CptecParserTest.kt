package br.com.pitinga.widgetweather

import br.com.pitinga.widgetweather.data.CptecParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CptecParserTest {

    @Test
    fun `parseForecastXml parses 7-day CPTEC payload cleanly`() {
        val xml = """
            <?xml version='1.0' encoding='ISO-8859-1'?>
            <cidade>
              <nome>Porto Alegre</nome>
              <uf>RS</uf>
              <atualizacao>2026-12-30</atualizacao>
              <previsao>
                <dia>2027-01-02</dia>
                <tempo>pn</tempo>
                <maxima>26</maxima>
                <minima>21</minima>
                <iuv>0.0</iuv>
              </previsao>
              <previsao>
                <dia>2027-01-03</dia>
                <tempo>c</tempo>
                <maxima>28</maxima>
                <minima>20</minima>
                <iuv>0.0</iuv>
              </previsao>
            </cidade>
        """.trimIndent()

        val parsed = CptecParser.parseForecastXml(xml)
        assertEquals(2, parsed.size)
        val sat = parsed["2027-01-02"]!!
        assertEquals(21, sat.minTemp)
        assertEquals(26, sat.maxTemp)
        assertEquals("pn", sat.conditionCode)

        val sun = parsed["2027-01-03"]!!
        assertEquals(20, sun.minTemp)
        assertEquals(28, sun.maxTemp)
        assertEquals("c", sun.conditionCode)
    }

    @Test
    fun `parseForecastXml returns empty map for invalid xml`() {
        assertTrue(CptecParser.parseForecastXml("invalid").isEmpty())
    }

    @Test
    fun `conditionToEmoji maps CPTEC acronyms`() {
        assertEquals("☀️", CptecParser.conditionToEmoji("cl"))
        assertEquals("🌤️", CptecParser.conditionToEmoji("pn"))
        assertEquals("🌦️", CptecParser.conditionToEmoji("pc"))
        assertEquals("🌧️", CptecParser.conditionToEmoji("c"))
        assertEquals("⛈️", CptecParser.conditionToEmoji("t"))
        assertEquals("☁️", CptecParser.conditionToEmoji("n"))
    }
}
