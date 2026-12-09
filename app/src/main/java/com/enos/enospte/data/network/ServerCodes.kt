package com.enos.enospte.data.network

import java.util.Locale

/**
 * Šifre, s katerimi strežnik (SQL baza informatikov) prepozna števec.
 *
 * Vir: šifrant v repozitoriju informatikov github.com/enos-it/enos_pte,
 * commit d0ee17e (27. 11. 2026), datoteka data/model/Meter.kt.
 * Ključ je naš notranji Meter.id, ki se ne spreminja.
 *
 * Opomba: besedila v šifrantu strežnika (npr. T4/P6 pri SPTE Jesenice) se lahko
 * razlikujejo od imen v aplikaciji; pomembne so samo številke.
 * Števci, ki jih tu ni, se na strežnik ne pošiljajo,
 * dokler jih informatiki ne dodajo v šifrant.
 */
data class ServerMeterCode(
    val siteId: Int,
    val groupId: Int,
    val subGroupId: Int,
    val meterNameId: Int
)

object ServerCodes {
    /** Šifra ponudnika lesnih sekancev (ChipDelivery.supplier) na strežniku (Supplier). */
    private val supplierIds: Map<String, Int> = mapOf(
        "GAJ LES" to 1,
        "ERŽEN" to 2,
        "MEGALES" to 3,
        "TISA" to 4
    )

    fun supplierId(supplier: String): Int? = supplierIds[supplier.trim().uppercase(Locale.ROOT)]

    /** Enota števca (Meter.unit) → šifra enote na strežniku (MeterUnit). */
    private val unitIds: Map<String, Int> = mapOf(
        "h" to 1,
        "m³" to 2,
        "kWh" to 3,
        "bar" to 4,
        "kW" to 5,
        "°C" to 6,
        "MWh" to 7,
        "Nm³" to 8,
        "m³/h" to 9,
        "" to 10
    )

    fun unitId(unit: String): Int? = unitIds[unit.trim()]

    fun meterCode(meterId: String): ServerMeterCode? = meterCodes[meterId]

    private val meterCodes: Map<String, ServerMeterCode> = mapOf(
        "bela_bosch_zagoni" to ServerMeterCode(2, 2, 3, 1), // Števec Zagonov
        "bela_bosch_ure" to ServerMeterCode(2, 2, 3, 2), // Števec Ur
        "bela_bosch_plinkorigirani" to ServerMeterCode(2, 2, 3, 3), // Korigiran Plinski Števec
        "bela_bosch_plinmehanski" to ServerMeterCode(2, 2, 3, 4), // Mehanski Plinski Števec
        "bela_loos_ure" to ServerMeterCode(2, 2, 4, 2), // Števec Ur
        "bela_loos_zagoni" to ServerMeterCode(2, 2, 4, 1), // Števec Zagonov
        "bela_glavni_plinkorigirani" to ServerMeterCode(2, 3, 12, 5), // Korigirani Plinski Števec
        "bela_glavni_plinmehanski" to ServerMeterCode(2, 3, 12, 4), // Mehanski Plinski Števec
        "bela_glavni_ekspanzija" to ServerMeterCode(2, 3, 13, 6), // Ekspanzija
        "bela_glavni_toplota" to ServerMeterCode(2, 3, 14, 7), // Toplotni števec
        "bela_vodarna_predtlak" to ServerMeterCode(2, 4, 0, 8), // Tlak Pred
        "bela_vodarna_potlak" to ServerMeterCode(2, 4, 0, 9), // Tlak Po
        "bela_vodarna_trenutna" to ServerMeterCode(2, 4, 0, 10), // Trenutni izmenjevalec
        "bela_vodarna_regureod" to ServerMeterCode(2, 4, 0, 11), // Ur Od Regeneracije
        "bela_vodarna_regkubdo" to ServerMeterCode(2, 4, 0, 12), // Kubikov do Regeneracije
        "bela_spte_plin" to ServerMeterCode(2, 1, 0, 13), // Plinski števec
        "bela_spte_toplota" to ServerMeterCode(2, 1, 0, 14), // Toplotni Števec
        "bela_spte_zagoni" to ServerMeterCode(2, 1, 0, 15), // Zagoni
        "bela_spte_ure" to ServerMeterCode(2, 1, 0, 16), // Ure Delovanja
        "bela_spte_elektrika" to ServerMeterCode(2, 1, 0, 93), // Elektrika - SPTE Bela (ST-035, dodano 03. 12. 2026)
        "bela_spte_moč" to ServerMeterCode(2, 1, 0, 17), // Moč Trenutno
        "bela_spte_tempvoda" to ServerMeterCode(2, 1, 0, 18), // Voda Temperatura
        "bela_spte_tempolje" to ServerMeterCode(2, 1, 0, 19), // Olje Temperatura
        "bela_spte_tlakolje" to ServerMeterCode(2, 1, 0, 20), // Olje Tlak
        "bela_spte_tempmesanica" to ServerMeterCode(2, 1, 0, 94), // Temperatura mešanice - SPTE Bela (dodano 04. 12. 2026)
        "bela_spte_lambda" to ServerMeterCode(2, 1, 0, 95), // Lambda sonda - SPTE Bela (dodano 04. 12. 2026)
        "bela_spte_izpuh1" to ServerMeterCode(2, 1, 0, 21), // Izpušni Temperatura 1 (v aplikaciji: izpuh A)
        "bela_spte_izpuh2" to ServerMeterCode(2, 1, 0, 22), // Izpušni Temperatura 2 (v aplikaciji: izpuh B)
        "bela_spte_izpuh3" to ServerMeterCode(2, 1, 0, 23), // Izpušni Temperatura 3 (v aplikaciji: izpuh C)
        "bela_spte_izpuh4" to ServerMeterCode(2, 1, 0, 24), // Izpušni Temperatura 4 (v aplikaciji: izpuh D)
        "ST-022" to ServerMeterCode(1, 2, 15, 13), // Plinski števec
        "ST-024" to ServerMeterCode(1, 2, 16, 13), // Plinski števec
        "ST-023" to ServerMeterCode(1, 2, 15, 25), // Ure
        "ST-025" to ServerMeterCode(1, 2, 16, 25), // Ure
        "ST-031" to ServerMeterCode(1, 2, 1, 7), // Toplotni števec
        "ST-026" to ServerMeterCode(1, 3, 12, 26), // Plin - Glavni mehanski
        "ST-027" to ServerMeterCode(1, 3, 12, 27), // Plin - Glavni korigirani
        "ST-028" to ServerMeterCode(1, 3, 14, 28), // Toplota - Glavni
        "ST-030" to ServerMeterCode(1, 3, 2, 29), // Toplota - Panterm
        "ST-001" to ServerMeterCode(1, 1, 5, 30), // Plin - SPTE 1 korigirani
        "plin_meh_spte1" to ServerMeterCode(1, 1, 5, 31), // Plin - SPTE 1 mehanski
        "ST-002" to ServerMeterCode(1, 1, 5, 32), // Toplota - SPTE 1
        "temp_mesanica_s1" to ServerMeterCode(1, 1, 5, 33), // T3-SPTE 1-Temp. mešanice
        "temp_voda_s1" to ServerMeterCode(1, 1, 5, 34), // T6-SPTE 1-Temp. vode
        "tlak_olje_s1" to ServerMeterCode(1, 1, 5, 35), // T4-SPTE 1-Tlak olja
        "temp_olje_s1" to ServerMeterCode(1, 1, 5, 36), // P6-SPTE 1-Temp. olja
        "ST-003" to ServerMeterCode(1, 1, 5, 37), // Elektrika - SPTE 1
        "ST-004" to ServerMeterCode(1, 1, 6, 38), // Plin - SPTE 2 korigirani
        "plin_meh_spte2" to ServerMeterCode(1, 1, 6, 39), // Plin - SPTE 2 mehanski
        "ST-005" to ServerMeterCode(1, 1, 6, 40), // Toplota - SPTE 2
        "temp_mesanica_s2" to ServerMeterCode(1, 1, 6, 41), // T3-SPTE 2-Temp. mešanice
        "temp_voda_s2" to ServerMeterCode(1, 1, 6, 42), // T6-SPTE 2-Temp. vode
        "tlak_olje_s2" to ServerMeterCode(1, 1, 6, 43), // T4-SPTE 2-Tlak olja
        "temp_olje_s2" to ServerMeterCode(1, 1, 6, 44), // P6-SPTE 2-Temp. olja
        "ST-006" to ServerMeterCode(1, 1, 6, 45), // Elektrika - SPTE 2
        "ST-007" to ServerMeterCode(1, 1, 7, 46), // Plin - SPTE 3 korigirani
        "plin_meh_spte3" to ServerMeterCode(1, 1, 7, 47), // Plin - SPTE 3 mehanski
        "ST-008" to ServerMeterCode(1, 1, 7, 48), // Toplota - SPTE 3
        "temp_mesanica_s3" to ServerMeterCode(1, 1, 7, 49), // T3-SPTE 3-Temp. mešanice
        "temp_voda_s3" to ServerMeterCode(1, 1, 7, 50), // T6-SPTE 3-Temp. vode
        "tlak_olje_s3" to ServerMeterCode(1, 1, 7, 51), // T4-SPTE 3-Tlak olja
        "temp_olje_s3" to ServerMeterCode(1, 1, 7, 52), // P6-SPTE 3-Temp. olja
        "ST-009" to ServerMeterCode(1, 1, 7, 53), // Elektrika - SPTE 3
        "ST-010" to ServerMeterCode(1, 1, 8, 54), // Plin - SPTE 4 korigirani
        "plin_meh_spte4" to ServerMeterCode(1, 1, 8, 55), // Plin - SPTE 4 mehanski
        "ST-011" to ServerMeterCode(1, 1, 8, 56), // Toplota - SPTE 4
        "temp_mesanica_s4" to ServerMeterCode(1, 1, 8, 57), // T3-SPTE 4-Temp. mešanice
        "temp_voda_s4" to ServerMeterCode(1, 1, 8, 58), // T6-SPTE 4-Temp. vode
        "tlak_olje_s4" to ServerMeterCode(1, 1, 8, 59), // T4-SPTE 4-Tlak olja
        "temp_olje_s4" to ServerMeterCode(1, 1, 8, 60), // P6-SPTE 4-Temp. olja
        "ST-012" to ServerMeterCode(1, 1, 8, 61), // Elektrika - SPTE 4
        "ST-013" to ServerMeterCode(1, 1, 9, 62), // Plin - SPTE 5 korigirani
        "plin_meh_spte5" to ServerMeterCode(1, 1, 9, 63), // Plin - SPTE 5 mehanski
        "ST-014" to ServerMeterCode(1, 1, 9, 64), // Toplota - SPTE 5
        "temp_mesanica_s5" to ServerMeterCode(1, 1, 9, 65), // T3-SPTE 5-Temp. mešanice
        "temp_voda_s5" to ServerMeterCode(1, 1, 9, 66), // T6-SPTE 5-Temp. vode
        "tlak_olje_s5" to ServerMeterCode(1, 1, 9, 67), // T4-SPTE 5-Tlak olja
        "temp_olje_s5" to ServerMeterCode(1, 1, 9, 68), // P6-SPTE 5-Temp. olja
        "ST-015" to ServerMeterCode(1, 1, 9, 69), // Elektrika - SPTE 5
        "ST-016" to ServerMeterCode(1, 1, 10, 70), // Plin - SPTE 6 korigirani
        "plin_meh_spte6" to ServerMeterCode(1, 1, 10, 71), // Plin - SPTE 6 mehanski
        "ST-017" to ServerMeterCode(1, 1, 10, 72), // Toplota - SPTE 6
        "temp_mesanica_s6" to ServerMeterCode(1, 1, 10, 73), // T3-SPTE 6-Temp. mešanice
        "temp_voda_s6" to ServerMeterCode(1, 1, 10, 74), // T6-SPTE 6-Temp. vode
        "tlak_olje_s6" to ServerMeterCode(1, 1, 10, 75), // T4-SPTE 6-Tlak olja
        "temp_olje_s6" to ServerMeterCode(1, 1, 10, 76), // P6-SPTE 6-Temp. olja
        "ST-018" to ServerMeterCode(1, 1, 10, 77), // Elektrika - SPTE 6
        "ST-019" to ServerMeterCode(1, 1, 11, 78), // Plin - SPTE 7 korigirani
        "plin_meh_spte7" to ServerMeterCode(1, 1, 11, 79), // Plin - SPTE 7 mehanski
        "ST-020" to ServerMeterCode(1, 1, 11, 80), // Toplota - SPTE 7
        "temp_mesanica_s7" to ServerMeterCode(1, 1, 11, 81), // T3-SPTE 7-Temp. mešanice
        "temp_voda_s7" to ServerMeterCode(1, 1, 11, 82), // T6-SPTE 7-Temp. vode
        "tlak_olje_s7" to ServerMeterCode(1, 1, 11, 83), // T4-SPTE 7-Tlak olja
        "temp_olje_s7" to ServerMeterCode(1, 1, 11, 84), // P6-SPTE 7-Temp. olja
        "ST-021" to ServerMeterCode(1, 1, 11, 85), // Elektrika - SPTE 7
        "tlak_pred_vodarna" to ServerMeterCode(1, 4, 0, 86), // Tlak pred filtrom
        "tlak_po_vodarna" to ServerMeterCode(1, 4, 0, 87), // Tlak po filtru
        "aktivni_izm_vodarna" to ServerMeterCode(1, 4, 0, 88), // Aktivni izmenjevalec
        "pretok_vodarna" to ServerMeterCode(1, 4, 0, 89), // Pretok
        "ur_od_regen" to ServerMeterCode(1, 4, 0, 90), // Ur od regeneracije
        "m3_do_regen" to ServerMeterCode(1, 4, 0, 91), // Kubikov do regeneracije
        "ST-029" to ServerMeterCode(1, 4, 0, 92) // Števec izgub vode
    )
}
