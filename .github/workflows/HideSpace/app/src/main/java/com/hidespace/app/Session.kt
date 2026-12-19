package com.hidespace.app

/** Trạng thái mở khoá trong RAM; mất khi thoát app hoặc app bị kill. */
object Session {
    @Volatile
    var unlocked = false
}
