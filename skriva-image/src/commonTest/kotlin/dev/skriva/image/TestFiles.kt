package dev.skriva.image

expect fun writeTestFile(path: String, bytes: ByteArray): Boolean

expect fun testFileExists(path: String): Boolean
