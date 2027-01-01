package com.leissa.slimtrack.data

import com.leissa.slimtrack.util.foldForMatching

/** Typical amounts of a food in grams, or millilitres for drinks. */
data class Portion(val small: Int, val medium: Int, val large: Int)

/**
 * Foods that share a portion. A word matches the end of a word in the food's name,
 * because German compounds end in what the food is: "suppe" covers "Tomatensuppe".
 * A leading "=" requires the whole word, for endings that are too common otherwise.
 *
 * [raw] replaces [portion] for names marked "roh", for foods that gain weight in the pot.
 */
private class PortionRule(val portion: Portion, words: String, val raw: Portion = portion) {
    private val exact: Set<String>
    private val endings: List<String>

    init {
        val (whole, suffixes) = words.trim().split(Regex("\\s+")).partition { it.startsWith("=") }
        exact = whole.map { foldForMatching(it.drop(1)) }.toSet()
        endings = suffixes.map(::foldForMatching)
    }

    fun matches(word: String): Boolean = word in exact || endings.any(word::endsWith)
}

/** For foods no rule knows: a rough entry in the diary beats a missing one. */
internal val GENERIC_PORTION = Portion(100, 200, 300)

private val DRY_STARCH = Portion(60, 90, 125)

/**
 * Everyday estimates, not nutrition advice. The first matching rule wins, so specific
 * foods come before general ones: "Milchreis" before "Reis", and "Reis" before "Eis".
 */
private val RULES = listOf(
    // Dishes
    PortionRule(Portion(150, 250, 350), "pizzabaguette pizzabaguettes"),
    PortionRule(Portion(250, 350, 450), "pizza pizzen pizzas flammkuchen calzone"),
    PortionRule(Portion(250, 350, 500), "=döner kebab lahmacun dürüm shawarma gyros burrito wrap"),
    PortionRule(Portion(250, 350, 500), "lasagne cannelloni moussaka auflauf gratin casserole"),
    PortionRule(Portion(100, 200, 350), "sushi"),
    PortionRule(Portion(250, 350, 500), "risotto paella curry chili eintopf stew"),
    PortionRule(Portion(200, 300, 450), "suppe suppen soup brühe bouillon kraftbrühe"),
    PortionRule(Portion(100, 150, 250), "pommes fries kroketten wedges rösti kartoffelpuffer"),
    PortionRule(Portion(150, 250, 350), "kartoffelsalat nudelsalat reissalat couscoussalat"),
    PortionRule(Portion(100, 150, 250), "fleischsalat wurstsalat heringssalat eiersalat geflügelsalat"),
    PortionRule(Portion(80, 150, 250), "salat salad coleslaw rucola endivie"),
    PortionRule(Portion(150, 250, 350), "ravioli maultaschen tortellini gnocchi schupfnudeln"),
    PortionRule(Portion(100, 200, 300), "knödel klöße kloß dumplings"),
    PortionRule(Portion(60, 75, 120), "krapfen donut muffin muffins donuts"),
    PortionRule(Portion(100, 200, 300), "pfannkuchen crepe crêpes pancake pancakes kaiserschmarrn"),
    PortionRule(Portion(100, 150, 200), "omelett omelette rührei rühreier spiegelei spiegeleier"),

    // Sides and breakfast
    PortionRule(Portion(200, 300, 400), "milchreis grießbrei porridge haferbrei milchsuppe"),
    PortionRule(
        Portion(150, 250, 350),
        "teigwaren nudeln nudel spaghetti pasta penne makkaroni tagliatelle fusilli spätzle noodles",
        raw = DRY_STARCH,
    ),
    PortionRule(
        Portion(40, 60, 90),
        "müsli müslimischung granola muesli cornflakes flakes haferflocken flocken cerealien cereal",
    ),
    PortionRule(Portion(50, 100, 150), "beereis"),
    PortionRule(
        Portion(125, 180, 250),
        "reis =rice bulgur couscous quinoa polenta hirse",
        raw = DRY_STARCH,
    ),
    PortionRule(Portion(150, 250, 350), "kartoffelpüree kartoffelbrei pellkartoffeln"),
    PortionRule(Portion(150, 220, 300), "kartoffel kartoffeln potato potatoes"),
    PortionRule(Portion(10, 15, 25), "knäckebrot crispbread zwieback"),
    PortionRule(Portion(50, 70, 100), "brötchen semmel bagel laugengebäck brezel bretzel"),
    PortionRule(Portion(45, 90, 135), "brot toast toastbrot bread baguette ciabatta"),
    PortionRule(Portion(50, 70, 90), "croissant croissants hörnchen"),
    PortionRule(Portion(25, 40, 60), "riegel"),

    // Sweets and snacks, before the fruit, nuts and milk they are named after
    PortionRule(Portion(15, 30, 50), "lebkuchen keks kekse plätzchen cookies cookie waffeln waffel"),
    PortionRule(Portion(80, 120, 180), "kuchen torte stollen cake strudel tarte"),
    PortionRule(Portion(20, 35, 50), "schokolade chocolate pralinen praline =nougat marzipan"),
    PortionRule(Portion(25, 50, 100), "chips gummibärchen fruchtgummi bonbons lakritz popcorn flips"),
    PortionRule(Portion(50, 100, 150), "eis eiscreme sorbet =ice"),
    PortionRule(Portion(100, 150, 250), "pudding quarkspeise mousse grütze"),

    // Spreads, fats and sauces
    PortionRule(Portion(5, 10, 20), "butter margarine schmalz mayonnaise"),
    PortionRule(Portion(5, 10, 20), "öl =oil"),
    PortionRule(Portion(15, 20, 30), "konfitüre marmelade honig honey jam nutella erdnussbutter"),
    PortionRule(Portion(15, 30, 50), "dressing ketchup tomatenketchup senf pesto"),
    PortionRule(Portion(50, 100, 150), "sauce soße saucen sosse"),

    // Dairy and eggs
    PortionRule(Portion(100, 150, 250), "joghurt yogurt yoghurt skyr kefir"),
    PortionRule(Portion(50, 125, 250), "quark speisequark"),
    PortionRule(Portion(20, 30, 50), "frischkäse frischkäsezubereitung schmelzkäse"),
    PortionRule(Portion(50, 80, 150), "fleischkäse leberkäse"),
    PortionRule(
        Portion(25, 50, 80),
        "käse cheese gouda emmentaler camembert mozzarella feta limburger parmesan edamer brie tilsiter",
    ),
    PortionRule(Portion(15, 30, 50), "sahne =cream schmand kondensmilch"),
    PortionRule(Portion(50, 60, 120), "hühnerei =ei =eier =egg =eggs"),

    // Drinks
    PortionRule(Portion(40, 60, 100), "espresso"),
    PortionRule(Portion(150, 250, 400), "kaffee coffee cappuccino latte macchiato tee =tea kakao"),
    PortionRule(Portion(330, 500, 1000), "bier =beer pilsner hefeweizen radler =pils"),
    PortionRule(Portion(100, 200, 250), "=wein weißwein rotwein roséwein glühwein apfelwein schaumwein =wine sekt prosecco"),
    PortionRule(Portion(20, 40, 60), "likör schnaps wodka whisky rum =gin"),
    PortionRule(
        Portion(200, 330, 500),
        "limonade cola fruchtsaftgetränk milchmischgetränk milkshake smoothie cocktail wasser",
    ),
    PortionRule(Portion(150, 200, 300), "saft juice milch vollmilch =milk drink buttermilch"),

    // Meat, sausage and fish
    PortionRule(Portion(100, 150, 250), "currywurst bratwurst rostbratwurst würstchen frankfurter =wiener"),
    PortionRule(
        Portion(20, 40, 80),
        "wurst salami schinken =ham speck aufschnitt =bacon lyoner mortadella",
    ),
    PortionRule(Portion(100, 150, 250), "schnitzel steak kotelett frikadelle frikadellen cordon"),
    PortionRule(Portion(150, 250, 350), "gulasch ragout frikassee geschnetzeltes"),
    PortionRule(Portion(150, 250, 350), "keule schenkel haxe"),
    PortionRule(Portion(30, 50, 90), "nuggets"),
    PortionRule(
        Portion(100, 150, 200),
        "fleisch hähnchen chicken pute schwein rind kalb lamm schaf ente gans wild braten beef pork " +
            "turkey filet brust brustfilet tofu",
    ),
    PortionRule(
        Portion(100, 150, 200),
        "fisch fish lachs salmon forelle thunfisch tuna kabeljau seelachs dorsch rotbarsch hering " +
            "makrele zander scholle heilbutt fischstäbchen garnele garnelen shrimps pollack karpfen",
    ),
    PortionRule(
        Portion(180, 250, 350),
        "=burger =hamburger =cheeseburger =chickenburger =fischburger =veggieburger",
    ),

    // Fruit, vegetables and nuts
    PortionRule(
        Portion(15, 30, 50),
        "nüsse =nuss =nuts mandel mandeln almonds erdnuss haselnuss walnuss cashew cashews " +
            "pistazie pistazien sonnenblumenkerne kürbiskerne rosinen",
    ),
    PortionRule(Portion(120, 160, 220), "=apfel =apple birne pear orange apfelsine pfirsich peach nektarine"),
    PortionRule(Portion(90, 120, 150), "banane banana"),
    PortionRule(Portion(40, 60, 80), "mandarine clementine aprikose pflaume kiwi feige"),
    PortionRule(Portion(150, 250, 400), "melone wassermelone =melon ananas mango"),
    PortionRule(
        Portion(75, 125, 200),
        "beere beeren berries strawberries trauben weintraube grapes kirsche kirschen kompott apfelmark obstsalat",
    ),
    PortionRule(Portion(50, 75, 150), "avocado"),
    PortionRule(Portion(50, 100, 150), "zwiebel zwiebeln"),
    PortionRule(
        Portion(100, 150, 250),
        "gemüse gemüsemischung vegetables blumenkohl rosenkohl kohl broccoli brokkoli spinat spargel " +
            "karotte karotten möhren carrots tomate tomaten tomato tomatoes gurke gurken cucumber " +
            "paprika gemüsepaprika zucchini aubergine champignon champignons pilze kohlrabi sauerkraut " +
            "bohne bohnen beans erbse erbsen peas linsen kichererbsen mais zuckermais kürbis porree " +
            "wirsing mangold kaisergemüse",
    ),
)

/** Concentrated, dried or partial foods, for which the plain food's portion is far too large. */
private val CONCENTRATED = listOf(
    "pulver", "mehl", "stärke", "extrakt", "konzentrat", "getrocknet", "würfel", "essig",
    "kleie", "grieß", "gepufft", "hefe", "eigelb", "eiklar",
    "powder", "flour", "dried",
).map(::foldForMatching)

private val PARENTHESES = Regex("\\([^)]*\\)")
private val WORD_BREAK = Regex("[^\\p{L}\\p{N}-]+")

/** Alcohol content, whose "vol" would otherwise pass for an oil. */
private val ALCOHOL = Regex("% vol\\b")

/** What follows describes ingredients or preparation: "Spaghetti mit Tomatensauce". */
private val DETAILS = Regex(",| (?:mit|für|fur|in|im|aus|with|for|from|und|and) ")

/**
 * The typical portion of a food judged by its German or English name, [GENERIC_PORTION]
 * when the name is unknown, or `null` for powders and the like, which are used by the spoon.
 */
fun typicalPortion(foodName: String): Portion? {
    val plain = foldForMatching(foodName).replace(ALCOHOL, " ")
    val allWords = headWords(plain)
    if (allWords.any { word -> CONCENTRATED.any(word::endsWith) }) return null

    val words = headWords(plain.replace(PARENTHESES, " ").split(DETAILS, limit = 2).first())
    val rule = RULES.firstOrNull { rule -> words.any(rule::matches) } ?: return GENERIC_PORTION
    return if ("roh" in allWords) rule.raw else rule.portion
}

/** The words of a name; "Sahne-Windbeutel" counts as "Windbeutel", which is what it is. */
private fun headWords(text: String): List<String> =
    text.split(WORD_BREAK)
        .map { it.trim('-').substringAfterLast('-') }
        .filter(String::isNotEmpty)
