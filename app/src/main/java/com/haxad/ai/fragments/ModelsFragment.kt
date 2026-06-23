package com.haxad.ai.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.haxad.ai.activities.ModelManagerActivity
import com.haxad.ai.adapters.ModelAdapter
import com.haxad.ai.databinding.FragmentModelsBinding
import com.haxad.ai.utils.ModelManager

class ModelsFragment : Fragment() {
    private var _binding: FragmentModelsBinding? = null
    private val binding get() = _binding!!
    private lateinit var modelManager: ModelManager
    private lateinit var modelAdapter: ModelAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentModelsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        modelManager = ModelManager(requireContext())

        modelAdapter = ModelAdapter(
            mutableListOf(),
            onSelect = { model ->
                startActivity(Intent(requireContext(), com.haxad.ai.activities.ChatActivity::class.java).apply {
                    putExtra(com.haxad.ai.activities.ChatActivity.EXTRA_MODEL_PATH, model.path)
                    putExtra(com.haxad.ai.activities.ChatActivity.EXTRA_MODEL_ID, model.id)
                })
            },
            onDelete = { model ->
                modelManager.removeModel(model.id)
                refreshModels()
            },
            onConfig = { model ->
                startActivity(Intent(requireContext(), com.haxad.ai.activities.SettingsActivity::class.java).apply {
                    putExtra(com.haxad.ai.activities.SettingsActivity.EXTRA_MODEL_ID, model.id)
                })
            }
        )

        binding.rvModels.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = modelAdapter
        }

        binding.fabAddModel.setOnClickListener {
            startActivity(Intent(requireContext(), ModelManagerActivity::class.java))
        }

        refreshModels()
    }

    private fun refreshModels() {
        val models = modelManager.getSavedModels()
        modelAdapter.updateModels(models)
        binding.emptyState.visibility = if (models.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onResume() {
        super.onResume()
        refreshModels()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
