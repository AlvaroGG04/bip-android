package com.alvarogg.bip.core.domain.order

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class LineLabelOrderTest {

    @Test
    fun `numeric lines go by their number`() {
        assertEquals(listOf("1", "2", "9", "15", "146"), sorted("146", "15", "2", "1", "9"))
    }

    @Test
    fun `001 goes right after 1 and before 2`() {
        assertEquals(listOf("1", "001", "2"), sorted("2", "001", "1"))
    }

    @Test
    fun `numeric lines go before lines that start with a letter`() {
        assertEquals(listOf("203", "C1", "N1"), sorted("N1", "203", "C1"))
    }

    @Test
    fun `lines with a letter go by letter, then by their number`() {
        assertEquals(listOf("C1", "E1", "N5", "N20"), sorted("N20", "N5", "E1", "C1"))
    }

    @Test
    fun `leading zeros do not change the order of lines with a letter`() {
        assertEquals(listOf("C1", "C2", "C03"), sorted("C03", "C1", "C2"))
    }

    @Test
    fun `stop 69 as EMT sends it`() {
        assertEquals(
            listOf("1", "001", "2", "9", "15", "20", "51", "52", "53", "74", "146", "203", "N16", "N17", "N18", "N19"),
            STOP_69_EMT_ORDER.sortedWith(LineLabelOrder),
        )
    }

    @Test
    fun `stop 72 as EMT sends it`() {
        assertEquals(
            listOf("5", "14", "27", "37", "45", "53", "150", "C03", "N1", "N4", "N22", "N24", "N25", "N26"),
            STOP_72_EMT_ORDER.sortedWith(LineLabelOrder),
        )
    }

    @Test
    fun `the result does not depend on the input order`() {
        // Both stops plus the tie-breaks: 1 against 001, C3 against C03, 1A, no number.
        val labels = (STOP_69_EMT_ORDER + STOP_72_EMT_ORDER + listOf("C3", "1A", "", "BUHO")).distinct()
        val expected = labels.sortedWith(LineLabelOrder)

        assertEquals(expected, labels.reversed().sortedWith(LineLabelOrder))
        assertEquals(expected, labels.shuffled(Random(seed = 42)).sortedWith(LineLabelOrder))
    }

    @Test
    fun `unexpected labels do not break the order and labels without a number go last`() {
        assertEquals(
            listOf("1", "001", "1A", "N1", "", "BUHO"),
            sorted("BUHO", "", "N1", "1A", "001", "1"),
        )
    }

    private fun sorted(vararg labels: String) = labels.sortedWith(LineLabelOrder)

    private companion object {
        // Line labels of stops 69 and 72 in the live stops-around answer (fixture stops_around_cibeles.json).
        val STOP_69_EMT_ORDER =
            listOf("001", "1", "146", "15", "2", "20", "203", "51", "52", "53", "74", "9", "N16", "N17", "N18", "N19")
        val STOP_72_EMT_ORDER =
            listOf("14", "150", "27", "37", "45", "5", "53", "C03", "N1", "N22", "N24", "N25", "N26", "N4")
    }
}
