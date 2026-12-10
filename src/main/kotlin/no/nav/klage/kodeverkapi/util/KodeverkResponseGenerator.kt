package no.nav.klage.kodeverkapi.util

import no.nav.klage.kodeverk.Brevmottakertype
import no.nav.klage.kodeverk.Enhet
import no.nav.klage.kodeverk.Fagsystem
import no.nav.klage.kodeverk.FradelingReason
import no.nav.klage.kodeverk.Kode
import no.nav.klage.kodeverk.SattPaaVentReason
import no.nav.klage.kodeverk.Source
import no.nav.klage.kodeverk.Tema
import no.nav.klage.kodeverk.Type
import no.nav.klage.kodeverk.Utfall
import no.nav.klage.kodeverk.hjemmel.Hjemmel
import no.nav.klage.kodeverk.hjemmel.HjemmelAndUtfasesStatus
import no.nav.klage.kodeverk.hjemmel.Registreringshjemmel
import no.nav.klage.kodeverk.hjemmel.ytelseToHjemler
import no.nav.klage.kodeverk.hjemmel.ytelseToRegistreringshjemlerV1
import no.nav.klage.kodeverk.hjemmel.ytelseToRegistreringshjemlerV2
import no.nav.klage.kodeverk.innsendingsytelse.Innsendingsytelse
import no.nav.klage.kodeverk.innsendingsytelse.innsendingsytelseToDisplayName
import no.nav.klage.kodeverk.klageenhetToYtelser
import no.nav.klage.kodeverk.klageenheter
import no.nav.klage.kodeverk.klageenheterForAnkeinnsending
import no.nav.klage.kodeverk.styringsenheter
import no.nav.klage.kodeverk.typeToSattPaaVentReason
import no.nav.klage.kodeverk.typeToUtfall
import no.nav.klage.kodeverk.ytelse.Ytelse
import no.nav.klage.kodeverk.ytelse.ytelseToDisplayName
import no.nav.klage.kodeverk.ytelse.ytelseToKlageenheter
import no.nav.klage.kodeverk.ytelse.ytelseToVedtaksenheter
import no.nav.klage.kodeverkapi.DateCheckUtil
import no.nav.klage.kodeverkapi.api.view.KabalytelseKode
import no.nav.klage.kodeverkapi.api.view.KlageenhetKode
import no.nav.klage.kodeverkapi.api.view.KodeverkDto
import no.nav.klage.kodeverkapi.api.view.KodeverkFagsystemDto
import no.nav.klage.kodeverkapi.api.view.KodeverkResponse
import no.nav.klage.kodeverkapi.api.view.KodeverkSimpleDto
import no.nav.klage.kodeverkapi.api.view.KodeverkSimpleWithUtfasesDto
import no.nav.klage.kodeverkapi.api.view.KodeverkWithDeprecatedDto
import no.nav.klage.kodeverkapi.api.view.KodeverkWithUtfasesDto
import no.nav.klage.kodeverkapi.api.view.LovKildeAndHjemlerWithUtfases
import no.nav.klage.kodeverkapi.api.view.LovKildeAndHjemmelnavn
import no.nav.klage.kodeverkapi.api.view.LovKildeAndRegistreringshjemler
import no.nav.klage.kodeverkapi.api.view.LovKildeToHjemler
import no.nav.klage.kodeverkapi.api.view.LovKildeToRegistreringshjemler
import no.nav.klage.kodeverkapi.api.view.TypeToSattPaaVentReasons
import no.nav.klage.kodeverkapi.api.view.TypeToUtfallKode
import no.nav.klage.kodeverkapi.api.view.YtelseKode
import no.nav.klage.kodeverkapi.domain.LanguageEnum

val kodeverkSimpleDtoComparator =
    Comparator<KodeverkSimpleDto> { o1, o2 ->
        val firstNavn = o1?.navn
        val secondNavn = o2?.navn
        hjemmelComparator.compare(firstNavn, secondNavn)
    }

val kodeverkSimpleWithUtfasesDtoComparator =
    Comparator<KodeverkSimpleWithUtfasesDto> { o1, o2 ->
        val firstNavn = o1?.navn
        val secondNavn = o2?.navn
        hjemmelComparator.compare(firstNavn, secondNavn)
    }

val kodeverkWithDeprecatedDtoComparator =
    Comparator<KodeverkWithDeprecatedDto> { o1, o2 ->
        val firstNavn = o1?.navn
        val secondNavn = o2?.navn
        hjemmelComparator.compare(firstNavn, secondNavn)
    }

fun getKodeverkResponse(dateCheckUtil: DateCheckUtil): KodeverkResponse =
    KodeverkResponse(
        ytelser = getYtelseMapV1(),
        tema = getTemaList(),
        hjemler = getHjemlerAsKodeverkWithDeprecatedDto(),
        utfall = getUtfallList(),
        enheter = getEnhetList(),
        vedtaksenheter = getVedtaksenhetList(),
        klageenheter = getKlageenhetToYtelserList(),
        styringsenheter = getStyringsenhetList(),
        sakstyper = getTypeList(dateCheckUtil = dateCheckUtil),
        sakstyperToUtfall = getTypeToUtfallMap(dateCheckUtil = dateCheckUtil),
        sources = getSourceList(),
        brevmottakertyper = getBrevmottakertypeList(),
    )

fun getTemaList() = Tema.entries.toKodeverkDto().sortedBy { it.beskrivelse }

fun getFagsystemList(): List<KodeverkFagsystemDto> =
    Fagsystem.entries.map {
        KodeverkFagsystemDto(
            id = it.id,
            navn = it.navn,
            beskrivelse = it.beskrivelse,
            modernized = it.modernized,
        )
    }

fun getUtfallList() = Utfall.entries.toKodeverkSimpleDto()

fun getEnhetList() = Enhet.entries.toEnhetKodeverkSimpleDto()

fun getStyringsenhetList() = styringsenheter.toList().toEnhetKodeverkSimpleDto()

private val sorterteSakstyper =
    listOf(
        Type.KLAGE,
        Type.OMGJOERINGSKRAV,
        Type.ANKE_ETTER_2027,
        Type.ANKE_FOER_2027,
        Type.BEGJAERING_OM_GJENOPPTAK_ETTER_2027,
        Type.BEGJAERING_OM_GJENOPPTAK_FOER_2027,
        Type.BEHANDLING_ETTER_TRYGDERETTEN_OPPHEVET,
        Type.ANKE_I_TRYGDERETTEN_ETTER_2027,
        Type.ANKE_I_TRYGDERETTEN_FOER_2027,
        Type.BEGJAERING_OM_GJENOPPTAK_I_TRYGDERETTEN_ETTER_2027,
        Type.BEGJAERING_OM_GJENOPPTAK_I_TRYGDERETTEN_FOER_2027,
    )

fun getTypeList(dateCheckUtil: DateCheckUtil) =
    sorterteSakstyper.map {
        KodeverkSimpleDto(id = it.id, navn = it.apiNavn(dateCheckUtil.useNewTypeNames()))
    }

fun getSimpleYtelseList() = Ytelse.entries.toKodeverkSimpleDto()

fun getSimpleYtelseListForTema(temaId: String): List<KodeverkSimpleDto> = Tema.of(temaId).toYtelserCurrentlyInUse().toKodeverkSimpleDto()

fun getSourceList() = Source.entries.toKodeverkSimpleDto()

fun getFradelingReasonList() = FradelingReason.entries.toKodeverkDto()

fun getSattPaaVentReasonList(): List<KodeverkDto> {
    val sattPaaVentReasonList =
        SattPaaVentReason.entries
            .minus(SattPaaVentReason.ANNET)
            .toKodeverkDto()
            .toMutableList()
    sattPaaVentReasonList.add(SattPaaVentReason.ANNET.toKodeverkDto())
    return sattPaaVentReasonList
}

fun getBrevmottakertypeList() = Brevmottakertype.entries.toKodeverkSimpleDto()

fun getVedtaksenhetList() =
    Enhet.entries
        .filter { it !in klageenheter && it !in styringsenheter && it !in klageenheterForAnkeinnsending }
        .toEnhetKodeverkSimpleDto()

fun getKlageenheterForAnkeinnsendingList() = klageenheterForAnkeinnsending.toEnhetKodeverkSimpleDto()

fun getKlageenhetToYtelserList(): List<KlageenhetKode> =
    klageenhetToYtelser.map { klageenhetTilYtelse ->
        KlageenhetKode(
            id = klageenhetTilYtelse.key.navn,
            navn = klageenhetTilYtelse.key.beskrivelse,
            ytelser = klageenhetTilYtelse.value.toKodeverkSimpleDto().sortedBy { it.navn },
        )
    }

fun getHjemlerAsKodeverkWithDeprecatedDto(): List<KodeverkWithDeprecatedDto> {
    val hjemlerInYtelseMap =
        ytelseToHjemler.values
            .flatten()
            .distinct()
            .map { it.hjemmel }

    return Hjemmel.entries
        .map { it.toKodeverkWithDeprecatedDto(!hjemlerInYtelseMap.contains(it)) }
        .sortedWith(kodeverkWithDeprecatedDtoComparator)
}

private fun Hjemmel.toKodeverkWithDeprecatedDto(isDeprecated: Boolean = false) =
    KodeverkWithDeprecatedDto(
        id = id,
        navn = lovKilde.beskrivelse + " - " + spesifikasjon,
        beskrivelse = lovKilde.navn + " - " + spesifikasjon,
        deprecated = isDeprecated,
    )

private fun HjemmelAndUtfasesStatus.toKodeverkWithUtfasesDto() =
    KodeverkWithUtfasesDto(
        id = hjemmel.id,
        navn = hjemmel.lovKilde.beskrivelse + " - " + hjemmel.spesifikasjon,
        beskrivelse = hjemmel.lovKilde.navn + " - " + hjemmel.spesifikasjon,
        utfases = utfases,
    )

private val ytelseToLovKildeToRegistreringshjemmelV1: Map<Ytelse, List<LovKildeAndRegistreringshjemler>> =
    ytelseToRegistreringshjemlerV1.mapValues { (_, hjemler) ->
        hjemler
            .groupBy(
                keySelector = { hjemmel -> hjemmel.lovKilde },
                valueTransform = { hjemmel -> KodeverkSimpleDto(id = hjemmel.id, navn = hjemmel.spesifikasjon) },
            ).map { hjemmel ->
                LovKildeAndRegistreringshjemler(
                    lovkilde = hjemmel.key.toKodeverkDto(),
                    registreringshjemler = hjemmel.value.sortedWith(kodeverkSimpleDtoComparator),
                )
            }
    }

private val ytelseToLovKildeToRegistreringshjemmelV2: Map<Ytelse, List<LovKildeAndRegistreringshjemler>> =
    ytelseToRegistreringshjemlerV2.mapValues { (_, hjemler) ->
        hjemler
            .groupBy(
                keySelector = { hjemmel -> hjemmel.lovKilde },
                valueTransform = { hjemmel -> KodeverkSimpleDto(id = hjemmel.id, navn = hjemmel.spesifikasjon) },
            ).map { hjemmel ->
                LovKildeAndRegistreringshjemler(
                    lovkilde = hjemmel.key.toKodeverkDto(),
                    registreringshjemler = hjemmel.value.sortedWith(kodeverkSimpleDtoComparator),
                )
            }
    }

private val ytelseToLovKildeToHjemmel: Map<Ytelse, List<LovKildeAndHjemlerWithUtfases>> =
    ytelseToHjemler.mapValues { (_, hjemler) ->
        hjemler
            .groupBy(
                keySelector = { hjemmel -> hjemmel.hjemmel.lovKilde },
                valueTransform = { hjemmel ->
                    KodeverkSimpleWithUtfasesDto(
                        id = hjemmel.hjemmel.id,
                        navn = hjemmel.hjemmel.spesifikasjon,
                        utfases = hjemmel.utfases,
                    )
                },
            ).map { hjemmel ->
                LovKildeAndHjemlerWithUtfases(
                    lovkilde = hjemmel.key.toKodeverkDto(),
                    hjemler = hjemmel.value.sortedWith(kodeverkSimpleWithUtfasesDtoComparator),
                )
            }
    }

fun getLovkildeToRegistreringshjemlerList(): List<LovKildeToRegistreringshjemler> {
    val hjemler = Registreringshjemmel.entries.toSet()
    val lovkildeGrouping = lovKildeToRegistreringshjemler(hjemler)
    return lovkildeGrouping
}

fun getLovkildeToHjemlerList(): List<LovKildeToHjemler> {
    val hjemler = Hjemmel.entries.toSet()
    val lovkildeGrouping = lovKildeToHjemler(hjemler)
    return lovkildeGrouping
}

fun getLovkildeToRegistreringshjemlerListV1(): List<LovKildeToRegistreringshjemler> {
    val hjemler = ytelseToRegistreringshjemlerV1.map { it.value }.flatten().toSet()
    val lovkildeGrouping = lovKildeToRegistreringshjemler(hjemler)
    return lovkildeGrouping
}

fun getLovkildeToRegistreringshjemlerListV2(): List<LovKildeToRegistreringshjemler> {
    val hjemler = ytelseToRegistreringshjemlerV2.map { it.value }.flatten().toSet()
    val lovkildeGrouping = lovKildeToRegistreringshjemler(hjemler)
    return lovkildeGrouping
}

private fun lovKildeToRegistreringshjemler(hjemler: Set<Registreringshjemmel>): List<LovKildeToRegistreringshjemler> {
    val lovkildeGrouping =
        hjemler
            .groupBy {
                it.lovKilde
            }.map { (lovkilde, registreringshjemler) ->
                LovKildeToRegistreringshjemler(
                    id = lovkilde.id,
                    navn = lovkilde.navn,
                    beskrivelse = lovkilde.beskrivelse,
                    registreringshjemler =
                        registreringshjemler
                            .map {
                                KodeverkSimpleDto(id = it.id, navn = it.spesifikasjon)
                            }.sortedWith(kodeverkSimpleDtoComparator),
                )
            }
    return lovkildeGrouping
}

private fun lovKildeToHjemler(hjemler: Set<Hjemmel>): List<LovKildeToHjemler> {
    val lovkildeGrouping =
        hjemler
            .groupBy {
                it.lovKilde
            }.map { (lovkilde, innerHjemler) ->
                LovKildeToHjemler(
                    id = lovkilde.id,
                    navn = lovkilde.navn,
                    beskrivelse = lovkilde.beskrivelse,
                    hjemler =
                        innerHjemler
                            .map {
                                KodeverkSimpleDto(id = it.id, navn = it.spesifikasjon)
                            }.sortedWith(kodeverkSimpleDtoComparator),
                )
            }
    return lovkildeGrouping
}

fun getRegistreringshjemlerMap(): Map<String, LovKildeAndHjemmelnavn> =
    Registreringshjemmel.entries
        .map {
            it.id to
                LovKildeAndHjemmelnavn(
                    lovkilde = it.lovKilde.toKodeverkDto(),
                    hjemmelnavn = it.spesifikasjon,
                )
        }.toMap()

fun getHjemlerMap(): Map<String, String> =
    Hjemmel.entries
        .map {
            it.id to "${it.lovKilde.beskrivelse} - ${it.spesifikasjon}"
        }.toMap()

fun getTypeToUtfallMap(dateCheckUtil: DateCheckUtil): List<TypeToUtfallKode> =
    sorterteSakstyper.map { type ->
        // Make sure "Retur" is at end of list
        val utfallList = typeToUtfall[type]?.minus(Utfall.RETUR)?.toMutableList()
        if (typeToUtfall[type]?.contains(Utfall.RETUR) == true) {
            utfallList!!.add(Utfall.RETUR)
        }

        TypeToUtfallKode(
            id = type.id,
            navn = type.apiNavn(useNewTypeNames = dateCheckUtil.useNewTypeNames()),
            utfall = utfallList?.map { it.toKodeverkSimpleDto() } ?: emptyList(),
        )
    }

fun getUtfallForSakstype(saksTypeId: String): List<KodeverkSimpleDto> {
    val type = Type.of(id = saksTypeId)
    val utfallList = typeToUtfall[type]?.minus(Utfall.RETUR)?.toMutableList()
    if (typeToUtfall[type]?.contains(Utfall.RETUR) == true) {
        utfallList!!.add(Utfall.RETUR)
    }
    return utfallList?.map { it.toKodeverkSimpleDto() } ?: emptyList()
}

fun getTypeToSattPaaVentReasonMap(dateCheckUtil: DateCheckUtil): List<TypeToSattPaaVentReasons> =
    sorterteSakstyper.map { type ->
        // Make sure "Annet" is at end of list
        val sattPaaVentReasonList = typeToSattPaaVentReason[type]?.minus(SattPaaVentReason.ANNET)?.toMutableList()
        if (typeToSattPaaVentReason[type]?.contains(SattPaaVentReason.ANNET) == true) {
            sattPaaVentReasonList!!.add(SattPaaVentReason.ANNET)
        }

        TypeToSattPaaVentReasons(
            id = type.id,
            navn = type.apiNavn(useNewTypeNames = dateCheckUtil.useNewTypeNames()),
            sattPaaVentReasons = sattPaaVentReasonList?.map { it.toKodeverkDto() } ?: emptyList(),
        )
    }

fun getYtelseMapV1(): List<YtelseKode> =
    Ytelse.entries.map { ytelse ->
        YtelseKode(
            id = ytelse.id,
            navn = ytelse.navn,
            lovKildeToRegistreringshjemler = ytelseToLovKildeToRegistreringshjemmelV1[ytelse] ?: emptyList(),
            lovKildeToHjemler = ytelseToLovKildeToHjemmel[ytelse] ?: emptyList(),
            enheter = ytelseToVedtaksenheter[ytelse]?.map { it.toEnhetKodeverkSimpleDto() } ?: emptyList(),
            klageenheter = ytelseToKlageenheter[ytelse]?.map { it.toEnhetKodeverkSimpleDto() } ?: emptyList(),
            innsendingshjemler = ytelseToHjemler[ytelse]?.map { it.toKodeverkWithUtfasesDto() } ?: emptyList(),
        )
    }

fun getYtelseMapV2(): List<YtelseKode> =
    Ytelse.entries.map { ytelse ->
        ytelseKodeV2(ytelse)
    }

fun getKabalytelserMap(): List<KabalytelseKode> =
    ytelseToHjemler.keys.map { ytelse ->
        getKabalYtelseKodeV2(ytelse)
    }

private fun getKabalYtelseKodeV2(ytelse: Ytelse) =
    KabalytelseKode(
        id = ytelse.id,
        navn = ytelse.navn,
        lovKildeToRegistreringshjemler = lovKildeToRegistreringshjemler(ytelseToRegistreringshjemlerV2[ytelse]!!.toSet()),
    )

private fun ytelseKodeV2(ytelse: Ytelse) =
    YtelseKode(
        id = ytelse.id,
        navn = ytelse.navn,
        lovKildeToRegistreringshjemler = ytelseToLovKildeToRegistreringshjemmelV2[ytelse] ?: emptyList(),
        lovKildeToHjemler = ytelseToLovKildeToHjemmel[ytelse] ?: emptyList(),
        enheter = ytelseToVedtaksenheter[ytelse]?.map { it.toEnhetKodeverkSimpleDto() } ?: emptyList(),
        klageenheter = ytelseToKlageenheter[ytelse]?.map { it.toEnhetKodeverkSimpleDto() } ?: emptyList(),
        innsendingshjemler = ytelseToHjemler[ytelse]?.map { it.toKodeverkWithUtfasesDto() } ?: emptyList(),
    )

fun getYtelseMap(): List<YtelseKode> =
    Ytelse.entries.map { ytelse ->
        val allRegistreringshjemler =
            setOf(
                ytelseToRegistreringshjemlerV1[ytelse],
                ytelseToRegistreringshjemlerV2[ytelse],
            ).flatMap { it?.toSet() ?: emptySet() }.toSet().sortedBy { it.spesifikasjon }
        val lovKildeToRegistreringshjemler =
            allRegistreringshjemler
                .groupBy(
                    keySelector = { hjemmel -> hjemmel.lovKilde },
                    valueTransform = { hjemmel -> KodeverkSimpleDto(id = hjemmel.id, navn = hjemmel.spesifikasjon) },
                ).map { hjemmel ->
                    LovKildeAndRegistreringshjemler(
                        lovkilde = hjemmel.key.toKodeverkDto(),
                        registreringshjemler = hjemmel.value.sortedWith(kodeverkSimpleDtoComparator),
                    )
                }

        YtelseKode(
            id = ytelse.id,
            navn = ytelse.navn,
            lovKildeToRegistreringshjemler = lovKildeToRegistreringshjemler,
            lovKildeToHjemler = ytelseToLovKildeToHjemmel[ytelse] ?: emptyList(),
            enheter = ytelseToVedtaksenheter[ytelse]?.map { it.toEnhetKodeverkSimpleDto() } ?: emptyList(),
            klageenheter = ytelseToKlageenheter[ytelse]?.map { it.toEnhetKodeverkSimpleDto() } ?: emptyList(),
            innsendingshjemler = ytelseToHjemler[ytelse]?.map { it.toKodeverkWithUtfasesDto() } ?: emptyList(),
        )
    }

fun getYtelseDisplaynameList(language: LanguageEnum): List<KodeverkSimpleDto> =
    Ytelse.entries.map { ytelse ->
        KodeverkSimpleDto(
            id = ytelse.id,
            navn =
                when (language) {
                    LanguageEnum.NB -> ytelseToDisplayName[ytelse]!!.nb
                    LanguageEnum.EN -> ytelseToDisplayName[ytelse]!!.en
                    LanguageEnum.NN -> ytelseToDisplayName[ytelse]!!.nn
                },
        )
    }

fun getInnsendingsytelseDisplaynameList(language: LanguageEnum): List<KodeverkSimpleDto> =
    Innsendingsytelse.entries.map { innsendingsytelse ->
        KodeverkSimpleDto(
            id = innsendingsytelse.id,
            navn =
                when (language) {
                    LanguageEnum.NB -> innsendingsytelseToDisplayName[innsendingsytelse]!!.nb
                    LanguageEnum.EN -> innsendingsytelseToDisplayName[innsendingsytelse]!!.en
                    LanguageEnum.NN -> innsendingsytelseToDisplayName[innsendingsytelse]!!.nn
                },
        )
    }

private val typeNavnOverrides =
    mapOf(
        Type.ANKE_FOER_2027 to "Anke før 2027",
        Type.ANKE_I_TRYGDERETTEN_FOER_2027 to "Anke i Trygderetten før 2027",
        Type.BEGJAERING_OM_GJENOPPTAK_FOER_2027 to "Begjæring om gjenopptak før 2027",
        Type.BEGJAERING_OM_GJENOPPTAK_I_TRYGDERETTEN_FOER_2027 to "Begjæring om gjenopptak i Trygderetten før 2027",
        Type.ANKE_ETTER_2027 to "Anke",
        Type.ANKE_I_TRYGDERETTEN_ETTER_2027 to "Anke i Trygderetten",
        Type.BEGJAERING_OM_GJENOPPTAK_ETTER_2027 to "Begjæring om gjenopptak",
        Type.BEGJAERING_OM_GJENOPPTAK_I_TRYGDERETTEN_ETTER_2027 to "Begjæring om gjenopptak i Trygderetten",
    )

private fun Type.apiNavn(useNewTypeNames: Boolean): String = if (useNewTypeNames) typeNavnOverrides[this] ?: navn else navn

private fun Kode.toKodeverkDto() = KodeverkDto(id = id, navn = navn, beskrivelse = beskrivelse)

fun Kode.toKodeverkSimpleDto() = KodeverkSimpleDto(id = id, navn = navn)

private fun Kode.toEnhetKodeverkSimpleDto() = KodeverkSimpleDto(id = navn, navn = beskrivelse)

private fun Collection<Kode>.toKodeverkDto(): List<KodeverkDto> = map { it.toKodeverkDto() }

private fun Collection<Kode>.toKodeverkSimpleDto() = map { it.toKodeverkSimpleDto() }

private fun Collection<Kode>.toEnhetKodeverkSimpleDto() = map { it.toEnhetKodeverkSimpleDto() }
