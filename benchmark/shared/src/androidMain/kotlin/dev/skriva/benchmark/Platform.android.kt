package dev.skriva.benchmark

import android.os.Build
import android.os.Debug

actual fun memoryUsedMb(): Double = Debug.getPss() / 1024.0

actual fun deviceName(): String = "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}"

actual fun collectGarbage() {
    Runtime.getRuntime().gc()
    System.runFinalization()
    Runtime.getRuntime().gc()
}
