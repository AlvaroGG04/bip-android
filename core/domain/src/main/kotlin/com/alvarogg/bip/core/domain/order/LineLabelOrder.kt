package com.alvarogg.bip.core.domain.order

/**
 * Natural order of line labels, the way riders look for them. EMT sends them in text order
 * (1, 146, 15, 2…), so this puts:
 * 1. numeric lines by their number, "001" right after "1": 1, 001, 2, 9, 15, 146;
 * 2. then lines that start with letters, by letters and then number: C1, C03, E1, N5, N20;
 * 3. then any label without a number, in text order.
 */
object LineLabelOrder : Comparator<String> {

    override fun compare(a: String, b: String): Int = keyOrder.compare(SortKey.of(a), SortKey.of(b))

    private val keyOrder = compareBy<SortKey> { it.group }
        .thenBy { it.prefix }
        // Value of the number without overflow: fewer significant digits is smaller.
        .thenBy { it.significantDigits.length }
        .thenBy { it.significantDigits }
        .thenBy { it.rest }
        // Same value: as written with fewer digits first, so 1 before 001 and C3 before C03.
        .thenBy { it.writtenDigits }
        .thenBy { it.label }

    private class SortKey(
        val group: Int,
        val prefix: String,
        val significantDigits: String,
        val writtenDigits: Int,
        val rest: String,
        val label: String,
    ) {
        companion object {
            private const val NUMERIC = 0
            private const val LETTERS_THEN_NUMBER = 1
            private const val NO_NUMBER = 2

            private val LABEL = Regex("""^(\p{L}*)(\d+)(.*)$""")

            fun of(label: String): SortKey {
                val match = LABEL.matchEntire(label)
                    ?: return SortKey(NO_NUMBER, prefix = "", significantDigits = "", writtenDigits = 0, rest = label, label = label)
                val (prefix, digits, rest) = match.destructured
                return SortKey(
                    group = if (prefix.isEmpty()) NUMERIC else LETTERS_THEN_NUMBER,
                    prefix = prefix.uppercase(),
                    significantDigits = digits.trimStart('0'),
                    writtenDigits = digits.length,
                    rest = rest,
                    label = label,
                )
            }
        }
    }
}
