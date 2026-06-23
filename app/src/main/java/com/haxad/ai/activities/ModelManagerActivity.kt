package com.haxad.ai.activities

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.haxad.ai.R
import com.haxad.ai.adapters.ModelAdapter
import com.haxad.ai.databinding.ActivityModelManagerBinding
import com.haxad.ai.utils.ModelManager
import com.haxad.ai.utils.ModelType
import com.haxad.ai.utils.SavedModel

class ModelManagerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityModelManagerBinding
    private lateinit var modelManager: ModelManager
    private lateinit var modelAdapter: ModelAdapter

    companion object {
        const val FILE_PICK_CODE = 2001
        const val RESULT_MODEL_SELECTED = "selected_model_path"
        const val RESULT_MODEL_ID = "selected_model_id"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityModelManagerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        modelManager = ModelManager(this)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = "মডেল ম্যানেজার"
            setDisplayHomeAsUpEnabled(true)
        }

        setupRecycler()
        setupButtons()
        showRecommendation()
        loadModels()
    }

    private fun setupRecycler() {
        modelAdapter = ModelAdapter(
            models = mutableListOf(),
            onSelect = { model -> openChat(model) },
            onDelete = { model -> confirmDelete(model) },
            onConfig = { model ->
                startActivity(Intent(this, SettingsActivity::class.java).apply {
                    putExtra(SettingsActivity.EXTRA_MODEL_ID, model.id)
                })
            }
        )
        binding.rvModels.apply {
            layoutManager = LinearLayoutManager(this@ModelManagerActivity)
            adapter = modelAdapter
        }
    }

    private fun setupButtons() {
        binding.btnAddModel.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                type = "*/*"
                addCategory(Intent.CATEGORY_OPENABLE)
                putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/octet-stream", "*/*"))
            }
            startActivityForResult(intent, FILE_PICK_CODE)
        }
    }

    private fun showRecommendation() {
        val rec = modelManager.getRecommendedSettings()
        binding.tvRecommendation.text = "📊 ${rec.note}\n" +
                "✅ প্রস্তাবিত: ${rec.recommendedQuant} • সর্বোচ্চ ${rec.maxModelSizeMB}MB"
    }

    private fun loadModels() {
        val models = modelManager.getSavedModels()
        if (models.isEmpty()) {
            binding.emptyState.visibility = View.VISIBLE
            binding.rvModels.visibility = View.GONE
        } else {
            binding.emptyState.visibility = View.GONE
            binding.rvModels.visibility = View.VISIBLE
            modelAdapter.updateModels(models)
        }
    }

    private fun openChat(model: SavedModel) {
        if (!model.isValid()) {
            Toast.makeText(this, "ফাইল পাওয়া যায়নি: ${model.path}", Toast.LENGTH_LONG).show()
            return
        }
        modelManager.setLastUsedModel(model.path)
        startActivity(Intent(this, ChatActivity::class.java).apply {
            putExtra(ChatActivity.EXTRA_MODEL_PATH, model.path)
            putExtra(ChatActivity.EXTRA_MODEL_ID, model.id)
        })
    }

    private fun confirmDelete(model: SavedModel) {
        AlertDialog.Builder(this)
            .setTitle("মডেল মুছুন")
            .setMessage("\"${model.name}\" তালিকা থেকে সরাবেন?\n(ফাইল ডিলিট হবে না)")
            .setPositiveButton("সরান") { _, _ ->
                modelManager.removeModel(model.id)
                loadModels()
            }
            .setNegativeButton("না", null)
            .show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == FILE_PICK_CODE && resultCode == Activity.RESULT_OK) {
            val uri = data?.data ?: return

            // Get actual file path
            val path = getRealPathFromUri(uri)
            if (path == null) {
                Toast.makeText(this, "GGUF ফাইলের পথ খুঁজে পাওয়া যায়নি।\nঅনুগ্রহ করে ফাইল ম্যানেজার থেকে .gguf ফাইল বেছে নিন।", Toast.LENGTH_LONG).show()
                return
            }

            if (!path.endsWith(".gguf")) {
                Toast.makeText(this, "শুধুমাত্র .gguf ফরম্যাটের ফাইল সাপোর্ট করা হয়।", Toast.LENGTH_LONG).show()
                return
            }

            showModelTypeDialog(path)
        }
    }

    private fun showModelTypeDialog(path: String) {
        val types = ModelType.values()
        val labels = types.map { "${it.icon} ${it.label}" }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("মডেলের ধরন নির্বাচন করুন")
            .setItems(labels) { _, which ->
                val model = modelManager.addModel(path, types[which])
                if (model != null) {
                    Toast.makeText(this, "✅ ${model.name} যোগ করা হয়েছে", Toast.LENGTH_SHORT).show()
                    loadModels()
                } else {
                    Toast.makeText(this, "মডেল যোগ করা সম্ভব হয়নি।", Toast.LENGTH_SHORT).show()
                }
            }
            .show()
    }

    private fun getRealPathFromUri(uri: android.net.Uri): String? {
        return try {
            // Try content resolver path
            val cursor = contentResolver.query(uri, arrayOf(android.provider.MediaStore.Files.FileColumns.DATA), null, null, null)
            cursor?.use {
                if (it.moveToFirst()) {
                    val col = it.getColumnIndex(android.provider.MediaStore.Files.FileColumns.DATA)
                    if (col >= 0) return it.getString(col)
                }
            }
            // Fallback: parse path from URI
            uri.path?.let {
                if (it.contains("/primary:")) {
                    "/storage/emulated/0/" + it.substringAfter("/primary:")
                } else it
            }
        } catch (e: Exception) {
            null
        }
    }

    override fun onResume() {
        super.onResume()
        loadModels()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) onBackPressed()
        return super.onOptionsItemSelected(item)
    }
}
