package com.nirva.app.i18n

import com.nirva.app.data.Lang

/** Words Nirva shows and says on top of other apps during a help session. */
data class HelpCopy(
    val listening: String,
    val listeningHint: String,
    val thinking: String,
    val heard: (String) -> String,
    val silent: String,
    val offline: String,
    /** The internet dropped right after a tap: often the task itself (Airplane mode, Wi-Fi off). */
    val offlineAfterTap: String,
    val goodTap: String,
    val wrongTap: String,
    val done: String,
    val askHint: String,
    val unsupported: String,
    val stopTitle: String,
    val stopBody: String,
    val replay: String,
    val close: String,
    val understood: String,
    val tapHere: String,
    val scrollHint: String,
    val notFound: String,
    val step: (Int, Int) -> String,
)

private val HINGLISH = HelpCopy(
    listening = "Boliye, hum sun rahe hain",
    listeningHint = "Aaram se boliye. Bolna khatam hote hi hum samajh lenge.",
    thinking = "Ek second, samajh rahe hain…",
    heard = { "Aapne kaha: “$it”" },
    silent = "Kuch sunai nahi diya. Dot dabaiye aur phir se boliye.",
    offline = "Abhi jawab nahi mil raha. Internet dekhiye aur dobara koshish kijiye.",
    offlineAfterTap = "Internet abhi band ho gaya hai. Agar aap yahi chahte the, toh kaam ho gaya.",
    goodTap = "Shabash. Agla button dekh rahe hain…",
    wrongTap = "Koi baat nahi. Pink gol ke andar wala button dabaiye.",
    done = "Ho gaya",
    askHint = "Dot dabaakar jawab boliye.",
    unsupported = "Yeh main abhi nahi seekha. Jald seekh lunga.",
    stopTitle = "Ruko",
    stopBody = "Yahan paise, OTP ya password ki baat hai. OTP ya PIN kisi ko mat batayiye. Nirva yahan madad nahi karta.",
    replay = "Dobara sunaiye",
    close = "Band karein",
    understood = "Samajh gaya",
    tapHere = "Yahan dabaiye",
    scrollHint = "Ungli screen par rakhiye aur dheere se upar kheenchiye.",
    notFound = "Mujhe yeh option is screen par nahi dikh raha. Dot dabaakar doosre tareeke se boliye.",
    step = { n, t -> "Step $n / $t" },
)

private val HINDI = HelpCopy(
    listening = "बोलिए, हम सुन रहे हैं",
    listeningHint = "आराम से बोलिए। बोलना ख़त्म होते ही हम समझ लेंगे।",
    thinking = "एक सेकंड, समझ रहे हैं…",
    heard = { "आपने कहा: “$it”" },
    silent = "कुछ सुनाई नहीं दिया। डॉट दबाइए और फिर से बोलिए।",
    offline = "अभी जवाब नहीं मिल रहा। इंटरनेट देखिए और दोबारा कोशिश कीजिए।",
    offlineAfterTap = "इंटरनेट अभी बंद हो गया है। अगर आप यही चाहते थे, तो काम हो गया।",
    goodTap = "शाबाश। अगला बटन देख रहे हैं…",
    wrongTap = "कोई बात नहीं। गुलाबी गोले के अंदर वाला बटन दबाइए।",
    done = "हो गया",
    askHint = "डॉट दबाकर जवाब बोलिए।",
    unsupported = "यह मैं अभी नहीं सीखा। जल्द सीख लूँगा।",
    stopTitle = "रुकिए",
    stopBody = "यहाँ पैसे, OTP या पासवर्ड की बात है। OTP या PIN किसी को मत बताइए। Nirva यहाँ मदद नहीं करता।",
    replay = "दोबारा सुनाइए",
    close = "बंद करें",
    understood = "समझ गया",
    tapHere = "यहाँ दबाइए",
    scrollHint = "उँगली स्क्रीन पर रखिए और धीरे से ऊपर खींचिए।",
    notFound = "मुझे यह विकल्प इस स्क्रीन पर नहीं दिख रहा। डॉट दबाकर दूसरे तरीके से बोलिए।",
    step = { n, t -> "चरण $n / $t" },
)

private val ENGLISH = HelpCopy(
    listening = "Go ahead, I'm listening",
    listeningHint = "Take your time. I'll understand when you stop speaking.",
    thinking = "One second, working it out…",
    heard = { "You said: “$it”" },
    silent = "I didn't hear anything. Tap the dot and speak again.",
    offline = "No answer right now. Check the internet and try again.",
    offlineAfterTap = "The internet just went off. If that's what you wanted, it's done.",
    goodTap = "Well done. Finding the next button…",
    wrongTap = "That's okay. Tap the button inside the pink circle.",
    done = "Done",
    askHint = "Tap the dot and say your answer.",
    unsupported = "I haven't learned this yet.",
    stopTitle = "Stop",
    stopBody = "This is about money, an OTP or a password. Never share your OTP or PIN. Nirva does not help here.",
    replay = "Say it again",
    close = "Close",
    understood = "Okay",
    tapHere = "Tap here",
    scrollHint = "Put a finger on the screen and slowly slide it up.",
    notFound = "I can't find that option on this screen. Tap the dot and try saying it another way.",
    step = { n, t -> "Step $n / $t" },
)

fun helpCopyFor(lang: Lang): HelpCopy = when (lang) {
    Lang.HINGLISH -> HINGLISH
    Lang.ENGLISH -> ENGLISH
    Lang.HINDI, Lang.MARATHI, Lang.BANGLA -> HINDI
}
