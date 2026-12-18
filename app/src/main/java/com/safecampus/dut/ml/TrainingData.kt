package com.safecampus.dut.ml

import com.safecampus.dut.data.model.IncidentCategory
import com.safecampus.dut.data.model.IncidentCategory.ACCIDENT
import com.safecampus.dut.data.model.IncidentCategory.ASSAULT
import com.safecampus.dut.data.model.IncidentCategory.FIRE
import com.safecampus.dut.data.model.IncidentCategory.HARASSMENT
import com.safecampus.dut.data.model.IncidentCategory.MEDICAL
import com.safecampus.dut.data.model.IncidentCategory.SUBSTANCE
import com.safecampus.dut.data.model.IncidentCategory.SUSPICIOUS
import com.safecampus.dut.data.model.IncidentCategory.THEFT
import com.safecampus.dut.data.model.IncidentCategory.VANDALISM

/** Labelled example reports the incident classifier learns from when the app starts. */
object TrainingData {
    /**
     * Words that signal each category, including South African terms (e.g. "dagga"). The classifier counts
     * them as extra evidence, so it copes with wording that none of the example reports use.
     */
    val lexicon: Map<IncidentCategory, String> = mapOf(
        THEFT to "steal stole stolen theft thief rob robbed robbery mug mugged snatch snatched pickpocket burglary missing taken wallet phone laptop bag cash purse bicycle hijack grabbed",
        ASSAULT to "assault attack attacked fight fighting punch punched hit kick beat beaten stab stabbed knife gun shot shoot violence violent threaten weapon gang slap",
        HARASSMENT to "harass harassment stalk stalking follow followed catcall sexual inappropriate touch grope rape abuse abusive bully bullying intimidate messages consent gbv boyfriend lecturer comments",
        SUSPICIOUS to "suspicious strange stranger unknown loiter loitering lurking watching circling unattended package fence climbing trespass intruder hiding prowling tailgating handles photos",
        VANDALISM to "vandalism vandal graffiti spray paint smash smashed broken damage damaged destroy destroyed slash tyres windows property burned bins",
        MEDICAL to "collapse collapsed faint fainted unconscious seizure asthma breathing chest pain allergic reaction diabetic sick vomit overdose ambulance bleeding attack heart",
        FIRE to "fire smoke burning flames gas leak smell sparks sparking electrical wires cables chemical spill fumes explosion alarm flood flooding stove",
        ACCIDENT to "accident fell fall slipped tripped crash collision car knocked pedestrian injured hurt broken leg ankle cut glass lift stuck workshop machine ceiling",
        SUBSTANCE to "drugs drug dagga weed marijuana alcohol drunk drinking intoxicated beer liquor smoking selling dealer needles pills spiked glue party",
    )

    val examples: List<Pair<String, IncidentCategory>> = listOf(
        // Theft / robbery
        "My laptop was stolen from the library while I went to the bathroom" to THEFT,
        "Someone stole my phone from my bag in the lecture hall" to THEFT,
        "I was robbed at knifepoint outside the residence and they took my phone" to THEFT,
        "My wallet went missing from the cafeteria table" to THEFT,
        "A man snatched my handbag near the main gate and ran away" to THEFT,
        "Bicycle stolen from the bike rack outside the engineering building" to THEFT,
        "Car window broken and radio stolen in the parking lot" to THEFT,
        "Pickpocket took my cellphone on the walkway" to THEFT,
        "My room in res was broken into and my belongings are gone" to THEFT,
        "Someone took my bag with my student card and money" to THEFT,
        "Mugged on the way to the taxi rank, they took my phone and cash" to THEFT,
        "Items missing from the lab, a projector was stolen" to THEFT,
        // Assault / violence
        "Two students are fighting outside the student centre and one is bleeding" to ASSAULT,
        "I was punched by a man near the bus stop" to ASSAULT,
        "A group attacked a student behind the residence" to ASSAULT,
        "Someone hit me and pushed me to the ground" to ASSAULT,
        "There is a person with a gun threatening people at the gate" to ASSAULT,
        "Man with a knife stabbed someone near the cafeteria" to ASSAULT,
        "Violent fight broke out at the sports field" to ASSAULT,
        "My roommate beat me up and threatened to kill me" to ASSAULT,
        "Students are throwing stones at each other" to ASSAULT,
        "I was assaulted on my way back to res last night" to ASSAULT,
        "A person was kicked and beaten by a gang" to ASSAULT,
        // Harassment / GBV
        "A lecturer keeps sending me inappropriate messages and touching me" to HARASSMENT,
        "A man followed me from the library and made sexual comments" to HARASSMENT,
        "Someone is stalking me around campus and outside my residence" to HARASSMENT,
        "I was sexually harassed by a student in the computer lab" to HARASSMENT,
        "My boyfriend is abusive and threatens me at res" to HARASSMENT,
        "A group of guys keep catcalling and grabbing female students" to HARASSMENT,
        "I am being bullied and intimidated by my classmates" to HARASSMENT,
        "Someone shared my private photos without consent" to HARASSMENT,
        "I was raped at a party at the residence" to HARASSMENT,
        "A staff member is asking for sexual favours for marks" to HARASSMENT,
        "Received threatening messages and someone keeps calling me" to HARASSMENT,
        "Inappropriate touching on the campus shuttle" to HARASSMENT,
        // Suspicious activity
        "There is a suspicious man walking around the parking lot looking into cars" to SUSPICIOUS,
        "Unknown people climbing the fence at night" to SUSPICIOUS,
        "An unattended bag has been left in the lecture hall for hours" to SUSPICIOUS,
        "A strange car keeps circling the residence" to SUSPICIOUS,
        "Someone without a student card got into the building by following students" to SUSPICIOUS,
        "Group of men loitering near the ATM watching people" to SUSPICIOUS,
        "A person is trying door handles in the residence corridor" to SUSPICIOUS,
        "Strangers taking photos of the security gate" to SUSPICIOUS,
        "Suspicious package left near the library entrance" to SUSPICIOUS,
        "Someone is hiding in the bushes near the path at night" to SUSPICIOUS,
        "Unknown person wandering in the lab after hours" to SUSPICIOUS,
        // Vandalism / damage
        "Someone spray painted graffiti on the walls of the admin building" to VANDALISM,
        "Windows of the lecture hall were smashed" to VANDALISM,
        "Students broke the vending machine and the toilets are damaged" to VANDALISM,
        "Computers in the lab have been damaged on purpose" to VANDALISM,
        "Someone slashed the tyres of cars in the parking" to VANDALISM,
        "Protesters damaged property and burned bins" to VANDALISM,
        "The access gate was broken by a group of people" to VANDALISM,
        "Desks and chairs destroyed in the classroom" to VANDALISM,
        "Fire extinguishers were emptied and thrown around" to VANDALISM,
        "Street lights on the walkway were broken" to VANDALISM,
        // Medical
        "A student collapsed in class and is not breathing properly" to MEDICAL,
        "Someone fainted in the queue at the finance office" to MEDICAL,
        "Student having a seizure in the library" to MEDICAL,
        "My friend is having an asthma attack and has no pump" to MEDICAL,
        "A person is unconscious on the stairs" to MEDICAL,
        "Someone is having chest pains and difficulty breathing" to MEDICAL,
        "Student had an allergic reaction and her face is swelling" to MEDICAL,
        "A diabetic student is shaking and confused" to MEDICAL,
        "Person is vomiting and very sick in the residence" to MEDICAL,
        "Someone took an overdose of pills" to MEDICAL,
        "A student is having a panic attack and cannot calm down" to MEDICAL,
        // Fire / hazard
        "There is smoke coming from the chemistry lab" to FIRE,
        "Fire in the residence kitchen, the stove is burning" to FIRE,
        "I smell gas leaking in the building" to FIRE,
        "Electrical wires are sparking near the water" to FIRE,
        "The bin outside the hall is on fire" to FIRE,
        "Fire alarm is ringing and there is smoke on the third floor" to FIRE,
        "A chemical spill in the lab with strong fumes" to FIRE,
        "Exposed live cables on the walkway after the storm" to FIRE,
        "Flooding in the basement and water near the electrical room" to FIRE,
        "A tree fell on power lines and they are burning" to FIRE,
        // Accident / injury
        "A student fell down the stairs and hurt her leg" to ACCIDENT,
        "Car accident in the campus parking lot" to ACCIDENT,
        "Someone slipped on the wet floor and hit their head" to ACCIDENT,
        "A taxi knocked down a pedestrian at the campus entrance" to ACCIDENT,
        "Student injured in the workshop by a machine" to ACCIDENT,
        "Person cut their hand badly on broken glass" to ACCIDENT,
        "Collision between a car and a bicycle near the gate" to ACCIDENT,
        "Someone got hurt playing soccer and cannot walk" to ACCIDENT,
        "Ceiling collapsed in the lecture room and a student was hurt" to ACCIDENT,
        "Lift got stuck with people inside" to ACCIDENT,
        // Substance abuse
        "Students smoking dagga in the residence corridor" to SUBSTANCE,
        "People drinking alcohol in the lecture hall" to SUBSTANCE,
        "Someone is selling drugs near the gate" to SUBSTANCE,
        "A drunk student is causing trouble at res" to SUBSTANCE,
        "Group using drugs behind the sports centre" to SUBSTANCE,
        "Party with heavy drinking and underage students" to SUBSTANCE,
        "Found needles and pills in the bathroom" to SUBSTANCE,
        "Someone spiked my drink at the event" to SUBSTANCE,
        "Intoxicated person shouting at students" to SUBSTANCE,
        "Students sniffing glue near the parking" to SUBSTANCE,
    )
}
