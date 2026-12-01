package dev.skriva.benchmark

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.skriva.core.Document
import dev.skriva.core.EditorValue
import dev.skriva.core.TextRegion
import dev.skriva.core.commitText
import dev.skriva.editor.SkrivaEditor
import dev.skriva.editor.SkrivaEditorDefaults
import dev.skriva.editor.SkrivaEditorState
import dev.skriva.json.SkrivaJson
import kotlin.math.abs
import kotlin.math.roundToLong
import kotlin.time.Duration
import kotlin.time.TimeSource

@Composable
fun BenchmarkApp(only: String? = null) {
    val results = remember { mutableStateListOf<String>() }
    var status by remember { mutableStateOf("Starting") }
    var running by remember { mutableStateOf<Running?>(null) }
    val probe = remember { FrameProbe() }
    LaunchedEffect(Unit) {
        val frame = idleFrameMs()
        results += report(line = "${deviceName()}, frame ${frame.oneDecimal()}ms, memory at start ${memoryUsedMb().oneDecimal()}MB")
        Scenarios.filter { only == null || it.key == only }.forEach { scenario ->
            status = "Running ${scenario.name}"
            val document = benchmarkDocument(blocks = scenario.blocks, mixed = scenario.mixed)
            collectGarbage()
            val (made, creating) = timed { Running(state = SkrivaEditorState(document = document), list = LazyListState()) }
            val opening = frames(count = 2, probe = probe) { index -> if (index == 0) running = made }
            val open = creating.ms() + opening.work.sum()
            collectGarbage()
            val memory = memoryUsedMb()
            val scroll = frames(count = 180, probe = probe) { made.list.scrollBy(value = 60f) }
            val target = document.blocks.drop(made.list.firstVisibleItemIndex).firstNotNullOfOrNull { it.firstParagraphId() }
            if (target != null) made.state.edit { EditorValue(document = it.document, focus = target, selection = TextRegion.caret(offset = 0)) }
            withFrameNanos { }
            val typing = frames(count = 60, probe = probe) { made.state.edit { it.commitText(text = "a") } }
            running = null
            withFrameNanos { }
            val json = jsonTimes(document = document)
            results += report(
                line = "${scenario.name}: open ${open.oneDecimal()}ms (${opening.unmatched} unmatched), memory ${memory.oneDecimal()}MB, " +
                    "scroll ${scroll.summary(budget = frame)}, typing ${typing.summary(budget = frame)}, " +
                    "JSON write ${json.write.oneDecimal()}ms, read ${json.read.oneDecimal()}ms",
            )
        }
        status = "Done"
        println("SKRIVA_BENCH done")
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .drawWithContent {
                probe.tick
                drawContent()
                probe.draws += TimeSource.Monotonic.markNow()
            }
            .background(color = Color.White)
            .safeDrawingPadding()
            .padding(all = 16.dp),
    ) {
        BasicText(text = status)
        Box(modifier = Modifier.fillMaxWidth().weight(weight = 1f)) {
            running?.let { SkrivaEditor(state = it.state, colors = BenchmarkColors, modifier = Modifier.fillMaxSize(), scrollState = it.list) }
        }
        results.forEach { BasicText(text = it, modifier = Modifier.padding(top = 8.dp)) }
    }
}

private class Running(val state: SkrivaEditorState, val list: LazyListState)

private class FrameProbe {
    var tick by mutableIntStateOf(value = 0)
    val draws = mutableListOf<TimeSource.Monotonic.ValueTimeMark>()
}

private class FrameTimes(val intervals: DoubleArray, val work: DoubleArray, val unmatched: Int) {
    fun summary(budget: Double): String {
        val slow = work.count { it > budget }
        return "frames ${Percentiles(values = intervals).summary()}, work ${Percentiles(values = work).summary()} " +
            "($slow/${work.size} over budget, $unmatched unmatched)"
    }
}

private class Percentiles(values: DoubleArray) {
    private val sorted = values.sortedArray()
    private fun at(percent: Int) = sorted[((sorted.size - 1) * percent / 100.0).toInt()]
    fun summary(): String = "p50 ${at(percent = 50).oneDecimal()} / p90 ${at(percent = 90).oneDecimal()} / p99 ${at(percent = 99).oneDecimal()}ms"
}

private class JsonTimes(val write: Double, val read: Double)

private suspend fun idleFrameMs(): Double {
    val intervals = DoubleArray(60)
    var last = withFrameNanos { it }
    for (index in intervals.indices) {
        val now = withFrameNanos { it }
        intervals[index] = (now - last) / 1_000_000.0
        last = now
    }
    return intervals.median()
}

private suspend fun frames(count: Int, probe: FrameProbe, step: suspend (index: Int) -> Unit): FrameTimes {
    val intervals = DoubleArray(count)
    val steps = DoubleArray(count)
    val starts = mutableListOf<TimeSource.Monotonic.ValueTimeMark>()
    var last = withFrameNanos { it }
    probe.draws.clear()
    for (index in intervals.indices) {
        steps[index] = timed { step(index) }.second.ms()
        probe.tick++
        val now = withFrameNanos { frameTime ->
            starts += TimeSource.Monotonic.markNow()
            frameTime
        }
        intervals[index] = (now - last) / 1_000_000.0
        last = now
    }
    withFrameNanos { starts += TimeSource.Monotonic.markNow() }
    val drawn = List(size = count) { index -> probe.draws.firstOrNull { it >= starts[index] && it < starts[index + 1] } }
    val work = DoubleArray(count) { index -> steps[index] + (drawn[index]?.let { (it - starts[index]).ms() } ?: 0.0) }
    return FrameTimes(intervals = intervals, work = work, unmatched = drawn.count { it == null })
}

private fun jsonTimes(document: Document): JsonTimes {
    SkrivaJson.read(json = SkrivaJson.write(document = document))
    val writes = DoubleArray(5)
    val reads = DoubleArray(5)
    for (round in writes.indices) {
        val (json, write) = timed { SkrivaJson.write(document = document) }
        writes[round] = write.ms()
        reads[round] = timed { SkrivaJson.read(json = json) }.second.ms()
    }
    return JsonTimes(write = writes.median(), read = reads.median())
}

private inline fun <T> timed(block: () -> T): Pair<T, Duration> {
    val mark = TimeSource.Monotonic.markNow()
    val value = block()
    return value to mark.elapsedNow()
}

private fun Duration.ms(): Double = inWholeMicroseconds / 1000.0

private fun DoubleArray.median(): Double = sortedArray()[size / 2]

private fun report(line: String): String {
    println("SKRIVA_BENCH $line")
    return line
}

private fun Double.oneDecimal(): String {
    val tenths = (abs(this) * 10).roundToLong()
    val sign = if (this < 0 && tenths != 0L) "-" else ""
    return "$sign${tenths / 10}.${tenths % 10}"
}

private val BenchmarkColors = SkrivaEditorDefaults.colors(
    content = Color(0xFF1B1B1F),
    accent = Color(0xFF3D4FD0),
    container = Color.White,
    outline = Color(0xFFC6C5D0),
)
