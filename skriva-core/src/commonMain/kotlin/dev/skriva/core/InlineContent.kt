package dev.skriva.core

sealed interface Mark {
    data object Bold : Mark
    data object Italic : Mark
    data object Underline : Mark
    data object Strike : Mark
    data object Code : Mark
    data class Link(
        val href: String,
        val target: String? = "_blank",
        val rel: String? = "noopener noreferrer nofollow",
    ) : Mark
    data class TextStyle(val color: String? = null, val backgroundColor: String? = null, val font: String? = null) : Mark
}

data class MarkRange(val start: Int, val end: Int, val mark: Mark)

data class InlineContent(val text: String = "", val marks: List<MarkRange> = emptyList()) {
    val length: Int get() = text.length

    fun addMark(start: Int, end: Int, mark: Mark): InlineContent =
        if (start >= end) this else copy(marks = normalized(marks + MarkRange(start, end, mark)))

    fun removeMark(start: Int, end: Int, mark: Mark): InlineContent =
        copy(marks = normalized(marks.flatMap { if (it.mark == mark) it.cutOut(start, end) else listOf(it) }))

    fun hasMark(start: Int, end: Int, mark: Mark): Boolean =
        marks.any { it.mark == mark && it.start <= start && it.end >= end }

    fun replace(start: Int, end: Int, inserted: String, marks: Set<Mark>? = null): InlineContent {
        val carried = marks ?: if (end > start) marksAcross(start, end) else marksAt(start)
        val removed = end - start
        val insertedEnd = start + inserted.length
        val afterDelete = this.marks.mapNotNull { range ->
            MarkRange(range.start.shiftedPast(start, end, removed), range.end.shiftedPast(start, end, removed), range.mark)
                .takeIf { it.start < it.end }
        }
        val grown = afterDelete.map { range ->
            when {
                range.start >= start -> range.copy(start = range.start + inserted.length, end = range.end + inserted.length)
                range.end > start -> range.copy(end = range.end + inserted.length)
                else -> range
            }
        }
        val ranges = if (inserted.isEmpty()) {
            grown
        } else {
            grown.flatMap { if (it.mark in carried) listOf(it) else it.cutOut(start, insertedEnd) } +
                carried.map { MarkRange(start, insertedEnd, it) }
        }
        return InlineContent(text.replaceRange(start, end, inserted), normalized(ranges))
    }

    fun slice(start: Int, end: Int): InlineContent = InlineContent(
        text.substring(start, end),
        marks.mapNotNull { range ->
            MarkRange(range.start.coerceIn(start, end) - start, range.end.coerceIn(start, end) - start, range.mark)
                .takeIf { it.start < it.end }
        },
    )

    operator fun plus(other: InlineContent): InlineContent = InlineContent(
        text + other.text,
        normalized(marks + other.marks.map { it.copy(start = it.start + length, end = it.end + length) }),
    )

    fun withoutMarks(): InlineContent = InlineContent(text)

    fun updateTextStyle(start: Int, end: Int, change: (Mark.TextStyle) -> Mark.TextStyle): InlineContent {
        if (start >= end) return this
        val styles = marks.filter { it.mark is Mark.TextStyle }
        val cuts = (styles.flatMap { listOf(it.start, it.end) } + start + end).filter { it in start..end }.distinct().sorted()
        val restyled = cuts.zipWithNext().mapNotNull { (from, to) ->
            val current = styles.firstOrNull { it.start <= from && it.end >= to }?.mark as? Mark.TextStyle
            change(current ?: Mark.TextStyle()).takeUnless { it.isEmpty }?.let { MarkRange(from, to, it) }
        }
        val kept = marks.flatMap { if (it.mark is Mark.TextStyle) it.cutOut(start, end) else listOf(it) }
        return copy(marks = normalized(kept + restyled))
    }

    internal fun textStylesIn(start: Int, end: Int): List<Mark.TextStyle?> = (start until end).map { index ->
        marks.firstNotNullOfOrNull { range -> (range.mark as? Mark.TextStyle)?.takeIf { range.start <= index && index < range.end } }
    }

    fun marksAt(offset: Int): Set<Mark> {
        val after = coveringChar(offset)
        val before = if (offset > 0) coveringChar(offset - 1) else after
        return before.filter { it !is Mark.Link || (offset > 0 && it in after) }.toSet()
    }

    private fun marksAcross(start: Int, end: Int): Set<Mark> {
        val atEnd = marksAt(end)
        return coveringChar(start).filter { it !is Mark.Link || it in atEnd }.toSet()
    }

    private fun coveringChar(index: Int): List<Mark> = marks.filter { it.start <= index && index < it.end }.map { it.mark }
}

internal val Mark.TextStyle.isEmpty: Boolean
    get() = color == null && backgroundColor == null && font == null

private fun MarkRange.cutOut(start: Int, end: Int): List<MarkRange> {
    if (this.end <= start || this.start >= end) return listOf(this)
    return listOfNotNull(
        MarkRange(this.start, start, mark).takeIf { it.start < it.end },
        MarkRange(end, this.end, mark).takeIf { it.start < it.end },
    )
}

private fun Int.shiftedPast(start: Int, end: Int, removed: Int) = when {
    this <= start -> this
    this >= end -> this - removed
    else -> start
}

private val Mark.order: Int
    get() = when (this) {
        Mark.Bold -> 0
        Mark.Italic -> 1
        Mark.Underline -> 2
        Mark.Strike -> 3
        Mark.Code -> 4
        is Mark.Link -> 5
        is Mark.TextStyle -> 6
    }

private fun normalized(ranges: List<MarkRange>): List<MarkRange> =
    ranges.groupBy { it.mark }.flatMap { (mark, sameMark) ->
        sameMark.sortedBy { it.start }.fold(mutableListOf<MarkRange>()) { merged, range ->
            val last = merged.lastOrNull()
            if (last != null && range.start <= last.end) {
                merged[merged.lastIndex] = last.copy(end = maxOf(last.end, range.end))
            } else {
                merged += MarkRange(range.start, range.end, mark)
            }
            merged
        }
    }.sortedWith(compareBy({ it.start }, { it.end }, { it.mark.order }))
