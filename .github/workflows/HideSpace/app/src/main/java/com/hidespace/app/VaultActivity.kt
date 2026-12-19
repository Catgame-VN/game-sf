package com.hidespace.app

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

/**
 * Không gian riêng: mở từ icon HideSpace, phải nhập mật khẩu.
 * Hiện các app bạn đã đưa vào đây, kèm ảnh nền riêng. Rời màn hình là tự khoá lại.
 */
class VaultActivity : AppCompatActivity() {

    private lateinit var loader: IconLoader
    private lateinit var adapter: LauncherAdapter
    private lateinit var tvTitle: TextView
    private lateinit var vaultBg: ImageView

    private var allApps: List<AppInfo> = emptyList()
    private val hidden = mutableSetOf<String>()
    private var vaultBitmap: Bitmap? = null

    private var awaitingUnlock = false
    private var internalNav = false

    private val lockResult =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
            awaitingUnlock = false
            if (r.resultCode == Activity.RESULT_OK) {
                Session.unlocked = true
                refresh()
            } else {
                finish()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Chưa đặt mật khẩu: đưa thẳng vào cài đặt để đặt.
        if (!LockStore.isSet(this)) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_launcher)
        loader = IconLoader(this)
        tvTitle = findViewById(R.id.tvTitle)
        vaultBg = findViewById(R.id.vaultBg)

        adapter = LauncherAdapter(loader, { openApp(it) }, { showMenu(it) })
        findViewById<RecyclerView>(R.id.rvApps).apply {
            layoutManager = GridLayoutManager(this@VaultActivity, 4)
            this.adapter = this@VaultActivity.adapter
        }
        findViewById<TextView>(R.id.btnVault).setOnClickListener {
            Session.unlocked = false
            finish()
        }
        findViewById<TextView>(R.id.btnSettings).setOnClickListener {
            internalNav = true
            startActivity(Intent(this, MainActivity::class.java))
        }

        if (!Session.unlocked) {
            awaitingUnlock = true
            lockResult.launch(
                Intent(this, LockActivity::class.java)
                    .putExtra(LockActivity.EXTRA_MODE, LockActivity.MODE_VERIFY)
            )
        }
    }

    override fun onResume() {
        super.onResume()
        internalNav = false
        if (!::loader.isInitialized) return
        Thread {
            val apps = AppListHelper.loadAll(this, userOnly = false)
            val bg = WallpaperHelper.loadVaultBitmap(this)
            runOnUiThread {
                allApps = apps
                vaultBitmap = bg
                hidden.clear()
                hidden.addAll(HideStore.getHidden(this))
                refresh()
            }
        }.start()
    }

    override fun onStop() {
        super.onStop()
        if (::loader.isInitialized && !awaitingUnlock && !internalNav) {
            Session.unlocked = false
            finish()
        }
    }

    override fun onDestroy() {
        if (::loader.isInitialized) loader.shutdown()
        super.onDestroy()
    }

    private fun refresh() {
        if (!Session.unlocked) return
        val list = allApps.filter { it.packageName in hidden }
        adapter.submit(list)
        tvTitle.text = if (list.isEmpty()) "Không gian riêng (trống)" else "Không gian riêng"
        vaultBg.setImageBitmap(vaultBitmap)
        vaultBg.visibility = if (vaultBitmap != null) View.VISIBLE else View.GONE
    }

    private fun openApp(app: AppInfo) {
        try {
            val i = packageManager.getLaunchIntentForPackage(app.packageName)?.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            )
            if (i != null) startActivity(i) else toast("Không mở được ${app.name}")
        } catch (e: Exception) {
            toast("Không mở được ${app.name}")
        }
    }

    private fun showMenu(app: AppInfo) {
        AlertDialog.Builder(this)
            .setTitle(app.name)
            .setItems(arrayOf("Gỡ khỏi không gian riêng", "Tắt thông báo của app này (Cài đặt hệ thống)")) { _, which ->
                if (which == 0) {
                    hidden.remove(app.packageName)
                    HideStore.save(this, hidden)
                    refresh()
                } else {
                    openNotificationSettings(app)
                }
            }
            .show()
    }

    private fun openNotificationSettings(app: AppInfo) {
        try {
            internalNav = true
            startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, app.packageName)
            )
        } catch (e: Exception) {
            internalNav = false
            toast("Không mở được cài đặt thông báo")
        }
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
