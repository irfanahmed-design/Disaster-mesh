package com.example.disastermesh.ai

import com.example.disastermesh.model.AiChatMessage
import com.example.disastermesh.model.AiCitation
import com.example.disastermesh.model.AiLanguage
import com.example.disastermesh.model.RuntimeState
import com.example.disastermesh.model.TriageLevel
import java.util.UUID

/**
 * 100% On-Device Offline AI Assistant Engine (Perplexity/Gemini-style structured retrieval).
 * Uses local weighted keyword + synonym scoring over a curated offline emergency knowledge base
 * combined with live device telemetry (GPS, BLE peers, SOS state, battery).
 * Never claims cloud connectivity when offline.
 */
object OfflineAiEngine {

    private data class KnowledgeEntry(
        val id: String,
        val keywords: List<String>,
        val titleEn: String,
        val titleTe: String,
        val summaryEn: String,
        val summaryTe: String,
        val stepsEn: List<String>,
        val stepsTe: List<String>,
        val citationTitle: String,
        val citationSection: String,
        val triage: TriageLevel? = null,
        val suggestedBroadcastEn: String? = null,
        val followUpsEn: List<String>,
        val followUpsTe: List<String>
    )

    private val knowledgeBase: List<KnowledgeEntry> = listOf(
        KnowledgeEntry(
            id = "flood",
            keywords = listOf("flood", "water", "rising", "submerged", "drown", "rain", "varada", "వరద", "నీరు"),
            titleEn = "Flash Flood & Rising Water Protocol",
            titleTe = "వరదలు మరియు పెరుగుతున్న నీటి రక్షణ చర్యలు",
            summaryEn = "Move immediately to the highest available ground or upper floor. Never walk, swim, or drive through moving floodwater—just 15 cm of fast water can knock an adult down.",
            summaryTe = "వెంటనే ఎత్తైన ప్రదేశానికి లేదా పై అంతస్తుకు వెళ్లండి. ప్రవహిస్తున్న వరద నీటిలో నడవకండి లేదా వాహనాలు నడపకండి.",
            stepsEn = listOf(
                "Disconnect main electricity and gas if safe before water enters.",
                "Move to upper floors or roof with drinking water, flashlight, and phone.",
                "Avoid downed power lines and metal poles in standing water.",
                "Boil or chlorinate water before drinking; floodwater carries pathogens."
            ),
            stepsTe = listOf(
                "నీరు ఇంట్లోకి రాకముందే మెయిన్ కరెంట్ మరియు గ్యాస్ ఆఫ్ చేయండి.",
                "తాగునీరు, టార్చ్ మరియు ఫోన్‌తో పై అంతస్తుకు వెళ్లండి.",
                "పడిపోయిన విద్యుత్ తీగలకు దూరంగా ఉండండి.",
                "వరద నీటిని మరిగించి లేదా శుద్ధి చేసి మాత్రమే తాగండి."
            ),
            citationTitle = "NDMA Flood Preparedness Manual",
            citationSection = "Section 2.1 • Urban & Riverine Floods",
            triage = TriageLevel.CRITICAL_SOS,
            suggestedBroadcastEn = "FLOOD SOS: Rising water at location, moving to high ground. Need boat/rescue.",
            followUpsEn = listOf("How to purify flood water?", "Check my GPS & nearby shelters", "What if someone is electrocuted?"),
            followUpsTe = listOf("నీటిని శుద్ధి చేయడం ఎలా?", "దగ్గరలో ఉన్న షెల్టర్లు చూపించు", "కరెంట్ షాక్ తగిలితే ఏమి చేయాలి?")
        ),
        KnowledgeEntry(
            id = "earthquake",
            keywords = listOf("earthquake", "quake", "tremor", "debris", "trapped", "collapsed", "building", "భూకంపం", "శిథిలాలు"),
            titleEn = "Earthquake & Trapped-in-Debris Survival",
            titleTe = "భూకంపం మరియు శిథిలాల కింద చిక్కుకున్నప్పుడు తీసుకోవలసిన జాగ్రత్తలు",
            summaryEn = "If indoors during shaking: DROP, COVER, and HOLD ON under sturdy furniture away from glass. If trapped under debris, conserve oxygen and tap on pipes/walls instead of shouting.",
            summaryTe = "భూకంపం వచ్చినప్పుడు గట్టి బల్ల కిందకు వెళ్లి తలను కాపాడుకోండి. శిథిలాల కింద చిక్కుకుంటే అరవకుండా పైపులు లేదా గోడలపై శబ్దం చేయండి.",
            stepsEn = listOf(
                "Cover mouth and nose with cloth to block concrete dust.",
                "Do NOT light matches or lighters (possible gas leaks).",
                "Tap rhythmically on metal pipes or use a whistle; enable SOS mesh beacon.",
                "Expect aftershocks—stay clear of damaged walls and facades."
            ),
            stepsTe = listOf(
                "దుమ్ము లోపలికి వెళ్లకుండా ముక్కు, నోటికి గుడ్డ కట్టుకోండి.",
                "గ్యాస్ లీక్ ఉండవచ్చు కాబట్టి అగ్గిపుల్లలు వెలిగించకండి.",
                "లోహపు పైపులపై తడుతూ శబ్దం చేయండి మరియు SOS మెష్ సిగ్నల్ ఆన్ చేయండి.",
                "ప్రకంపనల (Aftershocks) పట్ల అప్రమత్తంగా ఉండండి."
            ),
            citationTitle = "NDMA Earthquake Response Guide",
            citationSection = "Section 3.4 • Structural Collapse",
            triage = TriageLevel.CRITICAL_SOS,
            suggestedBroadcastEn = "TRAPPED SOS: Structural collapse / debris. Need extrication team.",
            followUpsEn = listOf("Activate Critical SOS beacon", "First aid for crush injury", "Mesh radio battery tips"),
            followUpsTe = listOf("SOS సిగ్నల్ పంపండి", "గాయాలకు ప్రథమ చికిత్స", "బ్యాటరీ సేవ్ చేయడం ఎలా?")
        ),
        KnowledgeEntry(
            id = "bleeding",
            keywords = listOf("bleed", "bleeding", "blood", "wound", "cut", "tourniquet", "trauma", "injury", "రక్తస్రావం", "గాయం"),
            titleEn = "Severe Bleeding Control (Educational First Aid)",
            titleTe = "తీవ్రమైన రక్తస్రావం నియంత్రణ (ప్రథమ చికిత్స)",
            summaryEn = "Apply firm, continuous direct pressure over the wound using clean cloth or sterile gauze. Educational guidance only—seek trained medical responders immediately.",
            summaryTe = "శుభ్రమైన గుడ్డ లేదా గాజ్‌తో గాయంపై గట్టిగా నొక్కి పట్టండి. ఇది ప్రాథమిక సమాచారం మాత్రమే—వెంటనే వైద్య సహాయం కోరండి.",
            stepsEn = listOf(
                "Press directly on the wound with both hands using clean cloth/gauze.",
                "Do not remove soaked dressings—add more layers on top and keep pressing.",
                "If life-threatening limb bleeding won't stop, apply a tourniquet 5–7 cm above the wound.",
                "Keep the person warm and lying flat; broadcast HIGH MEDICAL alert."
            ),
            stepsTe = listOf(
                "శుభ్రమైన గుడ్డతో గాయంపై నిరంతరం గట్టిగా నొక్కి ఉంచండి.",
                "తడిసిన గుడ్డను తీయకుండా దాని పైనే మరో గుడ్డ వేసి నొక్కండి.",
                "కాలు లేదా చేతి నుండి రక్తం ఆగకపోతే గాయానికి పైన గట్టిగా కట్టు (Tourniquet) కట్టండి.",
                "బాధితుడిని పడుకోబెట్టి వెచ్చగా ఉంచండి మరియు మెడికల్ అలర్ట్ పంపండి."
            ),
            citationTitle = "WHO Basic Emergency Care",
            citationSection = "Module 2 • Hemorrhage Control",
            triage = TriageLevel.HIGH_MEDICAL,
            suggestedBroadcastEn = "MEDICAL ALERT: Severe bleeding trauma. Need bandages/tourniquet and paramedic.",
            followUpsEn = listOf("Broadcast Medical Alert", "CPR steps for unresponsive person", "How to treat shock?"),
            followUpsTe = listOf("మెడికల్ అలర్ట్ పంపండి", "CPR ఎలా చేయాలి?", "షాక్ తగిలితే ఏమి చేయాలి?")
        ),
        KnowledgeEntry(
            id = "cpr",
            keywords = listOf("cpr", "breathing", "breath", "unconscious", "heart", "pulse", "faint", "శ్వాస", "స్పృహ"),
            titleEn = "Unresponsive Person & Hands-Only CPR",
            titleTe = "స్పృహ కోల్పోయిన వారికి CPR ప్రథమ చికిత్స",
            summaryEn = "Check responsiveness and normal breathing for 10 seconds. If not breathing normally, start hard, fast chest compressions in the center of the chest (100–120/min).",
            summaryTe = "10 సెకన్ల పాటు శ్వాస ఉందో లేదో చూడండి. శ్వాస లేకపోతే ఛాతీ మధ్యభాగంలో నిమిషానికి 100-120 సార్లు గట్టిగా నొక్కండి.",
            stepsEn = listOf(
                "Ensure the area is safe from electrical, flood, or debris hazards.",
                "Tap shoulders and shout; check chest rise for up to 10 seconds.",
                "Push hard and fast (5 cm deep) at center of chest; allow full recoil.",
                "Broadcast HIGH MEDICAL SOS so nearby medical teams can locate you."
            ),
            stepsTe = listOf(
                "చుట్టుపక్కల ప్రమాదం లేదని నిర్ధారించుకోండి.",
                "భుజంపై తట్టి పిలవండి; 10 సెకన్లు శ్వాసను గమనించండి.",
                "ఛాతీ మధ్యలో వేగంగా మరియు గట్టిగా (5 సెం.మీ లోతు) నొక్కండి.",
                "దగ్గరలోని వైద్య బృందం కోసం HIGH MEDICAL SOS పంపండి."
            ),
            citationTitle = "Red Cross / WHO Resuscitation Protocol",
            citationSection = "Adult BLS • Hands-Only CPR",
            triage = TriageLevel.HIGH_MEDICAL,
            suggestedBroadcastEn = "MEDICAL CRITICAL: Unresponsive person, CPR in progress. Need AED/paramedic.",
            followUpsEn = listOf("Broadcast Medical Alert", "Severe bleeding first aid", "Recovery position steps"),
            followUpsTe = listOf("మెడికల్ అలర్ట్ పంపండి", "రక్తస్రావం చికిత్స", "రికవరీ పొజిషన్ ఎలా?")
        ),
        KnowledgeEntry(
            id = "cyclone",
            keywords = listOf("cyclone", "hurricane", "storm", "wind", "tsunami", "surge", "coastal", "తుఫాను", "సునామీ"),
            titleEn = "Cyclone, High Wind & Tsunami Safety",
            titleTe = "తుఫాను మరియు సునామీ రక్షణ సూచనలు",
            summaryEn = "Evacuate low-lying coastal zones before storm surge arrives. During the calm 'eye' of a cyclone, do NOT go outside—violent winds resume from the opposite direction.",
            summaryTe = "తుఫాను లేదా సునామీ హెచ్చరిక ఉంటే తీర ప్రాంతాల నుండి సురక్షిత షెల్టర్లకు వెళ్లండి. తుఫాను మధ్యలో గాలి తగ్గినా బయటకు రాకండి.",
            stepsEn = listOf(
                "Stay in an interior room away from windows and glass doors.",
                "For tsunami signs (strong coastal quake or sudden sea withdrawal), run inland/uphill immediately.",
                "Keep emergency go-bag, ID, medications, and power bank sealed in waterproof bags.",
                "Use Offline Map to locate verified cyclone shelters."
            ),
            stepsTe = listOf(
                "కిటికీలు, అద్దాలకు దూరంగా ఇంటి లోపలి గదిలో ఉండండి.",
                "సముద్రం వెనక్కి తగ్గినా లేదా పెద్ద భూకంపం వచ్చినా వెంటనే ఎత్తైన ప్రాంతానికి పరుగెత్తండి.",
                "అవసరమైన మందులు, ఐడీ, పవర్ బ్యాంక్ వాటర్‌ప్రూఫ్ బ్యాగ్‌లో ఉంచండి.",
                "దగ్గరలోని షెల్టర్ కోసం ఆఫ్‌లైన్ మ్యాప్ చూడండి."
            ),
            citationTitle = "IMD & NDMA Cyclone Guidelines",
            citationSection = "Coastal Surge & Evacuation §4.2",
            triage = TriageLevel.SUPPLIES,
            suggestedBroadcastEn = "CYCLONE SHELTER: Seeking verified cyclone shelter & potable water.",
            followUpsEn = listOf("Open Offline Shelter Map", "How to purify water?", "Check disaster risk zones"),
            followUpsTe = listOf("షెల్టర్ మ్యాప్ చూపించు", "నీటిని శుద్ధి చేయడం ఎలా?", "ప్రమాదకర ప్రాంతాలు చూడండి")
        ),
        KnowledgeEntry(
            id = "water_purify",
            keywords = listOf("purify", "drink", "potable", "boil", "chlorine", "filter", "thirst", "తాగునీరు", "శుద్ధి"),
            titleEn = "Emergency Water Purification",
            titleTe = "అత్యవసర పరిస్థితుల్లో తాగునీటి శుద్ధి",
            summaryEn = "Filter cloudy water through clean cloth first, then bring to a rolling boil for at least 1 minute (3 minutes at high altitude) to kill bacteria, viruses, and parasites.",
            summaryTe = "మురికి నీటిని శుభ్రమైన గుడ్డతో వడకట్టి, కనీసం 1 నిమిషం పాటు బాగా మరిగించండి.",
            stepsEn = listOf(
                "Let muddy water settle and pour through a clean cotton cloth.",
                "Boil vigorously for 1 full minute and let cool in a covered clean vessel.",
                "If boiling is impossible, use unscented household chlorine bleach (2 drops per liter, wait 30 min).",
                "Never drink floodwater mixed with fuel, sewage, or chemical odors."
            ),
            stepsTe = listOf(
                "మట్టి నీటిని శుభ్రమైన గుడ్డతో వడపోయండి.",
                "నీటిని కనీసం 1 నిమిషం బాగా మరిగించి, మూత పెట్టి చల్లార్చండి.",
                "మరిగించడం వీలుకాకపోతే లీటరు నీటికి 2 చుక్కల క్లోరిన్/బ్లీచ్ కలిపి 30 నిమిషాలు ఆగండి.",
                "రసాయనాలు లేదా మురుగు కలిసిన నీటిని అస్సలు తాగకండి."
            ),
            citationTitle = "WHO Emergency Water & Sanitation",
            citationSection = "Household Treatment §1.3",
            triage = TriageLevel.SUPPLIES,
            suggestedBroadcastEn = "SUPPLIES: Need clean drinking water and purification tablets.",
            followUpsEn = listOf("Request Water via Mesh", "Flood safety checklist", "Find nearest shelter"),
            followUpsTe = listOf("మంచి నీటి కోసం మెసేజ్ పంపండి", "వరద జాగ్రత్తలు", "దగ్గరలో ఉన్న షెల్టర్")
        ),
        KnowledgeEntry(
            id = "mesh_radio",
            keywords = listOf("mesh", "bluetooth", "ble", "offline", "relay", "battery", "hop", "signal", "network", "మెష్", "బ్లూటూత్"),
            titleEn = "Disaster Mesh Radio & Battery Optimization",
            titleTe = "ఆఫ్‌లైన్ మెష్ నెట్‌వర్క్ మరియు బ్యాటరీ పొదుపు",
            summaryEn = "Disaster Mesh uses real Bluetooth Low Energy (BLE) GATT store-and-forward packets. Keep Eco Mode ON for multi-hour standby; switch to Continuous mode only during active SOS or rescue coordination.",
            summaryTe = "డిజాస్టర్ మెష్ బ్లూటూత్ (BLE) ద్వారా ఇంటర్నెట్ లేకుండా పనిచేస్తుంది. బ్యాటరీ ఆదా చేయడానికి Eco Mode వాడండి.",
            stepsEn = listOf(
                "Keep Bluetooth & Location ON so BLE scanning and advertising can discover peers.",
                "Critical SOS packets get TTL=7 hops and 72-hour relay priority.",
                "Use a shared Family Circle passphrase in Mesh settings for AES-256-GCM encrypted messages.",
                "Enable Eco Duty-Cycle when battery drops below 20%."
            ),
            stepsTe = listOf(
                "సమీప పరికరాలను గుర్తించడానికి బ్లూటూత్ మరియు లొకేషన్ ఆన్‌లో ఉంచండి.",
                "Critical SOS సందేశాలకు గరిష్టంగా 7 హాప్స్ (hops) ప్రాధాన్యత ఉంటుంది.",
                "కుటుంబ సభ్యుల ప్రైవేట్ మెసేజ్‌ల కోసం Circle Passphrase వాడండి.",
                "బ్యాటరీ 20% కంటే తక్కువ ఉంటే Eco Mode ఆన్ చేయండి."
            ),
            citationTitle = "Disaster Mesh Architecture Spec",
            citationSection = "BLE GATT Store-and-Forward v2",
            triage = null,
            suggestedBroadcastEn = null,
            followUpsEn = listOf("Check my live mesh status", "How does multi-hop relay work?", "Open Nearby Radar"),
            followUpsTe = listOf("నా మెష్ స్టేటస్ చూపించు", "మల్టీ-హాప్ రిలే ఎలా పనిచేస్తుంది?", "దగ్గరలోని పరికరాలు")
        )
    )

    fun buildWelcomeMessage(language: AiLanguage, state: RuntimeState): AiChatMessage {
        val isTe = language == AiLanguage.TELUGU
        val gpsText = state.gpsCoords ?: if (isTe) "GPS ఇంకా లాక్ కాలేదు" else "Waiting for GPS fix"
        return AiChatMessage(
            id = "welcome_${System.currentTimeMillis()}",
            isUser = false,
            text = if (isTe) {
                "నమస్కారం! నేను డిజాస్టర్ మెష్ ఆఫ్‌లైన్ AI అసిస్టెంట్. ఇంటర్నెట్ లేకపోయినా స్థానిక జ్ఞానభాండారం మరియు మీ లైవ్ GPS/మెష్ డేటా ఆధారంగా సహాయం చేస్తాను. (ప్రస్తుత GPS: $gpsText, సమీప పరికరాలు: ${state.peers.size})"
            } else {
                "I am the Disaster Mesh Offline AI Agent. I operate 100% on-device using a verified emergency knowledge base and your live device telemetry (GPS: $gpsText • BLE Peers: ${state.peers.size} • Stored Packets: ${state.packets.size}). Ask any emergency, first-aid, or evacuation question."
            },
            steps = if (isTe) {
                listOf("వరదలు, భూకంపం, తుఫాను లేదా ప్రథమ చికిత్స గురించి అడగండి", "వాయిస్ బటన్ నొక్కి మాట్లాడండి లేదా కింది ప్రశ్నలను ఎంచుకోండి")
            } else {
                listOf(
                    "Ask about floods, earthquakes, cyclones, bleeding, CPR, or water purification",
                    "Ask \"Check my live status\" for a real-time GPS & mesh telemetry briefing"
                )
            },
            citations = listOf(
                AiCitation("On-Device Emergency Knowledge Base", "Offline Local Engine • Zero Cloud", 100)
            ),
            followUps = if (isTe) {
                listOf("వరద నీరు పెరుగుతోంది, ఏం చేయాలి?", "తీవ్ర రక్తస్రావం ప్రథమ చికిత్స", "నా లైవ్ మెష్ స్టేటస్ చెప్పు")
            } else {
                listOf("Floodwater is rising, what do I do?", "Severe bleeding first aid", "Check my live status", "How to purify water?")
            },
            language = language
        )
    }

    fun answer(query: String, state: RuntimeState, language: AiLanguage): AiChatMessage {
        val q = query.trim().lowercase()
        val isTe = language == AiLanguage.TELUGU

        // 1. Live telemetry query check
        if (q.contains("status") || q.contains("my gps") || q.contains("live") || q.contains("battery") ||
            q.contains("స్టేటస్") || q.contains("బ్యాటరీ")
        ) {
            val gpsLine = state.gpsCoords ?: if (isTe) "GPS లాక్ కాలేదు" else "No GPS lock yet"
            val bleLine = if (state.isBluetoothOn && state.hasBlePermissions) {
                if (isTe) "బ్లూటూత్ ఆన్ (${state.peers.size} పరికరాలు)" else "BLE Active (${state.peers.size} peers in range)"
            } else {
                if (isTe) "బ్లూటూత్ ఆఫ్ / అనుమతి లేదు" else "BLE Off or missing permissions"
            }
            val sosLine = if (state.sosActive) "ACTIVE CRITICAL SOS" else "Standby"
            return AiChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                text = if (isTe) {
                    "లైవ్ డివైజ్ మరియు మెష్ టెలిమెట్రీ: GPS: $gpsLine | రేడియో: $bleLine | SOS: $sosLine | స్టోర్ చేసిన ప్యాకెట్లు: ${state.packets.size} | బ్యాటరీ: ${state.batteryPercent}%."
                } else {
                    "Live Telemetry Briefing: Your SOS state is $sosLine. GPS location: $gpsLine. Radio status: $bleLine. Local SQLite queue holds ${state.packets.size} packets (${state.stats.waitingToRelay} eligible for relay). Device battery: ${state.batteryPercent}% (${if (state.ecoMode) "Eco Duty-Cycle" else "Continuous Scan"})."
                },
                steps = listOf(
                    if (isTe) "GPS: $gpsLine" else "GPS Coordinates: $gpsLine",
                    if (isTe) "నెట్‌వర్క్: $bleLine" else "Mesh Radio: $bleLine",
                    if (isTe) "ప్యాకెట్లు: ${state.packets.size} (${state.criticalIncomingCount} అత్యవసర)" else "Queue: ${state.packets.size} packets (${state.criticalIncomingCount} critical/medical)"
                ),
                citations = listOf(
                    AiCitation("Live Device Telemetry", "LocationProvider + GattMeshTransport", 100),
                    AiCitation("SQLite Mesh Queue", "Local Packet Store", 100)
                ),
                followUps = if (isTe) {
                    listOf("వరద జాగ్రత్తలు", "బ్యాటరీ పొదుపు ఎలా?", "షెల్టర్లు చూపించు")
                } else {
                    listOf("Mesh radio battery tips", "Flood safety protocol", "Severe bleeding first aid")
                },
                language = language
            )
        }

        // 2. Score knowledge base entries by keyword + token overlap
        val tokens = q.split(Regex("[\\s,?.!]+")).filter { it.length >= 2 }
        var bestEntry: KnowledgeEntry? = null
        var bestScore = 0

        for (entry in knowledgeBase) {
            var score = 0
            for (kw in entry.keywords) {
                if (q.contains(kw)) score += 10
                for (tok in tokens) {
                    if (kw.contains(tok) || tok.contains(kw)) score += 3
                }
            }
            if (score > bestScore) {
                bestScore = score
                bestEntry = entry
            }
        }

        if (bestEntry != null && bestScore >= 6) {
            val confidence = (68 + (bestScore.coerceAtMost(30))).coerceAtMost(98)
            val gpsNote = if (state.gpsCoords != null) {
                if (isTe) "\n\nమీ ప్రస్తుత GPS: ${state.gpsCoords}" else "\n\nContext: Your current GPS is ${state.gpsCoords} (${state.peers.size} BLE peers nearby)."
            } else ""

            return AiChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                text = (if (isTe) bestEntry.summaryTe else bestEntry.summaryEn) + gpsNote,
                steps = if (isTe) bestEntry.stepsTe else bestEntry.stepsEn,
                citations = listOf(
                    AiCitation(bestEntry.citationTitle, bestEntry.citationSection, confidence),
                    AiCitation("On-Device Offline AI", "Local Knowledge Graph", 100)
                ),
                detectedTriage = bestEntry.triage,
                suggestedBroadcast = bestEntry.suggestedBroadcastEn,
                followUps = if (isTe) bestEntry.followUpsTe else bestEntry.followUpsEn,
                language = language
            )
        }

        // 3. Honest fallback when query is outside local knowledge base
        return AiChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = false,
            text = if (isTe) {
                "మీ ప్రశ్నకు నా ఆఫ్‌లైన్ ఎమర్జెన్సీ నాలెడ్జ్ బేస్‌లో నేరుగా సమాధానం దొరకలేదు. అత్యవసర పరిస్థితి అయితే వెంటనే SOS పంపండి లేదా వరదలు, భూకంపం, తుఫాను, రక్తస్రావం, CPR, నీటి శుద్ధి గురించి అడగండి."
            } else {
                "I am running in 100% Offline Mode without cloud search, and your query did not match a verified entry in my local emergency knowledge base. If this is an active emergency, use the SOS tab immediately. Otherwise, ask about Floods, Earthquakes, Cyclones, Tsunamis, Bleeding, CPR, Water Purification, or your Live Status."
            },
            steps = if (isTe) {
                listOf("SOS ట్యాబ్ ద్వారా సమీప పరికరాలకు అలర్ట్ పంపండి", "కింది అంశాలలో ఒకదాన్ని ఎంచుకోండి")
            } else {
                listOf(
                    "Try one of the verified offline topics below",
                    "Use the Map tab to check nearby shelters and hospitals"
                )
            },
            citations = listOf(
                AiCitation("Offline Safety Guardrail", "Local KB • No Unverified Hallucination", 100)
            ),
            followUps = if (isTe) {
                listOf("వరద జాగ్రత్తలు", "రక్తస్రావం చికిత్స", "నా లైవ్ మెష్ స్టేటస్ చెప్పు")
            } else {
                listOf("Floodwater is rising", "Severe bleeding first aid", "Check my live status", "How to purify water?")
            },
            language = language
        )
    }
}
