
package com.example.proceduralworld

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import com.example.proceduralworld.save.SaveRepository
import com.example.proceduralworld.save.WorldInfo
import com.google.firebase.auth.FirebaseAuth

class WorldMenuActivity : Activity() {

    private val auth by lazy { FirebaseAuth.getInstance() }

    private lateinit var root: LinearLayout
    private lateinit var worldsContainer: LinearLayout
    private lateinit var createBtn: Button
    private lateinit var logoutBtn: Button
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val pad = dp(24)

        root = LinearLayout(this).apply {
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
            text = "Os meus mundos"
            textSize = 18f
            gravity = Gravity.CENTER
            setTextColor(Color.LTGRAY)
        }

        worldsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        status = TextView(this).apply {
            gravity = Gravity.CENTER
            textSize = 14f
            setTextColor(Color.LTGRAY)
        }

        createBtn = Button(this).apply {
            text = "Criar novo mundo"
            setOnClickListener { showCreateWorldDialog() }
        }

        logoutBtn = Button(this).apply {
            text = "Terminar sessão"
            setOnClickListener { logout() }
        }

        add(title)
        add(subtitle)
        add(worldsContainer)
        add(status)
        add(createBtn)
        add(logoutBtn)

        setContentView(root)

        loadWorlds()
    }

    private fun loadWorlds() {
        val uid = auth.currentUser?.uid ?: return

        status.text = "A carregar mundos..."
        createBtn.isEnabled = false

        SaveRepository.getWorlds(
            uid,
            onResult = { worlds ->
                worldsContainer.removeAllViews()

                if (worlds.isEmpty()) {
                    status.text = "Ainda não tens mundos."
                } else {
                    status.text = "Tens ${worlds.size} mundo(s)."

                    worlds.forEach { world ->
                        addWorldButton(world)
                    }
                }

                createBtn.isEnabled = true
            },
            onError = {
                status.text = "Erro ao carregar mundos: ${it.localizedMessage}"
                createBtn.isEnabled = true
            }
        )
    }

    private fun addWorldButton(world: WorldInfo) {
        val button = Button(this).apply {
            text = "${world.name}\nSeed: ${world.seed}"
            isAllCaps = false
            setOnClickListener {
                openGame(world.id)
            }
        }

        worldsContainer.addView(
            button,
            LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                topMargin = dp(8)
            }
        )
    }

    private fun showCreateWorldDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), 0)
        }

        val nameInput = EditText(this).apply {
            hint = "Nome do mundo"
        }

        val seedInput = EditText(this).apply {
            hint = "Seed (vazio = aleatória)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or
                    android.text.InputType.TYPE_NUMBER_FLAG_SIGNED
        }

        layout.addView(nameInput)
        layout.addView(seedInput)

        AlertDialog.Builder(this)
            .setTitle("Criar mundo")
            .setView(layout)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Criar", null)
            .create()
            .also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener {

                            val name = nameInput.text.toString().trim()
                            val seedText = seedInput.text.toString().trim()

                            if (name.isBlank()) {
                                nameInput.error = "Introduz um nome"
                                return@setOnClickListener
                            }

                            val manualSeed = if (seedText.isBlank()) {
                                null
                            } else {
                                seedText.toIntOrNull()
                            }

                            if (seedText.isNotBlank() && manualSeed == null) {
                                seedInput.error = "Seed inválida"
                                return@setOnClickListener
                            }

                            dialog.dismiss()
                            createWorld(name, manualSeed)
                        }
                }

                dialog.show()
            }
    }

    private fun createWorld(name: String, seed: Int?) {
        val uid = auth.currentUser?.uid ?: return

        createBtn.isEnabled = false
        status.text = "A criar mundo..."

        SaveRepository.createWorld(
            uid = uid,
            name = name,
            manualSeed = seed,
            onDone = { world ->
                openGame(world.id)
            },
            onError = {
                status.text = "Erro ao criar mundo: ${it.localizedMessage}"
                createBtn.isEnabled = true
            }
        )
    }

    private fun openGame(worldId: String) {
        val intent = Intent(this, MainActivity::class.java)
        intent.putExtra("worldId", worldId)
        startActivity(intent)
        finish()
    }

    private fun logout() {
        auth.signOut()
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    private fun dp(v: Int) =
        (v * resources.displayMetrics.density).toInt()
}
