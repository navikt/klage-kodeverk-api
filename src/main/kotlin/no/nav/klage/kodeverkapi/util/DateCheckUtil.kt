package no.nav.klage.kodeverkapi

import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.time.LocalDate

@Component
class DateCheckUtil(
    @Value($$"#{T(java.time.LocalDate).parse('${USE_NEW_TYPE_NAMES_DATE}')}")
    private val newTypeNamesDate: LocalDate,
) {
    fun useNewTypeNames(): Boolean {
        val now = LocalDate.now()
        return now >= newTypeNamesDate
    }
}
