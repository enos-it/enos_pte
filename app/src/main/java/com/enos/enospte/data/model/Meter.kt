package com.enos.enospte.data.model

data class Meter(
    val id: String,              // notranji ID števca (odčitki, rutine, vrstni red) – ne spreminjati
    val reportCode: String? = null, // šifra v Excelu za dnevno poročilo (ST-001 … ST-044); null = ni v poročilu
    val site: String,            // npr. "BELA", "JESENICE"

    val group: String = "OSTALO",        // npr. "KOTLI", "SPTE", "VODARNA"
    val subgroup: String = "",           // npr. "KOTEL 1", "SPTE 1", "GLAVNI ŠTEVEC"

    val name: String,            // npr. "Plinski števec", "Števec ur"
    val unit: String,            // npr. "m3", "h", "kWh", "bar"
    val decimals: Int = 0,
    val active: Boolean = true,
    val cumulative: Boolean = false   // števec, ki samo narašča (ure, zagoni, plin, toplota ...); preverja padce in skoke
)
/** Groups whose subgroup is a measurement type (PLIN, TOPLOTA ...), not a device. */
private val GROUPS_SHOWN_BY_GROUP = setOf("GLAVNI")

/**
 * Device the meter belongs to: subgroup (e.g. "BOSCH", "SPTE 1"),
 * or group when no subgroup exists (e.g. "SPTE", "VODARNA") or the group is GLAVNI.
 */
val Meter.deviceLabel: String
    get() = (if (group.uppercase() in GROUPS_SHOWN_BY_GROUP) group else subgroup.ifBlank { group }).trim()

/**
 * Name shown during reading entry and in history, so that meters with the same
 * name on different devices (e.g. "Števec Zagonov" on BOSCH and LOOS) can't be confused.
 * The device is not repeated when the name already contains it (e.g. "Plin - SPTE 1 korigirani").
 */
val Meter.displayName: String
    get() {
        val device = deviceLabel
        return if (device.isBlank() || name.contains(device, ignoreCase = true)) name else "$device · $name"
    }
