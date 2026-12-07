package com.example.proceduralworld

import androidx.activity.ComponentActivity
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
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import com.example.proceduralworld.viewmodel.LoginViewModel
import kotlinx.coroutines.launch

class LoginActivity : ComponentActivity() {

    private lateinit var viewModel: LoginViewModel

    private lateinit var email: EditText
    private lateinit var username: EditText
    private lateinit var password: EditText
    private lateinit var status: TextView
    private lateinit var loginBtn: Button
    private lateinit var registerBtn: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        viewModel = ViewModelProvider(this)[LoginViewModel::class.java]

        val pad = dp(24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(pad, pad, pad, pad)
            setBackgroundColor(Color.rgb(20, 25, 35))
        }

        if (viewModel.hasCurrentUser()) {
            openGame()
            return
        }

        fun add(v: View) {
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

        email = field(
            "Email",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        )

        username = field("Nome (só para criar conta)", InputType.TYPE_CLASS_TEXT)

        password = field(
            "Password",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        )

        add(email)
        add(username)
        add(password)

        loginBtn = Button(this).apply {
            text = "Entrar"
            setOnClickListener {
                viewModel.login(
                    email.text.toString(),
                    password.text.toString()
                )
            }
        }

        registerBtn = Button(this).apply {
            text = "Criar conta"
            setOnClickListener {
                viewModel.register(
                    email.text.toString(),
                    username.text.toString(),
                    password.text.toString()
                )
            }
        }

        add(loginBtn)
        add(registerBtn)

        status = TextView(this).apply {
            setTextColor(Color.rgb(255, 120, 120))
            gravity = Gravity.CENTER
        }

        add(status)

        setContentView(root)

        observeViewModel()
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->

                    loginBtn.isEnabled = !state.isLoading
                    registerBtn.isEnabled = !state.isLoading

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
