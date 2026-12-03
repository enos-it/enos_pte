package com.enos.enospte.data.source

/**
 * TESTNA začetna stanja števcev (admin → ZAČETNA STANJA).
 *
 * Vir: Zacetna_stanja_stevcev.xlsx (03. 12. 2026), vrednosti iz Excela za dnevno poročilo
 * (stanje ~30. 8. 2026). Namen: hitro testiranje pošiljanja v bazo, predizpolnitve in
 * opozoril brez ročnega vpisa vseh števcev. Za pravo uporabo te vrednosti NISO mišljene.
 *
 * Ključ je Meter.id (notranji ID števca), vrednost v enoti števca iz kataloga.
 */
object TestInitialReadings {

    const val ENTERED_BY = "Uvoz"

    val values: Map<String, Double> = mapOf(
        "ST-001" to 26845284.0, // ST-001
        "ST-002" to 134769.0, // ST-002
        "ST-003" to 34452358.0, // ST-003
        "ST-004" to 30342020.0, // ST-004
        "ST-005" to 35015.1, // ST-005
        "ST-006" to 42165762.0, // ST-006
        "ST-007" to 20101288.0, // ST-007
        "ST-008" to 6787.8, // ST-008
        "ST-009" to 3207400.0, // ST-009
        "ST-010" to 13517345.0, // ST-010
        "ST-011" to 63291.8, // ST-011
        "ST-012" to 50585468.0, // ST-012
        "ST-013" to 12804910.0, // ST-013
        "ST-014" to 58916.4, // ST-014
        "ST-015" to 53137005.0, // ST-015
        "ST-016" to 14822930.0, // ST-016
        "ST-017" to 69584.9, // ST-017
        "ST-018" to 62368204.0, // ST-018
        "ST-019" to 8828395.0, // ST-019
        "ST-020" to 40930.3, // ST-020
        "ST-021" to 501544.0, // ST-021
        "ST-022" to 749043.0, // ST-022
        "ST-023" to 38797.0, // ST-023
        "ST-024" to 606320.0, // ST-024
        "ST-025" to 40504.0, // ST-025
        "ST-026" to 25044649.0, // ST-026
        "ST-027" to 65467522.0, // ST-027
        "ST-028" to 139529.3, // ST-028
        "ST-029" to 33995.0, // ST-029
        "ST-030" to 7760.8, // ST-030
        "ST-031" to 195326.0, // ST-031
        "bela_spte_plin" to 2437705.0, // ST-032
        "bela_spte_toplota" to 16986.1, // ST-033
        "bela_spte_ure" to 33163.0, // ST-034
        "bela_spte_elektrika" to 11843170.0, // ST-035
        "bela_bosch_plinkorigirani" to 492684.0, // ST-036
        "bela_bosch_plinmehanski" to 213812.0, // ST-037
        "bela_bosch_ure" to 13479.0, // ST-038
        "bela_bosch_zagoni" to 6258.0, // ST-039
        "bela_loos_ure" to 46388.0, // ST-040
        "bela_loos_zagoni" to 46516.0, // ST-041
        "bela_glavni_plinkorigirani" to 7718318.0, // ST-042
        "bela_glavni_toplota" to 95501.3, // ST-043
        "bela_glavni_ekspanzija" to 1099.0, // ST-044
        "bela_glavni_plinmehanski" to 3866665.0 // ni v dnevnem poročilu
    )
}
