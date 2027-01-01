package com.leissa.slimtrack.data

import com.leissa.slimtrack.util.foldForMatching

/**
 * One way to read a search: every term must occur in a food's name. A leading or
 * trailing space in a term stands for a word boundary, see [searchableWords].
 */
internal data class SearchVariant(val terms: List<String>) {
    private val text: String = terms.joinToString(" ") { it.trim() }

    fun matches(words: String): Boolean = terms.all(words::contains)

    /**
     * Lower is better. Unlike for typed text, a compound that ends in the term counts as
     * much as one that starts with it: bread is "Roggenbrot" rather than "Brotsuppe".
     */
    fun rank(foldedName: String, words: String): Int {
        val firstWord = " " + words.trim().substringBefore(' ') + " "
        return when {
            foldedName == text -> 0
            // Not "Joghurt-Dip", which only looks like a yogurt once it is split into words.
            foldedName.startsWith("$text ") -> 1
            terms.first() in firstWord -> 2
            " " + terms.first().trimStart() in words -> 3
            else -> 4
        }
    }
}

/**
 * English (and some regional German) names for what the BLS table calls something else.
 *
 * Each line reads "names = BLS terms", both separated by commas. Names may have several
 * words and are given in the singular. A "_" in a term marks a word boundary, for terms
 * that hide in unrelated words otherwise: "_ei_" is not in "Reis", "öl_" not in "Kohl".
 */
private const val FOODS = """
    yogurt, yoghurt = joghurt
    cheese = käse_
    cream cheese = frischkäse
    cottage cheese, hüttenkäse = körniger frischkäse
    cheesecake, cheese cake = käsekuchen
    hard cheese = hartkäse
    curd, topfen = quark
    cream = sahne_, rahm_
    whipped cream, whipping cream = schlagsahne
    sour cream = saure sahne, sauerrahm
    milk = milch
    whole milk = vollmilch
    skim milk, skimmed milk = magermilch, entrahmt
    condensed milk, evaporated milk = kondensmilch
    milk powder, powdered milk = milchpulver
    soy milk, soya milk, soy drink = sojadrink
    oat milk, oat drink = haferdrink
    almond milk, almond drink = mandeldrink
    rice milk, rice drink = reisdrink
    whey = molke
    egg = hühnerei, _ei_, _eier_
    egg yolk, yolk = eigelb
    egg white = eiklar
    scrambled egg = rührei
    fried egg = spiegelei
    omelette, omelet = omelett
    oil = öl_
    olive oil = olivenöl
    sunflower oil = sonnenblumenöl
    rapeseed oil, canola oil = rapsöl

    bread = brot_
    white bread = weißbrot
    wholemeal bread, whole wheat bread, wholegrain bread = vollkornbrot
    rye bread = roggenbrot
    crispbread, crisp bread = knäckebrot
    bread roll, roll, bun, semmel, schrippe = brötchen
    pretzel = brezel
    flour = mehl_
    oat = hafer
    oatmeal = porridge, haferflocken
    rolled oat = haferflocken
    muesli, granola = müsli
    wheat = weizen
    rye = roggen
    barley = gerste
    spelt = dinkel
    millet = hirse
    buckwheat = buchweizen
    semolina = grieß
    bran = kleie
    rice = _reis
    rice pudding = milchreis
    rice cake = reiswaffel
    pasta = teigwaren
    noodle = nudel, teigwaren
    spaghetti, macaroni, penne = teigwaren
    dumpling = knödel, klöße
    corn = mais
    sweetcorn, sweet corn = zuckermais
    starch = stärke
    yeast = hefe
    baking powder = backpulver

    potato, erdapfel = kartoffel
    sweet potato = süßkartoffel
    mashed potato = kartoffelpüree
    fried potato = bratkartoffeln
    potato salad = kartoffelsalat
    potato pancake, hash brown = kartoffelpuffer
    french fry, fry = pommes
    potato chip, crisp, potato crisp = kartoffelchips

    meat = fleisch
    beef = rind
    pork = schwein
    veal = kalb
    lamb = lamm
    mutton = hammel, schaf
    chicken = hähnchen, huhn, hühner
    turkey, truthahn = pute
    duck = _ente_, _enten
    goose = _gans_, gänse
    rabbit = kaninchen
    venison, deer = hirsch, _reh
    wild boar = wildschwein
    poultry = geflügel
    minced meat, ground meat, mince = hackfleisch
    minced beef, ground beef = rind hackfleisch, rinderhackfleisch
    minced pork, ground pork = schwein hackfleisch
    ham = schinken
    bacon = speck
    sausage = wurst, würstchen
    liver sausage = leberwurst
    liver = leber_
    kidney = niere
    heart = _herz
    tongue = zunge
    breast = brust
    thigh = oberschenkel, keule
    drumstick = unterschenkel, keule
    leg = keule
    wing = flügel
    chop, cutlet = kotelett
    meatball = frikadelle, fleischklößchen
    meat loaf, meatloaf = hackbraten
    goulash = gulasch
    roast = braten_
    skin = haut

    fish = fisch
    fish finger, fish stick = fischstäbchen
    salmon = lachs
    tuna = thunfisch
    cod = kabeljau
    pollock, pollack = seelachs
    herring = hering
    mackerel = makrele
    trout = forelle
    anchovy = sardelle
    halibut = heilbutt
    plaice = scholle
    sole = seezunge
    carp = karpfen
    eel = _aal
    shrimp, prawn = garnele, krabbe
    crab = krabbe, krebs
    lobster = hummer
    mussel = miesmuschel
    oyster = auster_
    squid, calamari, octopus = tintenfisch

    fruit = obst, frucht, früchte
    apple = apfel
    apple pie, apple cake = apfelkuchen
    apple juice = apfelsaft
    applesauce, apple sauce = apfelmus
    pear = birne
    banana = banane
    apfelsine = orange
    orange juice = orangensaft
    lemon = zitrone
    lime = limette
    pampelmuse = grapefruit
    tangerine = mandarine
    grape = weintraube, traube
    cherry = kirsch
    berry = beere
    strawberry = erdbeer
    raspberry = himbeer
    blueberry, blaubeere = heidelbeer
    blackberry = brombeer
    currant = johannisbeer
    gooseberry = stachelbeer
    cranberry, lingonberry = preiselbeer
    peach = pfirsich
    apricot, marille = aprikose
    plum = pflaume
    nectarine = nektarine
    pineapple = ananas
    melon = melone
    watermelon = wassermelone
    fig = feige
    date = dattel
    raisin = rosine
    pomegranate = granatapfel
    rhubarb = rhabarber
    coconut = kokos

    vegetable, veggie = gemüse
    tomato, paradeiser = tomate
    cucumber = gurke
    pickle, pickled cucumber, gherkin = gewürzgurke, gurke gesäuert
    pepper, bell pepper = paprika, pfeffer
    onion = zwiebel
    garlic = knoblauch
    carrot, rübli = karotte, möhre
    möhre = karotte
    brokkoli = broccoli
    cauliflower, karfiol = blumenkohl
    brussels sprout, brussel sprout = rosenkohl
    cabbage = kohl_, weißkraut
    white cabbage = weißkohl, weißkraut
    red cabbage, rotkraut, blaukraut = rotkohl
    chinese cabbage, napa cabbage = chinakohl
    kale = grünkohl
    coleslaw = weißkrautsalat
    spinach = spinat
    salad = salat
    lettuce = kopfsalat, eisbergsalat
    arugula, rocket = rucola
    celery, celeriac = sellerie
    leek = lauch
    asparagus = spargel
    eggplant = aubergine
    courgette = zucchini
    pumpkin, squash = kürbis
    beetroot, beet = rote bete
    radish = radieschen, rettich
    mushroom = champignon, pilz
    pea = erbse
    bean = bohne
    green bean, string bean = bohne grün, grüne bohne
    kidney bean = kidneybohne
    lentil = linse
    chickpea, chick pea = kichererbse
    soybean, soy bean = sojabohne
    edamame = sojabohne unreif
    artichoke = artischocke
    fennel = fenchel
    chard = mangold
    ginger = ingwer
    parsley = petersilie
    basil = basilikum

    nut = nuss, nüsse
    almond = mandel
    peanut = erdnuss
    peanut butter = erdnussbutter, erdnussmus
    hazelnut = haselnuss
    walnut = walnuss
    pistachio = pistazie
    pecan = pekannuss
    brazil nut = paranuss
    chestnut, maroni = kastanie
    sunflower seed = sonnenblumenkern
    pumpkin seed = kürbiskern
    linseed, flaxseed, flax seed = leinsamen
    sesame = sesam
    poppy seed = mohn

    sugar = zucker
    honey = honig
    jam, marmalade = konfitüre, marmelade
    chocolate spread, hazelnut spread = nuss nougat creme
    syrup = sirup
    maple syrup = ahornsirup
    chocolate = schokolade
    dark chocolate = zartbitter
    milk chocolate = vollmilchschokolade
    white chocolate = schokolade weiß, weiße schokolade
    cocoa = kakao
    candy, sweet = bonbon, fruchtgummi
    gummy bear = fruchtgummi
    licorice, liquorice = lakritz
    cookie, biscuit = keks, plätzchen
    cake = kuchen, torte
    pie, tart = torte, kuchen
    pancake = pfannkuchen
    waffle = waffel
    doughnut = donut
    ice cream, eiscreme = speiseeis
    jelly = gelee

    mustard = senf
    mayo = mayonnaise
    vinegar = essig
    salt = salz
    soy sauce, soya sauce = sojasauce
    gravy = bratensoße
    broth, stock = brühe
    soup = suppe
    chicken soup = hühnersuppe
    stew = eintopf
    casserole = auflauf

    water = wasser
    tap water = trinkwasser
    mineral water, sparkling water = mineralwasser
    juice = saft
    lemonade, soda = limonade
    coke = cola
    coffee = kaffee
    tea = tee_
    green tea = grüntee
    black tea = schwarztee
    iced tea, ice tea = eistee
    beer = bier
    wine = wein_
    white wine = weißwein
    red wine = rotwein
    mulled wine = glühwein
    sparkling wine, champagne = sekt
    brandy = weinbrand
"""

/** Like [FOODS], but these describe a food and follow its name in the table: "Tomate roh". */
private const val PROPERTIES = """
    raw = _roh
    cooked, boiled = gekocht
    fried = gebraten, frittiert
    deep fried = frittiert
    baked = gebacken
    grilled = gegrillt
    roasted = geröstet, gebraten
    steamed = gedünstet, gedämpft
    braised = geschmort
    smoked = geräuchert
    dried = getrocknet
    breaded = paniert
    frozen = tiefgefroren
    canned, tinned = konserve
    ground = gemahlen
    salted = gesalzen
    sweetened = _gesüßt
    unsweetened = ungesüßt
    low fat = fettarm, fettreduziert
    lean = mager
    wholemeal, whole wheat, wholegrain, whole grain = vollkorn
    gluten free = glutenfrei
    lactose free = laktosefrei
    alcohol free, non alcoholic = alkoholfrei
    vegetarian = vegetarisch
    sliced = scheiben
    mixed = gemischt
    red = rot
    green = grün
    white = weiß
    black = schwarz
    with = mit
    without = ohne
    and = und
"""

internal class Synonym(val terms: List<String>, val isProperty: Boolean)

/** Synonyms by their folded name. */
internal val SYNONYMS: Map<String, Synonym> by lazy {
    buildMap {
        for ((table, isProperty) in listOf(FOODS to false, PROPERTIES to true)) {
            for (line in table.lines().filter(String::isNotBlank)) {
                val (names, terms) = line.split('=').map { side -> side.split(',').map(String::trim) }
                val synonym = Synonym(terms.map { foldForMatching(it).replace('_', ' ') }, isProperty)
                names.forEach { name -> check(put(foldForMatching(name), synonym) == null) { "Duplicate: $name" } }
            }
        }
    }
}

private const val MAX_PHRASE_WORDS = 3
private const val MAX_VARIANTS = 24

private val NOT_ALPHANUMERIC = Regex("[^\\p{L}\\p{N}]+")

/**
 * A folded name reduced to its words, with a space around each one, so that terms can
 * ask for word boundaries: "Karotte/Möhre, roh" becomes " karotte mohre roh ".
 */
internal fun searchableWords(foldedName: String): String =
    " " + foldedName.replace(NOT_ALPHANUMERIC, " ").trim() + " "

/**
 * The readings of a query in the vocabulary of the BLS table. Words without a synonym are
 * kept, so "tomato mit Mozzarella" works too. Empty when nothing can be translated.
 */
internal fun translateQuery(query: String): List<SearchVariant> {
    val words = searchableWords(foldForMatching(query)).trim().split(' ').filter(String::isNotEmpty)
    val foods = mutableListOf<List<String>>()
    val properties = mutableListOf<List<String>>()
    var translated = false

    var index = 0
    while (index < words.size) {
        // The longest phrase wins: "sour cream" is not a sour kind of cream.
        val length = (minOf(MAX_PHRASE_WORDS, words.size - index) downTo 1).firstOrNull {
            findSynonym(words.subList(index, index + it)) != null
        }
        if (length == null) {
            foods += listOf(words[index])
            index++
            continue
        }
        val synonym = findSynonym(words.subList(index, index + length))!!
        (if (synonym.isProperty) properties else foods) += synonym.terms
        translated = true
        index += length
    }
    if (!translated) return emptyList()

    return (foods + properties)
        .fold(listOf(emptyList<String>())) { variants, alternatives ->
            variants.flatMap { variant -> alternatives.map { variant + it } }.take(MAX_VARIANTS)
        }
        .map(::SearchVariant)
}

private fun findSynonym(words: List<String>): Synonym? {
    val phrase = words.joinToString(" ")
    return singularForms(phrase).firstNotNullOfOrNull(SYNONYMS::get)
}

/** The phrase itself, then what it could be the English plural of. */
private fun singularForms(phrase: String): List<String> = buildList {
    add(phrase)
    if (phrase.endsWith("ies")) add(phrase.dropLast(3) + "y")
    if (phrase.endsWith("s")) add(phrase.dropLast(1))
    if (phrase.endsWith("es")) add(phrase.dropLast(2))
}
