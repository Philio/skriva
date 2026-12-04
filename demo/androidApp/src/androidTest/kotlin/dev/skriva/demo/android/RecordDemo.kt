package dev.skriva.demo.android

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Activity
import android.app.Instrumentation
import android.app.UiAutomation
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.Rect
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.util.TypedValue
import android.view.InputDevice
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import kotlin.math.abs

class RecordDemo : Instrumentation() {
    private lateinit var automation: UiAutomation
    private lateinit var output: String
    private lateinit var colour: String
    private var toolbarScroll = 0f
    private var keys: Map<String, PointF> = emptyMap()

    override fun onCreate(arguments: Bundle) {
        super.onCreate(arguments)
        output = arguments.getString("output") ?: "/sdcard/Movies/skriva-demo.mp4"
        colour = arguments.getString("colour") ?: "#e60000"
        start()
    }

    override fun onStart() {
        val results = Bundle()
        val code = runCatching { record() }.fold(
            onSuccess = { Activity.RESULT_OK },
            onFailure = { error ->
                results.putString(REPORT_KEY_STREAMRESULT, error.stackTraceToString())
                Activity.RESULT_CANCELED
            },
        )
        finish(code, results)
    }

    private fun record() {
        automation = uiAutomation
        automation.serviceInfo = automation.serviceInfo.apply {
            flags = flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS or AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS or AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runOnMainSync { targetContext.getSystemService(ClipboardManager::class.java).clearPrimaryClip() }
        }
        val launch = Intent(Intent.ACTION_MAIN)
            .setClassName(targetContext.packageName, MainActivity::class.java.name)
            .putExtra("startEmpty", true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        startActivitySync(launch)
        waitForIdleSync()
        pause(millis = 1500)

        val recording = automation.executeShellCommand("screenrecord --bit-rate 16000000 $output")
        try {
            pause(millis = 1000)
            script()
            pause(millis = 4500)
        } finally {
            automation.executeShellCommand("pkill -INT screenrecord").close()
            ParcelFileDescriptor.AutoCloseInputStream(recording).use { it.readBytes() }
        }
    }

    private fun script() {
        val toolbar = centre(node = appNode(description = "Bold"))
        uiTap(point = PointF(width() / 2f, toolbar.y - height() * 0.3f))
        beat()

        textStyle(name = "Heading 1")
        type(text = "Three days in Stockholm\n")
        type(text = "Fika every afternoon is not optional.")
        beat()

        val note = bounds(node = textNode(startingWith = "Fika"))
        val before = bodyWidth(text = "Fika every afternoon is ")
        val word = bodyWidth(text = "not")
        longPress(point = PointF(note.left + before + word / 2f, note.exactCenterY()))
        menuBeat()
        uiTap(point = centre(node = appNode(description = "Bold")))
        beat()
        uiTap(point = centre(node = appNode(description = "Text colour", orElse = "Text color")))
        menuBeat()
        uiTap(point = centre(node = appNode(description = colour)))
        menuBeat()
        uiTap(point = PointF(note.right - note.height() * 0.5f, note.exactCenterY()))
        beat()
        type(text = "\n")

        textStyle(name = "Heading 2")
        type(text = "Day one\n")
        beat()
        scrollToolbarToBullets()
        uiTap(point = centre(node = appNode(description = "Bulleted list")))
        beat()
        type(text = "Vasa Museum, the 17th-century warship\nGamla stan, the old town\nSkansen, the open-air museum\nVete-Katten, cinnamon buns since 1928\n\n")
        beat()
        scrollToolbarToStart()
        textStyle(name = "Heading 2")
        type(text = "Day two\n")
        beat()

        val skansen = bounds(node = textNode(startingWith = "Skansen"))
        val cafe = bounds(node = textNode(startingWith = "Vete-Katten"))
        drag(
            from = PointF(skansen.left + skansen.height() * 0.6f, skansen.exactCenterY()),
            to = PointF(cafe.right - cafe.height() * 0.3f, cafe.exactCenterY()),
            holdFirst = 800,
            millis = 1300,
            holdLast = 400,
        )
        menuBeat()
        uiTap(point = centre(node = find { it.text?.toString() == "Cut" }))
        beat()
        type(text = "\b\b")
        beat()

        val dayTwo = bounds(node = textNode(startingWith = "Day two"))
        longPress(point = PointF(dayTwo.left + dayTwo.height().toFloat(), dayTwo.bottom + dayTwo.height() * 0.6f))
        menuBeat()
        uiTap(point = centre(node = find { it.text?.toString() == "Paste" }))
        menuBeat()

        uiTap(point = centre(node = appNode(description = "Move blocks")))
        menuBeat()
        val moving = bounds(node = textNode(startingWith = "Vete-Katten"))
        val first = bounds(node = textNode(startingWith = "Skansen"))
        val grip = grips().minBy { abs(it.exactCenterY() - moving.exactCenterY()) }
        drag(
            from = PointF(grip.exactCenterX(), grip.exactCenterY()),
            to = PointF(grip.exactCenterX(), first.top - first.height() * 0.2f),
            holdFirst = 400,
            millis = 1400,
            holdLast = 500,
        )
        menuBeat()
        uiTap(point = centre(node = appNode(description = "Move blocks")))
        menuBeat()

        val last = bounds(node = textNode(startingWith = "Skansen"))
        val end = PointF(last.left + bodyWidth(text = "Skansen, the open-air museum") + last.height() * 0.3f, last.exactCenterY())
        repeat(times = 3) {
            if (automation.windows.any { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD }) return@repeat
            uiTap(point = end)
            menuBeat()
        }
        beat()
        type(text = "\n\n")
        textStyle(name = "Heading 2")
        type(text = "Day three\n")
        beat()
        scrollToolbarToBullets()
        uiTap(point = centre(node = appNode(description = "Bulleted list")))
        beat()
        type(text = "Fotografiska, the photography museum\nABBA The Museum, obviously")
        beat()

        scrollToolbarToStart()
        val abba = bounds(node = textNode(startingWith = "ABBA"))
        val lead = bodyWidth(text = "ABBA The Museum, ")
        val obviously = bodyWidth(text = "obviously")
        longPress(point = PointF(abba.left + lead + obviously / 2f, abba.exactCenterY()))
        menuBeat()
        uiTap(point = centre(node = find { it.text?.toString() == "Select all" }))
        menuBeat()
        uiTap(point = centre(node = appNode(description = "Font")))
        menuBeat()
        uiTap(point = centre(node = find { it.text?.toString() == "Serif" }))
        menuBeat()
        val serif = bounds(node = textNode(startingWith = "ABBA"))
        uiTap(point = PointF(serif.right - serif.height() * 0.5f, serif.exactCenterY()))
        beat()

        copyPhoto()
        scrollEditorToTop()
        val title = bounds(node = textNode(startingWith = "Three days"))
        uiTap(point = PointF(title.left.toFloat(), title.exactCenterY()))
        beat()
        type(text = "\n")
        beat()
        val heading = bounds(node = textNode(startingWith = "Three days"))
        longPress(point = PointF(heading.left + heading.height().toFloat(), heading.top - bodyLineHeight() * 0.6f))
        menuBeat()
        uiTap(point = centre(node = find { it.text?.toString() == "Paste" }))
        pause(millis = 2000)
        hideKeyboard()
        beat()
    }

    private fun hideKeyboard() {
        val ime = automation.windows.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD }?.root ?: error("The keyboard isn't showing")
        val hide = descendants(node = ime).firstOrNull { it.viewIdResourceName == "android:id/input_method_nav_back" } ?: error("No button to hide the keyboard")
        uiTap(point = centre(node = hide))
    }

    private fun copyPhoto() {
        val clip = ClipData("Stockholm", arrayOf("image/jpeg"), ClipData.Item(Uri.parse("content://${context.packageName}.photo")))
        runOnMainSync { targetContext.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip) }
    }

    private fun scrollEditorToTop() {
        repeat(times = 8) {
            val title = appNodes().firstOrNull { it.packageName == targetContext.packageName && it.text?.toString()?.startsWith("Three days") == true }
            if (title != null && bounds(node = title).top > height() * 0.12f) return
            drag(
                from = PointF(width() / 2f, height() * 0.22f),
                to = PointF(width() / 2f, height() * 0.5f),
                holdFirst = 20,
                millis = 350,
                holdLast = 0,
            )
            beat()
        }
    }

    private fun bodyLineHeight(): Float {
        val paint = Paint().apply {
            textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 16f, targetContext.resources.displayMetrics)
        }
        return paint.fontSpacing
    }

    private fun textStyle(name: String) {
        uiTap(point = centre(node = appNode(description = "Text style")))
        menuBeat()
        uiTap(point = centre(node = find { it.text?.toString() == name }))
        beat()
    }

    private fun uiTap(point: PointF) = tap(point = point, millis = UiTapMillis)

    private fun beat() = pause(millis = BeatMillis)

    private fun menuBeat() = pause(millis = MenuBeatMillis)

    private fun bodyWidth(text: String): Float {
        val metrics = targetContext.resources.displayMetrics
        val paint = Paint().apply {
            typeface = Typeface.DEFAULT
            textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 16f, metrics)
            letterSpacing = 0.5f / 16f
        }
        return paint.measureText(text)
    }

    private fun longPress(point: PointF) {
        val down = SystemClock.uptimeMillis()
        touch(action = MotionEvent.ACTION_DOWN, point = point, down = down)
        pause(millis = LongPressMillis)
        touch(action = MotionEvent.ACTION_UP, point = point, down = down)
    }

    private fun type(text: String) {
        var refresh = true
        for (char in text) {
            refresh = refresh || char.isUpperCase()
            pressKey(char = char, refresh = refresh)
            refresh = char.isUpperCase() || char in ".\n-\b" || (char == ' ' && refresh)
            pause(millis = KeyGapMillis)
        }
    }

    private fun pressKey(char: Char, refresh: Boolean) {
        val wanted = when (char) {
            ' ' -> "Space"
            '\n' -> "Enter"
            '.' -> "Period"
            '-' -> "Dash"
            '\b' -> "Delete"
            else -> char.toString()
        }
        if (refresh) keys = keyboard()
        repeat(times = 4) {
            keys[wanted]?.let { key ->
                tap(point = key, millis = KeyDownMillis)
                return
            }
            val switch = when {
                char.isLetter() && keys.containsKey(flipCase(char = char)) -> keys.entries.firstOrNull { it.key.startsWith("Shift") }?.value
                char.isLetter() -> keys["Letter keyboard"]
                else -> keys["Symbol keyboard"]
            } ?: error("No key for '$char' in ${keys.keys}")
            tap(point = switch, millis = KeyDownMillis)
            pause(millis = KeyGapMillis)
            keys = keyboard()
        }
        error("Couldn't reach the key for '$char'")
    }

    private fun flipCase(char: Char): String =
        (if (char.isUpperCase()) char.lowercaseChar() else char.uppercaseChar()).toString()

    private fun keyboard(): Map<String, PointF> {
        val deadline = SystemClock.uptimeMillis() + 3000
        while (SystemClock.uptimeMillis() < deadline) {
            val root = automation.windows.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD }?.root
            val found = root?.let { descendants(node = it) }.orEmpty()
                .filter { it.isClickable && !it.contentDescription.isNullOrEmpty() }
                .associate { it.contentDescription.toString() to centre(node = it) }
            if (found.isNotEmpty()) return found
            pause(millis = 50)
        }
        error("The keyboard isn't showing")
    }

    private fun scrollToolbarToBullets() {
        val highlight = bounds(node = appNode(description = "Highlight"))
        val bulletsRight = highlight.right + dp(value = BulletsPastHighlightDp)
        val distance = bulletsRight - (width() - dp(value = ToolbarEndPaddingDp))
        if (distance > 0f) scrollToolbar(by = distance, y = highlight.exactCenterY())
    }

    private fun scrollToolbarToStart() {
        val y = bounds(node = appNode(description = "Bulleted list")).exactCenterY()
        if (toolbarScroll > 0f) scrollToolbar(by = -toolbarScroll, y = y)
    }

    private fun scrollToolbar(by: Float, y: Float) {
        val slop = ViewConfiguration.get(targetContext).scaledTouchSlop * if (by > 0f) 1f else -1f
        val from = PointF(if (by > 0f) width() * 0.8f else width() * 0.2f, y)
        drag(from = from, to = PointF(from.x - by - slop, y), holdFirst = 100, millis = 800, holdLast = 300)
        toolbarScroll += by
        beat()
    }

    private fun dp(value: Float): Float = value * targetContext.resources.displayMetrics.density

    private fun grips(): List<Rect> {
        val deadline = SystemClock.uptimeMillis() + 3000
        while (SystemClock.uptimeMillis() < deadline) {
            val found = appNodes().filter { it.contentDescription?.toString() == "Drag to move" }.map { bounds(node = it) }.toList()
            if (found.isNotEmpty()) return found
            pause(millis = 50)
        }
        error("No drag grips are showing")
    }

    private fun appNode(description: String, orElse: String = description): AccessibilityNodeInfo =
        find { it.packageName == targetContext.packageName && it.contentDescription?.toString() in setOf(description, orElse) }

    private fun textNode(startingWith: String): AccessibilityNodeInfo =
        find { it.packageName == targetContext.packageName && it.text?.toString()?.startsWith(startingWith) == true }

    private fun find(predicate: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo {
        val deadline = SystemClock.uptimeMillis() + 3000
        while (SystemClock.uptimeMillis() < deadline) {
            appNodes().firstOrNull(predicate)?.let { return it }
            pause(millis = 50)
        }
        error("Nothing on screen matched")
    }

    private fun appNodes(): Sequence<AccessibilityNodeInfo> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) automation.clearCache()
        return automation.windows.asSequence()
            .filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
            .mapNotNull { it.root }
            .flatMap { descendants(node = it) }
    }

    private fun descendants(node: AccessibilityNodeInfo): Sequence<AccessibilityNodeInfo> = sequence {
        yield(node)
        for (index in 0 until node.childCount) {
            node.getChild(index)?.let { yieldAll(descendants(node = it)) }
        }
    }

    private fun bounds(node: AccessibilityNodeInfo): Rect = Rect().also { node.getBoundsInScreen(it) }

    private fun centre(node: AccessibilityNodeInfo): PointF = bounds(node = node).let { PointF(it.exactCenterX(), it.exactCenterY()) }

    private fun width(): Int = targetContext.resources.displayMetrics.widthPixels

    private fun height(): Int = targetContext.resources.displayMetrics.heightPixels

    private fun tap(point: PointF, millis: Long = 60) {
        val down = SystemClock.uptimeMillis()
        touch(action = MotionEvent.ACTION_DOWN, point = point, down = down)
        pause(millis = millis)
        touch(action = MotionEvent.ACTION_UP, point = point, down = down)
    }

    private fun drag(from: PointF, to: PointF, holdFirst: Long, millis: Long, holdLast: Long) {
        val down = SystemClock.uptimeMillis()
        touch(action = MotionEvent.ACTION_DOWN, point = from, down = down)
        pause(millis = holdFirst)
        val steps = (millis / FrameMillis).toInt().coerceAtLeast(1)
        for (step in 1..steps) {
            val progress = step.toFloat() / steps
            val eased = progress * progress * (3 - 2 * progress)
            touch(
                action = MotionEvent.ACTION_MOVE,
                point = PointF(from.x + (to.x - from.x) * eased, from.y + (to.y - from.y) * eased),
                down = down,
            )
            pause(millis = FrameMillis)
        }
        pause(millis = holdLast)
        touch(action = MotionEvent.ACTION_UP, point = to, down = down)
    }

    private fun touch(action: Int, point: PointF, down: Long) {
        val event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, point.x, point.y, 0)
        event.source = InputDevice.SOURCE_TOUCHSCREEN
        automation.injectInputEvent(event, true)
        event.recycle()
    }

    private fun pause(millis: Long) = SystemClock.sleep(millis)

    private companion object {
        const val KeyDownMillis = 22L
        const val KeyGapMillis = 33L
        const val FrameMillis = 16L
        const val UiTapMillis = 220L
        const val BeatMillis = 700L
        const val MenuBeatMillis = 1100L
        const val LongPressMillis = 800L
        const val BulletsPastHighlightDp = 117f
        const val ToolbarEndPaddingDp = 6f
    }
}
