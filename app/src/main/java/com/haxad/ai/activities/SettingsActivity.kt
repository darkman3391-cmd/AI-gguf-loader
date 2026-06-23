package com.haxad.ai.activities

import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.haxad.ai.databinding.ActivitySettingsBinding
import com.haxad.ai.engine.PromptTemplate
import com.haxad.ai.utils.ModelConfig
import com.haxad.ai.utils.ModelManager

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private lateinit var modelManager: ModelManager
    private var modelId: String = ""
    private var config = ModelConfig()

    companion object {
        const val EXTRA_MODEL_ID = "model_id"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        modelManager = ModelManager(this)
        modelId = intent.getStringExtra(EXTRA_MODEL_ID) ?: ""
        config = modelManager.getModelConfig(modelId)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = "মডেল সেটিংস"
            setDisplayHomeAsUpEnabled(true)
        }

        populateFields()
        setupSave()
    }

    private fun populateFields() {
        binding.etSystemPrompt.setText(config.systemPrompt)
        binding.etMaxTokens.setText(config.maxNewTokens.toString())
        binding.etTemperature.setText(config.temperature.toString())
        binding.etTopP.setText(config.topP.toString())
        binding.etTopK.setText(config.topK.toString())
        binding.etRepeatPenalty.setText(config.repeatPenalty.toString())
        binding.etContextSize.setText(config.contextSize.toString())

        // Template spinner
        val templates = PromptTemplate.values().map { it.name }
        binding.spinnerTemplate.apply {
            // populate spinner
        }
        val templateIdx = PromptTemplate.values().indexOfFirst { it.name == config.template }
        // binding.spinnerTemplate.setSelection(if (templateIdx >= 0) templateIdx else 0)
    }

    private fun setupSave() {
        binding.btnSave.setOnClickListener {
            try {
                val newConfig = ModelConfig(
                    systemPrompt = binding.etSystemPrompt.text.toString().trim(),
                    template = config.template,
                    maxNewTokens = binding.etMaxTokens.text.toString().toIntOrNull() ?: 512,
                    temperature = binding.etTemperature.text.toString().toFloatOrNull() ?: 0.7f,
                    topP = binding.etTopP.text.toString().toFloatOrNull() ?: 0.9f,
                    topK = binding.etTopK.text.toString().toIntOrNull() ?: 40,
                    repeatPenalty = binding.etRepeatPenalty.text.toString().toFloatOrNull() ?: 1.1f,
                    contextSize = binding.etContextSize.text.toString().toIntOrNull() ?: 2048
                )
                modelManager.saveModelConfig(modelId, newConfig)
                Toast.makeText(this, "✅ সেটিংস সংরক্ষিত হয়েছে", Toast.LENGTH_SHORT).show()
                finish()
            } catch (e: Exception) {
                Toast.makeText(this, "সেটিংস সংরক্ষণে সমস্যা হয়েছে", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnReset.setOnClickListener {
            config = ModelConfig()
            populateFields()
            Toast.makeText(this, "ডিফল্ট মানে ফিরে গেছে", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) onBackPressed()
        return super.onOptionsItemSelected(item)
    }
}
