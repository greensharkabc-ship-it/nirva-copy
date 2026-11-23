package com.nirva.app.i18n

import com.nirva.app.data.Lang

/**
 * Every word the setup and settings screens say, per language.
 * Kept in one file so a copywriter can review it. Marathi and Bangla use Hindi
 * until the 2-3 regional languages are chosen (see PRD open questions).
 */
data class Copy(
    val step: (Int, Int) -> String,
    val permTitle: String,
    val permMicTitle: String,
    val permMicSub: String,
    val permScreenTitle: String,
    val permScreenSub: String,
    val stateDone: String,
    val stateNow: String,
    val stateLater: String,
    val privacy: String,
    val allowMic: String,
    val allowScreen: String,
    val screenHint: String,
    val next: String,
    val oneDone: String,
    val keepTitle: String,
    val keepPhone: (String) -> String,
    val keepBody: String,
    val keepOpen: String,
    val later: String,
    val readyTitle: String,
    val readyBody: String,
    val readyAsk: String,
    val readyEx1: String,
    val readyEx2: String,
    val readyTry: String,
    val settings: String,
    val statusOn: String,
    val statusOff: String,
    val statusFix: String,
    val language: String,
    val speed: String,
    val slow: String,
    val normal: String,
    val textSize: String,
    val dotSize: String,
    val small: String,
    val large: String,
    val askBefore: String,
    val yes: String,
    val no: String,
    val dotOff: String,
    val dotOn: String,
    val dotOffTitle: String,
    val dotOffBody: String,
    val dotOffYes: String,
    val dotOffNo: String,
    val listen: String,
)

/** Fixed bilingual words shown before a language is chosen. */
object Intro {
    const val HELLO = "नमस्ते"
    const val LINE_HI = "फ़ोन में कहीं अटक जाएँ, तो डॉट दबाइए और बोलिए।"
    const val LINE_ROMAN = "Phone mein atak gaye? Dot dabaiye aur boliye."
    const val LISTEN = "Sunaiye"
    const val START = "शुरू करें / Start"
    const val FREE = "Free hai. Koi paisa nahi lagega."
    const val LANG_TITLE = "किस भाषा में बात करें?"
    const val LANG_SUB = "Nirva kis bhasha mein bole?"
    const val LANG_NEXT = "Aage badhein"
    const val LANG_MORE = "Aur bhashayein dekhein"

    fun sample(lang: Lang) = when (lang) {
        Lang.HINDI -> "नमस्ते। Nirva आपसे पूरी बात हिंदी में करेगा।"
        Lang.HINGLISH -> "Namaste. Nirva aapse Hindi aur English mila kar baat karega."
        Lang.ENGLISH -> "Hello. Nirva will talk to you in simple English."
        Lang.MARATHI -> "नमस्कार. Nirva तुमच्याशी मराठीत बोलेल."
        Lang.BANGLA -> "নমস্কার। Nirva আপনার সঙ্গে বাংলায় কথা বলবে।"
    }
}

private val HINGLISH = Copy(
    step = { n, t -> "Step $n / $t" },
    permTitle = "Madad ke liye 2 ijazat chahiye",
    permMicTitle = "Aawaz sunna",
    permMicSub = "Taaki aapki baat sun sakein.",
    permScreenTitle = "Screen dekhna",
    permScreenSub = "Taaki sahi button dikha sakein.",
    stateDone = "Ho gaya",
    stateNow = "Ab yeh ijazat dijiye",
    stateLater = "Iske baad",
    privacy = "Screen sirf dot dabane par dekhi jaati hai. Paise, OTP, password kabhi nahi.",
    allowMic = "Mic ki ijazat dein",
    allowScreen = "Screen ki ijazat dein",
    screenHint = "Settings mein “Nirva” dabaiye aur ON kijiye. Android “full control” ka sawaal poochhega: “Allow” dabaiye. Nirva paise aur password kabhi nahi chhoota.",
    next = "Aage badhein",
    oneDone = "Ek ho gayi, ab doosri:",
    keepTitle = "Ek aakhri zaroori kaam",
    keepPhone = { "Aapka phone: $it" },
    keepBody = "Kuch phone battery bachane ke liye Nirva ko band kar dete hain. Do button dabane se dot hamesha rahega.",
    keepOpen = "Settings kholein",
    later = "Baad mein",
    readyTitle = "Nirva taiyaar hai",
    readyBody = "Yeh peela dot hamesha kinare rahega. Atak jaayein toh dabaiye.",
    readyAsk = "Aise poochh sakte hain",
    readyEx1 = "“Photo kaise bhejun?”",
    readyEx2 = "“Video call mein camera chalu karo”",
    readyTry = "Abhi try karein",
    settings = "Settings",
    statusOn = "Nirva chalu hai. Dot screen ke kinare hai.",
    statusOff = "Screen ki ijazat band hai, isliye dot nahi dikhega.",
    statusFix = "Ijazat chalu karein",
    language = "Bhasha",
    speed = "Bolne ki raftaar",
    slow = "Dheere",
    normal = "Normal",
    textSize = "Akshar ka size",
    dotSize = "Dot ka size",
    small = "Chhota",
    large = "Bada",
    askBefore = "Kuch karne se pehle poochhe",
    yes = "Haan",
    no = "Nahin",
    dotOff = "Dot band karein",
    dotOn = "Dot chalu karein",
    dotOffTitle = "Dot band karein?",
    dotOffBody = "Dot screen se chala jayega. Wapas laane ke liye Nirva app kholiye aur “Dot chalu karein” dabaiye.",
    dotOffYes = "Haan, band karein",
    dotOffNo = "Nahin, rehne dein",
    listen = "Sunaiye",
)

private val HINDI = Copy(
    step = { n, t -> "चरण $n / $t" },
    permTitle = "मदद के लिए 2 इजाज़त चाहिए",
    permMicTitle = "आवाज़ सुनना",
    permMicSub = "ताकि आपकी बात सुन सकें।",
    permScreenTitle = "स्क्रीन देखना",
    permScreenSub = "ताकि सही बटन दिखा सकें।",
    stateDone = "हो गया",
    stateNow = "अब यह इजाज़त दीजिए",
    stateLater = "इसके बाद",
    privacy = "स्क्रीन सिर्फ़ डॉट दबाने पर देखी जाती है। पैसे, OTP, पासवर्ड कभी नहीं।",
    allowMic = "माइक की इजाज़त दें",
    allowScreen = "स्क्रीन की इजाज़त दें",
    screenHint = "सेटिंग में “Nirva” दबाइए और ON कीजिए। Android “full control” का सवाल पूछेगा: “Allow” दबाइए। Nirva पैसे और पासवर्ड कभी नहीं छूता।",
    next = "आगे बढ़ें",
    oneDone = "एक हो गई, अब दूसरी:",
    keepTitle = "एक आख़िरी ज़रूरी काम",
    keepPhone = { "आपका फ़ोन: $it" },
    keepBody = "कुछ फ़ोन बैटरी बचाने के लिए Nirva को बंद कर देते हैं। दो बटन दबाने से डॉट हमेशा रहेगा।",
    keepOpen = "सेटिंग खोलें",
    later = "बाद में",
    readyTitle = "Nirva तैयार है",
    readyBody = "यह पीला डॉट हमेशा किनारे रहेगा। अटक जाएँ तो दबाइए।",
    readyAsk = "ऐसे पूछ सकते हैं",
    readyEx1 = "“फ़ोटो कैसे भेजूँ?”",
    readyEx2 = "“वीडियो कॉल में कैमरा चालू करो”",
    readyTry = "अभी आज़माइए",
    settings = "सेटिंग",
    statusOn = "Nirva चालू है। डॉट स्क्रीन के किनारे है।",
    statusOff = "स्क्रीन की इजाज़त बंद है, इसलिए डॉट नहीं दिखेगा।",
    statusFix = "इजाज़त चालू करें",
    language = "भाषा",
    speed = "बोलने की रफ़्तार",
    slow = "धीरे",
    normal = "सामान्य",
    textSize = "अक्षर का साइज़",
    dotSize = "डॉट का साइज़",
    small = "छोटा",
    large = "बड़ा",
    askBefore = "कुछ करने से पहले पूछे",
    yes = "हाँ",
    no = "नहीं",
    dotOff = "डॉट बंद करें",
    dotOn = "डॉट चालू करें",
    dotOffTitle = "डॉट बंद करें?",
    dotOffBody = "डॉट स्क्रीन से चला जाएगा। वापस लाने के लिए Nirva ऐप खोलिए और “डॉट चालू करें” दबाइए।",
    dotOffYes = "हाँ, बंद करें",
    dotOffNo = "नहीं, रहने दें",
    listen = "सुनाइए",
)

private val ENGLISH = Copy(
    step = { n, t -> "Step $n / $t" },
    permTitle = "Nirva needs 2 permissions to help",
    permMicTitle = "Hear your voice",
    permMicSub = "So Nirva can hear your question.",
    permScreenTitle = "See the screen",
    permScreenSub = "So Nirva can point at the right button.",
    stateDone = "Done",
    stateNow = "Allow this now",
    stateLater = "Next",
    privacy = "Nirva looks at the screen only when you tap the dot. Never money, OTPs or passwords.",
    allowMic = "Allow microphone",
    allowScreen = "Allow screen access",
    screenHint = "In Settings, tap “Nirva” and switch it on. Android will ask about “full control”: tap “Allow”. Nirva never touches money or passwords.",
    next = "Continue",
    oneDone = "One done, one to go:",
    keepTitle = "One last important step",
    keepPhone = { "Your phone: $it" },
    keepBody = "Some phones switch Nirva off to save battery. Two switches keep the dot on.",
    keepOpen = "Open settings",
    later = "Later",
    readyTitle = "Nirva is ready",
    readyBody = "This yellow dot stays at the edge of the screen. Stuck? Tap it.",
    readyAsk = "You can ask",
    readyEx1 = "“How do I send a photo?”",
    readyEx2 = "“Turn on my camera in the video call”",
    readyTry = "Try it now",
    settings = "Settings",
    statusOn = "Nirva is on. The dot is at the edge of the screen.",
    statusOff = "Screen access is off, so the dot won't show.",
    statusFix = "Turn it on",
    language = "Language",
    speed = "Speaking speed",
    slow = "Slow",
    normal = "Normal",
    textSize = "Text size",
    dotSize = "Dot size",
    small = "Small",
    large = "Large",
    askBefore = "Ask before doing anything",
    yes = "Yes",
    no = "No",
    dotOff = "Turn the dot off",
    dotOn = "Turn the dot on",
    dotOffTitle = "Turn the dot off?",
    dotOffBody = "The dot will leave the screen. To bring it back, open Nirva and tap “Turn the dot on”.",
    dotOffYes = "Yes, turn it off",
    dotOffNo = "No, keep it",
    listen = "Listen",
)

fun copyFor(lang: Lang): Copy = when (lang) {
    Lang.HINGLISH -> HINGLISH
    Lang.ENGLISH -> ENGLISH
    Lang.HINDI, Lang.MARATHI, Lang.BANGLA -> HINDI
}
