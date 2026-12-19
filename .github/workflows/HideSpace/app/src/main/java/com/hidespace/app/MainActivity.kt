package com.hidespace.app

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import rikka.shizuku.Shizuku

class MainActivity : AppCompatActivity() {

    private lateinit var appAdapter: AppAdapter
    private lateinit var tvStatus: TextView
    private val hidden = mutableSetOf<String>()
    private var apps: List<AppInfo> = emptyList()

    private val permListener = Shizuku.OnRequestPermissionResultListener { _, _ ->
        runOnUiThread { updateStatus() }
    }

    private val pickImage =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                val ok = WallpaperHelper.savePicked(this, uri)
                toast(if (ok) "Đã lưu ảnh wallpaper" else "Lưu ảnh thất bại")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        tvStatus = findViewById(R.id.tvStatus)

        try { Shizuku.addRequestPermissionResultListener(permListener) } catch (_: Throwable) { }

        hidden.addAll(HideStore.getHidden(this))
        apps = AppListHelper.loadUserApps(this)

        appAdapter = AppAdapter(apps, hidden) { app, hide -> toggle(app, hide) }
        findViewById<RecyclerView>(R.id.rvApps).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = appAdapter
        }

        findViewById<Button>(R.id.btnPickWallpaper).setOnClickListener {
            pickImage.launch("image/*")
        }
        findViewById<Button>(R.id.btnApplyWallpaper).setOnClickListener {
            val ok = WallpaperHelper.apply(this)
            toast(if (ok) "Đã đổi wallpaper" else "Chưa có ảnh hoặc đổi thất bại")
        }
        findViewById<Button>(R.id.btnUnlock).setOnClickListener { unlockAll() }
        tvStatus.setOnClickListener {
            if (ShizukuHelper.isRunning() && !ShizukuHelper.hasPermission()) {
                ShizukuHelper.requestPermission()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    override fun onDestroy() {
        try { Shizuku.removeRequestPermissionResultListener(permListener) } catch (_: Throwable) { }
        super.onDestroy()
    }

    private fun updateStatus() {
        tvStatus.text = when {
            !ShizukuHelper.isRunning() -> "Shizuku: chưa chạy (mở app Shizuku và khởi động trước)"
            !ShizukuHelper.hasPermission() -> "Shizuku: chạm vào đây để cấp quyền"
            else -> "Shizuku: sẵn sàng"
        }
    }

    private fun ready(): Boolean {
        if (!ShizukuHelper.isRunning()) {
            toast("Shizuku chưa chạy. Cần Shizuku để ẩn/hiện app.")
            return false
        }
        if (!ShizukuHelper.hasPermission()) {
            ShizukuHelper.requestPermission()
            return false
        }
        return true
    }

    private fun toggle(app: AppInfo, hide: Boolean) {
        if (!ready()) {
            revert(app, hide); return
        }
        Thread {
            val ok = AppHider.setHidden(app.component, hide)
            runOnUiThread {
                if (ok) {
                    if (hide) hidden.add(app.component) else hidden.remove(app.component)
                    HideStore.save(this, hidden)
                } else {
                    toast("Lỗi khi ${if (hide) "ẩn" else "hiện"} ${app.name}")
                    revert(app, hide)
                }
            }
        }.start()
    }

    private fun revert(app: AppInfo, attempted: Boolean) {
        if (attempted) hidden.remove(app.component) else hidden.add(app.component)
        appAdapter.notifyDataSetChanged()
    }

    private fun unlockAll() {
        if (!ready()) return
        Thread {
            val toShow = hidden.toList()
            val failed = toShow.filterNot { AppHider.setHidden(it, false) }
            runOnUiThread {
                hidden.clear()
                hidden.addAll(failed)
                HideStore.save(this, hidden)
                appAdapter.notifyDataSetChanged()
                val wp = WallpaperHelper.apply(this)
                toast("Đã hiện ${toShow.size - failed.size} app" +
                        (if (failed.isNotEmpty()) ", lỗi ${failed.size}" else "") +
                        (if (wp) ", đã đổi wallpaper" else ""))
            }
        }.start()
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
