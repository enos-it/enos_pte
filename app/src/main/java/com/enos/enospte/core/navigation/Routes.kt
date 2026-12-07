package com.enos.enospte.core.navigation

object Routes {
    const val LOGIN = "login"
    const val METER_ENTRY = "meter_entry"
    const val METER_REVIEW = "meter_review"
    const val ADMIN_INITIAL_READINGS = "admin_initial_readings"
    const val ADMIN_HISTORY_MENU = "admin_history_menu"
    const val ADMIN_SETTINGS_MENU = "admin_settings_menu"
    const val ADMIN_CONTAINER_TARES = "admin_container_tares"
    const val DASHBOARD = "dashboard"
    const val WOODCHIPS = "woodchips"
    const val WOODCHIPS_NEW = "woodchips_new"
    const val WOODCHIPS_HISTORY = "woodchips_history"
    const val WOODCHIPS_SAMPLING = "woodchips_sampling"
    const val WOODCHIPS_DRY = "woodchips_dry"
    const val INSPECTION = "inspection"
    const val INSPECTION_FORM = "inspection_form"
    const val INSPECTION_ORDER = "inspection_order"
    const val ADMIN_INSPECTIONS = "admin_inspections"
    const val ADMIN_RESET = "admin_reset"
    const val ADMIN_INSPECTION_FORM = "admin_inspection_form"

    const val ADMIN_HOME = "admin_home"
    const val ADMIN_USERS = "admin_users"
    const val ADMIN_HISTORY = "admin_history"
    const val ADMIN_EVENTS = "admin_events"
    const val ADMIN_WOODCHIPS = "admin_woodchips"

    const val SETTINGS = "settings"

    const val METER_ORDER_ARG_ROUTINE_ID = "routineId"
    const val METER_ORDER = "meter_order/{$METER_ORDER_ARG_ROUTINE_ID}"

    fun meterOrder(routineId: String): String = "meter_order/$routineId"
}
