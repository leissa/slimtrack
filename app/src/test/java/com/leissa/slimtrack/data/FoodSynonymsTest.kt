package com.leissa.slimtrack.data

import com.leissa.slimtrack.util.foldForMatching
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FoodSynonymsTest {

    private val foods = File("src/main/assets/bls_foods.tsv").readLines().mapNotNull(::parseBlsLine)
    private val index = FoodIndex(foods)

    private fun search(query: String): List<String> = index.search(query, 20).map { it.name }

    private fun assertFirst(query: String, start: String) {
        val hits = search(query)
        assertTrue("\"$query\" found $hits", hits.firstOrNull().orEmpty().startsWith(start))
    }

    @Test
    fun `English names find German foods`() {
        assertFirst("yogurt", "Joghurt mild")
        assertFirst("Egg", "Hühnerei")
        assertFirst("tomato soup", "Tomatensuppe")
        assertFirst("ground beef", "Rind Hackfleisch")
        assertFirst("low fat milk", "Milch fettarm")
    }

    @Test
    fun `plurals are understood`() {
        assertFirst("potatoes", "Kartoffel")
        assertFirst("peaches", "Pfirsich")
        assertFirst("carrots", "Karotte")
        assertEquals(search("blueberry"), search("blueberries"))
    }

    @Test
    fun `properties follow the food as they do in the table`() {
        assertFirst("raw tomatoes", "Tomate roh")
        assertFirst("cooked rice", "Reis gekocht")
    }

    @Test
    fun `short terms do not match inside unrelated words`() {
        assertTrue(search("oil").all { Regex("öl\\b", RegexOption.IGNORE_CASE) in it })
        assertTrue(search("tea").none { "steak" in it })
        assertTrue(search("egg").none { it.startsWith("Reis") })
    }

    @Test
    fun `German searches are unchanged`() {
        assertFirst("Joghurt", "Joghurt mild")
        assertFirst("broetchen", "Brötchen")
        assertTrue(translateQuery("Vollkornbrot mit Quark").isEmpty())
        assertTrue(search("").isEmpty())
        assertTrue(search("xyzzy").isEmpty())
    }

    @Test
    fun `every synonym leads to a food in the table`() {
        val names = foods.map { searchableWords(foldForMatching(it.name)) }
        val dead = SYNONYMS
            .flatMap { (name, synonym) -> synonym.terms.map { name to it } }
            .filter { (_, term) -> names.none { term in it } }
        assertEquals(emptyList<Any>(), dead)
    }
}
