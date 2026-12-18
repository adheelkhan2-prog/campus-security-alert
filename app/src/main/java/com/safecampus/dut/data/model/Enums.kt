package com.safecampus.dut.data.model

enum class Role(val label: String) {
    STUDENT("Student"),
    STAFF("Staff"),
    SECURITY("Security officer"),
}

/** How urgent an alert or incident is. Ordered from least to most severe. */
enum class Severity(val label: String) {
    INFO("Info"),
    ADVISORY("Advisory"),
    WARNING("Warning"),
    CRITICAL("Critical"),
}

enum class AlertCategory(val label: String) {
    LOCKDOWN("Lockdown"),
    FIRE("Fire / evacuation"),
    MEDICAL("Medical"),
    CRIME("Crime"),
    PROTEST("Protest / unrest"),
    WEATHER("Severe weather"),
    POWER("Power / load-shedding"),
    GENERAL("General"),
}

enum class IncidentCategory(val label: String) {
    THEFT("Theft / robbery"),
    ASSAULT("Assault / violence"),
    HARASSMENT("Harassment / GBV"),
    SUSPICIOUS("Suspicious activity"),
    VANDALISM("Vandalism / damage"),
    MEDICAL("Medical emergency"),
    FIRE("Fire / hazard"),
    ACCIDENT("Accident / injury"),
    SUBSTANCE("Drugs / alcohol"),
    OTHER("Other"),
}

enum class IncidentStatus(val label: String) {
    SUBMITTED("Submitted"),
    ACKNOWLEDGED("Acknowledged"),
    INVESTIGATING("Investigating"),
    RESOLVED("Resolved"),
    DISMISSED("Closed"),
    ;

    val isOpen: Boolean get() = this == SUBMITTED || this == ACKNOWLEDGED || this == INVESTIGATING
}

enum class PanicStatus(val label: String) {
    ACTIVE("Active"),
    ACKNOWLEDGED("Security responding"),
    RESOLVED("Resolved"),
    CANCELLED("Cancelled"),
}

enum class AlertSource { LOCAL, FEED }
