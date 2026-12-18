package com.safecampus.dut.data.model

data class EmergencyNumber(val name: String, val number: String, val description: String, val primary: Boolean = false)

/**
 * Numbers shown on the Call screen. The DUT Protection Services control-room number comes from DUT's
 * Protection Services page; check it against the DUT website before release, as published numbers change.
 */
object EmergencyNumbers {
    val campusSecurity = EmergencyNumber(
        "DUT Security Control Room",
        "0313732181",
        "Protection Services, 24-hour control room for all campuses",
        primary = true,
    )

    val all = listOf(
        campusSecurity,
        EmergencyNumber("DUT Security (alt. line)", "0313732182", "Second control-room line"),
        EmergencyNumber("DUT CCTV Control Room", "0313735555", "Report something on camera"),
        EmergencyNumber("SAPS Emergency", "10111", "South African Police Service", primary = true),
        EmergencyNumber("Ambulance & Fire", "10177", "Emergency medical and fire services", primary = true),
        EmergencyNumber("Emergency from a cell phone", "112", "Works on any network, even without airtime"),
        EmergencyNumber("GBV Command Centre", "0800428428", "24-hour gender-based violence support (free)"),
        EmergencyNumber("Higher Health 24h Helpline", "0800363636", "Student mental-health and crisis line (free)"),
        EmergencyNumber("SADAG Suicide Crisis Line", "0800567567", "24-hour crisis counselling (free)"),
    )
}
