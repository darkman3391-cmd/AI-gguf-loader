package com.haxad.ai.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.haxad.ai.R
import com.haxad.ai.databinding.ActivityMainBinding
import com.haxad.ai.engine.LlamaEngine
import com.haxad.ai.fragments.ChatListFragment
import com.haxad.ai.fragments.ModelsFragment
import com.haxad.ai.fragments.ExploreFragment
import com.haxad.ai.utils.ModelManager

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    lateinit var llamaEngine: LlamaEngine
    lateinit var modelManager: ModelManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        llamaEngine = LlamaEngine(this)
        modelManager = ModelManager(this)

        setupBottomNav()
        showFragment(ChatListFragment())

        // Auto-load last used model
        val lastModel = modelManager.getLastUsedModel()
        if (lastModel != null && java.io.File(lastModel).exists()) {
            binding.tvStatus.text = "শেষ মডেল: ${lastModel.substringAfterLast("/")}"
            binding.tvStatus.visibility = View.VISIBLE
        } else {
            binding.tvStatus.text = "কোনো মডেল লোড করা নেই"
            binding.tvStatus.visibility = View.VISIBLE
        }
    }

    private fun setupBottomNav() {
        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_chat -> { showFragment(ChatListFragment()); true }
                R.id.nav_models -> { showFragment(ModelsFragment()); true }
                R.id.nav_explore -> { showFragment(ExploreFragment()); true }
                else -> false
            }
        }
    }

    private fun showFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    fun updateStatus(text: String) {
        runOnUiThread {
            binding.tvStatus.text = text
            binding.tvStatus.visibility = View.VISIBLE
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // Don't unload model here — user may switch between activities
    }
}
