package com.example.proceduralworld.activitys

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.TextView
import com.example.proceduralworld.world.WorldGen
import com.example.proceduralworld.save.SaveData
import com.example.proceduralworld.save.SaveRepository
import com.google.firebase.auth.FirebaseAuth

class MainActivity : Activity() {

    private var gameView: GameView? = null
    private var uid: String? = null
    private var worldId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        uid = user.uid
        worldId = intent.getStringExtra("worldId")

        if (worldId == null) {
            startActivity(Intent(this, WorldMenuActivity::class.java))
            finish()
            return
        }

        loadAndStart()
    }

    private fun loadAndStart() {
        val id = uid ?: return
        val world = worldId ?: return

        val msg = TextView(this).apply {
            text = "A carregar o teu mundo..."
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(20, 25, 35))
            gravity = Gravity.CENTER
        }

        setContentView(msg)

        SaveRepository.load(
            id,
            world,
            onResult = { data ->
                startGame(id, data)
            },
            onError = {
                msg.text = "Não foi possível carregar:\n${it.localizedMessage}\n\nToca para tentar de novo"
                msg.setOnClickListener { loadAndStart() }
            }
        )
    }

    private fun startGame(id: String, data: SaveData) {
        WorldGen.seed = data.seed

        val view = GameView(this, data)

        view.onAutoSave = { snapshot ->
            worldId?.let { world ->
                SaveRepository.save(id, world, snapshot)
            }
        }

        gameView = view
        setContentView(view)
    }

    override fun onPause() {
        super.onPause()

        val view = gameView ?: return
        view.pauseGame()

        val id = uid
        val world = worldId

        if (id != null && world != null) {
            SaveRepository.save(id, world, view.snapshot())
        }
    }

    override fun onResume() {
        super.onResume()
        gameView?.resumeGame()
    }

    fun logout() {
        gameView?.let { view ->
            view.pauseGame()

            val id = uid
            val world = worldId

            if (id != null && world != null) {
                SaveRepository.save(id, world, view.snapshot())
            }
        }

        FirebaseAuth.getInstance().signOut()
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
}
