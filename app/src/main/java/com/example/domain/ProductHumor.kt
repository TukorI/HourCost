package com.example.domain

import com.example.data.ImpulseCategory
import java.util.Locale

data class ProductInsight(
  val category: ImpulseCategory,
  val tag: String,
  val roast: String,
  val wasTitleShortened: Boolean = false,
)

object ProductHumor {

  private fun isGerman(locale: Locale): Boolean = locale.language.equals("de", ignoreCase = true)

  private val shopSuffixRegex = Regex(
    """\s*(?:[:|–—-]\s*(?:amazon(?:\.[a-z.]+)?|geizhals(?:\s+(?:österreich|deutschland|eu))?(?:\.[a-z.]+)?|(?:preisvergleich\s+bei\s+)?idealo(?:\.[a-z.]+)?|ebay(?:\.[a-z.]+)?|mediamarkt(?:\.[a-z.]+)?|saturn(?:\.[a-z.]+)?|otto(?:\.[a-z.]+)?|zalando(?:\.[a-z.]+)?|galaxus(?:\.[a-z.]+)?|digitec(?:\.[a-z.]+)?|kaufland(?:\.[a-z.]+)?|temu(?:\.[a-z.]+)?|aliexpress(?:\.[a-z.]+)?|best\s*buy|walmart|target|etsy|jetzt\s+online\s+kaufen).*)$""",
    RegexOption.IGNORE_CASE,
  )

  private val fluffPhrasesRegex = Regex(
    """\b(?:inkl\.?\s+[^,|]+|mit\s+bis\s+zu\s+\d+[^,|]*|bis\s+zu\s+\d+\s*(?:std\.?|stunden|hours?|h)\s*(?:akku\w*|battery)?|für\s+(?:herren|damen|kinder|unisex|jungen|mädchen)(?:\s*(?:&|und|/|,)\s*(?:herren|damen|kinder|unisex|jungen|mädchen))*|for\s+(?:men|women|kids|unisex|boys|girls)(?:\s*(?:&|and|/|,)\s*(?:men|women|kids|unisex|boys|girls))*|günstig\s+(?:online\s+)?kaufen|jetzt\s+bestellen|versandkostenfrei|kostenloser\s+versand|free\s+shipping)\b""",
    RegexOption.IGNORE_CASE,
  )

  private val trailingParenDumpRegex = Regex("""\s*\((?=[^)]*(?:,|\d+\s*(?:mm|cm|ml|gb|tb|mah|hz|w|v|db|pack|pcs|stk|h|std)))[^)]{8,}\)\s*$""", RegexOption.IGNORE_CASE)
  private val trailingColorSizeRegex = Regex("""\s*,\s*(?:schwarz|weiß|weiss|grau|silber|blau|rot|grün|beige|braun|pink|rosa|gold|black|white|grey|gray|silver|blue|red|green|beige|brown|größe|size|xl|xxl|l|m|s|xs)\b.*$""", RegexOption.IGNORE_CASE)
  private val trailingConnectorRegex = Regex("""\s+(?:und|mit|für|von|bei|in|im|am|an|zu|zum|zur|der|die|das|and|with|for|of|the|by|at|on|to)$""", RegexOption.IGNORE_CASE)

  /**
   * Turns noisy browser tab titles & Amazon SEO keyword walls into a short, readable product name.
   */
  fun shortenProductTitle(rawTitle: String, maxLength: Int = 46): String {
    var s = rawTitle
      .replace("\n", " ")
      .replace(Regex("""\s+"""), " ")
      .trim()
    if (s.isEmpty()) return ""

    // Remove trailing shop/tab suffix after pipes, dashes, etc.
    s = s.replace(shopSuffixRegex, "").trim()

    // If pipe-separated tab title has a strong first part, keep just the first part
    if (s.contains('|')) {
      val firstPart = s.substringBefore('|').trim()
      if (firstPart.split(' ').size >= 2 || firstPart.length >= 10) {
        s = firstPart
      }
    }

    // Remove long parenthetical spec dumps and SEO marketing fluff
    s = s.replace(trailingParenDumpRegex, "")
    s = s.replace(fluffPhrasesRegex, " ")

    // Trim long Amazon comma/dash SEO lists once the main product phrase has >= 3 words
    val commaParts = s.split(',').map { it.trim() }.filter { it.isNotEmpty() }
    if (commaParts.size >= 2 && (commaParts[0].split(' ').size >= 3 || commaParts[0].length >= 18)) {
      s = commaParts[0]
    } else if (s.length > 36) {
      s = s.replace(trailingColorSizeRegex, "")
    }

    // Trim trailing " – ..." or " - ..." SEO spec clauses when the prefix is already descriptive
    val dashParts = s.split(Regex("""\s+[–—-]\s+"""))
    if (dashParts.size >= 2 && (dashParts[0].split(' ').size >= 2 && dashParts[0].length >= 12)) {
      s = dashParts[0]
    }

    // Clean punctuation & trailing connectors
    s = s
      .replace(Regex("""\s+"""), " ")
      .trim(' ', '-', '–', '—', '|', ':', ',', ';', '!', '•')
    repeat(2) {
      s = s.replace(trailingConnectorRegex, "").trim(' ', '-', '–', '—', '|', ':', ',', ';')
    }

    if (s.length <= maxLength) return s

    // Cut cleanly at a word boundary
    val cut = s.substring(0, maxLength)
    val lastSpace = cut.lastIndexOf(' ')
    val bounded = if (lastSpace >= 16) cut.substring(0, lastSpace) else cut
    return bounded
      .replace(trailingConnectorRegex, "")
      .trim(' ', '-', '–', '—', '|', ':', ',', ';')
      .ifEmpty { s.take(maxLength) }
  }

  private data class MatchRule(
    val tag: String,
    val category: ImpulseCategory,
    val keywords: List<String>,
    val wordKeywords: List<String> = emptyList(),
    val roastDe: String,
    val roastEn: String,
  ) {
    val wordRegexes: List<Regex> = wordKeywords.map { kw ->
      Regex("""(?<![\p{L}\p{N}])${Regex.escape(kw)}(?![\p{L}\p{N}])""")
    }

    fun matches(haystack: String): Boolean =
      keywords.any { kw -> haystack.contains(kw) } ||
        wordRegexes.any { regex -> regex.containsMatchIn(haystack) }
  }

  private val pixelPhoneRegex = Regex("""(?<![\p{L}\p{N}])(?:google\s+pixel|pixel\s*\d)""")

  private val rules = listOf(
    MatchRule(
      tag = "gadget_accessory",
      category = ImpulseCategory.TECH,
      keywords = listOf(
        "handyhülle", "handycase", "silikonhülle", "lederhülle", "schutzfolie",
        "panzerglas", "displayfolie", "ladekabel", "ladegerät", "charger",
        "powerbank", "netzteil", "laptoptasche", "handyhalter",
        "hülle",
      ),
      wordKeywords = listOf("case", "sleeve"),
      roastDe = "Klassisches Zubehör-Portal: fängt klein an, endet bei „damit sich der Versand lohnt“.",
      roastEn = "Classic accessory rabbit hole: starts small, ends with “free shipping minimum”.",
    ),
    MatchRule(
      tag = "headphones",
      category = ImpulseCategory.TECH,
      keywords = listOf(
        "kopfhörer", "kopfhorer", "headphone", "earbuds", "in-ear", "over-ear",
        "airpods", "soundcore", "noise-cancelling", "headset",
      ),
      wordKeywords = listOf("anc", "xm4", "xm5", "buds"),
      roastDe = "Schon wieder Kopfhörer? Deine Ohren hören bald teurer als dein Kontostand.",
      roastEn = "Another pair of headphones? Your ears are living better than your bank account.",
    ),
    MatchRule(
      tag = "keyboard",
      category = ImpulseCategory.TECH,
      keywords = listOf(
        "tastatur", "keyboard", "keycaps", "gaming-maus", "trackpad",
      ),
      wordKeywords = listOf("mechanical", "mechanische", "maus", "mouse"),
      roastDe = "Tastatur-Upgrade? Deine Nachbarn bedanken sich schon für das Klick-Konzert.",
      roastEn = "Keyboard upgrade? Your roommates will love the midnight clickety-clack concert.",
    ),
    MatchRule(
      tag = "gaming",
      category = ImpulseCategory.HOBBY,
      keywords = listOf(
        "playstation", "ps5", "xbox", "nintendo", "switch oled", "switch lite",
        "steam deck", "konsole", "meta quest", "dualsense", "dualshock",
        "joy-con", "joycon", "gaming controller", "spielecontroller", "pro controller",
      ),
      wordKeywords = listOf("steam", "game", "spiel", "console", "vr", "gamepad"),
      roastDe = "Frisch für den legendären „Pile of Shame“: 100 Std. Spielzeit, 0 freie Abende.",
      roastEn = "Straight onto the legendary backlog: 100h of gameplay, 0 free evenings.",
    ),
    MatchRule(
      tag = "monitor",
      category = ImpulseCategory.TECH,
      keywords = listOf(
        "monitor", "bildschirm", "fernseher", "oled tv", "oled-tv", "oled monitor",
        "smart-tv", "smart tv", "4k tv", "beamer", "projector",
      ),
      wordKeywords = listOf("display"),
      roastDe = "Mehr Pixel, um genau dieselben drei Browser-Tabs offenzulassen.",
      roastEn = "More pixels just to keep the exact same three browser tabs open.",
    ),
    MatchRule(
      tag = "phone_tablet",
      category = ImpulseCategory.TECH,
      keywords = listOf(
        "iphone", "smartphone", "handy", "galaxy s", "ipad", "tablet", "macbook", "laptop", "notebook", "kindle", "e-reader",
      ),
      roastDe = "Dein aktuelles Gerät atmet gerade ganz schwer und hofft still auf Gnade.",
      roastEn = "Your current device is sweating quietly and praying for mercy right now.",
    ),
    MatchRule(
      tag = "smartwatch",
      category = ImpulseCategory.TECH,
      keywords = listOf(
        "smartwatch", "apple watch", "garmin watch", "garmin fenix", "garmin forerunner",
        "fitbit", "fitness-tracker", "fitnesstracker", "armbanduhr",
      ),
      wordKeywords = listOf("uhr", "watch"),
      roastDe = "Eine Uhr, die dich ein Vermögen kostet, nur um dich ans Aufstehen zu erinnern.",
      roastEn = "A gadget charging you hundreds just to remind you to stand up occasionally.",
    ),
    MatchRule(
      tag = "book",
      category = ImpulseCategory.HOBBY,
      keywords = listOf(
        "manga", "comic", "taschenbuch", "hardcover", "hörbuch", "audiobook", "fachbuch", "kochbuch", "sachbuch", "romane",
      ),
      wordKeywords = listOf("buch", "book", "novel", "roman"),
      roastDe = "Ein weiteres für den Bücherstapel, der dich schon vorwurfsvoll vom Nachttisch ansieht.",
      roastEn = "Another recruit for the nightstand stack that's already judging you.",
    ),
    MatchRule(
      tag = "shoes",
      category = ImpulseCategory.MODE,
      keywords = listOf(
        "sneaker", "stiefel", "sandalen", "nike air", "air force", "air jordan",
        "adidas samba", "adidas gazelle", "ultraboost", "new balance", "birkenstock",
        "laufschuh", "wanderschuh", "turnschuh", "sportschuh", "hausschuh", "halbschuh",
      ),
      wordKeywords = listOf("schuh", "schuhe", "boots", "shoe", "shoes"),
      roastDe = "Noch ein Paar Schuhe? Du hast zwei Füße, keinen Tausendfüßler-Vertrag.",
      roastEn = "Another pair of shoes? You have two feet, not a centipede subscription.",
    ),
    MatchRule(
      tag = "clothing",
      category = ImpulseCategory.MODE,
      keywords = listOf(
        "hoodie", "pullover", "sweater", "jacke", "jacket", "wintermantel", "wollmantel",
        "regenmantel", "trenchcoat", "jeans", "t-shirt", "bluse", "hemd", "socken", "socks",
        "mütze", "wollschal", "winterschal", "schals",
      ),
      wordKeywords = listOf("coat", "mantel", "schal", "hose", "kleid", "dress", "shirt", "cap"),
      roastDe = "Passt perfekt zu den 4 Teilen im Schrank, die immer noch ihr Etikett tragen.",
      roastEn = "Will look great next to the 4 closet items still wearing their price tags.",
    ),
    MatchRule(
      tag = "bag",
      category = ImpulseCategory.MODE,
      keywords = listOf(
        "rucksack", "backpack", "handtasche", "umhängetasche", "sporttasche",
        "reisetasche", "bauchtasche", "einkaufstasche", "geldbörse", "portemonnaie",
        "wallet", "koffer", "suitcase",
      ),
      wordKeywords = listOf("tote", "bag", "tasche"),
      roastDe = "Eine neue Tasche, damit du den alten Krempel stilvoller mit dir herumträgst.",
      roastEn = "A new bag to carry the exact same clutter in slightly fancier style.",
    ),
    MatchRule(
      tag = "coffee",
      category = ImpulseCategory.HOME,
      keywords = listOf(
        "kaffee", "coffee", "espresso", "siebträger", "milchaufschäumer", "wasserkocher",
        "kettle", "french press", "thermobecher", "stanley cup", "stanley quencher", "tasse",
      ),
      wordKeywords = listOf("mug"),
      roastDe = "Barista-Fantasie erkannt: noch ein Gerät, das jeden Morgen entkalkt werden will.",
      roastEn = "Barista dream detected: another appliance waiting to be descaled tomorrow.",
    ),
    MatchRule(
      tag = "kitchen",
      category = ImpulseCategory.HOME,
      keywords = listOf(
        "heißluftfritteuse", "airfryer", "air fryer", "küchenmixer", "stabmixer", "standmixer",
        "blender", "pfanne", "kochtopf", "küchenmesser", "kochmesser", "brotmesser", "messerblock",
        "messerset", "toaster", "waffeleisen", "küche", "kitchen", "brotdose", "lunchbox", "trinkflasche",
      ),
      wordKeywords = listOf("topf", "bottle", "mixer", "messer"),
      roastDe = "Die Küchenschublade ist zwar schon voll – aber diesmal kochst du „wirklich“ öfter!",
      roastEn = "The kitchen cabinet is already overflowing, yet this time you'll “totally cook more”.",
    ),
    MatchRule(
      tag = "decor",
      category = ImpulseCategory.HOME,
      keywords = listOf(
        "kerze", "duftkerze", "candle", "lampe", "leuchte", "lichterkette", "vase",
        "kissen", "pillow", "blanket", "teppich", "deko", "pflanze", "stuhl", "sofa", "regal",
        "schreibtisch", "esstisch", "couchtisch", "nachttisch", "beistelltisch",
      ),
      wordKeywords = listOf("led", "decke", "rug", "plant", "chair", "tisch", "desk", "poster", "posters"),
      roastDe = "Sehr gemütlich. Nur dein Kontostand bekommt davon romantisches Flackern.",
      roastEn = "Super cozy vibes. Only your bank balance will flicker nervously.",
    ),
    MatchRule(
      tag = "tool",
      category = ImpulseCategory.HOME,
      keywords = listOf(
        "bohrer", "akkuschrauber", "werkzeug", "schraubendreher", "staubsauger", "vacuum", "wischroboter",
      ),
      wordKeywords = listOf("tool", "drill"),
      roastDe = "Einmal ein Regal anschrauben, danach lebenslanger Adel im Keller.",
      roastEn = "Assembles one shelf this weekend, then retires to the basement forever.",
    ),
    MatchRule(
      tag = "lego",
      category = ImpulseCategory.HOBBY,
      keywords = listOf(
        "lego", "klemmbaustein", "bausatz", "puzzle", "brettspiel", "board game", "modellbau", "funko",
      ),
      wordKeywords = listOf("figur", "figure"),
      roastDe = "Bauen macht 2 Stunden glücklich. Staubwischen im Regal die nächsten 4 Jahre.",
      roastEn = "Fun to build for 2 hours. Fun to dust off the shelf for the next 4 years.",
    ),
    MatchRule(
      tag = "fitness",
      category = ImpulseCategory.HOBBY,
      keywords = listOf(
        "hantel", "dumbbell", "yogamatte", "yoga", "fitness", "protein", "creatin",
        "fahrrad", "wandern", "camping", "isomatte", "garmin edge",
      ),
      wordKeywords = listOf("bike", "zelt", "tent"),
      roastDe = "Neues Sportzeug? Die Motivation joggt bekanntlich immer schneller weg als wir.",
      roastEn = "Fresh gear! Too bad motivation always sprints away faster than we do.",
    ),
    MatchRule(
      tag = "beauty",
      category = ImpulseCategory.SONSTIGES,
      keywords = listOf(
        "parfum", "parfüm", "perfume", "serum", "gesichtscreme", "handcreme", "hautcreme",
        "feuchtigkeitscreme", "sonnencreme", "tagescreme", "nachtcreme", "cream",
        "skincare", "hautpflege", "lippenstift", "makeup", "shampoo", "rasierer", "föhn",
      ),
      wordKeywords = listOf("creme"),
      roastDe = "Die Beauty-Industrie verspricht Jugend – liefert aber meist nur ein volles Badregal.",
      roastEn = "Promises eternal glow — usually delivers a crowded bathroom shelf.",
    ),
    MatchRule(
      tag = "gadget",
      category = ImpulseCategory.TECH,
      keywords = listOf(
        "kabel", "ladekabel", "ladegerät", "charger", "powerbank", "adapter", "usb-c",
        "handyhülle", "schutzfolie", "festplatte", "kamera", "webcam",
        "mikrofon", "lautsprecher", "speaker", "bluetooth", "router", "drohne", "drucker",
        "network switch", "hdmi switch",
      ),
      wordKeywords = listOf("hub", "hülle", "case", "ssd"),
      roastDe = "Klassisches Kleinkram-Portal: fängt klein an, endet bei „damit sich der Versand lohnt“.",
      roastEn = "Classic gadget rabbit hole: starts small, ends with “free shipping minimum”.",
    ),
  )

  fun analyzeProduct(
    title: String,
    url: String = "",
    locale: Locale = Locale.getDefault(),
  ): ProductInsight {
    val haystack = "${title.lowercase(Locale.ROOT)} ${url.lowercase(Locale.ROOT)}"
    val de = isGerman(locale)
    val matched = rules.firstOrNull { rule ->
      rule.matches(haystack) || (rule.tag == "phone_tablet" && pixelPhoneRegex.containsMatchIn(haystack))
    }
    if (matched != null) {
      return ProductInsight(
        category = matched.category,
        tag = matched.tag,
        roast = if (de) matched.roastDe else matched.roastEn,
      )
    }

    val fallbackRoast = when {
      haystack.contains("amazon.") || haystack.contains("amzn.") ->
        if (de) "Amazon will’s in 24 Std. liefern – genau deshalb warten wir erst mal ab."
        else "Amazon wants it on your doorstep tomorrow — exact reason to wait first."
      haystack.contains("geizhals.") || haystack.contains("idealo.") ->
        if (de) "Preisvergleich ist clever. Gar nicht kaufen spart trotzdem immer 100 %."
        else "Price hunting is smart. Skipping it still saves a clean 100%."
      haystack.contains("temu.") || haystack.contains("aliexpress.") ->
        if (de) "Verdächtig billig = meistens verdächtig kurzlebig. Erst mal durchatmen."
        else "Suspiciously cheap usually means suspiciously disposable. Take a breather."
      haystack.contains("zalando.") || haystack.contains("asos.") ->
        if (de) "Gratis-Retoure klingt harmlos – dein Schrank und Paketbote sehen das anders."
        else "Free returns sound harmless — your closet and courier politely disagree."
      title.isNotBlank() ->
        if (de) "Sieht verdächtig nach „Brauch ich heute unbedingt“-Moment aus. Erst abkühlen!"
        else "Looks suspiciously like a “need this today” moment. Let it cool down!"
      else -> ""
    }
    return ProductInsight(
      category = ImpulseCategory.SONSTIGES,
      tag = "generic",
      roast = fallbackRoast,
    )
  }
}
