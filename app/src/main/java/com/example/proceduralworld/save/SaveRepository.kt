package com.example.proceduralworld.save

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlin.random.Random

object SaveRepository {

    private val db get() = FirebaseFirestore.getInstance()

    private fun playerDoc(uid: String) =
        db.collection("players").document(uid)

    private fun worlds(uid: String) =
        playerDoc(uid).collection("worlds")

    // Registo do jogador

    fun createProfile(
        uid: String,
        email: String,
        username: String,
        onDone: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        val data = mapOf(
            "email" to email,
            "username" to username,
            "createdAt" to FieldValue.serverTimestamp()
        )

        playerDoc(uid).set(data)
            .addOnSuccessListener { onDone() }
            .addOnFailureListener { onError(it) }
    }


    // Criar mundo com seed aleatória ou manual
    fun createWorld(
        uid: String,
        name: String,
        manualSeed: Int? = null,
        onDone: (WorldInfo) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val newSeed = manualSeed ?: Random.nextInt()

        val worldRef = worlds(uid).document()

        val data = mapOf(
            "name" to name,
            "seed" to newSeed,
            "createdAt" to FieldValue.serverTimestamp()
        )

        worldRef.set(data)
            .addOnSuccessListener {
                onDone(WorldInfo(worldRef.id, name, newSeed))
            }
            .addOnFailureListener { onError(it) }
    }

    // Obter todos os mundos do jogador
    fun getWorlds(
        uid: String,
        onResult: (List<WorldInfo>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        worlds(uid).get()
            .addOnSuccessListener { snapshot ->
                val result = snapshot.documents.mapNotNull { doc ->
                    val seed = (doc.get("seed") as? Number)?.toInt()
                        ?: return@mapNotNull null

                    WorldInfo(
                        id = doc.id,
                        name = doc.getString("name") ?: "Mundo",
                        seed = seed
                    )
                }

                onResult(result)
            }
            .addOnFailureListener { onError(it) }
    }

    // Carregar um mundo específico
    @Suppress("UNCHECKED_CAST")
    fun load(
        uid: String,
        worldId: String,
        onResult: (SaveData) -> Unit,
        onError: (Exception) -> Unit
    ) {
        worlds(uid).document(worldId).get()
            .addOnSuccessListener { snap ->

                val seed = (snap.get("seed") as? Number)?.toInt()

                if (!snap.exists() || seed == null) {
                    onError(Exception("Mundo não encontrado."))
                    return@addOnSuccessListener
                }

                val save = snap.get("save") as? Map<String, Any?>

                val gameTimeMinutes = (save?.get("gameTimeMinutes") as? Number)?.toFloat() ?: 480f

                val px = (save?.get("playerX") as? Number)?.toFloat()
                val py = (save?.get("playerY") as? Number)?.toFloat()

                val mobs = (save?.get("mobs") as? List<Map<String, Any?>>)
                    ?.mapNotNull { m ->
                        MobSave(
                            type = m["type"] as? String
                                ?: return@mapNotNull null,
                            x = (m["x"] as? Number)?.toFloat()
                                ?: return@mapNotNull null,
                            y = (m["y"] as? Number)?.toFloat()
                                ?: return@mapNotNull null,
                            dir = m["dir"] as? String ?: "SE"
                        )
                    }

                onResult(
                    SaveData(
                        seed = seed,
                        playerX = px,
                        playerY = py,
                        mobs = mobs,
                        gameTimeMinutes = gameTimeMinutes
                    )
                )
            }
            .addOnFailureListener { onError(it) }
    }

    // Guardar progresso num mundo específico
    fun save(
        uid: String,
        worldId: String,
        data: SaveData
    ) {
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
                "gameTimeMinutes" to data.gameTimeMinutes.toDouble(),
                "savedAt" to FieldValue.serverTimestamp()
            )
        )

        worlds(uid).document(worldId)
            .update(payload)
    }

    // Apagar um mundo
    fun deleteWorld(
        uid: String,
        worldId: String,
        onDone: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        worlds(uid).document(worldId).delete()
            .addOnSuccessListener { onDone() }
            .addOnFailureListener { onError(it) }
    }
}

// Informação resumida de cada mundo
data class WorldInfo(
    val id: String,
    val name: String,
    val seed: Int
)
