package com.hidespace.app

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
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
 * Không gian ẩn: mở từ icon HideSpace, phải nhập mật khẩu.
 * Hiện các app đang bị ẩn khỏi launcher của máy. Rời màn hình là tự khoá lại.
 */
class VaultActivity : AppCompatActivity() {

    private lateinit var loader: IconLoader
    private lateinit var adapter: LauncherAdapter
    private lateinit var tvTitle: TextView
    private lateinit var vaultBg: ImageView

    private var allApps: List<AppInfo> = emptyList()
    private val hidden = mutableSetOf<String>()
    private val temp = mutableSetOf<String>()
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
        findViewById<TextView>(R.id.btnVault).setOnClickListener { lockNow() }
        findViewById<TextView>(R.id.btnSettings).setOnClickListener {
            internalNav = true
            startActivity(Intent(this, MainActivity::class.java))
        }

        // Ẩn lại các app đã bật tạm ở lần trước (nếu Shizuku đang chạy).
        Thread { rehideTemp() }.start()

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
        tvTitle.text = if (list.isEmpty()) "Không gian ẩn (trống)" else "Không gian ẩn"
        vaultBg.setImageBitmap(vaultBitmap)
        vaultBg.visibility = if (vaultBitmap != null) View.VISIBLE else View.GONE
    }

    private fun needShizuku(): Boolean {
        if (ShizukuHelper.ready()) return false
        if (ShizukuHelper.isRunning()) {
            ShizukuHelper.requestPermission()
            toast("Hãy cấp quyền Shizuku cho HideSpace rồi thử lại")
        } else {
            toast("Cần bật Shizuku để mở app ẩn")
        }
        return true
    }

    /** App ẩn đang bị tắt icon, nên phải bật lại icon trước khi mở. */
    private fun openApp(app: AppInfo) {
        if (needShizuku()) return
        Thread {
            val ok = AppHider.setHidden(this, app.packageName, hide = false)
            if (ok) {
                temp.addAll(HideStore.getTemp(this))
                temp.add(app.packageName)
                HideStore.saveTemp(this, temp)
            }
            runOnUiThread {
                val i = if (ok) packageManager.getLaunchIntentForPackage(app.packageName) else null
                if (i != null) {
                    try { startActivity(i) } catch (e: Exception) { toast("Không mở được ${app.name}") }
                } else {
                    toast("Không mở được ${app.name}")
                }
            }
        }.start()
    }

    private fun showMenu(app: AppInfo) {
        AlertDialog.Builder(this)
            .setTitle(app.name)
            .setItems(arrayOf("Bỏ ẩn app này")) { _, _ -> unhide(app) }
            .show()
    }

    private fun unhide(app: AppInfo) {
        if (needShizuku()) return
        Thread {
            val ok = AppHider.setHidden(this, app.packageName, hide = false)
            runOnUiThread {
                if (ok) {
                    hidden.remove(app.packageName)
                    HideStore.save(this, hidden)
                    temp.remove(app.packageName)
                    HideStore.saveTemp(this, temp)
                    refresh()
                } else {
                    toast("Lỗi khi bỏ ẩn ${app.name}")
                }
            }
        }.start()
    }

    /** Ẩn lại những app đã bật tạm. Gọi lúc mở HideSpace hoặc khi bấm 🔒. */
    private fun rehideTemp() {
        if (!ShizukuHelper.ready()) return
        val pending = HideStore.getTemp(this)
        if (pending.isEmpty()) return
        val hiddenNow = HideStore.getHidden(this)
        val left = pending.toMutableSet()
        for (pkg in pending) {
            // Chỉ ẩn lại nếu nó vẫn nằm trong danh sách ẩn.
            if (pkg !in hiddenNow || AppHider.setHidden(this, pkg, hide = true)) left.remove(pkg)
        }
        HideStore.saveTemp(this, left)
    }

    private fun lockNow() {
        Thread {
            rehideTemp()
            runOnUiThread {
                Session.unlocked = false
                finish()
            }
        }.start()
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
