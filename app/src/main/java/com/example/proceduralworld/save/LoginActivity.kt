package com.example.proceduralworld

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import com.example.proceduralworld.save.SaveRepository
import com.google.firebase.auth.FirebaseAuth

class LoginActivity : Activity() {

    private val auth by lazy { FirebaseAuth.getInstance() }

    private lateinit var email: EditText
    private lateinit var username: EditText
    private lateinit var password: EditText
    private lateinit var status: TextView
    private lateinit var loginBtn: Button
    private lateinit var registerBtn: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (auth.currentUser != null) {
            openGame()
            return
        }

        val pad = dp(24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(pad, pad, pad, pad)
            setBackgroundColor(Color.rgb(20, 25, 35))
        }

        fun add(v: android.view.View) {
            root.addView(v, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                topMargin = dp(8)
            })
        }

        fun field(hintText: String, type: Int) = EditText(this).apply {
            hint = hintText
            inputType = type
            setSingleLine()
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }

        add(TextView(this).apply {
            text = "Procedural World"
            textSize = 26f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        })

        email = field("Email", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
        username = field("Nome (só para criar conta)", InputType.TYPE_CLASS_TEXT)
        password = field("Password", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
        add(email); add(username); add(password)

        loginBtn = Button(this).apply { text = "Entrar"; setOnClickListener { login() } }
        registerBtn = Button(this).apply { text = "Criar conta"; setOnClickListener { register() } }
        add(loginBtn); add(registerBtn)

        status = TextView(this).apply {
            setTextColor(Color.rgb(255, 120, 120))
            gravity = Gravity.CENTER
        }
        add(status)

        setContentView(root)
    }

    private fun login() {
        val e = email.text.toString().trim()
        val p = password.text.toString()
        if (e.isEmpty() || p.isEmpty()) { status.text = "Preenche o email e a password"; return }

        setBusy(true)
        auth.signInWithEmailAndPassword(e, p)
            .addOnSuccessListener { openGame() }
            .addOnFailureListener { setBusy(false); status.text = "Falhou: ${it.localizedMessage}" }
    }

    private fun register() {
        val e = email.text.toString().trim()
        val n = username.text.toString().trim()
        val p = password.text.toString()
        if (e.isEmpty() || n.isEmpty()) { status.text = "Preenche o email e o nome"; return }
        if (p.length < 6) { status.text = "A password precisa de pelo menos 6 caracteres"; return }

        setBusy(true)
        auth.createUserWithEmailAndPassword(e, p)
            .addOnSuccessListener { result ->
                val uid = result.user?.uid
                if (uid == null) { setBusy(false); return@addOnSuccessListener }
                SaveRepository.createProfile(uid, e, n) { openGame() }
            }
            .addOnFailureListener { setBusy(false); status.text = "Falhou: ${it.localizedMessage}" }
    }

    private fun setBusy(busy: Boolean) {
        loginBtn.isEnabled = !busy
        registerBtn.isEnabled = !busy
        if (busy) status.text = ""
    }

    private fun openGame() {
        startActivity(Intent(this, WorldMenuActivity::class.java))
        finish()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}