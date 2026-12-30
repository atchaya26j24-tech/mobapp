package com.dropora.app.data

object SampleData {
    fun initialDrops(nowMillis: Long = System.currentTimeMillis()): List<DropItem> {
        val hour = 3_600_000L
        return listOf(
            DropItem(
                id = "drop-1",
                trackingCode = "DRP-84K2M9",
                title = "Studio Headphones & DAC",
                senderName = "Atchaya Govind",
                recipientName = "Karthik Raman",
                recipientPhone = "+91 98401 44512",
                pickupAddress = "42 Lakeview Tech Park, Block B, Chennai",
                dropAddress = "18 Marina Crescent, Adyar, Chennai",
                size = PackageSize.MEDIUM,
                weightKg = 2.4f,
                speed = DeliverySpeed.EXPRESS,
                isFragile = true,
                isInsured = true,
                notes = "Keep upright · call 5 mins before arrival",
                fareUsd = FareCalculator.calculate(
                    PackageSize.MEDIUM, 2.4f, DeliverySpeed.EXPRESS, isFragile = true, isInsured = true
                ).total,
                status = DropStatus.OUT_FOR_DELIVERY,
                etaText = "Today · 2:45 PM",
                createdAtMillis = nowMillis - 5 * hour,
                assignedVolunteer = "Priya S.",
                events = listOf(
                    TrackingEvent(
                        DropStatus.OUT_FOR_DELIVERY,
                        "Out for final delivery",
                        "Courier Priya S. is 12 mins away from Adyar drop point.",
                        "Adyar Local Depot",
                        "Today, 1:50 PM"
                    ),
                    TrackingEvent(
                        DropStatus.IN_TRANSIT,
                        "Arrived at Adyar sorting hub",
                        "Cleared automated fragility scan and assigned to EV van #14.",
                        "Dropora South Hub",
                        "Today, 11:20 AM"
                    ),
                    TrackingEvent(
                        DropStatus.PICKED_UP,
                        "Parcel collected by courier",
                        "Picked up from reception desk at Lakeview Tech Park.",
                        "Lakeview Tech Park",
                        "Today, 9:05 AM"
                    ),
                    TrackingEvent(
                        DropStatus.PLACED,
                        "Drop order confirmed",
                        "Express priority slot reserved with full transit coverage.",
                        "Dropora App",
                        "Today, 8:15 AM"
                    )
                )
            ),
            DropItem(
                id = "drop-2",
                trackingCode = "DRP-52J7Q1",
                title = "Architectural Model Blueprints",
                senderName = "Atchaya Govind",
                recipientName = "Meera Nair",
                recipientPhone = "+91 97890 33120",
                pickupAddress = "Dropora Smart Hub · T. Nagar",
                dropAddress = "77 Cloud Nine Tower, Koramangala, Bengaluru",
                size = PackageSize.LARGE,
                weightKg = 4.2f,
                speed = DeliverySpeed.STANDARD,
                isFragile = true,
                isInsured = false,
                notes = "Tube mailer — do not bend",
                fareUsd = FareCalculator.calculate(
                    PackageSize.LARGE, 4.2f, DeliverySpeed.STANDARD, isFragile = true, isInsured = false
                ).total,
                status = DropStatus.IN_TRANSIT,
                etaText = "Tomorrow · by 6:00 PM",
                createdAtMillis = nowMillis - 20 * hour,
                events = listOf(
                    TrackingEvent(
                        DropStatus.IN_TRANSIT,
                        "En route on intercity express",
                        "Departed Chennai Gateway heading toward Bengaluru East Hub.",
                        "NH-48 Corridor",
                        "Yesterday, 11:40 PM"
                    ),
                    TrackingEvent(
                        DropStatus.PICKED_UP,
                        "Collected from Smart Locker #19",
                        "Locker hatch verified sealed and loaded onto nightly trunk.",
                        "T. Nagar Hub",
                        "Yesterday, 6:15 PM"
                    ),
                    TrackingEvent(
                        DropStatus.PLACED,
                        "Drop order confirmed",
                        "Standard intercity parcel registered via Dropora.",
                        "Dropora App",
                        "Yesterday, 4:00 PM"
                    )
                )
            ),
            DropItem(
                id = "drop-3",
                trackingCode = "DRP-19N6X4",
                title = "Mechanical Keyboard Kit",
                senderName = "Atchaya Govind",
                recipientName = "Rohan Kulkarni",
                recipientPhone = "+91 99001 88743",
                pickupAddress = "42 Lakeview Tech Park, Block B, Chennai",
                dropAddress = "5 Banyan Grove, Velachery, Chennai",
                size = PackageSize.MEDIUM,
                weightKg = 1.8f,
                speed = DeliverySpeed.STANDARD,
                isFragile = false,
                isInsured = true,
                notes = "Leave with lobby security if unavailable",
                fareUsd = FareCalculator.calculate(
                    PackageSize.MEDIUM, 1.8f, DeliverySpeed.STANDARD, isFragile = false, isInsured = true
                ).total,
                status = DropStatus.PLACED,
                etaText = "Est. 1–2 Business Days",
                createdAtMillis = nowMillis - 2 * hour,
                events = listOf(
                    TrackingEvent(
                        DropStatus.PLACED,
                        "Drop order confirmed",
                        "Awaiting courier assignment near Lakeview Tech Park.",
                        "Lakeview Tech Park",
                        "Today, 10:30 AM"
                    )
                )
            ),
            DropItem(
                id = "drop-4",
                trackingCode = "DRP-90C3V8",
                title = "Organic Coffee Gift Box",
                senderName = "Atchaya Govind",
                recipientName = "Divya Prakash",
                recipientPhone = "+91 94440 22918",
                pickupAddress = "102 Anna Salai, Guindy, Chennai",
                dropAddress = "29 Palm Court, Besant Nagar, Chennai",
                size = PackageSize.SMALL,
                weightKg = 1.1f,
                speed = DeliverySpeed.ECO,
                isFragile = false,
                isInsured = false,
                notes = "Gift wrap included",
                fareUsd = FareCalculator.calculate(
                    PackageSize.SMALL, 1.1f, DeliverySpeed.ECO, isFragile = false, isInsured = false
                ).total,
                status = DropStatus.DELIVERED,
                etaText = "Delivered",
                createdAtMillis = nowMillis - 72 * hour,
                events = listOf(
                    TrackingEvent(
                        DropStatus.DELIVERED,
                        "Delivered & signed",
                        "Received by Divya Prakash at front door.",
                        "Besant Nagar",
                        "2 days ago, 4:12 PM"
                    ),
                    TrackingEvent(
                        DropStatus.OUT_FOR_DELIVERY,
                        "Out for final delivery",
                        "Dispatched via electric cargo bike.",
                        "Besant Nagar Depot",
                        "2 days ago, 2:05 PM"
                    ),
                    TrackingEvent(
                        DropStatus.IN_TRANSIT,
                        "Sorted at South Hub",
                        "Consolidated on zero-emission neighborhood route.",
                        "Dropora South Hub",
                        "2 days ago, 9:40 AM"
                    ),
                    TrackingEvent(
                        DropStatus.PICKED_UP,
                        "Parcel collected by courier",
                        "Scanned at Guindy business reception.",
                        "Guindy",
                        "3 days ago, 5:18 PM"
                    ),
                    TrackingEvent(
                        DropStatus.PLACED,
                        "Drop order confirmed",
                        "Eco route selected — saved 0.42 kg CO₂.",
                        "Dropora App",
                        "3 days ago, 12:10 PM"
                    )
                )
            ),
            DropItem(
                id = "drop-5",
                trackingCode = "DRP-37P5R2",
                title = "Signed Legal Documents",
                senderName = "Atchaya Govind",
                recipientName = "Sandeep Verma",
                recipientPhone = "+91 98840 77011",
                pickupAddress = "42 Lakeview Tech Park, Block B, Chennai",
                dropAddress = "14 High Court Avenue, Parry's, Chennai",
                size = PackageSize.SMALL,
                weightKg = 0.5f,
                speed = DeliverySpeed.EXPRESS,
                isFragile = false,
                isInsured = true,
                notes = "OTP verification required",
                fareUsd = FareCalculator.calculate(
                    PackageSize.SMALL, 0.5f, DeliverySpeed.EXPRESS, isFragile = false, isInsured = true
                ).total,
                status = DropStatus.DELIVERED,
                etaText = "Delivered",
                createdAtMillis = nowMillis - 120 * hour,
                events = listOf(
                    TrackingEvent(
                        DropStatus.DELIVERED,
                        "Delivered with OTP confirmation",
                        "Handed directly to Sandeep Verma.",
                        "Parry's Corner",
                        "5 days ago, 1:05 PM"
                    ),
                    TrackingEvent(
                        DropStatus.PICKED_UP,
                        "Parcel collected by courier",
                        "Tamper-proof envelope sealed at pickup.",
                        "Lakeview Tech Park",
                        "5 days ago, 10:45 AM"
                    ),
                    TrackingEvent(
                        DropStatus.PLACED,
                        "Drop order confirmed",
                        "Priority express courier dispatched.",
                        "Dropora App",
                        "5 days ago, 10:20 AM"
                    )
                )
            )
        )
    }

    val hubs: List<DropHub> = listOf(
        DropHub(
            id = "hub-1",
            name = "Dropora Smart Hub · T. Nagar",
            neighborhood = "Central Chennai",
            address = "12 Usman Road Plaza, T. Nagar, Chennai",
            distanceKm = 1.4,
            hours = "Open 24/7",
            availableLockers = 18,
            totalLockers = 24,
            services = listOf("24/7 Lockers", "Express Drop", "Packaging"),
            isOpenNow = true,
            latitude = 13.0418,
            longitude = 80.2341
        ),
        DropHub(
            id = "hub-2",
            name = "Dropora Locker Pod · Adyar",
            neighborhood = "South Chennai",
            address = "88 Sardar Patel Rd, Adyar, Chennai",
            distanceKm = 2.9,
            hours = "6:00 AM – 11:00 PM",
            availableLockers = 9,
            totalLockers = 16,
            services = listOf("Self Check-in", "EV Dispatch", "QR Scan"),
            isOpenNow = true,
            latitude = 13.0067,
            longitude = 80.2565
        ),
        DropHub(
            id = "hub-3",
            name = "Dropora Tech Park Station",
            neighborhood = "OMR Corridor",
            address = "42 Lakeview Tech Park Lobby, OMR, Chennai",
            distanceKm = 0.6,
            hours = "7:00 AM – 10:00 PM",
            availableLockers = 12,
            totalLockers = 20,
            services = listOf("Same-day Cutoff", "Cold Pack", "Returns"),
            isOpenNow = true,
            latitude = 12.9716,
            longitude = 80.2432
        ),
        DropHub(
            id = "hub-4",
            name = "Dropora Gateway · Guindy",
            neighborhood = "West Chennai",
            address = "102 Anna Salai Junction, Guindy, Chennai",
            distanceKm = 4.3,
            hours = "Open 24/7",
            availableLockers = 31,
            totalLockers = 40,
            services = listOf("Heavy Cargo", "Intercity Hub", "Insurance Desk"),
            isOpenNow = true,
            latitude = 13.0067,
            longitude = 80.2206
        ),
        DropHub(
            id = "hub-5",
            name = "Dropora Express Corner · Velachery",
            neighborhood = "South-West",
            address = "21 Bypass Main Rd, Velachery, Chennai",
            distanceKm = 5.8,
            hours = "9:00 AM – 8:00 PM",
            availableLockers = 0,
            totalLockers = 12,
            services = listOf("Returns", "Label Print"),
            isOpenNow = false,
            latitude = 12.9756,
            longitude = 80.2207
        )
    )

    fun initialReliefRequests(nowMillis: Long = System.currentTimeMillis()): List<ReliefRequest> {
        val hour = 3_600_000L
        return listOf(
            ReliefRequest(
                id = "rlf-1",
                requestCode = "RLF-42H9K1",
                requesterName = "Lakshmi Narayanan",
                contactPhone = "+91 98402 11904",
                location = "Community Shelter Hall, Saidapet, Chennai",
                category = ReliefCategory.WATER,
                urgency = ReliefUrgency.CRITICAL,
                peopleAffected = 18,
                itemsNeeded = "Clean drinking water cans (20L x 6) & ORS packets",
                notes = "Gate near metro pillar 142 · call on arrival",
                status = ReliefStatus.ASSIGNED,
                assignedVolunteer = "Arjun Nair",
                createdAtMillis = nowMillis - 2 * hour
            ),
            ReliefRequest(
                id = "rlf-2",
                requestCode = "RLF-78M3P5",
                requesterName = "Vikram Sethi",
                contactPhone = "+91 97901 66420",
                location = "14 Canal Bank Rd, Mylapore, Chennai",
                category = ReliefCategory.MEDICAL,
                urgency = ReliefUrgency.HIGH,
                peopleAffected = 4,
                itemsNeeded = "First-aid kit, fever medicine & prescription refill",
                notes = "Elderly residents on ground floor",
                status = ReliefStatus.SUBMITTED,
                assignedVolunteer = null,
                createdAtMillis = nowMillis - 5 * hour
            )
        )
    }

    val initialReliefResources: List<ReliefResource> = listOf(
        ReliefResource(
            id = "res-1",
            sku = "RES-WTR-01",
            name = "Drinking Water Cans (20L)",
            category = ReliefCategory.WATER,
            quantity = 68,
            unit = "cans",
            reorderThreshold = 25,
            maxCapacity = 100,
            hubName = "T. Nagar Hub",
            lastUpdatedLabel = "Updated 20m ago"
        ),
        ReliefResource(
            id = "res-2",
            sku = "RES-FD-02",
            name = "Dry Ration Family Kits",
            category = ReliefCategory.FOOD,
            quantity = 18,
            unit = "kits",
            reorderThreshold = 25,
            maxCapacity = 80,
            hubName = "Guindy Gateway",
            lastUpdatedLabel = "Updated 1h ago"
        ),
        ReliefResource(
            id = "res-3",
            sku = "RES-MED-03",
            name = "Emergency First-Aid Kits",
            category = ReliefCategory.MEDICAL,
            quantity = 42,
            unit = "boxes",
            reorderThreshold = 15,
            maxCapacity = 60,
            hubName = "Adyar Locker Pod",
            lastUpdatedLabel = "Updated 2h ago"
        ),
        ReliefResource(
            id = "res-4",
            sku = "RES-SHL-04",
            name = "Waterproof Tarpaulin Sheets",
            category = ReliefCategory.SHELTER,
            quantity = 0,
            unit = "sheets",
            reorderThreshold = 10,
            maxCapacity = 40,
            hubName = "Velachery Corner",
            lastUpdatedLabel = "Depleted today"
        ),
        ReliefResource(
            id = "res-5",
            sku = "RES-CL-05",
            name = "Thermal Blankets",
            category = ReliefCategory.CLOTHING,
            quantity = 95,
            unit = "blankets",
            reorderThreshold = 20,
            maxCapacity = 120,
            hubName = "Tech Park Station",
            lastUpdatedLabel = "Updated 3h ago"
        ),
        ReliefResource(
            id = "res-6",
            sku = "RES-OTH-06",
            name = "Solar Lanterns & Power Packs",
            category = ReliefCategory.OTHER,
            quantity = 11,
            unit = "packs",
            reorderThreshold = 15,
            maxCapacity = 50,
            hubName = "Guindy Gateway",
            lastUpdatedLabel = "Updated 4h ago"
        )
    )

    val initialVolunteers: List<VolunteerProfile> = listOf(
        VolunteerProfile(
            id = "vol-1",
            name = "Priya S.",
            phone = "+91 98401 77210",
            email = "priya.s@dropora.app",
            zone = "South Chennai",
            vehicle = "EV Scooter",
            status = VolunteerStatus.ON_DELIVERY,
            rating = 4.9,
            completedDrops = 42,
            isVerified = true
        ),
        VolunteerProfile(
            id = "vol-2",
            name = "Arjun Nair",
            phone = "+91 97890 55412",
            email = "arjun.nair@dropora.app",
            zone = "Central Chennai",
            vehicle = "Cargo Bike",
            status = VolunteerStatus.ON_DELIVERY,
            rating = 4.8,
            completedDrops = 31,
            isVerified = true
        ),
        VolunteerProfile(
            id = "vol-3",
            name = "Deepak Kumar",
            phone = "+91 99402 88123",
            email = "deepak.k@dropora.app",
            zone = "OMR Corridor",
            vehicle = "Compact Van",
            status = VolunteerStatus.ACTIVE,
            rating = 4.7,
            completedDrops = 24,
            isVerified = true
        ),
        VolunteerProfile(
            id = "vol-4",
            name = "Kavya Menon",
            phone = "+91 94441 66309",
            email = "kavya.m@dropora.app",
            zone = "West Chennai",
            vehicle = "EV Scooter",
            status = VolunteerStatus.ACTIVE,
            rating = 4.9,
            completedDrops = 19,
            isVerified = true
        ),
        VolunteerProfile(
            id = "vol-5",
            name = "Sanjay Rao",
            phone = "+91 98845 30198",
            email = "sanjay.rao@dropora.app",
            zone = "South-West",
            vehicle = "Motorcycle",
            status = VolunteerStatus.OFF_DUTY,
            rating = 4.6,
            completedDrops = 11,
            isVerified = false
        )
    )

    fun initialAllocations(nowMillis: Long = System.currentTimeMillis()): List<MaterialAllocation> {
        val hour = 3_600_000L
        return listOf(
            MaterialAllocation(
                id = "alc-1",
                allocationCode = "ALC-29K4W7",
                requestId = "rlf-1",
                requestCode = "RLF-42H9K1",
                requesterName = "Lakshmi Narayanan",
                resourceId = "res-1",
                resourceName = "Drinking Water Cans (20L)",
                category = ReliefCategory.WATER,
                quantity = 6,
                unit = "cans",
                hubName = "T. Nagar Hub",
                assignedVolunteer = "Arjun Nair",
                status = AllocationStatus.DISPATCHED,
                allocatedAtMillis = nowMillis - hour
            ),
            MaterialAllocation(
                id = "alc-2",
                allocationCode = "ALC-63M8R2",
                requestId = "rlf-2",
                requestCode = "RLF-78M3P5",
                requesterName = "Vikram Sethi",
                resourceId = "res-3",
                resourceName = "Emergency First-Aid Kits",
                category = ReliefCategory.MEDICAL,
                quantity = 2,
                unit = "boxes",
                hubName = "Adyar Locker Pod",
                assignedVolunteer = "Priya S.",
                status = AllocationStatus.ALLOCATED,
                allocatedAtMillis = nowMillis - 3 * hour
            )
        )
    }
}
