package dev.skriva.image

import java.io.File

actual fun writeTestFile(path: String, bytes: ByteArray): Boolean {
    File(path).writeBytes(bytes)
    return true
}

actual fun testFileExists(path: String): Boolean = File(path).exists()
