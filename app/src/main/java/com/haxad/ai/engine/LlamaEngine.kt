package com.haxad.ai.engine

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.File

/**
 * LlamaEngine — llama.cpp official Android API wrapper
 *
 * llama.cpp Android .aar ব্যবহার করে।
 * ডাউনলোড: https://github.com/ggerganov/llama.cpp/releases
 * ফাইল: llama-android.aar → app/libs/ ফোল্ডারে রাখুন
 *
 * Official package: de.kherud.llama
 * Docs: https://github.com/kherud/java-llama.cpp
 */
class LlamaEngine {

    companion object {
        private const val TAG = "LlamaEngine"
    }

    // llama.cpp Android API objects
    // de.kherud.llama.LlamaModel এবং de.kherud.llama.LlamaModel.Parameters
    private var model: Any? = null   // LlamaModel instance (reflection দিয়ে বা import দিয়ে)
    private var isLoaded = false
    private var currentModelPath: String? = null
    private var shouldStop = false

    var onLoadProgress: ((Int, String) -> Unit)? = null

    // ── Model Loading ─────────────────────────────────────────────────────────

    suspend fun loadModel(
        modelPath: String,
        params: ModelParams = ModelParams()
    ): Result<ModelInfo> = withContext(Dispatchers.IO) {
        try {
            if (isLoaded) unloadModel()

            val file = File(modelPath)
            if (!file.exists()) return@withContext Result.failure(
                Exception("ফাইল পাওয়া যায়নি:\n$modelPath")
            )
            if (!file.name.endsWith(".gguf")) return@withContext Result.failure(
                Exception("শুধুমাত্র .gguf ফরম্যাট সাপোর্ট করা হয়।")
            )

            onLoadProgress?.invoke(10, "মডেল যাচাই করা হচ্ছে…")

            // ── llama.cpp official Android API ────────────────────────────
            // import de.kherud.llama.LlamaModel
            // import de.kherud.llama.ModelParameters
            // import de.kherud.llama.InferenceParameters
            //
            // val modelParams = ModelParameters()
            //     .setModelFilePath(modelPath)
            //     .setNCtx(params.contextSize)
            //     .setNThreads(params.nThreads)
            //     .setNGpuLayers(0)
            //
            // model = LlamaModel(modelParams)
            // ─────────────────────────────────────────────────────────────

            onLoadProgress?.invoke(40, "মডেল লোড হচ্ছে…")

            // Reflection দিয়ে ডাইনামিক লোড (AAR না থাকলেও compile হবে)
            try {
                val modelParamsClass = Class.forName("de.kherud.llama.ModelParameters")
                val llamaModelClass  = Class.forName("de.kherud.llama.LlamaModel")

                val modelParamsObj = modelParamsClass.getDeclaredConstructor().newInstance()

                // setModelFilePath(path)
                modelParamsClass.getMethod("setModelFilePath", String::class.java)
                    .invoke(modelParamsObj, modelPath)

                // setNCtx(ctx)
                runCatching {
                    modelParamsClass.getMethod("setNCtx", Int::class.java)
                        .invoke(modelParamsObj, params.contextSize.coerceAtMost(2048))
                }

                // setNThreads(n)
                runCatching {
                    modelParamsClass.getMethod("setNThreads", Int::class.java)
                        .invoke(modelParamsObj, params.nThreads)
                }

                onLoadProgress?.invoke(70, "Context তৈরি হচ্ছে…")

                model = llamaModelClass
                    .getDeclaredConstructor(modelParamsClass)
                    .newInstance(modelParamsObj)

            } catch (e: ClassNotFoundException) {
                // .aar লোড হয়নি — ব্যবহারকারীকে জানাই
                return@withContext Result.failure(
                    Exception(
                        "llama-android.aar পাওয়া যায়নি!\n\n" +
                        "করণীয়:\n" +
                        "1. https://github.com/ggerganov/llama.cpp/releases\n" +
                        "   থেকে llama-android.aar ডাউনলোড করুন\n\n" +
                        "2. ফাইলটি app/libs/ ফোল্ডারে রাখুন\n\n" +
                        "3. Android Studio Sync করুন"
                    )
                )
            }

            isLoaded = true
            currentModelPath = modelPath
            onLoadProgress?.invoke(100, "প্রস্তুত!")

            Result.success(
                ModelInfo(
                    name         = file.nameWithoutExtension,
                    path         = modelPath,
                    sizeBytes    = file.length(),
                    contextLength = params.contextSize,
                    quantization = detectQuant(file.name),
                    architecture = "transformer"
                )
            )

        } catch (e: Exception) {
            Log.e(TAG, "loadModel error", e)
            Result.failure(Exception("মডেল লোড ব্যর্থ: ${e.message}"))
        }
    }

    // ── Streaming Inference ───────────────────────────────────────────────────

    fun inferStream(
        prompt: String,
        params: InferenceParams = InferenceParams()
    ): Flow<String> = flow {

        if (!isLoaded || model == null) {
            emit("[ERROR] কোনো মডেল লোড করা নেই।")
            return@flow
        }

        shouldStop = false

        try {
            val llamaModelClass      = Class.forName("de.kherud.llama.LlamaModel")
            val inferParamsClass     = Class.forName("de.kherud.llama.InferenceParameters")

            // InferenceParameters তৈরি
            val inferParamsObj = inferParamsClass.getDeclaredConstructor(String::class.java)
                .newInstance(prompt)

            // সেটিংস
            runCatching {
                inferParamsClass.getMethod("setTemperature", Float::class.java)
                    .invoke(inferParamsObj, params.temperature)
                inferParamsClass.getMethod("setNPredict", Int::class.java)
                    .invoke(inferParamsObj, params.maxNewTokens)
                inferParamsClass.getMethod("setTopP", Float::class.java)
                    .invoke(inferParamsObj, params.topP)
                inferParamsClass.getMethod("setTopK", Int::class.java)
                    .invoke(inferParamsObj, params.topK)
                inferParamsClass.getMethod("setRepeatPenalty", Float::class.java)
                    .invoke(inferParamsObj, params.repeatPenalty)
            }

            // generate() → Iterable<LlamaOutput>
            val generateMethod = llamaModelClass.getMethod("generate", inferParamsClass)
            val iterable = generateMethod.invoke(model, inferParamsObj)

            val iterator = (iterable as Iterable<*>).iterator()
            while (iterator.hasNext() && !shouldStop) {
                val output = iterator.next() ?: continue
                // LlamaOutput.text field
                val text = output.javaClass.getField("text").get(output)?.toString() ?: continue
                emit(text)
            }

        } catch (e: ClassNotFoundException) {
            emit("[ERROR] llama-android.aar লোড হয়নি। app/libs/ ফোল্ডারে .aar ফাইল আছে কিনা দেখুন।")
        } catch (e: Exception) {
            Log.e(TAG, "inferStream error", e)
            emit("[ERROR] ${e.message}")
        }

    }.flowOn(Dispatchers.IO)

    // ── Full (non-streaming) Inference ────────────────────────────────────────

    suspend fun infer(
        prompt: String,
        params: InferenceParams = InferenceParams()
    ): Result<String> = withContext(Dispatchers.IO) {
        val sb = StringBuilder()
        try {
            inferStream(prompt, params).collect { sb.append(it) }
            Result.success(sb.toString())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ── Control ───────────────────────────────────────────────────────────────

    fun stop() { shouldStop = true }

    fun unloadModel() {
        try {
            model?.javaClass?.getMethod("close")?.invoke(model)
        } catch (_: Exception) {}
        model = null
        isLoaded = false
        currentModelPath = null
        System.gc()
        Log.d(TAG, "Model unloaded")
    }

    fun isModelLoaded()      = isLoaded && model != null
    fun getCurrentModelPath() = currentModelPath

    // ── Prompt Templates ──────────────────────────────────────────────────────

    fun buildChatPrompt(
        messages: List<ChatMessage>,
        systemPrompt: String = "You are a helpful AI assistant.",
        template: PromptTemplate = PromptTemplate.CHATML
    ): String = when (template) {

        PromptTemplate.CHATML -> buildString {
            append("<|im_start|>system\n$systemPrompt<|im_end|>\n")
            for (m in messages) {
                val role = if (m.isUser) "user" else "assistant"
                append("<|im_start|>$role\n${m.content}<|im_end|>\n")
            }
            append("<|im_start|>assistant\n")
        }

        PromptTemplate.LLAMA2 -> buildString {
            append("[INST] <<SYS>>\n$systemPrompt\n<</SYS>>\n\n")
            for (m in messages) {
                if (m.isUser) append("${m.content} [/INST] ")
                else append("${m.content} </s><s>[INST] ")
            }
        }

        PromptTemplate.LLAMA3 -> buildString {
            append("<|begin_of_text|><|start_header_id|>system<|end_header_id|>\n$systemPrompt<|eot_id|>\n")
            for (m in messages) {
                val role = if (m.isUser) "user" else "assistant"
                append("<|start_header_id|>$role<|end_header_id|>\n${m.content}<|eot_id|>\n")
            }
            append("<|start_header_id|>assistant<|end_header_id|>\n")
        }

        PromptTemplate.ALPACA -> buildString {
            append("### System:\n$systemPrompt\n\n")
            for (m in messages) {
                if (m.isUser) append("### Instruction:\n${m.content}\n\n")
                else append("### Response:\n${m.content}\n\n")
            }
            append("### Response:\n")
        }

        PromptTemplate.GEMMA -> buildString {
            append("<bos><start_of_turn>system\n$systemPrompt<end_of_turn>\n")
            for (m in messages) {
                val role = if (m.isUser) "user" else "model"
                append("<start_of_turn>$role\n${m.content}<end_of_turn>\n")
            }
            append("<start_of_turn>model\n")
        }

        PromptTemplate.PHI3 -> buildString {
            append("<|system|>\n$systemPrompt<|end|>\n")
            for (m in messages) {
                val role = if (m.isUser) "user" else "assistant"
                append("<|$role|>\n${m.content}<|end|>\n")
            }
            append("<|assistant|>\n")
        }

        PromptTemplate.PLAIN -> buildString {
            messages.forEach {
                if (it.isUser) append("User: ${it.content}\n")
                else append("AI: ${it.content}\n")
            }
            append("AI:")
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun detectQuant(name: String): String {
        val u = name.uppercase()
        return when {
            "Q8_0"   in u -> "Q8_0"
            "Q6_K_S" in u -> "Q6_K_S"
            "Q6_K"   in u -> "Q6_K"
            "Q5_K_M" in u -> "Q5_K_M"
            "Q5_K_S" in u -> "Q5_K_S"
            "Q5_K"   in u -> "Q5_K"
            "Q4_K_M" in u -> "Q4_K_M ✅ (প্রস্তাবিত)"
            "Q4_K_S" in u -> "Q4_K_S"
            "Q4_K"   in u -> "Q4_K"
            "Q4_0"   in u -> "Q4_0"
            "Q3_K_M" in u -> "Q3_K_M"
            "Q3_K"   in u -> "Q3_K"
            "Q2_K"   in u -> "Q2_K"
            "IQ4_XS" in u -> "IQ4_XS"
            "IQ3_M"  in u -> "IQ3_M"
            "F16"    in u -> "F16 (বড়, ভালো মান)"
            "F32"    in u -> "F32 (সবচেয়ে বড়)"
            else -> "Unknown"
        }
    }
}

// ── Data Classes ──────────────────────────────────────────────────────────────

data class ModelParams(
    val contextSize: Int = 2048,
    val nThreads:    Int = 4,
    val nGpuLayers:  Int = 0
)

data class InferenceParams(
    val maxNewTokens:  Int   = 512,
    val temperature:  Float = 0.7f,
    val topP:         Float = 0.9f,
    val topK:         Int   = 40,
    val repeatPenalty: Float = 1.1f
)

data class ChatMessage(
    val content:   String,
    val isUser:    Boolean,
    val timestamp: Long   = System.currentTimeMillis(),
    val imageUri:  String? = null
)

data class ModelInfo(
    val name:          String,
    val path:          String,
    val sizeBytes:     Long,
    val contextLength: Int,
    val quantization:  String,
    val architecture:  String
) {
    fun fileSizeMB() = sizeBytes / (1024 * 1024)
    fun fileSizeDisplay(): String {
        val mb = fileSizeMB()
        return if (mb >= 1024) "${"%.1f".format(mb / 1024f)} GB" else "$mb MB"
    }
}

enum class PromptTemplate(val label: String) {
    CHATML ("ChatML — Mistral, Qwen, Phi"),
    LLAMA2 ("LLaMA-2 Chat"),
    LLAMA3 ("LLaMA-3 / Meta"),
    PHI3   ("Phi-3 Mini"),
    GEMMA  ("Gemma / Google"),
    ALPACA ("Alpaca"),
    PLAIN  ("Plain text")
}
