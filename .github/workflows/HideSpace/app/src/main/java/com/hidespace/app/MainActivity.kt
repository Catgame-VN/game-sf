package com.hidespace.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

/** Cài đặt: chọn app cho không gian riêng, đặt mật khẩu, đổi ảnh nền. Cần mở khoá nếu đã có mật khẩu. */
class MainActivity : AppCompatActivity() {

    private lateinit var loader: IconLoader
    private lateinit var appAdapter: AppAdapter
    private lateinit var content: View
    private lateinit var tvLock: TextView
    private lateinit var tvNotif: TextView
    private lateinit var rv: RecyclerView
    private val hidden = mutableSetOf<String>()

    private var awaitingVerify = false
    private var internalNav = false

    private val verifyResult =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
            awaitingVerify = false
            if (r.resultCode == Activity.RESULT_OK) {
                Session.unlocked = true
                content.visibility = View.VISIBLE
            } else {
                finish()
            }
        }

    private val lockResult =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
            if (r.resultCode == Activity.RESULT_OK) {
                Session.unlocked = true // vừa đặt mật khẩu xong
                toast("Đã lưu mật khẩu")
            }
            updateStatus()
        }

    private val pickImage =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                val ok = WallpaperHelper.savePicked(this, uri)
                toast(if (ok) "Đã lưu ảnh nền" else "Lưu ảnh thất bại")
            }
        }

    private val pickVaultImage =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                val ok = WallpaperHelper.saveVaultPicked(this, uri)
                toast(if (ok) "Đã lưu ảnh nền không gian riêng" else "Lưu ảnh thất bại")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        content = findViewById(R.id.root)
        tvLock = findViewById(R.id.tvLock)
        tvNotif = findViewById(R.id.tvNotif)
        rv = findViewById(R.id.rvApps)
        loader = IconLoader(this)

        hidden.addAll(HideStore.getHidden(this))
        appAdapter = AppAdapter(loader, hidden) { app, add -> toggle(app, add) }
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = appAdapter

        Thread {
            val apps = AppListHelper.loadAll(this, userOnly = true)
            runOnUiThread { appAdapter.submit(apps) }
        }.start()

        findViewById<Button>(R.id.btnNotifAccess).setOnClickListener {
            internalNav = true
            try {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            } catch (e: Exception) {
                internalNav = false
                toast("Mở Cài đặt > Thông báo > Truy cập thông báo")
            }
        }
        findViewById<Button>(R.id.btnSetPattern).setOnClickListener { setLock(LockStore.PATTERN) }
        findViewById<Button>(R.id.btnSetPin).setOnClickListener { setLock(LockStore.PIN) }
        findViewById<Button>(R.id.btnPickWallpaper).setOnClickListener {
            internalNav = true
            pickImage.launch("image/*")
        }
        findViewById<Button>(R.id.btnApplyWallpaper).setOnClickListener {
            val ok = WallpaperHelper.apply(this)
            toast(if (ok) "Đã đổi ảnh nền" else "Chưa có ảnh hoặc đổi thất bại")
        }
        findViewById<Button>(R.id.btnPickVaultWallpaper).setOnClickListener {
            internalNav = true
            pickVaultImage.launch("image/*")
        }

        updateStatus()

        // Đã có mật khẩu mà chưa mở khoá thì phải mở khoá mới vào được cài đặt.
        if (LockStore.isSet(this) && !Session.unlocked) {
            content.visibility = View.INVISIBLE
            awaitingVerify = true
            verifyResult.launch(
                Intent(this, LockActivity::class.java)
                    .putExtra(LockActivity.EXTRA_MODE, LockActivity.MODE_VERIFY)
            )
        }
    }

    override fun onResume() {
        super.onResume()
        internalNav = false
        updateStatus()
    }

    override fun onStop() {
        super.onStop()
        // Rời cài đặt (về Home, đổi app...) thì khoá lại.
        if (LockStore.isSet(this) && !awaitingVerify && !internalNav) {
            Session.unlocked = false
            finish()
        }
    }

    override fun onDestroy() {
        loader.shutdown()
        super.onDestroy()
    }

    private fun updateStatus() {
        tvLock.text = when (LockStore.type(this)) {
            LockStore.PATTERN -> "Mật khẩu: hình vẽ"
            LockStore.PIN -> "Mật khẩu: mã số"
            else -> "Mật khẩu: chưa đặt (cần đặt để mở không gian riêng)"
        }
        tvNotif.text = if (notifAccessOn()) "Chặn thông báo: đã bật" else "Chặn thông báo: CHƯA bật (bấm nút bên dưới)"
    }

    private fun notifAccessOn(): Boolean = try {
        NotificationManagerCompat.getEnabledListenerPackages(this).contains(packageName)
    } catch (e: Exception) { false }

    private fun setLock(type: String) {
        internalNav = true
        lockResult.launch(
            Intent(this, LockActivity::class.java)
                .putExtra(LockActivity.EXTRA_MODE, LockActivity.MODE_SET)
                .putExtra(LockActivity.EXTRA_TYPE, type)
        )
    }

    private fun toggle(app: AppInfo, add: Boolean) {
        if (add) hidden.add(app.packageName) else hidden.remove(app.packageName)
        HideStore.save(this, hidden)
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
