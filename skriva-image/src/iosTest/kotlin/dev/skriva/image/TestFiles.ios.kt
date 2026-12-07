@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package dev.skriva.image

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.Foundation.create
import platform.Foundation.writeToFile
import platform.Foundation.writeToURL

actual fun writeTestFile(path: String, bytes: ByteArray): Boolean = bytes.toNSData().writeToFile(path, atomically = true)

actual fun testFileExists(path: String): Boolean = NSFileManager.defaultManager.fileExistsAtPath(path)

fun fileOf(data: NSData): NSURL {
    val file = NSURL.fileURLWithPath(NSTemporaryDirectory().trimEnd('/') + "/skriva-test-" + NSUUID().UUIDString)
    check(data.writeToURL(file, atomically = true))
    return file
}

fun ByteArray.toNSData(): NSData = usePinned { NSData.create(bytes = it.addressOf(0), length = size.toULong()) }
