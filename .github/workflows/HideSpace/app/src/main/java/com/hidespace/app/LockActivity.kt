package com.hidespace.app

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class LockActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_MODE = "mode"
        const val EXTRA_TYPE = "type"
        const val MODE_VERIFY = "verify"
        const val MODE_SET = "set"
    }

    private var mode = MODE_VERIFY
    private var type = LockStore.PATTERN
    private var first: String? = null

    private lateinit var tvTitle: TextView
    private lateinit var tvHint: TextView
    private lateinit var pattern: PatternView
    private lateinit var etPin: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mode = intent.getStringExtra(EXTRA_MODE) ?: MODE_VERIFY
        type = if (mode == MODE_SET) {
            intent.getStringExtra(EXTRA_TYPE) ?: LockStore.PATTERN
        } else {
            LockStore.type(this)
        }
        if (mode == MODE_VERIFY && type == LockStore.NONE) {
            setResult(Activity.RESULT_OK)
            finish()
            return
        }

        setContentView(R.layout.activity_lock)
        tvTitle = findViewById(R.id.tvTitle)
        tvHint = findViewById(R.id.tvHint)
        pattern = findViewById(R.id.patternView)
        etPin = findViewById(R.id.etPin)

        val isPattern = type == LockStore.PATTERN
        pattern.visibility = if (isPattern) View.VISIBLE else View.GONE
        findViewById<View>(R.id.pinBox).visibility = if (isPattern) View.GONE else View.VISIBLE
        showTitle()

        pattern.onPatternComplete = { seq ->
            if (seq.length < 4) {
                toast("Nối ít nhất 4 điểm")
                pattern.reset()
            } else {
                handle(seq)
            }
        }
        findViewById<Button>(R.id.btnPinOk).setOnClickListener {
            val s = etPin.text.toString()
            if (s.length < 4) toast("PIN cần ít nhất 4 số") else handle(s)
        }
        findViewById<Button>(R.id.btnCancel).setOnClickListener {
            setResult(Activity.RESULT_CANCELED)
            finish()
        }
    }

    private fun showTitle() {
        val what = if (type == LockStore.PATTERN) "hình vẽ" else "mã PIN"
        if (mode == MODE_VERIFY) {
            tvTitle.text = "Mở khoá HideSpace"
            tvHint.text = if (type == LockStore.PATTERN) "Vẽ hình mở khoá" else "Nhập mã PIN"
        } else if (first == null) {
            tvTitle.text = "Đặt mật khẩu $what"
            tvHint.text = if (type == LockStore.PATTERN) "Nối ít nhất 4 điểm" else "Ít nhất 4 số"
        } else {
            tvTitle.text = "Nhập lại để xác nhận"
            tvHint.text = ""
        }
    }

    private fun handle(secret: String) {
        if (mode == MODE_VERIFY) {
            if (LockStore.verify(this, secret)) {
                setResult(Activity.RESULT_OK)
                finish()
            } else {
                toast("Sai mật khẩu")
                clearInput()
            }
            return
        }
        val f = first
        if (f == null) {
            first = secret
            showTitle()
            clearInput()
        } else if (f == secret) {
            LockStore.set(this, type, secret)
            setResult(Activity.RESULT_OK)
            finish()
        } else {
            toast("Không khớp, thử lại từ đầu")
            first = null
            showTitle()
            clearInput()
        }
    }

    private fun clearInput() {
        pattern.reset()
        etPin.setText("")
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
