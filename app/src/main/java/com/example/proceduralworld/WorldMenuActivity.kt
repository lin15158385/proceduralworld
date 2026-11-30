package com.example.proceduralworld

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.example.proceduralworld.save.SaveRepository
import com.google.firebase.auth.FirebaseAuth

class WorldMenuActivity : Activity() {

    private val auth by lazy { FirebaseAuth.getInstance() }

    private lateinit var createBtn: Button
    private lateinit var continueBtn: Button

    private lateinit var logoutBtn: Button
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val pad = dp(24)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(pad, pad, pad, pad)
            setBackgroundColor(Color.rgb(20, 25, 35))
        }

        fun add(v: View) {
            root.addView(
                v,
                LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                    topMargin = dp(12)
                }
            )
        }

        val title = TextView(this).apply {
            text = "Procedural World"
            textSize = 30f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }

        val subtitle = TextView(this).apply {
            text = "Escolhe o teu mundo"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(Color.LTGRAY)
        }

        createBtn = Button(this).apply {
            text = "Criar Mundo"
            setOnClickListener {
                createWorld()
            }
        }

        continueBtn = Button(this).apply {
            text = "Continuar Mundo"
            isEnabled = false

            setOnClickListener {
                continueWorld()
            }
        }

        logoutBtn = Button(this).apply {
            text = "Sair"

            setOnClickListener {
                logout()
            }
        }

        status = TextView(this).apply {
            gravity = Gravity.CENTER
            textSize = 14f
            setTextColor(Color.rgb(255, 120, 120))
        }

        add(title)
        add(subtitle)
        add(createBtn)
        add(continueBtn)
        add(logoutBtn)
        add(status)

        setContentView(root)

        checkWorld()
    }

    private fun logout() {
        auth.signOut()

        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
    private fun checkWorld() {
        val uid = auth.currentUser?.uid ?: return

        continueBtn.isEnabled = false
        status.text = "A verificar mundo..."

        SaveRepository.hasWorld(
            uid,
            onResult = { exists ->
                continueBtn.isEnabled = exists

                status.text = if (exists) {
                    "Existe um mundo guardado."
                } else {
                    "Ainda não tens nenhum mundo."
                }
            },
            onError = {
                status.text = "Erro ao verificar mundo."
            }
        )
    }

    private fun createWorld() {
        val uid = auth.currentUser?.uid ?: return

        setBusy(true)
        status.text = "A criar mundo..."

        SaveRepository.createWorld(
            uid,
            onDone = {
                openGame()
            },
            onError = {
                setBusy(false)
                status.text = "Erro ao criar mundo: ${it.localizedMessage}"
            }
        )
    }

    private fun continueWorld() {
        val uid = auth.currentUser?.uid ?: return

        setBusy(true)
        status.text = "A carregar mundo..."

        SaveRepository.load(
            uid,
            onResult = {
                openGame()
            },
            onError = {
                setBusy(false)
                status.text = "Erro ao carregar mundo: ${it.localizedMessage}"
            }
        )
    }

    private fun setBusy(busy: Boolean) {
        createBtn.isEnabled = !busy
        continueBtn.isEnabled = !busy
    }

    private fun openGame() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun dp(v: Int) =
        (v * resources.displayMetrics.density).toInt()
}