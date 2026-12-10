package no.nav.klage.kodeverkapi

import io.mockk.every
import io.mockk.mockk
import no.nav.klage.kodeverk.Type
import no.nav.klage.kodeverk.Utfall
import no.nav.klage.kodeverkapi.api.view.TypeToUtfallKode
import no.nav.klage.kodeverkapi.util.getTypeList
import no.nav.klage.kodeverkapi.util.getTypeToSattPaaVentReasonMap
import no.nav.klage.kodeverkapi.util.getTypeToUtfallMap
import no.nav.klage.kodeverkapi.util.hjemmelComparator
import no.nav.klage.kodeverkapi.util.toKodeverkSimpleDto
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.boot.test.context.SpringBootTest

@SpringBootTest
class KlageKodeverkApiApplicationTests {
    val dateCheckUtil = mockk<DateCheckUtil>(relaxed = true)

    @Test
    fun contextLoads() {
    }

    @ParameterizedTest
    @ValueSource(booleans = [false, true])
    fun `alle sakstypelister har fast rekkefølge uavhengig av navnebyttet`(useNewTypeNames: Boolean) {
        every { dateCheckUtil.useNewTypeNames() } returns useNewTypeNames
        val expectedTypesAndNewNames =
            listOf(
                Type.KLAGE to "Klage",
                Type.OMGJOERINGSKRAV to "Omgjøringskrav",
                Type.ANKE_ETTER_2027 to "Anke",
                Type.ANKE_FOER_2027 to "Anke før 2027",
                Type.BEGJAERING_OM_GJENOPPTAK_ETTER_2027 to "Begjæring om gjenopptak",
                Type.BEGJAERING_OM_GJENOPPTAK_FOER_2027 to "Begjæring om gjenopptak før 2027",
                Type.BEHANDLING_ETTER_TRYGDERETTEN_OPPHEVET to "Behandling etter Trygderetten opphevet",
                Type.ANKE_I_TRYGDERETTEN_ETTER_2027 to "Anke i Trygderetten",
                Type.ANKE_I_TRYGDERETTEN_FOER_2027 to "Anke i Trygderetten før 2027",
                Type.BEGJAERING_OM_GJENOPPTAK_I_TRYGDERETTEN_ETTER_2027 to "Begjæring om gjenopptak i Trygderetten",
                Type.BEGJAERING_OM_GJENOPPTAK_I_TRYGDERETTEN_FOER_2027 to "Begjæring om gjenopptak i Trygderetten før 2027",
            )
        val expected = expectedTypesAndNewNames.map { (type, newName) -> type.id to if (useNewTypeNames) newName else type.navn }

        assertThat(getTypeList(dateCheckUtil = dateCheckUtil).map { it.id to it.navn }).containsExactlyElementsOf(expected)
        assertThat(getTypeToUtfallMap(dateCheckUtil = dateCheckUtil).map { it.id to it.navn }).containsExactlyElementsOf(expected)
        val ventarsaker = getTypeToSattPaaVentReasonMap(dateCheckUtil = dateCheckUtil)
        assertThat(ventarsaker.map { it.id to it.navn }).containsExactlyElementsOf(expected)
        assertThat(Type.entries).containsExactlyInAnyOrderElementsOf(expectedTypesAndNewNames.map { it.first })
    }

    @Test
    fun utfallSort() {
        every { dateCheckUtil.useNewTypeNames() } returns false
        val output = getTypeToUtfallMap(dateCheckUtil = dateCheckUtil)
        val wantedResult =
            listOf(
                TypeToUtfallKode(
                    id = Type.KLAGE.id,
                    navn = Type.KLAGE.navn,
                    utfall =
                        listOf(
                            Utfall.TRUKKET.toKodeverkSimpleDto(),
                            Utfall.OPPHEVET.toKodeverkSimpleDto(),
                            Utfall.MEDHOLD.toKodeverkSimpleDto(),
                            Utfall.DELVIS_MEDHOLD.toKodeverkSimpleDto(),
                            Utfall.STADFESTELSE.toKodeverkSimpleDto(),
                            Utfall.AVVIST.toKodeverkSimpleDto(),
                            Utfall.UGUNST.toKodeverkSimpleDto(),
                            Utfall.HENLAGT.toKodeverkSimpleDto(),
                            Utfall.RETUR.toKodeverkSimpleDto(),
                        ),
                ),
                TypeToUtfallKode(
                    id = Type.ANKE_FOER_2027.id,
                    navn = Type.ANKE_FOER_2027.navn,
                    utfall =
                        listOf(
                            Utfall.TRUKKET.toKodeverkSimpleDto(),
                            Utfall.OPPHEVET.toKodeverkSimpleDto(),
                            Utfall.MEDHOLD.toKodeverkSimpleDto(),
                            Utfall.DELVIS_MEDHOLD.toKodeverkSimpleDto(),
                            Utfall.INNSTILLING_STADFESTELSE.toKodeverkSimpleDto(),
                            Utfall.INNSTILLING_AVVIST.toKodeverkSimpleDto(),
                            Utfall.UGUNST.toKodeverkSimpleDto(),
                            Utfall.HENLAGT.toKodeverkSimpleDto(),
                        ),
                ),
            )
        assertThat(output.find { it.id == Type.KLAGE.id }).isEqualTo(wantedResult.find { it.id == Type.KLAGE.id })
        assertThat(output.find { it.id == Type.ANKE_FOER_2027.id }).isEqualTo(wantedResult.find { it.id == Type.ANKE_FOER_2027.id })
    }

    @Test
    fun hjemmelComparatorTest() {
//        val l =
//            ytelseToRegistreringshjemlerV2.flatMap { it.value }.map { it.spesifikasjon }.filter { it.contains("§ 1") && (it.contains("ledd") || (it.contains("ortoser"))) }
//        val leddTest = l.sortedWith(hjemmelComparator)

        assertThat(hjemmelComparator.compare("1 andre ledd", "1 første ledd")).isGreaterThan(0)
        assertThat(hjemmelComparator.compare("1 første ledd", "1 brev ledd")).isLessThan(0)
        assertThat(hjemmelComparator.compare("1", "1-8")).isLessThan(0)
        assertThat(hjemmelComparator.compare("1-8", "1")).isGreaterThan(0)
        assertThat(hjemmelComparator.compare("5", "2")).isGreaterThan(0)
        assertThat(hjemmelComparator.compare("1", "1")).isEqualTo(0)

        val string1 = "§ 1-9"
        val string2 = "§ 2-11"
        val string3 = "§ 23-10"
        val string4 = "§ 2-10"
        val string5 = "§ 2-10c"
        val string6 = "§ 2-10a"
        val string7 = "§ 2-10b"
        val string8 = "§ 1"
        val string9 = "§ 25-1 tredje ledd"
        val string10 = "§ 25-1 første ledd"
        val string11 = "§ 25-1 andre ledd"

        val stringList =
            listOf(
                string1,
                string2,
                string3,
                string4,
                string5,
                string6,
                string7,
                string8,
                string9,
                string10,
                string11,
            )
        val output = stringList.sortedWith(hjemmelComparator)
        assertThat(output).isEqualTo(
            listOf(
                string8,
                string1,
                string4,
                string6,
                string7,
                string5,
                string2,
                string3,
                string10,
                string11,
                string9,
            ),
        )
    }
}
