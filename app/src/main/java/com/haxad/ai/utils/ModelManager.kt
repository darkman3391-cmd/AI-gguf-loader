package com.haxad.ai.utils

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.haxad.ai.engine.PromptTemplate
import java.io.File

class ModelManager(private val context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("haxad_models", Context.MODE_PRIVATE)
    private val gson = Gson()

    // ── Model Registry ────────────────────────────────────────────────────────

    fun getSavedModels(): List<SavedModel> {
        val json = prefs.getString("saved_models", "[]") ?: "[]"
        return try {
            gson.fromJson(json, object : TypeToken<List<SavedModel>>() {}.type) ?: emptyList()
        } catch (_: Exception) { emptyList() }
    }

    fun addModel(path: String, type: ModelType = ModelType.TEXT_TO_TEXT): SavedModel? {
        val file = File(path)
        if (!file.exists() || !file.name.endsWith(".gguf")) return null

        val model = SavedModel(
            id           = System.currentTimeMillis().toString(),
            name         = file.nameWithoutExtension,
            path         = path,
            sizeBytes    = file.length(),
            type         = type,
            quantization = detectQuantization(file.name),
            addedAt      = System.currentTimeMillis()
        )

        val list = getSavedModels().toMutableList()
        list.removeAll { it.path == path }
        list.add(0, model)
        prefs.edit().putString("saved_models", gson.toJson(list)).apply()
        return model
    }

    fun removeModel(id: String) {
        val list = getSavedModels().toMutableList()
        list.removeAll { it.id == id }
        prefs.edit().putString("saved_models", gson.toJson(list)).apply()
    }

    fun setLastUsedModel(path: String) =
        prefs.edit().putString("last_model", path).apply()

    fun getLastUsedModel(): String? = prefs.getString("last_model", null)

    // ── Per-model Config ──────────────────────────────────────────────────────

    fun getModelConfig(modelId: String): ModelConfig {
        val json = prefs.getString("config_$modelId", null) ?: return ModelConfig()
        return try { gson.fromJson(json, ModelConfig::class.java) } catch (_: Exception) { ModelConfig() }
    }

    fun saveModelConfig(modelId: String, config: ModelConfig) =
        prefs.edit().putString("config_$modelId", gson.toJson(config)).apply()

    // ── RAM Recommendation ────────────────────────────────────────────────────

    fun getRecommendedSettings(): ModelRecommendation {
        val maxMB = Runtime.getRuntime().maxMemory() / (1024 * 1024)
        return when {
            maxMB < 1500 -> ModelRecommendation(800,  "Q3_K_M বা Q4_0", 1024,
                "⚠️ কম RAM। ছোট মডেল ব্যবহার করুন (<800MB)")
            maxMB < 2500 -> ModelRecommendation(1500, "Q4_K_M",         2048,
                "✅ মাঝারি RAM। Q4_K_M সবচেয়ে ভালো")
            else         -> ModelRecommendation(2500, "Q5_K_M বা Q6_K", 4096,
                "🚀 পর্যাপ্ত RAM। উচ্চমানের মডেল চলবে")
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun detectQuantization(name: String): String {
        val u = name.uppercase()
        return when {
            "Q8_0"   in u -> "Q8_0"
            "Q6_K"   in u -> "Q6_K"
            "Q5_K_M" in u -> "Q5_K_M"
            "Q5_K"   in u -> "Q5_K"
            "Q4_K_M" in u -> "Q4_K_M ✅"
            "Q4_K"   in u -> "Q4_K"
            "Q4_0"   in u -> "Q4_0"
            "Q3_K_M" in u -> "Q3_K_M"
            "Q3_K"   in u -> "Q3_K"
            "Q2_K"   in u -> "Q2_K"
            "IQ4_XS" in u -> "IQ4_XS"
            "F16"    in u -> "F16"
            "F32"    in u -> "F32"
            else -> "Unknown"
        }
    }
}

// ── Data Classes ──────────────────────────────────────────────────────────────

data class SavedModel(
    val id:           String    = "",
    val name:         String    = "",
    val path:         String    = "",
    val sizeBytes:    Long      = 0,
    val type:         ModelType = ModelType.TEXT_TO_TEXT,
    val quantization: String    = "",
    val addedAt:      Long      = 0
) {
    fun sizeDisplay(): String {
        val mb = sizeBytes / (1024 * 1024)
        return if (mb >= 1024) "${"%.1f".format(mb / 1024f)} GB" else "$mb MB"
    }
    fun isValid() = java.io.File(path).exists()
}

data class ModelConfig(
    val systemPrompt:  String = "You are a helpful AI assistant.",
    val template:      String = PromptTemplate.CHATML.name,
    val maxNewTokens:  Int    = 512,
    val temperature:   Float  = 0.7f,
    val topP:          Float  = 0.9f,
    val topK:          Int    = 40,
    val repeatPenalty: Float  = 1.1f,
    val contextSize:   Int    = 2048
)

data class ModelRecommendation(
    val maxModelSizeMB:  Int,
    val recommendedQuant: String,
    val maxContext:      Int,
    val note:            String
)

enum class ModelType(val label: String, val icon: String) {
    TEXT_TO_TEXT  ("টেক্সট → টেক্সট", "💬"),
    IMAGE_TO_TEXT ("ছবি → টেক্সট",    "🖼️"),
    TEXT_TO_IMAGE ("টেক্সট → ছবি",    "🎨"),
    CODE          ("কোড",              "💻"),
    EMBEDDING     ("Embedding",        "🔢")
}
