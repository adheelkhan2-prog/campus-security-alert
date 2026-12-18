package com.safecampus.dut.data.model

data class SafetyGuide(
    val id: String,
    val title: String,
    val summary: String,
    val icon: String,
    val steps: List<String>,
    val doNot: List<String> = emptyList(),
    val keywords: List<String> = emptyList(),
)

/** Emergency procedures and safety tips, available offline. */
object SafetyTips {
    val guides = listOf(
        SafetyGuide(
            id = "lockdown",
            title = "Lockdown / active threat",
            summary = "When there is an armed person or violent threat on campus.",
            icon = "lock",
            steps = listOf(
                "RUN if there is a safe way out: leave your belongings and help others escape if you can.",
                "HIDE if you cannot get out: go into a room, lock or barricade the door, switch off the lights.",
                "Silence your phone and turn off vibration. Stay away from doors and windows.",
                "Stay low and quiet, out of sight of the door.",
                "TELL: when it is safe, press the panic button or call Security and 10111. Give your exact location.",
                "When police arrive, keep your hands empty and visible and follow their instructions.",
                "Stay hidden until Security or the police announce the all-clear in the app.",
            ),
            doNot = listOf("Do not pull the fire alarm.", "Do not open the door for anyone you cannot confirm.", "Do not post your location on social media."),
            keywords = listOf("gun", "shooter", "armed", "lockdown", "hide", "attack", "knife", "weapon", "threat"),
        ),
        SafetyGuide(
            id = "fire",
            title = "Fire & evacuation",
            summary = "Fire, smoke, gas leaks or an evacuation order.",
            icon = "fire",
            steps = listOf(
                "Raise the alarm: shout \"Fire!\" and activate the nearest fire alarm.",
                "Leave by the nearest safe exit. Use the stairs, never the lift.",
                "Feel doors with the back of your hand before opening; if hot, use another way.",
                "In smoke, crawl low where the air is cleaner and cover your nose and mouth.",
                "Go to the assembly point for your building and report to the fire marshal.",
                "Call 10177 and Security and tell them if anyone is still inside.",
                "Do not go back in until the fire services say it is safe.",
            ),
            doNot = listOf("Do not use lifts.", "Do not stop to collect belongings.", "Do not use water on electrical or oil fires."),
            keywords = listOf("fire", "smoke", "burn", "evacuate", "evacuation", "gas", "alarm", "flame", "assembly"),
        ),
        SafetyGuide(
            id = "medical",
            title = "Medical emergency",
            summary = "Someone is injured, unconscious, not breathing or very ill.",
            icon = "medical",
            steps = listOf(
                "Check for danger to yourself and others before you approach.",
                "Call 10177 (or 112 from a cell phone) and Campus Security. Say where you are and what happened.",
                "Check if the person responds and is breathing.",
                "If not breathing, start CPR: 30 firm chest compressions in the centre of the chest, then 2 breaths if trained.",
                "If breathing but unconscious, roll them on their side (recovery position).",
                "Press firmly on bleeding wounds with a clean cloth.",
                "Stay with the person and send someone to meet the ambulance at the gate.",
            ),
            doNot = listOf("Do not move someone with a possible neck or back injury unless they are in danger.", "Do not give food or drink to an unconscious person."),
            keywords = listOf("medical", "injured", "unconscious", "breathing", "cpr", "bleeding", "faint", "seizure", "ambulance", "sick", "hurt", "first aid"),
        ),
        SafetyGuide(
            id = "night",
            title = "Walking safely at night",
            summary = "Getting between classes, residences and transport after dark.",
            icon = "night",
            steps = listOf(
                "Use Safe Walk in this app: set your destination and time, and your contacts are alerted if you don't check in.",
                "Walk with friends and stay on lit, busy routes.",
                "Ask Security for an escort through the chat or by phone.",
                "Keep your phone charged, but out of sight while walking.",
                "Stay alert: keep one ear free of earphones.",
                "If you feel followed, go to a busy place or a security point and call Security.",
            ),
            keywords = listOf("night", "walk", "dark", "escort", "alone", "followed", "route", "late"),
        ),
        SafetyGuide(
            id = "theft",
            title = "Theft & robbery",
            summary = "Protecting your belongings and staying safe if you are robbed.",
            icon = "theft",
            steps = listOf(
                "Never leave laptops, phones or bags unattended, even for a minute.",
                "Lock your residence room and windows every time you leave.",
                "If someone threatens you, hand over your belongings: your life is worth more.",
                "Note what the robber looked like, what they wore and which way they went.",
                "Report it in the app right away and open a case at SAPS for insurance.",
                "Block your SIM and bank cards, and change your passwords.",
            ),
            doNot = listOf("Do not chase or fight the robber."),
            keywords = listOf("theft", "stolen", "steal", "robbed", "robbery", "mugged", "laptop", "phone", "bag", "wallet"),
        ),
        SafetyGuide(
            id = "gbv",
            title = "Harassment & GBV",
            summary = "Sexual harassment, gender-based violence, stalking or abuse.",
            icon = "gbv",
            steps = listOf(
                "If you are in danger now, press the panic button or call Security or 10111.",
                "Get to a safe place and to people you trust.",
                "You can report anonymously in this app.",
                "For medical care after sexual assault, go to a clinic or hospital within 72 hours (PEP and emergency care). Try not to wash first, to keep evidence.",
                "Call the GBV Command Centre on 0800 428 428 for free 24-hour support.",
                "Campus Health and Student Counselling offer confidential support.",
            ),
            keywords = listOf("harass", "harassment", "gbv", "rape", "sexual", "abuse", "stalk", "stalking", "touch", "bully", "violence", "consent"),
        ),
        SafetyGuide(
            id = "protest",
            title = "Protests & unrest",
            summary = "When a protest or shutdown is taking place on or near campus.",
            icon = "protest",
            steps = listOf(
                "Follow the alerts in this app for areas to avoid and changes to classes.",
                "Keep away from crowds, burning objects and police lines.",
                "If you are caught in a crowd, move to the edges and away from the front.",
                "If teargas is used, move upwind, do not rub your eyes, and rinse with clean water.",
                "Plan another way home and stay in contact with friends.",
            ),
            keywords = listOf("protest", "strike", "shutdown", "unrest", "march", "teargas", "crowd", "riot"),
        ),
        SafetyGuide(
            id = "weather",
            title = "Floods & severe weather",
            summary = "Heavy rain, floods, storms and lightning.",
            icon = "weather",
            steps = listOf(
                "Watch for weather warnings in the app and from the SA Weather Service.",
                "Never walk or drive through flowing water: 15 cm can knock you down.",
                "Move to higher floors if water rises in your building.",
                "Stay away from fallen power lines and report them.",
                "In lightning, stay indoors and away from open fields and tall trees.",
            ),
            keywords = listOf("flood", "rain", "storm", "weather", "lightning", "water", "wind"),
        ),
        SafetyGuide(
            id = "loadshedding",
            title = "Power outages",
            summary = "Staying safe during load-shedding and outages.",
            icon = "power",
            steps = listOf(
                "Keep your phone and a power bank charged, and carry a small torch.",
                "Know the schedule and avoid walking alone during dark outages.",
                "Lifts may stop: use the stairs during outage hours.",
                "Do not use open flames or gas heaters indoors without ventilation.",
                "Switch off appliances so the power surge does not damage them when power returns.",
            ),
            keywords = listOf("power", "loadshedding", "load-shedding", "outage", "electricity", "dark", "torch"),
        ),
        SafetyGuide(
            id = "mental",
            title = "Mental health crisis",
            summary = "When you or someone else is in emotional crisis.",
            icon = "mental",
            steps = listOf(
                "If someone is in immediate danger of harming themselves, call 10177 or Security now and stay with them.",
                "Listen without judging, and take what they say seriously.",
                "Call the Higher Health 24-hour helpline: 0800 36 36 36, or SADAG: 0800 567 567.",
                "DUT Student Counselling offers free, confidential sessions.",
            ),
            keywords = listOf("depressed", "suicide", "anxiety", "panic attack", "stress", "mental", "counselling", "sad", "overwhelmed"),
        ),
    )

    fun byId(id: String): SafetyGuide? = guides.firstOrNull { it.id == id }

    /** Short tips shown one at a time on the home screen. */
    val dailyTips = listOf(
        "Save the Security control-room number: 031 373 2181.",
        "Add at least two emergency contacts so the panic button can text them.",
        "Use Safe Walk when you walk alone at night.",
        "Never leave your laptop unattended in the library.",
        "Know the evacuation assembly point for your building.",
        "Shake your phone three times to open the panic button (turn it on in Settings).",
        "You can report incidents anonymously.",
        "Keep a power bank with you during load-shedding.",
    )
}
