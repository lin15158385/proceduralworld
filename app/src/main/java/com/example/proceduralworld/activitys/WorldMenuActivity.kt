package com.example.proceduralworld.activitys

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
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
import android.graphics.BitmapFactory
import android.widget.ImageView
import java.io.File
import android.widget.ScrollView

class WorldMenuActivity : ComponentActivity() {

    private lateinit var viewModel: WorldMenuViewModel

    private lateinit var root: LinearLayout
    private lateinit var worldsContainer: LinearLayout
    private lateinit var createBtn: Button
    private lateinit var logoutBtn: Button
    private lateinit var status: TextView

    private val backgroundColor = Color.rgb(13, 24, 25)
    private val panelColor = Color.rgb(25, 39, 38)
    private val greenColor = Color.rgb(91, 166, 112)
    private val textColor = Color.rgb(235, 240, 235)

    private fun roundedBackground(color: Int, radius: Int) =
        android.graphics.drawable.GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        viewModel = ViewModelProvider(this)[WorldMenuViewModel::class.java]

        val pad = dp(24)

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(32), dp(24), dp(24))
            setBackgroundColor(backgroundColor)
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
            text = "PROCEDURAL WORLD"
            textSize = 27f
            gravity = Gravity.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        }

        val subtitle = TextView(this).apply {
            text = "OS MEUS MUNDOS"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(160, 185, 170))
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
            text = "+ Criar novo mundo"
            isAllCaps = false
            textSize = 16f
            setTextColor(Color.WHITE)
            background = roundedBackground(greenColor, 14)
            setOnClickListener { showCreateWorldDialog() }
        }

        logoutBtn = Button(this).apply {
            text = "Terminar sessão"
            isAllCaps = false
            setTextColor(Color.LTGRAY)
            background = roundedBackground(panelColor, 14)
            setOnClickListener { viewModel.logout() }
        }

        add(title)
        add(subtitle)

        val scrollView = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false

            addView(worldsContainer)
        }

        root.addView(
            scrollView,
            LinearLayout.LayoutParams(
                MATCH_PARENT,
                0,
                1f
            ).apply {
                topMargin = dp(12)
            }
        )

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

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            background = roundedBackground(panelColor, 16)
        }

        val previewFile = File(filesDir, "world_previews/${world.id}.png")

        val preview = ImageView(this).apply {
            if (previewFile.exists()) {
                setImageBitmap(BitmapFactory.decodeFile(previewFile.absolutePath))
            }

            scaleType = ImageView.ScaleType.CENTER_CROP
            background = roundedBackground(Color.rgb(35, 48, 45), 12)
        }

        val info = TextView(this).apply {
            text = world.name
            textSize = 18f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(textColor)
        }

        val seed = TextView(this).apply {
            text = "Seed: ${world.seed}"
            textSize = 13f
            setTextColor(Color.LTGRAY)
        }

        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val openButton = Button(this).apply {
            text = "Abrir mundo"
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = roundedBackground(greenColor, 12)

            setOnClickListener {
                openGame(world.id)
            }
        }

        val deleteButton = Button(this).apply {
            text = "Eliminar"
            isAllCaps = false
            setTextColor(Color.rgb(255, 150, 140))
            background = roundedBackground(Color.rgb(75, 43, 43), 12)

            setOnClickListener {
                showDeleteWorldDialog(world)
            }
        }

        buttons.addView(
            openButton,
            LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
        )

        buttons.addView(
            deleteButton,
            LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
                leftMargin = dp(8)
            }
        )

        card.addView(
            preview,
            LinearLayout.LayoutParams(
                MATCH_PARENT,
                dp(140)
            ).apply {
                bottomMargin = dp(10)
            }
        )

        card.addView(info)
        card.addView(seed)
        card.addView(buttons)

        worldsContainer.addView(
            card,
            LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                topMargin = dp(12)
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
            inputType = InputType.TYPE_CLASS_NUMBER or
                    InputType.TYPE_NUMBER_FLAG_SIGNED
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
