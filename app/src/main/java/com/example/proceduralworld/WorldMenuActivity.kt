
package com.example.proceduralworld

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
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.proceduralworld.save.WorldInfo
import com.example.proceduralworld.viewmodel.WorldMenuViewModel
import kotlinx.coroutines.launch

class WorldMenuActivity : ComponentActivity() {

    private lateinit var viewModel: WorldMenuViewModel

    private lateinit var root: LinearLayout
    private lateinit var worldsContainer: LinearLayout
    private lateinit var createBtn: Button
    private lateinit var logoutBtn: Button
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        viewModel = ViewModelProvider(this)[WorldMenuViewModel::class.java]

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
            setOnClickListener { viewModel.logout() }
        }

        add(title)
        add(subtitle)
        add(worldsContainer)
        add(status)
        add(createBtn)
        add(logoutBtn)

        setContentView(root)

        observeViewModel()
        viewModel.loadWorlds()
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->

                    status.text = state.status

                    createBtn.isEnabled =
                        !state.isLoading && !state.isCreating

                    if (state.worlds != displayedWorlds) {
                        displayedWorlds = state.worlds
                        worldsContainer.removeAllViews()

                        state.worlds.forEach { world ->
                            addWorldButton(world)
                        }
                    }

                    state.openedWorldId?.let { worldId ->
                        openGame(worldId)
                    }

                    if (state.loggedOut) {
                        startActivity(
                            Intent(this@WorldMenuActivity, LoginActivity::class.java)
                        )
                        finish()
                    }
                }
            }
        }
    }

    private var displayedWorlds = emptyList<WorldInfo>()

    private fun showDeleteWorldDialog(world: WorldInfo) {

        AlertDialog.Builder(this)
            .setTitle("Eliminar mundo")
            .setMessage(
                "Tens a certeza que queres eliminar '${world.name}'?\n\n" +
                        "Esta ação não pode ser desfeita."
            )
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Eliminar") { _, _ ->
                viewModel.deleteWorld(world.id)
            }
            .show()
    }
    private fun addWorldButton(world: WorldInfo) {

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        // Botão para abrir o mundo
        val openButton = Button(this).apply {
            text = "${world.name}\nSeed: ${world.seed}"
            isAllCaps = false

            setOnClickListener {
                openGame(world.id)
            }
        }

        // Botão para eliminar o mundo
        val deleteButton = Button(this).apply {
            text = "Eliminar"
            isAllCaps = false

            setOnClickListener {
                showDeleteWorldDialog(world)
            }
        }

        row.addView(
            openButton,
            LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
        )

        row.addView(
            deleteButton,
            LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT)
        )

        worldsContainer.addView(
            row,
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
                            viewModel.createWorld(name, manualSeed)
                        }
                }

                dialog.show()
            }
    }

    private fun openGame(worldId: String) {
        val intent = Intent(this, MainActivity::class.java)
        intent.putExtra("worldId", worldId)
        startActivity(intent)
        finish()
    }

    private fun dp(v: Int) =
        (v * resources.displayMetrics.density).toInt()
}
