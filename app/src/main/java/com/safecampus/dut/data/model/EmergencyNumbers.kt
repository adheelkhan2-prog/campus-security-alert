package com.safecampus.dut.data.model

data class EmergencyNumber(val name: String, val number: String, val description: String, val primary: Boolean = false)

/**
 * Numbers shown on the Call screen.
 *
 * DUT numbers are from the Protection Services Unit contact details on dut.ac.za
 * (Support Services → Protection Services), checked December 2026. The Pietermaritzburg lines are from
 * DUT's notice to staff and students of 24 May 2017, the latest DUT page that lists them.
 */
object EmergencyNumbers {
    /** Protection Services Unit, Security Control Room (Durban, all campuses). */
    val campusSecurity = EmergencyNumber(
        "DUT Security Control Room",
        "0313732181",
        "Protection Services, 24-hour control room for all campuses",
        primary = true,
    )

    /** Protection Services in Pietermaritzburg, for the Midlands campuses (Indumiso and Riverside). */
    val midlandsSecurity = EmergencyNumber(
        "DUT Security Pietermaritzburg",
        "0338458979",
        "Indumiso and Riverside campuses",
        primary = true,
    )

    /** The Security number for a user's home campus: Pietermaritzburg for the Midlands campuses, else Durban. */
    fun securityFor(campus: String?): EmergencyNumber =
        if (campus != null && Campuses.all.firstOrNull { it.name == campus }?.city == "Pietermaritzburg") midlandsSecurity else campusSecurity

    val all = listOf(
        campusSecurity,
        EmergencyNumber("DUT Security Control Room (line 2)", "0313732182", "Second control-room line"),
        midlandsSecurity,
        EmergencyNumber("DUT Security Pietermaritzburg (line 2)", "0338458803", "Second Midlands line"),
        EmergencyNumber("DUT CCTV Control Room", "0313735555", "Report something you've seen on camera"),
        EmergencyNumber("Protection Services Operations", "0313735177", "Operations office (alt. 031 373 5178)"),
        EmergencyNumber("Protection Services Investigations", "0313732582", "Follow up on a reported crime"),
        EmergencyNumber("DUT Health & Safety Office", "0313732488", "Health and safety on campus (also 031 373 2914 / 2769)"),
        EmergencyNumber("SAPS Emergency", "10111", "South African Police Service", primary = true),
        EmergencyNumber("Ambulance & Fire", "10177", "Emergency medical and fire services", primary = true),
        EmergencyNumber("Emergency from a cell phone", "112", "Works on any network, even without airtime"),
        EmergencyNumber("GBV Command Centre", "0800428428", "24-hour gender-based violence support (free)"),
        EmergencyNumber("Higher Health 24h Helpline", "0800363636", "Student mental-health and crisis line (free)"),
        EmergencyNumber("SADAG Suicide Crisis Line", "0800567567", "24-hour crisis counselling (free)"),
        EmergencyNumber("DUT Switchboard", "0313732000", "Durban (Pietermaritzburg: 033 845 8800)"),
    )
}
