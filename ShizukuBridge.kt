package com.apz.manager.backup

import java.io.File

/** Extension point only. Shizuku service and permission flow are not included in Stage 3. */
interface ShizukuBridge {
    fun isAvailable(): Boolean
    fun hasPermission(): Boolean
    fun copyObb(packageName: String, destination: File): Result<Int>
}

class ShizukuNotConfigured : ShizukuBridge {
    override fun isAvailable() = false
    override fun hasPermission() = false
    override fun copyObb(packageName: String, destination: File) =
        Result.failure<Int>(UnsupportedOperationException("Shizuku adapter is not configured."))
}
