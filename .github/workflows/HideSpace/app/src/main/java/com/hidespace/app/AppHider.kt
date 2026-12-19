package com.hidespace.app

object AppHider {
    /** component = "pkg/class". Trả về true nếu lệnh thành công. */
    fun setHidden(component: String, hide: Boolean): Boolean {
        val action = if (hide) "disable" else "enable"
        val (code, out) = ShizukuHelper.exec("pm $action --user 0 '$component'")
        android.util.Log.d("HideSpace", "pm $action $component -> $code: $out")
        return code == 0
    }
}
