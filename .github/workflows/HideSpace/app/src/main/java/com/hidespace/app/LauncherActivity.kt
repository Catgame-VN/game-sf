package com.hidespace.app

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

/**
 * Màn hình chính. Bình thường: hiện app KHÔNG bị ẩn.
 * Bấm 🔒 + mở khoá: hiện app bị ẩn (không gian ẩn). Rời màn hình là tự khoá lại.
 */
class LauncherActivity : AppCompatActivity() {

    private lateinit var loader: IconLoader
    private lateinit var adapter: LauncherAdapter
    private lateinit var tvTitle: TextView
    private lateinit var btnVault: TextView
    private lateinit var vaultBg: ImageView
    private var vaultBitmap: Bitmap? = null

    private var allApps: List<AppInfo> = emptyList()
    private val hidden = mutableSetOf<String>()
    private var vault = false
    private var awaitingUnlock = false

    private val lockResult =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
            awaitingUnlock = false
            vault = r.resultCode == Activity.RESULT_OK
            refresh()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_launcher)

        loader = IconLoader(this)
        tvTitle = findViewById(R.id.tvTitle)
        btnVault = findViewById(R.id.btnVault)
        vaultBg = findViewById(R.id.vaultBg)

        adapter = LauncherAdapter(loader, { openApp(it) }, { showMenu(it) })
        findViewById<RecyclerView>(R.id.rvApps).apply {
            layoutManager = GridLayoutManager(this@LauncherActivity, 4)
            this.adapter = this@LauncherActivity.adapter
        }

        btnVault.setOnClickListener {
            if (vault) {
                vault = false
                refresh()
            } else {
                openVault()
            }
        }
        findViewById<TextView>(R.id.btnSettings).setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Launcher: Back không thoát, chỉ thoát không gian ẩn.
                if (vault) {
                    vault = false
                    refresh()
                }
            }
        })
    }

    override fun onResume() {
        super.onResume()
        Thread {
            val apps = AppListHelper.loadAll(this)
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Bấm Home khi đang ở đây: thoát không gian ẩn.
        if (vault) {
            vault = false
            refresh()
        }
    }

    override fun onStop() {
        super.onStop()
        if (!awaitingUnlock && vault) {
            vault = false
            refresh()
        }
    }

    override fun onDestroy() {
        loader.shutdown()
        super.onDestroy()
    }

    private fun refresh() {
        val list = if (vault) {
            allApps.filter { it.packageName in hidden }
        } else {
            allApps.filter { it.packageName !in hidden }
        }
        adapter.submit(list)
        tvTitle.text = if (vault) "Không gian ẩn" else "HideSpace"
        btnVault.text = if (vault) "🏠" else "🔒"
        // Ảnh nền riêng chỉ hiện trong không gian ẩn; màn hình thường dùng wallpaper hệ thống.
        vaultBg.setImageBitmap(vaultBitmap)
        vaultBg.visibility = if (vault && vaultBitmap != null) View.VISIBLE else View.GONE
    }

    private fun openVault() {
        if (!LockStore.isSet(this)) {
            toast("Hãy đặt mật khẩu trước")
            startActivity(Intent(this, MainActivity::class.java))
            return
        }
        awaitingUnlock = true
        lockResult.launch(
            Intent(this, LockActivity::class.java)
                .putExtra(LockActivity.EXTRA_MODE, LockActivity.MODE_VERIFY)
        )
    }

    private fun openApp(app: AppInfo) {
        try {
            val i = packageManager.getLaunchIntentForPackage(app.packageName)
            if (i != null) startActivity(i) else toast("Không mở được ${app.name}")
        } catch (e: Exception) {
            toast("Không mở được ${app.name}")
        }
    }

    private fun showMenu(app: AppInfo) {
        val label = if (vault) "Bỏ ẩn app này" else "Ẩn app này"
        AlertDialog.Builder(this)
            .setTitle(app.name)
            .setItems(arrayOf(label)) { _, _ -> if (vault) unhide(app) else hide(app) }
            .show()
    }

    private fun hide(app: AppInfo) {
        if (app.packageName == packageName) {
            toast("Không thể ẩn chính HideSpace")
            return
        }
        if (!LockStore.isSet(this)) {
            toast("Hãy đặt mật khẩu trước khi ẩn app")
            startActivity(Intent(this, MainActivity::class.java))
            return
        }
        hidden.add(app.packageName)
        HideStore.save(this, hidden)
        refresh()
    }

    private fun unhide(app: AppInfo) {
        hidden.remove(app.packageName)
        HideStore.save(this, hidden)
        refresh()
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
