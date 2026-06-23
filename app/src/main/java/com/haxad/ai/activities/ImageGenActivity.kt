package com.haxad.ai.activities

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.haxad.ai.databinding.ActivityImageGenBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ImageGenActivity - Text to Image using stable-diffusion.cpp (GGUF format)
 * Uses sd.cpp JNI bridge for on-device image generation
 */
class ImageGenActivity : AppCompatActivity() {

    private lateinit var binding: ActivityImageGenBinding
    private var modelPath: String = ""
    private var isGenerating = false

    companion object {
        const val EXTRA_MODEL_PATH = "sd_model_path"

        // JNI for stable-diffusion.cpp
        external fun sdInit(modelPath: String, nThreads: Int): Long
        external fun sdGenerate(
            ctxPtr: Long,
            prompt: String,
            negPrompt: String,
            steps: Int,
            cfgScale: Float,
            width: Int,
            height: Int,
            seed: Long
        ): ByteArray?
        external fun sdFree(ctxPtr: Long)

        init {
            try {
                System.loadLibrary("stable-diffusion")
            } catch (e: UnsatisfiedLinkError) {
                // Library may not be available
            }
        }
    }

    private var sdCtx: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityImageGenBinding.inflate(layoutInflater)
        setContentView(binding.root)

        modelPath = intent.getStringExtra(EXTRA_MODEL_PATH) ?: ""

        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = "Image Generator"
            setDisplayHomeAsUpEnabled(true)
        }

        setupUI()
        if (modelPath.isNotEmpty()) loadSDModel()
    }

    private fun setupUI() {
        // Default values
        binding.etNegPrompt.setText("blurry, bad quality, distorted, ugly")
        binding.sliderSteps.value = 20f
        binding.sliderCfg.value = 7f
        binding.tvSteps.text = "Steps: 20"
        binding.tvCfg.text = "CFG: 7.0"

        binding.sliderSteps.addOnChangeListener { _, value, _ ->
            binding.tvSteps.text = "Steps: ${value.toInt()}"
        }
        binding.sliderCfg.addOnChangeListener { _, value, _ ->
            binding.tvCfg.text = "CFG: ${"%.1f".format(value)}"
        }

        binding.btnGenerate.setOnClickListener {
            if (!isGenerating) generateImage()
            else {
                isGenerating = false
                binding.btnGenerate.text = "🎨 তৈরি করুন"
            }
        }
    }

    private fun loadSDModel() {
        binding.progressBar.visibility = View.VISIBLE
        binding.tvStatus.text = "মডেল লোড হচ্ছে..."

        lifecycleScope.launch(Dispatchers.IO) {
            sdCtx = sdInit(modelPath, 4)
            withContext(Dispatchers.Main) {
                binding.progressBar.visibility = View.GONE
                if (sdCtx != 0L) {
                    binding.tvStatus.text = "✅ প্রস্তুত"
                    binding.btnGenerate.isEnabled = true
                } else {
                    binding.tvStatus.text = "❌ মডেল লোড ব্যর্থ"
                    Toast.makeText(this@ImageGenActivity, "SD মডেল লোড করা সম্ভব হয়নি।", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun generateImage() {
        val prompt = binding.etPrompt.text.toString().trim()
        if (prompt.isEmpty()) {
            Toast.makeText(this, "প্রম্পট লিখুন", Toast.LENGTH_SHORT).show()
            return
        }
        if (sdCtx == 0L) {
            Toast.makeText(this, "মডেল লোড করা নেই", Toast.LENGTH_SHORT).show()
            return
        }

        isGenerating = true
        binding.btnGenerate.text = "⏹ বন্ধ করুন"
        binding.progressBar.visibility = View.VISIBLE
        binding.tvStatus.text = "ছবি তৈরি হচ্ছে..."
        binding.ivResult.visibility = View.GONE

        val negPrompt = binding.etNegPrompt.text.toString()
        val steps = binding.sliderSteps.value.toInt()
        val cfg = binding.sliderCfg.value
        val seed = if (binding.etSeed.text.isNullOrEmpty()) -1L
                   else binding.etSeed.text.toString().toLongOrNull() ?: -1L

        lifecycleScope.launch(Dispatchers.IO) {
            val imgBytes = sdGenerate(sdCtx, prompt, negPrompt, steps, cfg, 512, 512, seed)
            withContext(Dispatchers.Main) {
                isGenerating = false
                binding.btnGenerate.text = "🎨 তৈরি করুন"
                binding.progressBar.visibility = View.GONE

                if (imgBytes != null && imgBytes.isNotEmpty()) {
                    val bmp = android.graphics.BitmapFactory.decodeByteArray(imgBytes, 0, imgBytes.size)
                    binding.ivResult.setImageBitmap(bmp)
                    binding.ivResult.visibility = View.VISIBLE
                    binding.tvStatus.text = "✅ ছবি তৈরি সম্পন্ন"
                    binding.btnSave.visibility = View.VISIBLE
                } else {
                    binding.tvStatus.text = "❌ ছবি তৈরি ব্যর্থ হয়েছে"
                }
            }
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) onBackPressed()
        return super.onOptionsItemSelected(item)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (sdCtx != 0L) sdFree(sdCtx)
    }
}
