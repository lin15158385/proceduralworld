
package com.example.proceduralworld.activitys

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.proceduralworld.viewmodel.LoginViewModel
import kotlinx.coroutines.launch

class LoginActivity : ComponentActivity() {

    private lateinit var viewModel: LoginViewModel

    private lateinit var email: EditText
    private lateinit var username: EditText
    private lateinit var password: EditText
    private lateinit var status: TextView
    private lateinit var actionBtn: Button

    private lateinit var root: LinearLayout
    private lateinit var panel: LinearLayout
    private lateinit var title: TextView
    private lateinit var subtitle: TextView
    private lateinit var switchMode: TextView
    private var isRegisterMode = false

    private val backgroundColor = Color.rgb(13, 24, 25)
    private val panelColor = Color.rgb(25, 39, 38)
    private val greenColor = Color.rgb(91, 166, 112)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        viewModel = ViewModelProvider(this)[LoginViewModel::class.java]

        if (viewModel.hasCurrentUser()) {
            openGame()
            return
        }

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(24), dp(28), dp(24))
            setBackgroundColor(backgroundColor)
        }

        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(30), dp(24), dp(30))
            background = roundedBackground(panelColor, 24)
        }

        root.addView(
            panel,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        status = TextView(this).apply {
            setTextColor(Color.rgb(255, 130, 120))
            textSize = 13f
            gravity = Gravity.CENTER
        }

        setContentView(root)

        showLoginScreen()
        observeViewModel()
    }

    private fun showLoginScreen() {
        isRegisterMode = false
        panel.removeAllViews()
        status.text = ""

        addToPanel(createTitle("PROCEDURAL WORLD"))
        addToPanel(createSubtitle("Iniciar sessão"), 8)

        email = createField(
            "Email",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        )

        password = createField(
            "Password",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        )

        actionBtn = createActionButton("ENTRAR") {
            viewModel.login(
                email.text.toString(),
                password.text.toString()
            )
        }

        val switch = createSwitchText("Ainda não tens conta? Criar conta") {
            showRegisterScreen()
        }

        addToPanel(email, 28)
        addToPanel(password)
        addToPanel(actionBtn, 24)
        addToPanel(switch, 12)
        addToPanel(status)
    }

    private fun showRegisterScreen() {
        isRegisterMode = true
        panel.removeAllViews()
        status.text = ""

        addToPanel(createTitle("PROCEDURAL WORLD"))
        addToPanel(createSubtitle("Criar conta"), 8)

        username = createField(
            "Nome de utilizador",
            InputType.TYPE_CLASS_TEXT
        )

        email = createField(
            "Email",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        )

        password = createField(
            "Password",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        )

        actionBtn = createActionButton("CRIAR CONTA") {
            viewModel.register(
                email.text.toString(),
                username.text.toString(),
                password.text.toString()
            )
        }

        val switch = createSwitchText("Já tens conta? Iniciar sessão") {
            showLoginScreen()
        }

        addToPanel(username, 28)
        addToPanel(email)
        addToPanel(password)
        addToPanel(actionBtn, 24)
        addToPanel(switch, 12)
        addToPanel(status)
    }

    private fun createTitle(text: String) = TextView(this).apply {
        this.text = text
        textSize = 25f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
    }

    private fun createSubtitle(text: String) = TextView(this).apply {
        this.text = text
        textSize = 16f
        setTextColor(Color.rgb(160, 185, 170))
        gravity = Gravity.CENTER
    }

    private fun createField(hintText: String, type: Int) =
        EditText(this).apply {
            hint = hintText
            inputType = type
            setSingleLine()
            textSize = 15f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.rgb(155, 170, 160))
            setPadding(dp(16), dp(12), dp(16), dp(12))
            background = roundedBackground(Color.rgb(39, 55, 51), 12)
        }

    private fun createActionButton(
        text: String,
        action: () -> Unit
    ) = Button(this).apply {
        this.text = text
        isAllCaps = false
        textSize = 16f
        setTextColor(Color.WHITE)
        background = roundedBackground(greenColor, 14)
        setOnClickListener { action() }
    }

    private fun createSwitchText(
        text: String,
        action: () -> Unit
    ) = TextView(this).apply {
        this.text = text
        gravity = Gravity.CENTER
        setTextColor(greenColor)
        setPadding(0, dp(12), 0, dp(8))
        setOnClickListener { action() }
    }

    private fun addToPanel(view: View, top: Int = 10) {
        panel.addView(
            view,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(top)
            }
        )
    }

    private fun roundedBackground(color: Int, radius: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->

                    actionBtn.isEnabled = !state.isLoading

                    status.text = when {
                        state.isLoading -> "A carregar..."
                        state.error != null -> state.error
                        else -> ""
                    }

                    if (state.success) {
                        openGame()
                    }
                }
            }
        }
    }

    private fun openGame() {
        startActivity(Intent(this, WorldMenuActivity::class.java))
        finish()
    }

    private fun dp(v: Int) =
        (v * resources.displayMetrics.density).toInt()
}
