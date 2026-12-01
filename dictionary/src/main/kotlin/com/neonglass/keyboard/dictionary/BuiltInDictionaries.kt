package com.neonglass.keyboard.dictionary

/**
 * Offline built-in word frequency dictionaries for English and Tamil.
 * Designed for fast in-memory prefix matching and edit-distance autocorrect
 * with zero network requests.
 */
object BuiltInDictionaries {

    val englishWords: List<Pair<String, Int>> by lazy {
        val raw = """
            the be to of and a in that have I it for not on with he as you do at
            this but his by from they we say her she or an will my one all would there their what
            so up out if about who get which go me when make can like time no just him know take
            people into year your good some could them see other than then now look only come its over
            think also back after use two how our work first well way even new want because any these
            give day most us are is was were been being had has did does doing made got going
            here where why how much many more very really still already always never sometimes often
            please thank thanks sorry hello hey hi okay ok yes yeah nope sure maybe great awesome
            good morning afternoon evening night today tomorrow yesterday weekend week month
            love happy excited proud tired busy free ready done call text message email send
            reply chat meeting office work home school college class project code build test
            app phone android keyboard screen dark neon glass theme privacy security password
            settings update install download upload check verify confirm cancel delete save
            open close start stop next back continue finish help support guide info
            friend friends family mom dad brother sister team group user account profile
            food water coffee tea lunch dinner breakfast snack order delivery shop store
            price money pay card bank wallet address street city state country world
            music video photo image camera gallery file folder document note list reminder
            calendar alarm clock weather rain sun cold hot warm fast slow quick easy hard
            important urgent special normal custom default local offline private secure
            kotlin java compose gradle studio device emulator battery memory performance
            network wifi bluetooth location permission storage clipboard emoji symbol
            language english tamil transliteration layout qwerty qwertz azerty shift space
            enter backspace delete cursor select copy paste cut undo redo search find
            replace dictionary suggestion autocorrect prediction learning mode lock pin
            biometric encryption keystore hash token key value state flow coroutine
            what's don't doesn't didn't won't can't couldn't wouldn't shouldn't isn't aren't
            wasn't weren't haven't hasn't hadn't I'm I've I'll I'd you're you've you'll
            he's she's it's we're we've we'll they're they've they'll that's there's
            let's who's how's where's when's why's
        """.trimIndent()
        val tokens = raw.split(Regex("\\s+")).filter { it.isNotBlank() }.distinct()
        tokens.mapIndexed { index, word ->
            word to (1000 - (index * 2).coerceAtMost(850))
        }
    }

    val englishWordSet: Set<String> by lazy {
        englishWords.map { it.first.lowercase() }.toHashSet()
    }

    val englishBigrams: Map<String, List<String>> by lazy {
        mapOf(
            "i" to listOf("am", "will", "have"),
            "i'm" to listOf("going", "here", "ready"),
            "how" to listOf("are", "is", "much"),
            "are" to listOf("you", "we", "they"),
            "thank" to listOf("you", "god"),
            "good" to listOf("morning", "night", "luck"),
            "see" to listOf("you", "later", "soon"),
            "in" to listOf("the", "a", "my"),
            "on" to listOf("the", "my", "a"),
            "to" to listOf("the", "be", "do"),
            "for" to listOf("the", "you", "a"),
            "of" to listOf("the", "this", "my"),
            "it" to listOf("is", "was", "will"),
            "please" to listOf("send", "check", "let"),
            "let" to listOf("me", "us", "know"),
            "don't" to listOf("know", "worry", "forget"),
            "can" to listOf("you", "we", "i"),
            "will" to listOf("be", "do", "send"),
            "this" to listOf("is", "was", "will")
        )
    }

    val tamilWords: List<Pair<String, Int>> by lazy {
        val raw = """
            வணக்கம் நன்றி எப்படி இருக்கிறீர்கள் நலம் நல்லது சரி இல்லை ஆம்
            தமிழ் மொழி நாடு ஊர் வீடு குடும்பம் அம்மா அப்பா அண்ணன் தம்பி அக்கா தங்கை
            நண்பன் நண்பர் தோழி காதல் அன்பு மகிழ்ச்சி அமைதி வெற்றி முயற்சி கல்வி
            வேலை நேரம் நாள் வாரம் மாதம் ஆண்டு காலை மதியம் மாலை இரவு இன்று நாளை நேற்று
            உணவு தண்ணீர் காபி தேநீர் பழம் பால் சோறு இட்லி தோசை
            கைபேசி கணினி இணையம் மென்பொருள் விசைப்பலகை பாதுகாப்பு தனியுரிமை அமைப்புகள்
            புதிய பழைய பெரிய சிறிய நல்ல கெட்ட வேகமாக மெதுவாக எளிது கடினம்
            வாருங்கள் போங்கள் சொல்லுங்கள் கேளுங்கள் பாருங்கள் எழுதுங்கள் படியுங்கள்
            செய்யுங்கள் அனுப்புங்கள் சேமிக்கவும் நீக்கவும் மாற்றவும் தேடவும்
            என்ன ஏன் எப்போது எங்கே யார் எப்படி எத்தனை எவ்வளவு
            நான் நீ நீங்கள் நாம் நாங்கள் அவர் அவர்கள் இது அது இவை அவை
            இங்கே அங்கே உள்ளே வெளியே மேலே கீழே முன்னால் பின்னால்
            மழை வெயில் காற்று வானம் நிலா சூரியன் நட்சத்திரம் கடல் மலை ஆறு
        """.trimIndent()
        val tokens = raw.split(Regex("\\s+")).filter { it.isNotBlank() }.distinct()
        tokens.mapIndexed { index, word ->
            word to (1000 - (index * 3).coerceAtMost(800))
        }
    }

    val tamilBigrams: Map<String, List<String>> by lazy {
        mapOf(
            "எப்படி" to listOf("இருக்கிறீர்கள்", "உள்ளது", "செய்வது"),
            "நல்ல" to listOf("நாள்", "செய்தி", "விஷயம்"),
            "காலை" to listOf("வணக்கம்", "உணவு", "நேரம்"),
            "மாலை" to listOf("வணக்கம்", "நேரம்"),
            "தமிழ்" to listOf("மொழி", "நாடு", "விசைப்பலகை"),
            "மிகவும்" to listOf("நன்றி", "நல்லது", "மகிழ்ச்சி")
        )
    }
}

