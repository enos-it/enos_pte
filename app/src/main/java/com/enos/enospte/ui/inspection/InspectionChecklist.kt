package com.enos.enospte.ui.inspection

/** Ena kontrolna točka obhoda (✔ / ✖). ID je stalen – nanj so vezani odgovori. */
data class InspectionPoint(val id: String, val text: String)

/**
 * Postavka obhoda: ena točka ali sestavljena komponenta s podtočkami (npr. hidravlika).
 * Pri lastnem vrstnem redu se premikajo cele postavke.
 */
data class InspectionStep(
    val id: String,
    val area: String,
    val component: String? = null,
    val points: List<InspectionPoint>
)

/** Kontrolni seznam obhoda biomasne kotlovnice (privzeti vrstni red = kot na papirju). */
object InspectionChecklist {
    const val AREA_CONTROL = "KONTROLNA SOBA"
    const val AREA_SILO = "SILOS"
    const val AREA_BOILER = "KOTLOVNICA"

    private fun single(id: String, area: String, text: String) =
        InspectionStep(id, area, null, listOf(InspectionPoint(id, text)))

    private fun hydraulics(prefix: String, name: String) = InspectionStep(
        id = prefix, area = AREA_BOILER, component = name,
        points = listOf(
            InspectionPoint("${prefix}_olje", "Nivo hidravličnega olja"),
            InspectionPoint("${prefix}_cilinder", "Hidravlični cilinder"),
            InspectionPoint("${prefix}_vodi", "Oljni vodi"),
            InspectionPoint("${prefix}_stikala", "Končna stikala")
        )
    )

    val steps: List<InspectionStep> = listOf(
        single("ks_shema", AREA_CONTROL, "Preveri pozicije na shemi napram dejanskemu stanju."),
        single("ks_alarmi", AREA_CONTROL, "Preveri alarme in napake na shemi."),
        single("ks_ups", AREA_CONTROL, "Preveri UPS: na zaslonu OK, ONLINE in baterija na 100 %."),
        single("si_kolicina", AREA_SILO, "Preveri, ali je dovolj goriva (sekancev)."),
        single("si_nesnaga", AREA_SILO, "Preveri, ali se v sekancih pojavlja nesnaga."),
        hydraulics("hs", "Hidravlika štokerja"),
        hydraulics("hsi", "Hidravlika silosa"),
        hydraulics("ha", "Ostali hidravlični agregati"),
        single("ko_lopute_podpih", AREA_BOILER, "Preveri vse tri lopute na ventilatorjih za podpih – ali se pozicija ujema s shemo."),
        single("ko_lopute_recirk", AREA_BOILER, "Preveri lopute na recirkulaciji in sekundarnem zraku – ali se pozicija ujema s shemo."),
        single("ko_fotocelice", AREA_BOILER, "Preveri fotocelice – delujejo pravilno, se je na steklih nabral prah, je potrebno čiščenje?"),
        single("ko_kamera", AREA_BOILER, "Preveri kamero – deluje pravilno, je vidljivost dobra, je potrebno čiščenje?"),
        single("ko_resetke", AREA_BOILER, "Preveri napolnjenost rešetk s sekanci – ali je gorivo enakomerno razporejeno po širini?"),
        single("ko_pepel", AREA_BOILER, "Preveri kontejner pepela – po potrebi pepel razgrni; je potrebno praznjenje?"),
        InspectionStep(
            id = "am", area = AREA_BOILER, component = "Avtomatsko mazanje ventilatorjev",
            points = listOf(
                InspectionPoint("am_olje", "Nivo olja"),
                InspectionPoint("am_lucka", "Zelena lučka na dozatorju utripa")
            )
        ),
        single("ko_kompresor", AREA_BOILER, "Preveri delovanje kompresorja, tlak, vizualni pregled."),
        single("ko_susilec", AREA_BOILER, "Preveri delovanje sušilca zraka, vizualni pregled.")
    )

    val allPoints: List<InspectionPoint> get() = steps.flatMap { it.points }
    val pointCount: Int get() = allPoints.size

    fun step(id: String): InspectionStep? = steps.firstOrNull { it.id == id }

    /** Besedilo točke za prikaz/zgodovino, npr. „Hidravlika štokerja – Oljni vodi“. */
    fun pointLabel(pointId: String): String {
        val step = steps.firstOrNull { s -> s.points.any { it.id == pointId } } ?: return pointId
        val point = step.points.first { it.id == pointId }
        return if (step.component != null) "${step.component} – ${point.text}" else point.text
    }

    /**
     * Uporabnikov vrstni red: shranjene postavke, ki še obstajajo, nato vse manjkajoče
     * (nove) na konec – obhod vedno zajame vse postavke.
     */
    fun ordered(savedOrder: List<String>): List<InspectionStep> {
        val known = savedOrder.mapNotNull { step(it) }.distinctBy { it.id }
        val missing = steps.filter { s -> known.none { it.id == s.id } }
        return known + missing
    }
}
