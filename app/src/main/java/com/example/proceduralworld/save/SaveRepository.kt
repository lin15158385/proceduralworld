package com.example.proceduralworld.save

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlin.random.Random

object SaveRepository {

    private val db get() = FirebaseFirestore.getInstance()
    private fun doc(uid: String) = db.collection("players").document(uid)

    // Registo do jogador + a sua seed
    fun createProfile(uid: String, email: String, username: String, onDone: () -> Unit) {
        val data = mapOf(
            "email" to email,
            "username" to username,
            "createdAt" to FieldValue.serverTimestamp(),
            "seed" to Random.nextInt()
        )
        doc(uid).set(data, SetOptions.merge()).addOnCompleteListener { onDone() }
    }

    fun createWorld(
        uid: String,
        onDone: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        val newSeed = Random.nextInt()

        val data = mapOf(
            "seed" to newSeed,
            "save" to FieldValue.delete(),
            "createdAt" to FieldValue.serverTimestamp()
        )

        doc(uid).set(data, SetOptions.merge())
            .addOnSuccessListener {
                onDone()
            }
            .addOnFailureListener {
                onError(it)
            }
    }

    fun hasWorld(
        uid: String,
        onResult: (Boolean) -> Unit,
        onError: (Exception) -> Unit
    ) {
        doc(uid).get()
            .addOnSuccessListener { snap ->
                val seed = snap.get("seed") as? Number
                onResult(seed != null)
            }
            .addOnFailureListener {
                onError(it)
            }
    }
    @Suppress("UNCHECKED_CAST")
    fun load(uid: String, onResult: (SaveData) -> Unit, onError: (Exception) -> Unit) {
        doc(uid).get()
            .addOnSuccessListener { snap ->
                val seed = (snap.get("seed") as? Number)?.toInt()
                if (seed == null) {
                    // Conta sem perfil (registo interrompido): cria a seed agora
                    val s = Random.nextInt()
                    doc(uid).set(mapOf("seed" to s), SetOptions.merge())
                    onResult(SaveData(s))
                    return@addOnSuccessListener
                }

                val save = snap.get("save") as? Map<String, Any?>
                val px = (save?.get("playerX") as? Number)?.toFloat()
                val py = (save?.get("playerY") as? Number)?.toFloat()
                val mobs = (save?.get("mobs") as? List<Map<String, Any?>>)?.mapNotNull { m ->
                    MobSave(
                        type = m["type"] as? String ?: return@mapNotNull null,
                        x = (m["x"] as? Number)?.toFloat() ?: return@mapNotNull null,
                        y = (m["y"] as? Number)?.toFloat() ?: return@mapNotNull null,
                        dir = m["dir"] as? String ?: "SE"
                    )
                }
                onResult(SaveData(seed, px, py, mobs))
            }
            .addOnFailureListener { onError(it) }
    }

    fun save(uid: String, data: SaveData) {
        val px = data.playerX ?: return
        val py = data.playerY ?: return
        val payload = mapOf(
            "save" to mapOf(
                "playerX" to px.toDouble(),
                "playerY" to py.toDouble(),
                "mobs" to data.mobs.orEmpty().map {
                    mapOf(
                        "type" to it.type,
                        "x" to it.x.toDouble(),
                        "y" to it.y.toDouble(),
                        "dir" to it.dir
                    )
                },
                "savedAt" to FieldValue.serverTimestamp()
            )
        )
        doc(uid).set(payload, SetOptions.merge())
    }
}