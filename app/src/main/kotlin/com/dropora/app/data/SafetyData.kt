package com.dropora.app.data

import kotlinx.serialization.Serializable

@Serializable
enum class DisasterType(val label: String) {
    FLOOD("Flood"),
    CYCLONE("Cyclone"),
    EARTHQUAKE("Earthquake"),
    FIRE("Fire"),
    HEATWAVE("Heatwave"),
    MEDICAL("Medical")
}

data class SafetyGuide(
    val id: String,
    val type: DisasterType,
    val title: String,
    val summary: String,
    val beforeSteps: List<String>,
    val duringSteps: List<String>,
    val afterSteps: List<String>
)

@Serializable
data class EmergencyContact(
    val id: String,
    val name: String,
    val number: String,
    val category: String,
    val description: String,
    val isPersonal: Boolean = false
)

/**
 * Offline-ready disaster preparedness guides (Before / During / After),
 * go-bag checklist items, and verified official emergency helpline numbers.
 */
object SafetyData {

    val officialContacts: List<EmergencyContact> = listOf(
        EmergencyContact(
            id = "em-112",
            name = "National Emergency",
            number = "112",
            category = "SOS",
            description = "Unified Police, Fire & Ambulance dispatch (24/7)"
        ),
        EmergencyContact(
            id = "em-108",
            name = "Ambulance & Medical",
            number = "108",
            category = "Medical",
            description = "Emergency ambulance and trauma support"
        ),
        EmergencyContact(
            id = "em-101",
            name = "Fire & Rescue",
            number = "101",
            category = "Fire",
            description = "Firefighting, collapse & water rescue units"
        ),
        EmergencyContact(
            id = "em-100",
            name = "Police Helpline",
            number = "100",
            category = "Police",
            description = "Law enforcement & immediate safety dispatch"
        ),
        EmergencyContact(
            id = "em-1070",
            name = "State Disaster Control",
            number = "1070",
            category = "Disaster",
            description = "Flood, cyclone & shelter relief coordination"
        ),
        EmergencyContact(
            id = "em-1077",
            name = "District Control Room",
            number = "1077",
            category = "Disaster",
            description = "Local evacuation updates & boat/supply requests"
        ),
        EmergencyContact(
            id = "em-1098",
            name = "Childline",
            number = "1098",
            category = "Support",
            description = "24/7 emergency assistance for children"
        ),
        EmergencyContact(
            id = "em-drp",
            name = "Dropora Relief Desk",
            number = "+91 44 2815 0900",
            category = "Relief",
            description = "Smart locker aid & volunteer courier hotline"
        )
    )

    val safetyGuides: List<SafetyGuide> = listOf(
        SafetyGuide(
            id = "guide-flood",
            type = DisasterType.FLOOD,
            title = "Flood Safety Guide",
            summary = "Move to higher ground early and never walk or drive through moving water.",
            beforeSteps = listOf(
                "Store drinking water, dry food, medicines, and ID copies in waterproof bags.",
                "Know the nearest elevated shelter or Dropora Relief Hub.",
                "Charge phones and power banks when heavy rain alerts are issued."
            ),
            duringSteps = listOf(
                "Move immediately to higher floors or elevated ground; follow evacuation orders.",
                "Switch off main electricity and gas before water enters indoor rooms.",
                "Avoid wading or driving through flooded roads — 15 cm of moving water can knock you down."
            ),
            afterSteps = listOf(
                "Return only after authorities declare the area safe.",
                "Boil or purify drinking water until water supply safety is confirmed.",
                "Stay clear of downed power lines and report damaged roads via Dropora."
            )
        ),
        SafetyGuide(
            id = "guide-cyclone",
            type = DisasterType.CYCLONE,
            title = "Cyclone & Storm Surge",
            summary = "Secure loose items, stay indoors away from windows, and track official advisories.",
            beforeSteps = listOf(
                "Trim loose branches and secure rooftop tanks, signs, and outdoor furniture.",
                "Stock at least 3 days of drinking water, non-perishable food, and torches.",
                "Save emergency helplines and switch phones to low-power mode early."
            ),
            duringSteps = listOf(
                "Stay inside the strongest interior room away from glass windows and doors.",
                "Keep listening to battery radio or official SMS alerts — calm 'eye' winds return sharply.",
                "Do not step outside until the official all-clear announcement."
            ),
            afterSteps = listOf(
                "Watch for fallen trees, broken glass, and submerged electric cables.",
                "Photograph property damage for relief claims before clearing debris.",
                "Use Dropora Relief Request if urgent food, water, or shelter supplies are needed."
            )
        ),
        SafetyGuide(
            id = "guide-quake",
            type = DisasterType.EARTHQUAKE,
            title = "Earthquake Response",
            summary = "Drop, Cover, and Hold On during shaking; watch for aftershocks.",
            beforeSteps = listOf(
                "Anchor heavy shelves, wardrobes, and water heaters to walls.",
                "Keep sturdy shoes and a flashlight beside every bed.",
                "Identify safe indoor spots under sturdy desks or against interior walls."
            ),
            duringSteps = listOf(
                "DROP to your hands and knees, take COVER under sturdy furniture, and HOLD ON.",
                "Stay away from windows, mirrors, hanging lights, and exterior walls.",
                "If outdoors, move to an open area clear of buildings, trees, and utility poles."
            ),
            afterSteps = listOf(
                "Expect aftershocks and evacuate damaged structures carefully using stairs (never elevators).",
                "Check for gas leaks; if you smell gas, open windows and leave immediately.",
                "Check on elderly neighbors and send text messages instead of voice calls to save lines."
            )
        ),
        SafetyGuide(
            id = "guide-fire",
            type = DisasterType.FIRE,
            title = "Fire Emergency",
            summary = "Evacuate low under smoke, close doors behind you, and dial 101 immediately.",
            beforeSteps = listOf(
                "Keep hallways, balconies, and emergency exits completely unobstructed.",
                "Test smoke alarms regularly and learn how to use a fire extinguisher (PASS).",
                "Store flammable liquids safely away from stoves and heat sources."
            ),
            duringSteps = listOf(
                "Stay low beneath rising smoke and exit using the nearest safe staircase.",
                "Feel closed doors with the back of your hand before opening; never use elevators.",
                "If clothes catch fire: Stop, Drop, and Roll. Call 101 once safely outside."
            ),
            afterSteps = listOf(
                "Do not re-enter the building until Fire & Rescue confirms it is safe.",
                "Seek medical checkup for anyone who inhaled smoke or suffered burns.",
                "Keep emergency contact numbers and insurance documents ready."
            )
        ),
        SafetyGuide(
            id = "guide-heat",
            type = DisasterType.HEATWAVE,
            title = "Extreme Heat Safety",
            summary = "Hydrate continuously, stay shaded during peak afternoon hours, and recognize heatstroke.",
            beforeSteps = listOf(
                "Keep ORS packets, clean water bottles, and light cotton clothing ready.",
                "Close curtains/blinds on sun-facing windows during late morning and afternoon.",
                "Check weather advisories and plan outdoor errands for early morning or evening."
            ),
            duringSteps = listOf(
                "Drink water or ORS regularly even if you do not feel thirsty; avoid excess caffeine.",
                "Avoid strenuous outdoor activity between 12:00 PM and 4:00 PM.",
                "Move anyone showing confusion, fainting, or hot dry skin to shade and call 108."
            ),
            afterSteps = listOf(
                "Continue cooling with damp cloths and cool water sips until recovery.",
                "Check on infants, elderly relatives, and outdoor workers.",
                "Request water or ORS relief drops for vulnerable households if needed."
            )
        ),
        SafetyGuide(
            id = "guide-medical",
            type = DisasterType.MEDICAL,
            title = "First-Aid & Medical Crisis",
            summary = "Keep the scene safe, call 108/112 early, and provide calm basic first aid.",
            beforeSteps = listOf(
                "Maintain a stocked first-aid kit with bandages, antiseptic, thermometer, and ORS.",
                "Keep a list of allergies, blood group, and critical prescriptions accessible.",
                "Know the route to the nearest hospital and emergency room."
            ),
            duringSteps = listOf(
                "Call 108 or 112 immediately and share your exact GPS coordinates from Dropora.",
                "For severe bleeding, apply firm steady pressure with a clean cloth.",
                "Do not move a person with suspected neck/spine injury unless in immediate danger."
            ),
            afterSteps = listOf(
                "Hand over symptom timeline and medication details to arriving paramedics.",
                "Restock used first-aid supplies right away.",
                "Arrange follow-up medicine drops via Dropora if homebound."
            )
        )
    )

    val goBagChecklist: List<String> = listOf(
        "Drinking water (3L per person)",
        "Dry / ready-to-eat food & ORS",
        "First-aid kit & essential medicines",
        "Flashlight / solar lantern & extra batteries",
        "Charged phone & power bank",
        "Waterproof pouch with ID copies & cash",
        "Whistle & emergency contact card"
    )
}
