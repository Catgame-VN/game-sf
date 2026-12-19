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
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

/** Cài đặt: chọn app ẩn, đặt mật khẩu, đổi wallpaper. Cần mở khoá nếu đã đặt mật khẩu. */
class MainActivity : AppCompatActivity() {

    private lateinit var loader: IconLoader
    private lateinit var appAdapter: AppAdapter
    private lateinit var content: View
    private lateinit var tvLock: TextView
    private lateinit var rv: RecyclerView
    private val hidden = mutableSetOf<String>()

    private val verifyResult =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
            if (r.resultCode == Activity.RESULT_OK) content.visibility = View.VISIBLE else finish()
        }

    private val lockResult =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
            if (r.resultCode == Activity.RESULT_OK) toast("Đã lưu mật khẩu")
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
                toast(if (ok) "Đã lưu ảnh nền không gian ẩn" else "Lưu ảnh thất bại")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        content = findViewById(R.id.root)
        tvLock = findViewById(R.id.tvLock)
        rv = findViewById(R.id.rvApps)
        loader = IconLoader(this)

        hidden.addAll(HideStore.getHidden(this))
        appAdapter = AppAdapter(loader, hidden) { app, hide -> toggle(app, hide) }
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = appAdapter

        Thread {
            val apps = AppListHelper.loadAll(this)
            runOnUiThread { appAdapter.submit(apps) }
        }.start()

        findViewById<Button>(R.id.btnSetPattern).setOnClickListener { setLock(LockStore.PATTERN) }
        findViewById<Button>(R.id.btnSetPin).setOnClickListener { setLock(LockStore.PIN) }
        findViewById<Button>(R.id.btnPickWallpaper).setOnClickListener { pickImage.launch("image/*") }
        findViewById<Button>(R.id.btnApplyWallpaper).setOnClickListener {
            val ok = WallpaperHelper.apply(this)
            toast(if (ok) "Đã đổi ảnh nền" else "Chưa có ảnh hoặc đổi thất bại")
        }
        findViewById<Button>(R.id.btnPickVaultWallpaper).setOnClickListener {
            pickVaultImage.launch("image/*")
        }
        findViewById<Button>(R.id.btnDefaultHome).setOnClickListener { openHomeSettings() }

        updateStatus()

        // Đã có mật khẩu thì phải mở khoá mới vào được cài đặt.
        if (LockStore.isSet(this)) {
            content.visibility = View.INVISIBLE
            verifyResult.launch(
                Intent(this, LockActivity::class.java)
                    .putExtra(LockActivity.EXTRA_MODE, LockActivity.MODE_VERIFY)
            )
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
            else -> "Mật khẩu: chưa đặt (cần đặt trước khi ẩn app)"
        }
    }

    private fun setLock(type: String) {
        lockResult.launch(
            Intent(this, LockActivity::class.java)
                .putExtra(LockActivity.EXTRA_MODE, LockActivity.MODE_SET)
                .putExtra(LockActivity.EXTRA_TYPE, type)
        )
    }

    private fun toggle(app: AppInfo, hide: Boolean) {
        if (hide) {
            if (app.packageName == packageName) {
                toast("Không thể ẩn chính HideSpace")
                redraw(); return
            }
            if (!LockStore.isSet(this)) {
                toast("Hãy đặt mật khẩu trước khi ẩn app")
                redraw(); return
            }
            hidden.add(app.packageName)
        } else {
            hidden.remove(app.packageName)
        }
        HideStore.save(this, hidden)
    }

    private fun redraw() {
        rv.post { appAdapter.notifyDataSetChanged() }
    }

    private fun openHomeSettings() {
        try {
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        } catch (e: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            } catch (_: Exception) {
                toast("Mở Cài đặt > Ứng dụng > Ứng dụng mặc định > Màn hình chính")
            }
        }
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
