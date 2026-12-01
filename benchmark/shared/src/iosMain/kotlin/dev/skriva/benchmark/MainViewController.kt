package dev.skriva.benchmark

import androidx.compose.ui.window.ComposeUIViewController
import platform.Foundation.NSProcessInfo

fun MainViewController() = ComposeUIViewController {
    val arguments = NSProcessInfo.processInfo.arguments.map { it.toString() }
    BenchmarkApp(only = arguments.zipWithNext().firstOrNull { it.first == "-scenario" }?.second)
}
