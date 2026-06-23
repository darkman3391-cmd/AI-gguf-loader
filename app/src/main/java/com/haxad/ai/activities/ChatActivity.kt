package com.haxad.ai.activities

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.haxad.ai.R
import com.haxad.ai.adapters.MessageAdapter
import com.haxad.ai.databinding.ActivityChatBinding
import com.haxad.ai.engine.ChatMessage
import com.haxad.ai.engine.InferenceParams
import com.haxad.ai.engine.LlamaEngine
import com.haxad.ai.engine.PromptTemplate
import com.haxad.ai.utils.ModelConfig
import com.haxad.ai.utils.ModelManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class ChatActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChatBinding
    private val llamaEngine = LlamaEngine()
    private lateinit var modelManager: ModelManager
    private lateinit var messageAdapter: MessageAdapter

    private val messages = mutableListOf<ChatMessage>()
    private var inferenceJob: Job? = null
    private var modelId = ""
    private var config = ModelConfig()
    private var isGenerating = false
    private var selectedImageUri: Uri? = null

    companion object {
        const val EXTRA_MODEL_PATH = "model_path"
        const val EXTRA_MODEL_ID   = "model_id"
        const val IMAGE_PICK_CODE  = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChatBinding.inflate(layoutInflater)
        setContentView(binding.root)

        modelManager = ModelManager(this)

        val modelPath = intent.getStringExtra(EXTRA_MODEL_PATH) ?: run { finish(); return }
        modelId = intent.getStringExtra(EXTRA_MODEL_ID) ?: ""
        config  = modelManager.getModelConfig(modelId)

        setupToolbar(modelPath.substringAfterLast("/").removeSuffix(".gguf"))
        setupRecycler()
        setupInput()
        loadModelAsync(modelPath)
    }

    private fun setupToolbar(name: String) {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = name
            subtitle = "লোড হচ্ছে…"
            setDisplayHomeAsUpEnabled(true)
        }
    }

    private fun setupRecycler() {
        messageAdapter = MessageAdapter(messages)
        binding.rvMessages.apply {
            layoutManager = LinearLayoutManager(this@ChatActivity).apply { stackFromEnd = true }
            adapter = messageAdapter
        }
    }

    private fun setupInput() {
        binding.btnSend.setOnClickListener {
            if (isGenerating) stopGeneration() else sendMessage()
        }
        binding.btnImage.setOnClickListener {
            startActivityForResult(
                Intent(Intent.ACTION_PICK).apply { type = "image/*" },
                IMAGE_PICK_CODE
            )
        }
        binding.btnClear.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("চ্যাট মুছুন")
                .setMessage("সব কথোপকথন মুছে ফেলবেন?")
                .setPositiveButton("হ্যাঁ") { _, _ -> clearChat() }
                .setNegativeButton("না", null)
                .show()
        }
    }

    private fun loadModelAsync(modelPath: String) {
        binding.loadingBar.visibility = View.VISIBLE
        binding.inputLayout.visibility = View.GONE

        lifecycleScope.launch {
            llamaEngine.onLoadProgress = { progress, msg ->
                runOnUiThread {
                    binding.loadingBar.progress = progress
                    supportActionBar?.subtitle = msg
                }
            }

            llamaEngine.loadModel(modelPath).fold(
                onSuccess = { info ->
                    binding.loadingBar.visibility = View.GONE
                    binding.inputLayout.visibility = View.VISIBLE
                    supportActionBar?.subtitle = "${info.quantization} • ${info.fileSizeDisplay()}"
                    addSystemMessage("✅ প্রস্তুত! ${info.name} (${info.quantization})")
                },
                onFailure = { e ->
                    binding.loadingBar.visibility = View.GONE
                    binding.inputLayout.visibility = View.VISIBLE
                    supportActionBar?.subtitle = "লোড ব্যর্থ"
                    addSystemMessage("❌ ${e.message}")
                }
            )
        }
    }

    private fun sendMessage() {
        val text = binding.etMessage.text?.toString()?.trim() ?: return
        if (text.isEmpty() && selectedImageUri == null) return

        val userMsg = ChatMessage(
            content  = text.ifEmpty { "[ছবি]" },
            isUser   = true,
            imageUri = selectedImageUri?.toString()
        )
        messages.add(userMsg)
        messageAdapter.notifyItemInserted(messages.size - 1)
        scrollToBottom()

        binding.etMessage.text?.clear()
        selectedImageUri = null
        binding.ivSelectedImage.visibility = View.GONE

        // Placeholder for assistant
        messages.add(ChatMessage("", isUser = false))
        val aiIdx = messages.size - 1
        messageAdapter.notifyItemInserted(aiIdx)
        scrollToBottom()

        isGenerating = true
        binding.btnSend.setImageResource(R.drawable.ic_stop)

        val template = runCatching {
            PromptTemplate.valueOf(config.template)
        }.getOrDefault(PromptTemplate.CHATML)

        val prompt = llamaEngine.buildChatPrompt(
            messages     = messages.dropLast(1),
            systemPrompt = config.systemPrompt,
            template     = template
        )

        val params = InferenceParams(
            maxNewTokens  = config.maxNewTokens,
            temperature   = config.temperature,
            topP          = config.topP,
            topK          = config.topK,
            repeatPenalty = config.repeatPenalty
        )

        val sb = StringBuilder()
        inferenceJob = lifecycleScope.launch {
            llamaEngine.inferStream(prompt, params)
                .catch { e ->
                    runOnUiThread {
                        messages[aiIdx] = messages[aiIdx].copy(content = "❌ ${e.message}")
                        messageAdapter.notifyItemChanged(aiIdx)
                        finishGeneration()
                    }
                }
                .collect { token ->
                    sb.append(token)
                    runOnUiThread {
                        messages[aiIdx] = messages[aiIdx].copy(content = sb.toString())
                        messageAdapter.notifyItemChanged(aiIdx)
                        scrollToBottom()
                    }
                }
            runOnUiThread { finishGeneration() }
        }
    }

    private fun stopGeneration() {
        llamaEngine.stop()
        inferenceJob?.cancel()
        finishGeneration()
    }

    private fun finishGeneration() {
        isGenerating = false
        binding.btnSend.setImageResource(R.drawable.ic_send)
    }

    private fun clearChat() {
        messages.clear()
        messageAdapter.notifyDataSetChanged()
        addSystemMessage("চ্যাট পরিষ্কার। মডেল এখনো লোড আছে।")
    }

    private fun addSystemMessage(text: String) {
        messages.add(ChatMessage(text, isUser = false))
        messageAdapter.notifyItemInserted(messages.size - 1)
        scrollToBottom()
    }

    private fun scrollToBottom() {
        if (messages.isNotEmpty())
            binding.rvMessages.scrollToPosition(messages.size - 1)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == IMAGE_PICK_CODE && resultCode == Activity.RESULT_OK) {
            selectedImageUri = data?.data
            selectedImageUri?.let {
                binding.ivSelectedImage.visibility = View.VISIBLE
                binding.ivSelectedImage.setImageURI(it)
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.chat_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem) = when (item.itemId) {
        android.R.id.home -> { onBackPressed(); true }
        R.id.action_settings -> {
            startActivity(Intent(this, SettingsActivity::class.java).apply {
                putExtra(SettingsActivity.EXTRA_MODEL_ID, modelId)
            })
            true
        }
        else -> super.onOptionsItemSelected(item)
    }

    override fun onDestroy() {
        super.onDestroy()
        inferenceJob?.cancel()
        llamaEngine.unloadModel()
    }
}
