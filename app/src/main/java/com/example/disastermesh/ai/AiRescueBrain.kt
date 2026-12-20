package com.example.disastermesh.ai

import com.example.disastermesh.model.AiAssistantRole
import com.example.disastermesh.model.AiChatMessage
import com.example.disastermesh.model.AiCitation
import com.example.disastermesh.model.AiLanguage
import com.example.disastermesh.model.AiMode
import com.example.disastermesh.model.RuntimeState
import com.example.disastermesh.model.TriageLevel
import java.util.UUID

/**
 * Module 2, 3, 4 & 5: Centralized DISASTER MESH – AI RESCUE BRAIN.
 * Integrates:
 * - Personal AI Survival Assistant (EN / TE / HI, multi-turn context, solo & no-internet guidance)
 * - AI Network Assistant (real BLE + Wi-Fi Direct diagnostics, never invents peers)
 * - Rescue Brain Telemetry Analyzer (SOS, shelters, resources, family, risk zones)
 * - Honest Online / Offline / Hybrid mode handling
 */
object AiRescueBrain {

    private var lastTopicId: String? = null

    private data class TopicEntry(
        val id: String,
        val keywords: List<String>,
        val shortEn: String,
        val shortTe: String,
        val shortHi: String,
        val detailEn: String,
        val detailTe: String,
        val detailHi: String,
        val stepsEn: List<String>,
        val stepsTe: List<String>,
        val stepsHi: List<String>,
        val soloTipEn: String,
        val soloTipTe: String,
        val soloTipHi: String,
        val citationTitle: String,
        val citationSection: String,
        val triage: TriageLevel? = null,
        val suggestedBroadcastEn: String? = null,
        val followUpsEn: List<String>,
        val followUpsTe: List<String>,
        val followUpsHi: List<String>
    )

    private val topics: List<TopicEntry> = listOf(
        TopicEntry(
            id = "flood",
            keywords = listOf("flood", "water", "rising", "submerged", "drown", "rain", "varada", "వరద", "నీరు", "बाढ़", "पानी"),
            shortEn = "Move immediately to the highest ground or upper floor. Never walk, swim, or drive through moving floodwater—15 cm of fast water can knock you down.",
            shortTe = "వెంటనే ఎత్తైన ప్రదేశానికి లేదా పై అంతస్తుకు వెళ్లండి. ప్రవహిస్తున్న వరద నీటిలో నడవకండి లేదా వాహనాలు నడపకండి.",
            shortHi = "तुरंत ऊंचे स्थान या ऊपरी मंजिल पर जाएं। बहते बाढ़ के पानी में कभी न चलें, तैरें या वाहन न चलाएं।",
            detailEn = "Detailed Flood Survival Protocol: Disconnect main electricity and gas before water enters. Seal important documents and phone in a waterproof pouch. Avoid downed power lines and metal poles in standing water. Boil or chlorinate all drinking water, and broadcast an SOS mesh beacon if water blocks your exit.",
            detailTe = "వివరమైన వరద రక్షణ చర్యలు: నీరు రాకముందే మెయిన్ కరెంట్, గ్యాస్ ఆఫ్ చేయండి. ముఖ్య పత్రాలు, ఫోన్ వాటర్‌ప్రూఫ్ బ్యాగ్‌లో ఉంచండి. విద్యుత్ స్తంభాలకు దూరంగా ఉండండి. తాగునీటిని మరిగించి మాత్రమే తాగండి.",
            detailHi = "विस्तृत बाढ़ सुरक्षा प्रोटोकॉल: पानी घुसने से पहले मुख्य बिजली और गैस बंद करें। फोन और जरूरी दस्तावेज वाटरप्रूफ बैग में रखें। बिजली के खंभों और टूटे तारों से दूर रहें। पीने का पानी उबालकर ही इस्तेमाल करें।",
            stepsEn = listOf(
                "Turn off main electrical breaker and gas valve if safe.",
                "Move to roof or upper floor with drinking water, flashlight, and phone.",
                "Stay clear of downed power lines, drains, and fast currents.",
                "Enable Critical SOS on the SOS tab if trapped by rising water."
            ),
            stepsTe = listOf(
                "సురక్షితంగా ఉంటే మెయిన్ కరెంట్ మరియు గ్యాస్ ఆఫ్ చేయండి.",
                "తాగునీరు, టార్చ్, ఫోన్‌తో పై అంతస్తుకు వెళ్లండి.",
                "విద్యుత్ తీగలు, డ్రైనేజీలకు దూరంగా ఉండండి.",
                "నీటిలో చిక్కుకుంటే SOS ట్యాబ్‌లో Critical SOS ఆన్ చేయండి."
            ),
            stepsHi = listOf(
                "सुरक्षित हो तो मुख्य बिजली और गैस बंद कर दें।",
                "पीने का पानी, टॉर्च और फोन लेकर छत या ऊपरी मंजिल पर जाएं।",
                "टूटे बिजली के तारों और तेज बहाव से दूर रहें।",
                "फंसने पर SOS टैब में Critical SOS चालू करें।"
            ),
            soloTipEn = "If you are alone during a flood: stay on the highest interior floor, tie a bright cloth outside a window for rescuers, conserve phone battery (enable Low-Battery Mode), and trigger SOS mesh broadcast every 2 minutes.",
            soloTipTe = "మీరు ఒంటరిగా ఉంటే: పై అంతస్తులో ఉండి కిటికీ వద్ద రంగు గుడ్డ కట్టండి, బ్యాటరీ సేవ్ మోడ్ ఆన్ చేయండి, SOS మెష్ సిగ్నల్ పంపండి.",
            soloTipHi = "यदि आप अकेले हैं: ऊपरी मंजिल पर रहें, खिड़की के बाहर चमकीला कपड़ा बांधें, बैटरी सेविंग मोड चालू करें और SOS मेश सिग्नल भेजें।",
            citationTitle = "NDMA Flood Preparedness Manual",
            citationSection = "Section 2.1 • Urban & Riverine Floods",
            triage = TriageLevel.CRITICAL_SOS,
            suggestedBroadcastEn = "FLOOD SOS: Rising water at location, sheltering on upper floor. Need rescue.",
            followUpsEn = listOf("Explain in detail", "What if I am alone?", "I have no internet", "How to purify water?"),
            followUpsTe = listOf("వివరంగా చెప్పు", "నేను ఒంటరిగా ఉంటే ఏం చేయాలి?", "ఇంటర్నెట్ లేదు"),
            followUpsHi = listOf("विस्तार से बताएं", "अगर मैं अकेला हूँ तो?", "इंटरनेट नहीं है")
        ),
        TopicEntry(
            id = "earthquake",
            keywords = listOf("earthquake", "quake", "tremor", "debris", "trapped", "collapsed", "building", "భూకంపం", "శిథిలాలు", "भूकंप", "मलबा"),
            shortEn = "DROP, COVER, and HOLD ON under sturdy furniture away from glass. If trapped under debris, cover your mouth and tap on pipes/walls instead of shouting.",
            shortTe = "గట్టి బల్ల కిందకు వెళ్లి తలను కాపాడుకోండి. శిథిలాల కింద చిక్కుకుంటే అరవకుండా పైపులు లేదా గోడలపై తట్టండి.",
            shortHi = "मजबूत मेज के नीचे झुकें, सिर ढकें और पकड़कर रखें। मलबे में फंसे होने पर चिल्लाने के बजाय पाइप या दीवार पर थपथपाएं।",
            detailEn = "Detailed Earthquake & Trapped Protocol: Do NOT run outside during shaking or use elevators. If trapped, conserve oxygen—cover nose/mouth with cloth against concrete dust, never light matches (gas leaks), tap rhythmically 3 times on metal pipes, and keep BLE SOS active.",
            detailTe = "వివరమైన భూకంప రక్షణ: ప్రకంపనల సమయంలో లిఫ్ట్ వాడకండి. శిథిలాల్లో చిక్కుకుంటే దుమ్ము రాకుండా ముక్కుకు గుడ్డ కట్టుకోండి, అగ్గిపుల్లలు వెలిగించకండి, పైపులపై తట్టండి.",
            detailHi = "विस्तृत भूकंप प्रोटोकॉल: झटकों के दौरान लिफ्ट का उपयोग न करें। मलबे में दबने पर धूल से बचने के लिए कपड़े से नाक-मुंह ढकें, माचिस न जलाएं, पाइप पर लगातार थपथपाएं और SOS चालू रखें।",
            stepsEn = listOf(
                "Drop to hands and knees; cover head/neck under sturdy table.",
                "Stay away from windows, heavy shelves, and exterior walls.",
                "If trapped: cover mouth with cloth, do NOT light flames.",
                "Tap on pipes/walls and activate Critical SOS mesh beacon."
            ),
            stepsTe = listOf(
                "మోకాళ్లపై కూర్చుని తల, మెడను కాపాడుకోండి.",
                "కిటికీలు, అద్దాలకు దూరంగా ఉండండి.",
                "చిక్కుకుంటే ముక్కుకు గుడ్డ కట్టుకుని అగ్గిపుల్లలు వెలిగించకండి.",
                "పైపులపై తడుతూ SOS మెష్ సిగ్నల్ ఆన్ చేయండి."
            ),
            stepsHi = listOf(
                "घुटनों के बल बैठें और मजबूत मेज के नीचे सिर-गर्दन ढकें।",
                "खिड़कियों और भारी अलमारियों से दूर रहें।",
                "फंसने पर मुंह कपड़े से ढकें और आग न जलाएं।",
                "पाइप थपथपाएं और Critical SOS बीकन चालू करें।"
            ),
            soloTipEn = "If trapped alone: keep your phone screen dim and Low-Battery Mode ON; BLE SOS packets continue broadcasting in background. Whistle or tap every few minutes when you hear movement.",
            soloTipTe = "ఒంటరిగా చిక్కుకుంటే: ఫోన్ స్క్రీన్ బ్రైట్‌నెస్ తగ్గించి బ్యాటరీ ఆదా చేయండి; BLE SOS బ్యాక్‌గ్రౌండ్‌లో పనిచేస్తుంది.",
            soloTipHi = "अकेले फंसे होने पर: फोन की ब्राइटनेस कम रखें और बैटरी सेवर चालू करें; BLE SOS बैकग्राउंड में चलता रहेगा।",
            citationTitle = "NDMA Earthquake Response Guide",
            citationSection = "Section 3.4 • Structural Collapse",
            triage = TriageLevel.CRITICAL_SOS,
            suggestedBroadcastEn = "TRAPPED SOS: Structural collapse / debris. Need extrication team.",
            followUpsEn = listOf("Explain in detail", "What if I am alone?", "I have no internet"),
            followUpsTe = listOf("వివరంగా చెప్పు", "నేను ఒంటరిగా ఉంటే?", "ఇంటర్నెట్ లేదు"),
            followUpsHi = listOf("विस्तार से बताएं", "अगर मैं अकेला हूँ?", "इंटरनेट नहीं है")
        ),
        TopicEntry(
            id = "bleeding",
            keywords = listOf("bleed", "bleeding", "blood", "wound", "cut", "tourniquet", "trauma", "injury", "రక్తస్రావం", "గాయం", "खून", "चोट"),
            shortEn = "Apply firm, continuous direct pressure on the wound using clean cloth or sterile gauze. Educational guidance only—seek medical responders immediately.",
            shortTe = "శుభ్రమైన గుడ్డతో గాయంపై గట్టిగా నొక్కి పట్టండి. వెంటనే వైద్య సహాయం కోరండి.",
            shortHi = "साफ कपड़े या पट्टी से घाव पर लगातार मजबूत दबाव डालें। तुरंत चिकित्सा सहायता लें।",
            detailEn = "Detailed Hemorrhage Control: Press directly with both hands. Never remove blood-soaked cloth—stack fresh cloth on top. For severe limb bleeding that won't stop, place a tourniquet 5–7 cm above the wound (not over a joint) and note the time.",
            detailTe = "వివరమైన రక్తస్రావం నియంత్రణ: తడిసిన గుడ్డను తీయకుండా దాని పైనే మరో గుడ్డ వేసి నొక్కండి. కాలు/చేతి నుండి రక్తం ఆగకపోతే గాయానికి 5 సెం.మీ పైన టోర్నిక్వెట్ కట్టండి.",
            detailHi = "विस्तृत रक्तस्राव नियंत्रण: दोनों हाथों से सीधा दबाव डालें। भीगा कपड़ा न हटाएं, ऊपर और कपड़ा रखें। यदि हाथ/पैर से खून न रुके तो घाव से 5-7 सेमी ऊपर टूर्निकेट बांधें और समय नोट करें।",
            stepsEn = listOf(
                "Press firmly over the wound with clean cloth/gauze.",
                "Do not remove soaked layers—add more cloth on top.",
                "If limb bleeding is life-threatening, apply tourniquet 5–7 cm above wound.",
                "Keep victim lying flat & warm; send HIGH MEDICAL alert."
            ),
            stepsTe = listOf(
                "శుభ్రమైన గుడ్డతో గాయంపై గట్టిగా నొక్కండి.",
                "తడిసిన గుడ్డ తీయకుండా పైనే మరో గుడ్డ వేయండి.",
                "రక్తం ఆగకపోతే గాయానికి పైన టోర్నిక్వెట్ కట్టండి.",
                "HIGH MEDICAL అలర్ట్ పంపండి."
            ),
            stepsHi = listOf(
                "साफ कपड़े से घाव पर जोर से दबाएं।",
                "भीगा कपड़ा न हटाएं, ऊपर नया कपड़ा रखें।",
                "खून न रुकने पर घाव के ऊपर टूर्निकेट बांधें।",
                "मरीज को लिटाएं और HIGH MEDICAL अलर्ट भेजें।"
            ),
            soloTipEn = "If you are alone and bleeding: press your own palm/fist firmly onto the wound, elevate the limb if no fracture is suspected, and use Voice SOS or 1-tap SOS.",
            soloTipTe = "ఒంటరిగా ఉంటే: మీ చేతితోనే గాయంపై గట్టిగా నొక్కి పట్టి, SOS బటన్ నొక్కండి.",
            soloTipHi = "अकेले होने पर: खुद के हाथ से घाव को जोर से दबाएं और एक-टैप SOS भेजें।",
            citationTitle = "WHO Basic Emergency Care",
            citationSection = "Module 2 • Hemorrhage Control",
            triage = TriageLevel.HIGH_MEDICAL,
            suggestedBroadcastEn = "MEDICAL ALERT: Severe bleeding trauma. Need bandages/tourniquet and paramedic.",
            followUpsEn = listOf("Explain in detail", "What if I am alone?", "CPR steps"),
            followUpsTe = listOf("వివరంగా చెప్పు", "CPR ఎలా చేయాలి?", "మెడికల్ అలర్ట్ పంపండి"),
            followUpsHi = listOf("विस्तार से बताएं", "CPR कैसे करें?", "मेडिकल अलर्ट भेजें")
        ),
        TopicEntry(
            id = "cpr",
            keywords = listOf("cpr", "breathing", "breath", "unconscious", "heart", "pulse", "faint", "శ్వాస", "స్పృహ", "सांस", "बेहोश"),
            shortEn = "Check responsiveness & breathing for 10 seconds. If not breathing normally, push hard and fast in the center of the chest at 100–120 compressions/minute.",
            shortTe = "10 సెకన్లు శ్వాస చూడండి. శ్వాస లేకపోతే ఛాతీ మధ్యభాగంలో నిమిషానికి 100-120 సార్లు గట్టిగా నొక్కండి.",
            shortHi = "10 सेकंड तक सांस जांचें। सामान्य सांस न होने पर छाती के बीच में 100-120 बार प्रति मिनट की गति से जोर से दबाएं।",
            detailEn = "Detailed Hands-Only CPR: Ensure scene safety first. Place victim flat on a firm surface. Interlock hands on the lower half of the breastbone, push 5 cm deep allowing full chest recoil between compressions. Continue until medical help arrives or person breathes.",
            detailTe = "వివరమైన CPR: బాధితుడిని గట్టి నేలపై పడుకోబెట్టండి. ఛాతీ మధ్యలో రెండు చేతులతో 5 సెం.మీ లోతుకు వేగంగా నొక్కండి.",
            detailHi = "विस्तृत CPR: व्यक्ति को सख्त सतह पर सीधा लिटाएं। छाती के बीच दोनों हाथों को रखकर 5 सेमी गहराई तक दबाएं और हर दबाव के बाद छाती को पूरा ऊपर आने दें।",
            stepsEn = listOf(
                "Verify scene is safe from electricity, water, or debris.",
                "Tap shoulders and shout; check breathing for max 10 seconds.",
                "Push hard & fast (5 cm deep, 100–120/min) at center of chest.",
                "Broadcast HIGH MEDICAL SOS immediately."
            ),
            stepsTe = listOf(
                "చుట్టుపక్కల ప్రమాదం లేదని నిర్ధారించండి.",
                "భుజంపై తట్టి 10 సెకన్లు శ్వాస చూడండి.",
                "ఛాతీ మధ్యలో నిమిషానికి 100-120 సార్లు నొక్కండి.",
                "HIGH MEDICAL SOS పంపండి."
            ),
            stepsHi = listOf(
                "सुनिश्चित करें कि आसपास बिजली या पानी का खतरा न हो।",
                "कंधे थपथपाएं और 10 सेकंड तक सांस देखें।",
                "छाती के बीच में 100-120/मिनट की गति से दबाएं।",
                "तुरंत HIGH MEDICAL SOS भेजें।"
            ),
            soloTipEn = "If you are alone with an unresponsive person: trigger the SOS tab first so your GPS is broadcasting over BLE mesh, then start chest compressions immediately without delay.",
            soloTipTe = "మీరు ఒక్కరే ఉంటే: ముందుగా SOS నొక్కి వెంటనే CPR ప్రారంభించండి.",
            soloTipHi = "यदि आप अकेले हैं: पहले SOS बटन दबाएं ताकि मेश पर अलर्ट जाए, फिर तुरंत CPR शुरू करें।",
            citationTitle = "Red Cross / WHO Resuscitation Protocol",
            citationSection = "Adult BLS • Hands-Only CPR",
            triage = TriageLevel.HIGH_MEDICAL,
            suggestedBroadcastEn = "MEDICAL CRITICAL: Unresponsive person, CPR in progress. Need AED/paramedic.",
            followUpsEn = listOf("Explain in detail", "Severe bleeding first aid", "Check my live status"),
            followUpsTe = listOf("వివరంగా చెప్పు", "రక్తస్రావం చికిత్స"),
            followUpsHi = listOf("विस्तार से बताएं", "खून बहने पर प्राथमिक उपचार")
        ),
        TopicEntry(
            id = "cyclone",
            keywords = listOf("cyclone", "hurricane", "storm", "wind", "tsunami", "surge", "coastal", "తుఫాను", "సునామీ", "तूफान", "चक्रवात", "सुनामी"),
            shortEn = "Evacuate coastal/low-lying zones early. Stay in an interior windowless room. During the calm 'eye' of a cyclone, do NOT go outside—winds reverse violently.",
            shortTe = "తీర ప్రాంతాల నుండి ముందే షెల్టర్లకు వెళ్లండి. తుఫాను మధ్యలో గాలి తగ్గినా బయటకు రాకండి.",
            shortHi = "तटीय इलाकों से पहले ही सुरक्षित शेल्टर में जाएं। चक्रवात की शांत 'आंख' के दौरान बाहर न निकलें—हवा फिर तेज चलती है।",
            detailEn = "Detailed Cyclone & Tsunami Safety: Secure loose outdoor objects, keep go-bag and medications in waterproof bags. If you feel a strong coastal earthquake or see the sea recede suddenly, run inland or to high ground immediately without waiting for an official siren.",
            detailTe = "వివరమైన తుఫాను/సునామీ సూచనలు: మందులు, ఐడీ వాటర్‌ప్రూఫ్ బ్యాగ్‌లో ఉంచండి. సముద్రం వెనక్కి తగ్గితే వెంటనే ఎత్తైన ప్రాంతానికి పరుగెత్తండి.",
            detailHi = "विस्तृत चक्रवात और सुनामी सुरक्षा: दवाइयां और दस्तावेज वाटरप्रूफ बैग में रखें। यदि समुद्र अचानक पीछे हटे या तेज भूकंप आए, तो तुरंत ऊंचे स्थान की ओर भागें।",
            stepsEn = listOf(
                "Move to an interior room away from glass windows.",
                "Never go outside during the temporary calm eye of a storm.",
                "For tsunami signs, move inland/uphill immediately.",
                "Use Offline Map to locate verified cyclone shelters."
            ),
            stepsTe = listOf(
                "కిటికీలకు దూరంగా ఇంటి లోపలి గదిలో ఉండండి.",
                "తుఫాను మధ్యలో గాలి తగ్గినా బయటకు వెళ్లకండి.",
                "సునామీ సంకేతాలు ఉంటే ఎత్తైన ప్రదేశానికి వెళ్లండి.",
                "ఆఫ్‌లైన్ మ్యాప్‌లో షెల్టర్లు చూడండి."
            ),
            stepsHi = listOf(
                "खिड़कियों से दूर घर के अंदरूनी कमरे में रहें।",
                "तूफान के बीच शांति होने पर भी बाहर न जाएं।",
                "सुनामी के संकेत दिखने पर तुरंत ऊंचे स्थान पर जाएं।",
                "ऑफलाइन मैप में सुरक्षित शेल्टर देखें।"
            ),
            soloTipEn = "Alone in a cyclone: stay under a sturdy staircase or interior bathroom, keep shoes on, and use Offline Map + BLE Mesh to locate nearby shelters.",
            soloTipTe = "ఒంటరిగా ఉంటే: మెట్ల కింద లేదా లోపలి గదిలో ఉండి బూట్లు వేసుకోండి.",
            soloTipHi = "अकेले होने पर: सीढ़ियों के नीचे या अंदरूनी कमरे में रहें और जूते पहनकर रखें।",
            citationTitle = "IMD & NDMA Cyclone Guidelines",
            citationSection = "Coastal Surge & Evacuation §4.2",
            triage = TriageLevel.SUPPLIES,
            suggestedBroadcastEn = "CYCLONE SHELTER: Seeking verified cyclone shelter & potable water.",
            followUpsEn = listOf("Explain in detail", "How to purify water?", "I have no internet"),
            followUpsTe = listOf("వివరంగా చెప్పు", "నీటిని శుద్ధి చేయడం ఎలా?"),
            followUpsHi = listOf("विस्तार से बताएं", "पानी शुद्ध कैसे करें?")
        ),
        TopicEntry(
            id = "fire",
            keywords = listOf("fire", "smoke", "burn", "flame", "gas", "cylinder", "మంటలు", "పొగ", "आग", "धुआं"),
            shortEn = "Stay low below smoke, cover nose/mouth with wet cloth, feel doors with the back of your hand before opening, and never use elevators.",
            shortTe = "పొగ కింద వంగి నడవండి, ముక్కుకు తడి గుడ్డ కట్టుకోండి, లిఫ్ట్ అస్సలు వాడకండి.",
            shortHi = "धुएं से बचने के लिए नीचे झुककर चलें, गीले कपड़े से नाक-मुंह ढकें, दरवाजा खोलने से पहले हाथ के पिछले हिस्से से गर्मी जांचें और लिफ्ट न लें।",
            detailEn = "Detailed Fire & Smoke Survival: Toxic smoke rises—crawl close to the floor where air is cleaner. If clothes catch fire: STOP, DROP, and ROLL. If trapped in a room, seal door gaps with wet towels and signal from a window.",
            detailTe = "వివరమైన అగ్నిప్రమాద రక్షణ: పొగ పైకి వెళ్తుంది కాబట్టి నేలపై పాకుతూ బయటకు రండి. బట్టలకు మంటలు అంటుకుంటే ఆగి, పడుకుని దొర్లండి.",
            detailHi = "विस्तृत आग से बचाव: जहरीला धुआं ऊपर उठता है, इसलिए फर्श के पास रेंगकर निकलें। कपड़ों में आग लगने पर रुकें, जमीन पर लेटें और लुढ़कें (Stop, Drop, Roll)।",
            stepsEn = listOf(
                "Crawl low under smoke with a damp cloth over nose/mouth.",
                "Test closed doors with back of hand before opening.",
                "Use stairs only—never elevators.",
                "If clothes catch fire: Stop, Drop, and Roll."
            ),
            stepsTe = listOf(
                "తడి గుడ్డ కట్టుకుని పొగ కింద వంగి నడవండి.",
                "తలుపు వేడిగా ఉందో లేదో చేతి వెనుక భాగంతో చూడండి.",
                "మెట్లు మాత్రమే వాడండి.",
                "మంటలు అంటుకుంటే నేలపై దొర్లండి."
            ),
            stepsHi = listOf(
                "गीले कपड़े से मुंह ढककर धुएं के नीचे झुककर निकलें।",
                "दरवाजे की गर्मी जांचकर ही खोलें।",
                "केवल सीढ़ियों का उपयोग करें।",
                "कपड़ों में आग लगे तो रुकें, लेटें और लुढ़कें।"
            ),
            soloTipEn = "If trapped alone by fire: seal door cracks with wet cloth, stay by an exterior window, and broadcast CRITICAL SOS with your floor/room details.",
            soloTipTe = "ఒంటరిగా చిక్కుకుంటే: తడి గుడ్డతో తలుపు సందులు మూసి కిటికీ వద్ద SOS పంపండి.",
            soloTipHi = "अकेले फंसे होने पर: दरवाजे की दरारें गीले कपड़े से बंद करें और खिड़की के पास से SOS भेजें।",
            citationTitle = "NDMA Fire Safety Protocol",
            citationSection = "Smoke Inhalation & Evacuation",
            triage = TriageLevel.CRITICAL_SOS,
            suggestedBroadcastEn = "FIRE SOS: Trapped by fire/smoke. Need fire rescue.",
            followUpsEn = listOf("Explain in detail", "First aid for burns", "What if I am alone?"),
            followUpsTe = listOf("వివరంగా చెప్పు", "కాలిన గాయాలకు చికిత్స"),
            followUpsHi = listOf("विस्तार से बताएं", "जलने पर प्राथमिक उपचार")
        ),
        TopicEntry(
            id = "water_purify",
            keywords = listOf("purify", "drink", "potable", "boil", "chlorine", "filter", "thirst", "తాగునీరు", "శుద్ధి", "पीने का पानी", "उबालें"),
            shortEn = "Filter cloudy water through clean cloth, then bring to a rolling boil for 1 full minute (3 minutes at high altitude).",
            shortTe = "మురికి నీటిని శుభ్రమైన గుడ్డతో వడకట్టి, కనీసం 1 నిమిషం బాగా మరిగించండి.",
            shortHi = "गंदे पानी को साफ कपड़े से छान लें, फिर कम से कम 1 मिनट तक अच्छी तरह उबालें।",
            detailEn = "Detailed Water Purification: Let sediment settle first. Boil vigorously for 1 minute and cool in a covered clean container. If boiling is impossible, add 2 drops of unscented household chlorine bleach per liter, stir, and wait 30 minutes.",
            detailTe = "వివరమైన నీటి శుద్ధి: మట్టి కిందకు చేరిన తర్వాత వడపోసి మరిగించండి. వీలుకాకపోతే లీటరుకు 2 చుక్కల క్లోరిన్/బ్లీచ్ వేసి 30 నిమిషాలు ఆగండి.",
            detailHi = "विस्तृत जल शुद्धिकरण: पहले मिट्टी बैठने दें, फिर छानकर 1 मिनट उबालें। उबालना संभव न हो तो प्रति लीटर 2 बूंद बिना सुगंध वाला ब्लीच डालकर 30 मिनट प्रतीक्षा करें।",
            stepsEn = listOf(
                "Let mud settle and filter through clean cotton cloth.",
                "Boil vigorously for 1 full minute.",
                "Alternative: 2 drops unscented bleach per liter, wait 30 min.",
                "Never drink water smelling of fuel, sewage, or chemicals."
            ),
            stepsTe = listOf(
                "శుభ్రమైన గుడ్డతో వడపోయండి.",
                "1 నిమిషం బాగా మరిగించండి.",
                "లేదా లీటరుకు 2 చుక్కల బ్లీచ్ కలిపి 30 నిమిషాలు ఆగండి.",
                "రసాయన వాసన ఉన్న నీరు తాగకండి."
            ),
            stepsHi = listOf(
                "साफ सूती कपड़े से पानी छानें।",
                "1 मिनट तक तेज उबालें।",
                "विकल्प: प्रति लीटर 2 बूंद ब्लीच डालकर 30 मिनट रुकें।",
                "रसायन या सीवेज की गंध वाला पानी न पिएं।"
            ),
            soloTipEn = "If alone with low water: ration small sips, avoid salty/dry foods, stay in shade, and broadcast a SUPPLIES request on the mesh.",
            soloTipTe = "నీరు తక్కువగా ఉంటే: నీడలో ఉండి కొద్దికొద్దిగా తాగండి, మెష్‌లో SUPPLIES రిక్వెస్ట్ పంపండి.",
            soloTipHi = "पानी कम हो तो छाया में रहें, थोड़ा-थोड़ा पानी पिएं और मेश पर SUPPLIES अनुरोध भेजें।",
            citationTitle = "WHO Emergency Water & Sanitation",
            citationSection = "Household Treatment §1.3",
            triage = TriageLevel.SUPPLIES,
            suggestedBroadcastEn = "SUPPLIES: Need clean drinking water and purification tablets.",
            followUpsEn = listOf("Explain in detail", "Check my live status"),
            followUpsTe = listOf("వివరంగా చెప్పు", "నా మెష్ స్టేటస్"),
            followUpsHi = listOf("विस्तार से बताएं", "मेरा लाइव स्टेटस")
        ),
        TopicEntry(
            id = "snakebite",
            keywords = listOf("snake", "bite", "venom", "పాము", "కాటు", "सांप", "जहर"),
            shortEn = "Keep the person calm and still; immobilize the bitten limb below heart level. Do NOT cut, suck, or apply ice/tight tourniquet. Rush to hospital for anti-venom.",
            shortTe = "పాము కరిచిన వ్యక్తిని కదలకుండా ప్రశాంతంగా ఉంచండి. గాయాన్ని కోయకండి, నోటితో పీల్చకండి. వెంటనే ఆసుపత్రికి తీసుకెళ్లండి.",
            shortHi = "व्यक्ति को शांत और स्थिर रखें, काटे हुए अंग को हृदय के स्तर से नीचे स्थिर रखें। घाव को काटें या चूसें नहीं, तुरंत अस्पताल ले जाएं।",
            detailEn = "Detailed Snakebite First Aid: Remove rings/tight clothing near the bite before swelling starts. Splint the limb gently. Note the snake's appearance if safe, and broadcast HIGH MEDICAL SOS immediately.",
            detailTe = "వివరమైన పాముకాటు ప్రథమ చికిత్స: వాపు రాకముందే ఉంగరాలు, టైట్ బట్టలు తీసేయండి. కదలకుండా సపోర్ట్ కట్టి HIGH MEDICAL SOS పంపండి.",
            detailHi = "विस्तृत सर्पदंश प्राथमिक उपचार: सूजन आने से पहले अंगूठी व तंग कपड़े हटा दें। अंग को हल्की खपच्ची से स्थिर करें और HIGH MEDICAL SOS भेजें।",
            stepsEn = listOf(
                "Keep victim calm & still—movement spreads venom faster.",
                "Remove rings, watches, or tight shoes near bite.",
                "Immobilize limb gently below heart level.",
                "Do NOT cut, suck venom, or apply ice; send HIGH MEDICAL SOS."
            ),
            stepsTe = listOf(
                "బాధితుడిని కదలకుండా ప్రశాంతంగా ఉంచండి.",
                "ఉంగరాలు, గడియారం తీసేయండి.",
                "కాలు/చేయి కదలకుండా ఉంచండి.",
                "గాయాన్ని కోయకండి; వెంటనే HIGH MEDICAL SOS పంపండి."
            ),
            stepsHi = listOf(
                "मरीज को शांत और स्थिर रखें।",
                "अंगूठी, घड़ी या तंग कपड़े हटा दें।",
                "अंग को हृदय के स्तर से नीचे स्थिर रखें।",
                "घाव न काटें; तुरंत HIGH MEDICAL SOS भेजें।"
            ),
            soloTipEn = "If bitten alone: sit or lie down immediately, avoid walking/running, trigger HIGH MEDICAL SOS, and call/message nearby peers.",
            soloTipTe = "ఒంటరిగా ఉంటే: నడవకుండా వెంటనే కూర్చుని HIGH MEDICAL SOS పంపండి.",
            soloTipHi = "अकेले होने पर: चलें-दौड़ें नहीं, तुरंत बैठ जाएं और HIGH MEDICAL SOS भेजें।",
            citationTitle = "WHO Snakebite Management",
            citationSection = "Pre-Hospital Immobilization",
            triage = TriageLevel.HIGH_MEDICAL,
            suggestedBroadcastEn = "MEDICAL ALERT: Snakebite emergency, need anti-venom transport.",
            followUpsEn = listOf("Explain in detail", "Check nearby hospitals"),
            followUpsTe = listOf("వివరంగా చెప్పు", "దగ్గరలో ఉన్న ఆసుపత్రులు"),
            followUpsHi = listOf("विस्तार से बताएं", "पास के अस्पताल देखें")
        ),
        TopicEntry(
            id = "checklist",
            keywords = listOf("checklist", "kit", "bag", "prepare", "battery", "conserve", "power", "కిట్", "బ్యాటరీ", "बैटरी", "तैयारी"),
            shortEn = "Emergency Go-Bag & Battery Plan: 3L water/person, dry food, first-aid kit, flashlight, power bank, medicines, ID copies. To save phone battery: enable Low-Battery Mode, dim screen, turn off Wi-Fi/mobile data if dead.",
            shortTe = "అత్యవసర బ్యాగ్ & బ్యాటరీ పొదుపు: తాగునీరు, ప్రథమ చికిత్స, మందులు, టార్చ్, పవర్ బ్యాంక్ ఉంచండి. బ్యాటరీ కోసం Low-Battery Mode ఆన్ చేయండి.",
            shortHi = "आपातकालीन किट और बैटरी बचत: पीने का पानी, प्राथमिक चिकित्सा, दवाइयां, टॉर्च, पावर बैंक रखें। बैटरी बचाने के लिए Low-Battery Mode चालू करें और स्क्रीन की चमक कम रखें।",
            detailEn = "Battery & Survival Checklist: When battery drops below 20%, enable Low-Battery Emergency Mode in Disaster Mesh (uses Eco BLE duty-cycle, reduces GPS polling, disables animations). Keep Bluetooth ON for SOS relay, turn off cellular search if there is zero signal.",
            detailTe = "బ్యాటరీ 20% కంటే తక్కువ ఉంటే Low-Battery Mode ఆన్ చేయండి. సిగ్నల్ లేకపోతే ఏరోప్లేన్ మోడ్ ఆన్ చేసి బ్లూటూత్ మాత్రమే ఆన్‌లో ఉంచండి.",
            detailHi = "बैटरी 20% से कम होने पर Low-Battery Mode चालू करें। मोबाइल सिग्नल न होने पर Airplane Mode ऑन करके केवल Bluetooth चालू रखें।",
            stepsEn = listOf(
                "Pack 3L water, dry rations, medicines, whistle, flashlight, power bank.",
                "Dim screen brightness to minimum & close background apps.",
                "If cellular is dead, turn on Airplane Mode + re-enable Bluetooth for Mesh.",
                "Enable Disaster Mesh Low-Battery Emergency Mode."
            ),
            stepsTe = listOf(
                "తాగునీరు, మందులు, టార్చ్, పవర్ బ్యాంక్ సిద్ధంగా ఉంచండి.",
                "స్క్రీన్ బ్రైట్‌నెస్ తగ్గించి బ్యాక్‌గ్రౌండ్ యాప్స్ మూసివేయండి.",
                "సెల్ సిగ్నల్ లేకపోతే ఏరోప్లేన్ మోడ్‌లో బ్లూటూత్ ఆన్ చేయండి.",
                "Low-Battery Emergency Mode ఆన్ చేయండి."
            ),
            stepsHi = listOf(
                "पानी, सूखा भोजन, दवाइयां, सीटी, टॉर्च और पावर बैंक रखें।",
                "स्क्रीन ब्राइटनेस कम करें और बैकग्राउंड ऐप बंद करें।",
                "नेटवर्क न होने पर Airplane Mode ऑन करके Bluetooth चालू करें।",
                "Low-Battery Emergency Mode सक्रिय करें।"
            ),
            soloTipEn = "Solo survival priority: Water -> Shelter -> Medical -> Signaling. Your phone in Airplane Mode + BLE Mesh can relay SOS packets for hours.",
            soloTipTe = "ఒంటరిగా ఉన్నప్పుడు: నీరు -> సురక్షిత స్థలం -> వైద్యం -> SOS సిగ్నల్ ప్రాధాన్యత ఇవ్వండి.",
            soloTipHi = "अकेले होने पर प्राथमिकता: पानी -> आश्रय -> चिकित्सा -> SOS सिग्नल।",
            citationTitle = "NDMA Survival & Power Conservation Guide",
            citationSection = "72-Hour Emergency Kit",
            triage = null,
            suggestedBroadcastEn = null,
            followUpsEn = listOf("Explain in detail", "Check my live status", "I have no internet"),
            followUpsTe = listOf("వివరంగా చెప్పు", "నా లైవ్ స్టేటస్"),
            followUpsHi = listOf("विस्तार से बताएं", "मेरा लाइव स्टेटस")
        )
    )

    fun buildWelcomeMessage(
        language: AiLanguage,
        state: RuntimeState,
        role: AiAssistantRole = state.aiRole
    ): AiChatMessage {
        val gpsText = state.gpsCoords ?: "Waiting for GPS"
        val modeLabel = "${state.aiMode.label} (${if (state.isOnline) "Online" else "No Internet"})"
        val text = when (language) {
            AiLanguage.TELUGU -> when (role) {
                AiAssistantRole.NETWORK_ASSISTANT -> "నమస్కారం! నేను AI నెట్‌వర్క్ అసిస్టెంట్. మీ బ్లూటూత్ (${state.peers.size} పరికరాలు), Wi-Fi Direct (${state.wifiDirectPeers.size} పరికరాలు) మరియు బ్యాటరీ (${state.batteryPercent}%) స్థితిని వివరిస్తాను."
                AiAssistantRole.RESCUE_BRAIN -> "డిజాస్టర్ మెష్ AI రెస్క్యూ బ్రెయిన్ సిద్ధంగా ఉంది. ${state.packets.size} మెష్ ప్యాకెట్లు (${state.criticalIncomingCount} అత్యవసర) మరియు ${state.shelters.size} షెల్టర్లను విశ్లేషిస్తోంది."
                AiAssistantRole.SURVIVAL_ASSISTANT -> "నమస్కారం! నేను మీ వ్యక్తిగత AI సర్వైవల్ అసిస్టెంట్. ఇంటర్నెట్ లేకపోయినా ($modeLabel) వరదలు, భూకంపం, ప్రథమ చికిత్స, SOS మరియు ఆఫ్‌లైన్ కమ్యూనికేషన్‌లో సహాయం చేస్తాను. (GPS: $gpsText)"
            }
            AiLanguage.HINDI -> when (role) {
                AiAssistantRole.NETWORK_ASSISTANT -> "नमस्ते! मैं AI नेटवर्क असिस्टेंट हूँ। मैं आपके BLE (${state.peers.size} डिवाइस), Wi-Fi Direct (${state.wifiDirectPeers.size} डिवाइस) और बैटरी (${state.batteryPercent}%) की वास्तविक स्थिति बताता हूँ।"
                AiAssistantRole.RESCUE_BRAIN -> "डिजास्टर मेश AI रेस्क्यू ब्रेन सक्रिय है। ${state.packets.size} मेश पैकेट (${state.criticalIncomingCount} गंभीर) और ${state.shelters.size} शेल्टर का विश्लेषण कर रहा है।"
                AiAssistantRole.SURVIVAL_ASSISTANT -> "नमस्ते! मैं आपका व्यक्तिगत AI सर्वाइवल असिस्टेंट हूँ। बिना इंटरनेट ($modeLabel) भी मैं बाढ़, भूकंप, प्राथमिक चिकित्सा, SOS और ऑफलाइन संचार में आपकी मदद कर सकता हूँ। (GPS: $gpsText)"
            }
            AiLanguage.ENGLISH -> when (role) {
                AiAssistantRole.NETWORK_ASSISTANT -> "AI Network Assistant active. Live diagnostics: BLE Peers=${state.peers.size}, Wi-Fi Direct Peers=${state.wifiDirectPeers.size}, Queued Packets=${state.packets.size}, Battery=${state.batteryPercent}%. Ask \"Why can't I call this person?\" or \"Is anyone nearby?\"."
                AiAssistantRole.RESCUE_BRAIN -> "DISASTER MESH – AI RESCUE BRAIN active ($modeLabel). Monitoring ${state.packets.size} mesh packets (${state.criticalIncomingCount} critical/medical), ${state.shelters.size} shelters, ${state.rescueRequests.size} rescue tasks, and ${state.peers.size} live peers."
                AiAssistantRole.SURVIVAL_ASSISTANT -> "Personal AI Survival Assistant ready ($modeLabel). GPS: $gpsText • BLE Peers: ${state.peers.size}. Ask anything about disasters, first aid, solo survival, or offline SOS."
            }
        }

        val followUps = when (language) {
            AiLanguage.TELUGU -> listOf("వరద వచ్చినప్పుడు ఏం చేయాలి?", "ఇంటర్నెట్ లేదు, ఏం చేయాలి?", "దగ్గరలో ఎవరైనా ఉన్నారా?")
            AiLanguage.HINDI -> listOf("बाढ़ में क्या करें?", "इंटरनेट नहीं है", "क्या आसपास कोई है?")
            AiLanguage.ENGLISH -> when (role) {
                AiAssistantRole.NETWORK_ASSISTANT -> listOf("Is anyone nearby?", "Why can't I call this person?", "Can I send a message without internet?")
                AiAssistantRole.RESCUE_BRAIN -> listOf("Analyze current emergency priority", "Check my live status", "Shelter & resource summary")
                AiAssistantRole.SURVIVAL_ASSISTANT -> listOf("What should I do during a flood?", "I have no internet", "What if I am alone?", "Severe bleeding first aid")
            }
        }

        return AiChatMessage(
            id = "welcome_${System.currentTimeMillis()}",
            isUser = false,
            text = text,
            citations = listOf(
                AiCitation("AI Rescue Brain (${role.label})", modeLabel, 100)
            ),
            followUps = followUps,
            language = language
        )
    }

    fun answer(
        query: String,
        state: RuntimeState,
        language: AiLanguage,
        role: AiAssistantRole = state.aiRole
    ): AiChatMessage {
        val q = query.trim().lowercase()

        // 0. Check Online mode honesty
        val modeWarning = if (state.aiMode == AiMode.ONLINE && !state.isOnline) {
            when (language) {
                AiLanguage.TELUGU -> "[గమనిక: Online AI ఎంచుకోబడింది కానీ ఇంటర్నెట్ అందుబాటులో లేదు. ఆఫ్‌లైన్ నాలెడ్జ్ బేస్ నుండి సమాధానం ఇస్తున్నాను.]\n\n"
                AiLanguage.HINDI -> "[नोट: Online AI चुना गया है लेकिन इंटरनेट उपलब्ध नहीं है। मैं ऑफलाइन नॉलेज बेस से सटीक उत्तर दे रहा हूँ।]\n\n"
                AiLanguage.ENGLISH -> "[Notice: Online AI selected, but no internet connection is available. Falling back to verified On-Device Offline KB—never pretending cloud AI is active.]\n\n"
            }
        } else ""

        // 1. Network Assistant questions (always handled honestly from real RuntimeState)
        if (role == AiAssistantRole.NETWORK_ASSISTANT ||
            q.contains("why can't i call") || q.contains("cant i call") ||
            q.contains("anyone nearby") || q.contains("nearby") ||
            q.contains("without internet") || q.contains("no internet") ||
            q.contains("ఇంటర్నెట్ లేదు") || q.contains("దగ్గరలో") ||
            q.contains("इंटरनेट नहीं") || q.contains("आसपास")
        ) {
            return answerNetworkOrOfflineQuestion(q, state, language, modeWarning)
        }

        // 2. Rescue Brain analysis
        if (role == AiAssistantRole.RESCUE_BRAIN ||
            q.contains("analyze") || q.contains("priority") || q.contains("rescue brain") || q.contains("shelter")
        ) {
            return answerRescueBrain(q, state, language, modeWarning)
        }

        // 3. Live telemetry status check
        if (q.contains("status") || q.contains("my gps") || q.contains("live") || q.contains("స్టేటస్")) {
            return answerLiveStatus(state, language, modeWarning)
        }

        // 4. Multi-turn follow-up: "Explain in detail" / "What if I am alone?"
        val wantsDetail = q.contains("detail") || q.contains("more") || q.contains("step") ||
            q.contains("వివరంగా") || q.contains("विस्तार")
        val wantsSolo = q.contains("alone") || q.contains("by myself") || q.contains("solo") ||
            q.contains("ఒంటరి") || q.contains("अकेल")

        if ((wantsDetail || wantsSolo) && lastTopicId != null) {
            val prev = topics.firstOrNull { it.id == lastTopicId }
            if (prev != null) {
                return buildTopicReply(prev, state, language, detailed = wantsDetail, solo = wantsSolo, prefix = modeWarning)
            }
        }

        // 5. Keyword + token scoring over all survival topics
        val tokens = q.split(Regex("[\\s,?.!]+")).filter { it.length >= 2 }
        var best: TopicEntry? = null
        var bestScore = 0
        for (t in topics) {
            var score = 0
            for (kw in t.keywords) {
                if (q.contains(kw)) score += 10
                for (tok in tokens) {
                    if (kw.contains(tok) || tok.contains(kw)) score += 3
                }
            }
            if (score > bestScore) {
                bestScore = score
                best = t
            }
        }

        if (best != null && bestScore >= 6) {
            lastTopicId = best.id
            return buildTopicReply(best, state, language, detailed = wantsDetail, solo = wantsSolo, prefix = modeWarning)
        }

        // 6. Solo fallback if no topic matched
        if (wantsSolo) {
            return AiChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                text = modeWarning + when (language) {
                    AiLanguage.TELUGU -> "మీరు ఒంటరిగా ఉంటే: 1) ముందుగా సురక్షిత ఎత్తైన ప్రదేశానికి వెళ్లండి. 2) Low-Battery Mode ఆన్ చేయండి. 3) SOS ట్యాబ్‌లో Critical SOS ఆన్ చేస్తే ఇంటర్నెట్ లేకపోయినా బ్లూటూత్ మెష్ ద్వారా సహాయం కోసం సిగ్నల్ వెళ్తుంది."
                    AiLanguage.HINDI -> "यदि आप अकेले हैं: 1) पहले सुरक्षित ऊंचे स्थान पर जाएं। 2) Low-Battery Mode चालू करें। 3) SOS टैब में Critical SOS दबाएं—बिना इंटरनेट के भी Bluetooth मेश के जरिए मदद का संदेश जाएगा।"
                    AiLanguage.ENGLISH -> "Solo Survival Guidance: 1) Secure immediate shelter & drinking water. 2) Enable Low-Battery Mode to preserve power. 3) Use 1-Tap SOS—your phone broadcasts your GPS over BLE mesh even with zero internet or cellular signal."
                },
                steps = listOf(
                    "Stay visible or tap rhythmically if trapped",
                    "Keep Bluetooth & GPS ON for mesh SOS relay",
                    "Ask about a specific hazard (Flood, Earthquake, Bleeding, Fire)"
                ),
                citations = listOf(AiCitation("Personal Survival Assistant", "Solo Protocol • Offline KB", 100)),
                followUps = listOf("What should I do during a flood?", "I have no internet", "Emergency checklist"),
                language = language
            )
        }

        // 7. Honest fallback
        return AiChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = false,
            text = modeWarning + when (language) {
                AiLanguage.TELUGU -> "నా ఆఫ్‌లైన్ నాలెడ్జ్ బేస్‌లో ఈ ప్రశ్నకు నేరుగా సమాధానం దొరకలేదు. వరదలు, భూకంపం, తుఫాను, మంటలు, పాముకాటు, రక్తస్రావం, CPR, నీటి శుద్ధి, లేదా నెట్‌వర్క్ స్థితి గురించి అడగండి."
                AiLanguage.HINDI -> "मेरे ऑफलाइन नॉलेज बेस में इसका सीधा उत्तर नहीं मिला। कृपया बाढ़, भूकंप, तूफान, आग, सर्पदंश, रक्तस्राव, CPR, जल शुद्धिकरण या नेटवर्क स्थिति के बारे में पूछें।"
                AiLanguage.ENGLISH -> "Your query did not match a verified entry in the On-Device Emergency Knowledge Base. If you are in danger, use the SOS tab immediately. Otherwise ask about Floods, Earthquakes, Cyclones, Fire, Snakebite, Bleeding, CPR, Water Purification, Emergency Checklist, or Network Status."
            },
            citations = listOf(AiCitation("Offline Safety Guardrail", "No Unverified Speculation", 100)),
            followUps = when (language) {
                AiLanguage.TELUGU -> listOf("వరద జాగ్రత్తలు", "రక్తస్రావం చికిత్స", "ఇంటర్నెట్ లేదు")
                AiLanguage.HINDI -> listOf("बाढ़ में क्या करें?", "खून बहने पर उपचार", "इंटरनेट नहीं है")
                AiLanguage.ENGLISH -> listOf("What should I do during a flood?", "Severe bleeding first aid", "I have no internet", "Is anyone nearby?")
            },
            language = language
        )
    }

    private fun buildTopicReply(
        entry: TopicEntry,
        state: RuntimeState,
        language: AiLanguage,
        detailed: Boolean,
        solo: Boolean,
        prefix: String
    ): AiChatMessage {
        val baseText = when (language) {
            AiLanguage.TELUGU -> when {
                solo -> entry.soloTipTe
                detailed -> entry.detailTe
                else -> entry.shortTe
            }
            AiLanguage.HINDI -> when {
                solo -> entry.soloTipHi
                detailed -> entry.detailHi
                else -> entry.shortHi
            }
            AiLanguage.ENGLISH -> when {
                solo -> entry.soloTipEn
                detailed -> entry.detailEn
                else -> entry.shortEn
            }
        }
        val gpsSuffix = if (state.gpsCoords != null) "\n\nGPS: ${state.gpsCoords} • BLE Peers: ${state.peers.size}" else ""
        return AiChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = false,
            text = prefix + baseText + gpsSuffix,
            steps = when (language) {
                AiLanguage.TELUGU -> entry.stepsTe
                AiLanguage.HINDI -> entry.stepsHi
                AiLanguage.ENGLISH -> entry.stepsEn
            },
            citations = listOf(
                AiCitation(entry.citationTitle, entry.citationSection, 95),
                AiCitation("On-Device Offline AI", "Zero Cloud Required", 100)
            ),
            detectedTriage = entry.triage,
            suggestedBroadcast = entry.suggestedBroadcastEn,
            followUps = when (language) {
                AiLanguage.TELUGU -> entry.followUpsTe
                AiLanguage.HINDI -> entry.followUpsHi
                AiLanguage.ENGLISH -> entry.followUpsEn
            },
            language = language
        )
    }

    private fun answerNetworkOrOfflineQuestion(
        q: String,
        state: RuntimeState,
        language: AiLanguage,
        prefix: String
    ): AiChatMessage {
        val bleCount = state.peers.size
        val wifiCount = state.wifiDirectPeers.size
        val canCall = state.wifiDirectConnectedPeer != null

        val text = when {
            q.contains("call") -> {
                if (canCall) {
                    "Wi-Fi Direct peer ${state.wifiDirectConnectedPeer} is connected. You can start a direct offline voice call or push-to-talk walkie-talkie from the Mesh -> Voice & Call tab."
                } else {
                    "You cannot place an offline voice call right now because no Wi-Fi Direct peer is connected (Discovered Wi-Fi Direct peers: $wifiCount, BLE peers: $bleCount). Alternative: Send an offline text/SOS packet via BLE Mesh (works without Wi-Fi Direct connection) or scan for Wi-Fi Direct peers in Mesh -> Voice & Call."
                }
            }
            q.contains("nearby") || q.contains("anyone") || q.contains("దగ్గరలో") || q.contains("आसपास") -> {
                if (bleCount == 0 && wifiCount == 0) {
                    when (language) {
                        AiLanguage.TELUGU -> "ప్రస్తుతం సమీపంలో ఎటువంటి BLE (${bleCount}) లేదా Wi-Fi Direct (${wifiCount}) పరికరాలు కనుగొనబడలేదు. బ్లూటూత్ & లొకేషన్ ఆన్‌లో ఉన్నాయో లేదో తనిఖీ చేయండి."
                        AiLanguage.HINDI -> "अभी आसपास कोई BLE ($bleCount) या Wi-Fi Direct ($wifiCount) डिवाइस नहीं मिला है। कृपया Bluetooth और Location चालू होने की जांच करें।"
                        AiLanguage.ENGLISH -> "No compatible devices have been discovered yet (BLE peers: 0, Wi-Fi Direct peers: 0). Ensure Bluetooth, Wi-Fi, and Location permissions are enabled, then check Mesh -> Nearby."
                    }
                } else {
                    val peerSummary = state.peers.joinToString(", ") { "${it.label} (~${it.distanceMeters}m, ${it.rssiDbm} dBm)" }
                    "Discovered $bleCount BLE mesh peer(s): $peerSummary. Wi-Fi Direct peers: $wifiCount."
                }
            }
            else -> {
                when (language) {
                    AiLanguage.TELUGU -> "ఇంటర్నెట్ లేకపోయినా ఇవి పనిచేస్తాయి: 1) BLE మెష్ SOS & టెక్స్ట్ మెసేజ్‌లు (స్టోర్-అండ్-ఫార్వర్డ్), 2) Wi-Fi Direct వాయిస్ కాల్/వాకీ-టాకీ (సమీప పరికరం కనెక్ట్ అయినప్పుడు), 3) ఆఫ్‌లైన్ AI గైడ్ మరియు క్యాష్ చేసిన మ్యాప్‌లు."
                    AiLanguage.HINDI -> "बिना इंटरनेट के ये सुविधाएं काम करती हैं: 1) BLE मेश SOS और टेक्स्ट मैसेज (स्टोर-एंड-फॉरवर्ड), 2) Wi-Fi Direct वॉयस कॉल/वॉकी-टॉकी, 3) ऑफलाइन AI गाइड और कैश्ड मैप।"
                    AiLanguage.ENGLISH -> "Available Offline Capabilities (No Internet Required):\n• BLE Mesh Text & SOS: Works now (${if (state.isBluetoothOn && state.hasBlePermissions) "Radio Ready" else "Enable Bluetooth"}).\n• Multi-Hop Relay: Intermediate devices store-and-forward your SOS.\n• Wi-Fi Direct Voice Call & Walkie-Talkie: Available when a nearby device connects via Wi-Fi Direct.\n• Offline AI & Cached OSM Map: 100% local."
                }
            }
        }

        return AiChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = false,
            text = prefix + text,
            steps = listOf(
                "BLE Radio: ${if (state.isBluetoothOn && state.hasBlePermissions) "Active ($bleCount peers)" else "Off / Missing Permission"}",
                "Wi-Fi Direct: ${if (state.wifiDirectConnectedPeer != null) "Connected to ${state.wifiDirectConnectedPeer}" else "$wifiCount discovered, not connected"}",
                "Device RAM/Storage: ${state.deviceCapabilities.totalRamMb} MB RAM • ${state.deviceCapabilities.availableStorageMb} MB free"
            ),
            citations = listOf(AiCitation("AI Network Assistant", "Live Hardware Diagnostics", 100)),
            followUps = listOf("Is anyone nearby?", "Why can't I call this person?", "Check my live status"),
            language = language
        )
    }

    private fun answerRescueBrain(
        q: String,
        state: RuntimeState,
        language: AiLanguage,
        prefix: String
    ): AiChatMessage {
        val critCount = state.packets.count { it.triageLevel == TriageLevel.CRITICAL_SOS }
        val medCount = state.packets.count { it.triageLevel == TriageLevel.HIGH_MEDICAL }
        val totalBeds = state.shelters.sumOf { it.availableBeds }
        val openRescue = state.rescueRequests.count { it.status.name != "RESOLVED" }

        val text = when (language) {
            AiLanguage.TELUGU -> "AI రెస్క్యూ బ్రెయిన్ విశ్లేషణ: $critCount Critical SOS, $medCount Medical అలర్ట్లు, $openRescue పెండింగ్ రెస్క్యూ అభ్యర్థనలు, $totalBeds షెల్టర్ బెడ్లు (Demo) ఉన్నాయి. తుది రెస్క్యూ నిర్ణయాలు అధికారిక సిబ్బంది ధృవీకరించాలి."
            AiLanguage.HINDI -> "AI रेस्क्यू ब्रेन विश्लेषण: $critCount Critical SOS, $medCount मेडिकल अलर्ट, $openRescue लंबित रेस्क्यू कार्य और $totalBeds शेल्टर बेड (Demo) उपलब्ध हैं। अंतिम निर्णय अधिकृत कर्मियों द्वारा सत्यापित होने चाहिए।"
            AiLanguage.ENGLISH -> "AI Rescue Brain Situation Report:\n• Mesh Queue: $critCount CRITICAL SOS, $medCount HIGH MEDICAL (${state.packets.size} total packets)\n• Rescue Tasks: $openRescue active (Human rescue personnel verification required for dispatch)\n• Shelters: $totalBeds available beds across ${state.shelters.size} listed shelters (Demo samples unless live-updated)\n• Comms: ${state.peers.size} BLE peers, ${state.wifiDirectPeers.size} Wi-Fi Direct peers"
        }

        return AiChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = false,
            text = prefix + text,
            steps = listOf(
                "Priority 1: Respond to $critCount CRITICAL SOS & $medCount HIGH MEDICAL packets",
                "Priority 2: Verify shelter capacity & family check-in status",
                "Device Profile: ${state.deviceCapabilities.recommendation}"
            ),
            citations = listOf(AiCitation("DISASTER MESH – AI Rescue Brain", "Multi-Module Telemetry Fusion", 100)),
            followUps = listOf("Check my live status", "Is anyone nearby?", "Emergency checklist"),
            language = language
        )
    }

    private fun answerLiveStatus(state: RuntimeState, language: AiLanguage, prefix: String): AiChatMessage {
        val gps = state.gpsCoords ?: "No GPS fix yet"
        val ble = if (state.isBluetoothOn && state.hasBlePermissions) "Active (${state.peers.size} peers)" else "Off / Missing Permission"
        val text = "Live Telemetry: SOS=${if (state.sosActive) "ACTIVE" else "Standby"} | GPS=$gps | BLE=$ble | Wi-Fi Direct=${state.wifiDirectPeers.size} peers | Queue=${state.packets.size} packets | Battery=${state.batteryPercent}% (${if (state.lowBatteryEmergencyMode) "LOW-BATTERY EMERGENCY MODE" else if (state.ecoMode) "Eco" else "Continuous"})."
        return AiChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = false,
            text = prefix + text,
            steps = listOf(
                "GPS: $gps",
                "BLE Mesh: $ble",
                "Black Box Events: ${state.blackBoxEvents.size} encrypted records"
            ),
            citations = listOf(AiCitation("Live Device Telemetry", "GPS + BLE + Wi-Fi Direct + Black Box", 100)),
            followUps = listOf("Is anyone nearby?", "I have no internet", "Emergency checklist"),
            language = language
        )
    }
}
