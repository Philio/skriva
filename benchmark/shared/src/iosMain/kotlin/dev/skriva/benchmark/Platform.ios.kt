package dev.skriva.benchmark

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.sizeOf
import kotlinx.cinterop.value
import kotlin.native.runtime.GC
import kotlin.native.runtime.NativeRuntimeApi
import platform.Foundation.NSProcessInfo
import platform.UIKit.UIDevice
import platform.UIKit.UIScreen
import platform.darwin.KERN_SUCCESS
import platform.darwin.TASK_VM_INFO
import platform.darwin.integer_tVar
import platform.darwin.mach_msg_type_number_tVar
import platform.darwin.mach_task_self_
import platform.darwin.task_info
import platform.darwin.task_vm_info_data_t

@OptIn(ExperimentalForeignApi::class)
actual fun memoryUsedMb(): Double = memScoped {
    val info = alloc<task_vm_info_data_t>()
    val count = alloc<mach_msg_type_number_tVar>()
    count.value = (sizeOf<task_vm_info_data_t>() / sizeOf<integer_tVar>()).convert()
    val result = task_info(mach_task_self_, TASK_VM_INFO.convert(), info.ptr.reinterpret(), count.ptr)
    if (result == KERN_SUCCESS) info.phys_footprint.toDouble() / (1024 * 1024) else -1.0
}

actual fun deviceName(): String {
    val device = UIDevice.currentDevice
    val process = NSProcessInfo.processInfo
    return "${device.model}, ${device.systemName} ${device.systemVersion}, ${process.activeProcessorCount} cores, " +
        "${process.physicalMemory / 1_048_576u}MB RAM, up to ${UIScreen.mainScreen.maximumFramesPerSecond}Hz"
}

@OptIn(NativeRuntimeApi::class)
actual fun collectGarbage() {
    GC.collect()
}
