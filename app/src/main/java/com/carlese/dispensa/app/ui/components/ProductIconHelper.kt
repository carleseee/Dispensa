package com.carlese.dispensa.app.ui.components

/**
 * Smart, keyword-based product icon (emoji) chosen from the product name.
 *
 * Rules are ordered from most specific to most generic, and the first keyword
 * contained in the (lowercased) product name wins. When nothing matches, a
 * sensible fallback is picked from the product category.
 */
private val productEmojiRules: List<Pair<List<String>, String>> = listOf(
    listOf("latte", "milk") to "🥛",
    listOf("yogurt", "yoghurt") to "🥣",
    listOf(
        "mozzarella", "formaggio", "parmigiano", "grana", "pecorino", "ricotta",
        "fontina", "gorgonzola", "stracchino", "cheese"
    ) to "🧀",
    listOf("burro", "butter", "margarina") to "🧈",
    listOf("uova", "uovo", "egg") to "🥚",
    listOf("pane", "baguette", "panino", "panini", "toast", "focaccia", "pancarrè", "bread") to "🍞",
    listOf(
        "pasta", "spaghetti", "rigatoni", "penne", "fusilli", "maccheroni",
        "lasagne", "gnocchi", "tortellini", "ravioli", "tagliatelle"
    ) to "🍝",
    listOf("riso", "risotto", "rice") to "🍚",
    listOf("farina", "flour") to "🌾",
    listOf("zucchero", "sugar") to "🍬",
    listOf("sale ", " sale", "sale", "salt") to "🧂",
    listOf("olio", "olive oil", "oil") to "🫒",
    listOf("aceto", "vinegar") to "🧴",
    listOf("miele", "honey") to "🍯",
    listOf("marmellata", "confettura", "nutella", "crema spalmabile", "jam") to "🍓",
    listOf("pomodoro", "pomodori", "passata", "pelati", "tomato", "pomodorini") to "🍅",
    listOf("mela", "mele", "apple") to "🍎",
    listOf("banana", "banane") to "🍌",
    listOf("arancia", "arance", "orange") to "🍊",
    listOf("limone", "limoni", "lemon") to "🍋",
    listOf("uva", "grapes") to "🍇",
    listOf("fragola", "fragole", "strawberry") to "🍓",
    listOf("anguria", "melone", "watermelon") to "🍉",
    listOf("pesca", "pesche", "peach") to "🍑",
    listOf("albicocca", "albicocche", "apricot") to "🍑",
    listOf("ciliegia", "ciliegie", "cherry") to "🍒",
    listOf("pera", "pere", "pear") to "🍐",
    listOf("kiwi") to "🥝",
    listOf("ananas", "pineapple") to "🍍",
    listOf("mirtillo", "mirtilli", "lampone", "lamponi", "blueberry", "raspberry") to "🫐",
    listOf("prugna", "prugne", "susine", "plum", "fico", "fichi", "fig") to "🍑",
    listOf("cachi", "caco", "mandarino", "mandarini", "clementina", "pompelmo") to "🍊",
    listOf("avocado") to "🥑",
    listOf("cocomero") to "🍉",
    listOf("mango") to "🥭",
    listOf("papaya") to "🍈",
    listOf("datteri", "dattero", "dates") to "🌴",
    listOf("melanzana", "melanzane", "eggplant") to "🍆",
    listOf("zucchina", "zucchine", "zucchino", "courgette") to "🥒",
    listOf("cetriolo", "cetrioli", "cucumber") to "🥒",
    listOf("zucca", "pumpkin") to "🎃",
    listOf("finocchio", "finocchi", "sedano", "celery") to "🥬",
    listOf("asparagi", "asparago", "asparagus", "carciofo", "carciofi", "artichoke") to "🌿",
    listOf("fagiolini", "barbabietola", "beetroot") to "🫛",
    listOf("zenzero", "ginger") to "🫚",
    listOf("peperoncino", "peperoncini", "chili", "chilli") to "🌶️",
    listOf("carota", "carote", "carrot") to "🥕",
    listOf("patata", "patate", "potato") to "🥔",
    listOf("cipolla", "cipolle", "onion") to "🧅",
    listOf("aglio", "garlic") to "🧄",
    listOf("peperone", "peperoni", "pepper") to "🫑",
    listOf("insalata", "lattuga", "rucola", "spinaci", "lettuce", "salad") to "🥬",
    listOf("broccoli", "broccolo") to "🥦",
    listOf("mais", "corn") to "🌽",
    listOf("fungo", "funghi", "mushroom") to "🍄",
    listOf(
        "pesce", "salmone", "tonno", "merluzzo", "fish", "gambero", "gamberi",
        "shrimp", "vongole", "cozze"
    ) to "🐟",
    listOf("carne", "manzo", "vitello", "maiale", "beef", "steak", "bistecca") to "🥩",
    listOf("pollo", "tacchino", "chicken", "turkey") to "🍗",
    listOf("prosciutto", "salame", "pancetta", "bacon", "mortadella", "ham", "bresaola") to "🥓",
    listOf("salsiccia", "wurstel", "hotdog", "sausage") to "🌭",
    listOf("caffè", "caffe", "coffee", "espresso") to "☕",
    listOf("tè", "tea") to "🍵",
    listOf("succo", "juice") to "🧃",
    listOf("vino", "wine", "prosecco", "spumante") to "🍷",
    listOf("birra", "beer") to "🍺",
    listOf("acqua", "water") to "💧",
    listOf("coca", "cola", "bibita", "aranciata", "soda", "energy drink") to "🥤",
    listOf("cioccolato", "cioccolata", "chocolate") to "🍫",
    listOf("biscotto", "biscotti", "cookie", "cracker", "wafer") to "🍪",
    listOf("torta", "dolce", "cake", "brioche", "cornetto") to "🎂",
    listOf("gelato", "ice cream") to "🍦",
    listOf("cereali", "cereal", "cornflakes", "muesli") to "🥣",
    listOf("noci", "mandorle", "nocciole", "arachidi", "nuts", "peanut", "pistacchi") to "🥜",
    listOf("patatine", "chips") to "🍟",
    listOf("surgelat", "gelo", "frozen") to "🧊",
    listOf("sugo", "salsa", "sauce", "ragù", "ragu", "pesto", "maionese", "ketchup") to "🥫",
    listOf("scatoletta", "in scatola", "canned", "conserva", "sottaceti") to "🥫",
    listOf("fagioli", "ceci", "lenticchie", "legumi", "beans", "lentils", "chickpeas") to "🫘",
    listOf("piselli", "peas") to "🫛",
    listOf("pesto", "basilico") to "🌿",
    listOf("pizza", "focaccia") to "🍕",
    listOf("sushi", "sashimi") to "🍣",
    // More Italian supermarket products and synonyms.
    listOf("panna", "cream", "mascarpone", "philadelphia", "formaggino", "sottiletta", "scamorza", "provola", "taleggio", "brie", "camembert", "feta", "emmental", "groviera", "halloumi", "asiago") to "🧀",
    listOf("budino", "panna cotta", "tiramisù", "tiramisu", "cheesecake", "crema pasticcera", "semifreddo") to "🍮",
    listOf("kefir", "skyr", "latte fermentato", "latte vegetale", "latte di soia", "latte di mandorla", "latte di avena") to "🥛",
    listOf("prosciutto cotto", "prosciutto crudo", "speck", "coppa", "guanciale", "lardo", "soppressata", "nduja", "salame", "salsiccia", "cotechino", "zampone") to "🥓",
    listOf("agnello", "capretto", "coniglio", "anatra", "cinghiale", "fegato", "trippa", "costine", "arrosto", "polpette") to "🍖",
    listOf("branzino", "orata", "trota", "platessa", "sogliola", "pesce spada", "baccalà", "stoccafisso", "calamari", "seppie", "polpo", "scampi", "ostriche", "surimi", "sardine", "acciughe", "sgombro") to "🐟",
    listOf("cavolfiore", "cavolo", "verza", "cavolini", "cicoria", "radicchio", "indivia", "bietola", "coste", "scarola", "verza") to "🥬",
    listOf("fave", "taccole", "edamame", "germogli", "soia", "tofu", "tempeh", "seitan", "falafel", "burger vegetale") to "🌱",
    listOf("funghi porcini", "champignon", "tartufo", "funghetti") to "🍄",
    listOf("melagrana", "melograno", "lime", "bergamotto", "cedro", "nespole", "ribes", "more", "cocco", "frutto della passione", "maracuja", "dattero", "datteri") to "🍇",
    listOf("ciabatta", "pagnotta", "rosetta", "michetta", "piadina", "tigella", "grissini", "taralli", "friselle", "fette biscottate", "croissant", "cornetto", "muffin", "bagel") to "🥖",
    listOf("cous cous", "couscous", "farro", "orzo", "quinoa", "bulgur", "polenta", "semolino") to "🌾",
    listOf("besciamella", "senape", "maionese", "ketchup", "tabasco", "salsa di soia", "soia sauce", "salsa barbecue", "salsa piccante") to "🥫",
    listOf("polpa", "concentrato", "passata di pomodoro", "pomodori pelati", "sugo pronto") to "🍅",
    listOf("tonno in scatola", "sgombro in scatola", "sardine in scatola", "acciughe in scatola") to "🐟",
    listOf("detersivo", "sapone", "shampoo", "bagnoschiuma", "dentifricio", "deodorante", "crema corpo", "crema viso", "crema solare", "lozione", "gel doccia", "rasoio", "assorbenti") to "🧴",
    listOf("carta igienica", "carta da cucina", "tovaglioli", "sacchetti", "spugna", "candeggina", "ammorbidente", "sgrassatore", "detergente", "disinfettante", "sacchi immondizia") to "🧻",
    listOf("crocchette", "cibo per gatto", "cibo per cane", "umido gatto", "umido cane", "snack per cani", "snack per gatti") to "🐾",
    listOf("popcorn", "caramelle", "gomme", "merendine", "snack", "patatine", "tarallini") to "🍿",
    listOf("pinoli", "anacardi", "noci pecan", "castagne", "marroni", "semi di girasole", "semi di zucca", "semi di lino", "chia") to "🥜",
    listOf("sciroppo", "sciroppo d'acero", "miele") to "🍯",
    listOf("tè freddo", "tè verde", "tisana", "camomilla", "infuso") to "🍵",
    listOf("frullato", "smoothie", "centrifuga", "nettare", "sciroppo di frutta") to "🧃",
    listOf("vino rosso", "vino bianco", "vino rosato", "spumante", "prosecco", "champagne", "liquore", "gin", "rum", "vodka", "whisky", "whiskey", "limoncello") to "🍷",
    listOf("birra", "birra artigianale", "lager", "ipa", "weiss") to "🍺",
    listOf("gelato", "ghiacciolo", "sorbetto", "granita") to "🍦",
    listOf("pane in cassetta", "pancarrè", "pane bianco", "pane integrale", "pane ai cereali") to "🍞",
    listOf("pasta fresca", "tortellini", "ravioli", "gnocchi", "lasagne", "cannelloni") to "🍝",
    listOf("riso basmati", "riso arborio", "riso carnaroli", "riso venere", "riso jasmine") to "🍚",
    listOf("olio extravergine", "olio evo", "olio di oliva", "olio di semi", "olio di girasole") to "🫒",
    listOf("aceto balsamico", "aceto di vino", "aceto di mele") to "🧴",
    listOf("sale grosso", "sale fino", "sale marino", "pepe nero", "pepe bianco", "peperoncino in polvere") to "🧂",
    listOf("zucchero di canna", "zucchero a velo", "zucchero semolato", "dolcificante") to "🍬"
)

fun productEmojiFor(name: String, category: String = ""): String {
    val normalized = name.lowercase().trim()
    if (normalized.isNotBlank()) {
        for ((keywords, emoji) in productEmojiRules) {
            if (keywords.any { keyword -> matchesProductKeyword(normalized, keyword) }) return emoji
        }
    }
    val cat = category.lowercase()
    return when {
        "frutta" in cat || "verdura" in cat -> "🥬"
        "latt" in cat -> "🧀"
        "surgel" in cat -> "🧊"
        "bevand" in cat -> "🥤"
        "fresch" in cat || "frigo" in cat -> "🧊"
        "dispensa" in cat -> "🥫"
        else -> "🍽️"
    }
}

/**
 * Short ASCII keywords (mela, pera, uva, pane…) must match as whole words so
 * that e.g. "mela" does not fire on "melanzana". Longer or accented keywords
 * fall back to a plain substring match.
 */
private fun matchesProductKeyword(text: String, keyword: String): Boolean {
    val plainAsciiShort = keyword.length <= 4 && keyword.all { it in 'a'..'z' }
    if (!plainAsciiShort) return text.contains(keyword)
    return Regex("(^|[^a-z])${Regex.escape(keyword)}([^a-z]|$)").containsMatchIn(text)
}
