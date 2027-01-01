package com.leissa.slimtrack.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PortionsTest {

    private val blsNames = File("src/main/assets/bls_foods.tsv").readLines().map { it.substringBefore('\t') }

    private fun medium(name: String): Int? = typicalPortion(name)?.medium

    @Test
    fun `dishes are recognised in German and English`() {
        assertEquals(Portion(250, 350, 450), typicalPortion("Pizza"))
        assertEquals(medium("Pizza"), medium("Pizza Margherita (mit Tomatensauce, Mozzarella)"))
        assertEquals(medium("Suppe"), medium("Tomatensuppe"))
        assertEquals(medium("Suppe"), medium("Tomato soup"))
        assertEquals(medium("Brötchen"), medium("Weizenbroetchen mit Mohn"))
    }

    @Test
    fun `the dish counts, not its ingredients`() {
        assertEquals(medium("Spaghetti"), medium("Spaghetti mit Tomatensauce"))
        assertNotEquals(medium("Pizza"), medium("Hefeteig für Pizza/Pizzateig"))
        assertEquals(medium("Brot"), medium("Käsebrot"))
        assertNotEquals(medium("Sahne"), medium("Sahne-Windbeutel (Brandmasse) mit Kirschen"))
    }

    @Test
    fun `endings shared by unrelated foods are kept apart`() {
        assertEquals(medium("Fleisch"), medium("Schwein Nuss, roh"))
        assertEquals(medium("Vanilleeis"), medium("Himbeereis"))
        assertNotEquals(medium("Vanilleeis"), medium("Reis gekocht"))
        assertEquals(medium("Käse"), medium("Limburger mind. 40 % Fett i. Tr."))
        assertEquals(medium("Likör"), medium("Bitterlikör 11 % vol"))
        assertNotEquals(medium("Bier"), medium("Erdbeer-Charlotte"))
    }

    @Test
    fun `dry pasta and rice are portioned before cooking`() {
        assertEquals(90, medium("Reis poliert, roh"))
        assertEquals(180, medium("Reis poliert, gekocht"))
        assertEquals(90, medium("Eierteigwaren roh"))
    }

    @Test
    fun `powders and dried foods get no portion`() {
        assertNull(typicalPortion("Vollmilchpulver"))
        assertNull(typicalPortion("Reis Mehl"))
        assertNull(typicalPortion("Apfel getrocknet"))
    }

    @Test
    fun `unknown foods still get a rough portion`() {
        assertEquals(GENERIC_PORTION, typicalPortion("Bouillabaisse"))
    }

    @Test
    fun `most of the bundled table is covered with increasing sizes`() {
        val portions = blsNames.mapNotNull(::typicalPortion).filter { it !== GENERIC_PORTION }
        assertTrue("${portions.size} of ${blsNames.size}", portions.size > blsNames.size * 2 / 3)
        assertTrue(portions.all { it.small in 1 until it.medium && it.medium < it.large })
    }
}
