package com.hidespace.app

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

/**
 * App thường không có quyền CHANGE_COMPONENT_ENABLED_STATE.
 * Shizuku cho app chạy lệnh với quyền shell (adb), và shell có quyền này.
 */
object ShizukuHelper {
    const val REQ_CODE = 1001

    fun isRunning(): Boolean = try { Shizuku.pingBinder() } catch (e: Throwable) { false }

    fun hasPermission(): Boolean = try {
        Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (e: Throwable) { false }

    fun requestPermission() {
        try { Shizuku.requestPermission(REQ_CODE) } catch (_: Throwable) { }
    }

    /** Trả về (exitCode, output). */
    fun exec(cmd: String): Pair<Int, String> {
        return try {
            val m = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java, Array<String>::class.java, String::class.java
            )
            m.isAccessible = true
            val p = m.invoke(null, arrayOf("sh", "-c", cmd), null, null) as Process
            val out = p.inputStream.bufferedReader().readText()
            val err = p.errorStream.bufferedReader().readText()
            p.waitFor() to (out + err).trim()
        } catch (e: Throwable) {
            -1 to (e.message ?: e.toString())
        }
    }
}
