package com.example.proceduralworld

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.TextView
import com.example.proceduralworld.save.SaveData
import com.example.proceduralworld.save.SaveRepository
import com.google.firebase.auth.FirebaseAuth

class MainActivity : Activity() {

    private var gameView: GameView? = null
    private var uid: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        uid = user.uid
        loadAndStart()
    }

    private fun loadAndStart() {
        val id = uid ?: return
        val msg = TextView(this).apply {
            text = "A carregar o teu mundo..."
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(20, 25, 35))
            gravity = Gravity.CENTER
        }
        setContentView(msg)

        SaveRepository.load(
            id,
            onResult = { data -> startGame(id, data) },
            onError = {
                msg.text = "Não foi possível carregar:\n${it.localizedMessage}\n\nToca para tentar de novo"
                msg.setOnClickListener { loadAndStart() }
            }
        )
    }

    private fun startGame(id: String, data: SaveData) {
        WorldGen.seed = data.seed              // antes de criar o GameView

        val view = GameView(this, data)
        view.onAutoSave = { snapshot -> SaveRepository.save(id, snapshot) }
        gameView = view
        setContentView(view)
    }

    override fun onPause() {
        super.onPause()
        val view = gameView ?: return
        view.pauseGame()                        // pára o loop antes de ler o estado
        uid?.let { SaveRepository.save(it, view.snapshot()) }
    }

    override fun onResume() {
        super.onResume()
        gameView?.resumeGame()
    }

    // Para ligar a um botão mais tarde
    fun logout() {
        gameView?.let { v ->
            v.pauseGame()
            uid?.let { SaveRepository.save(it, v.snapshot()) }
        }
        FirebaseAuth.getInstance().signOut()
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
}