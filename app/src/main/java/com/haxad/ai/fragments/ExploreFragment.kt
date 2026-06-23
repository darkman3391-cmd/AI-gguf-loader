package com.haxad.ai.fragments

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.haxad.ai.databinding.FragmentExploreBinding
import com.haxad.ai.utils.ModelManager

class ExploreFragment : Fragment() {
    private var _binding: FragmentExploreBinding? = null
    private val binding get() = _binding!!

    data class ModelRec(
        val name: String,
        val desc: String,
        val size: String,
        val quant: String,
        val hfUrl: String,
        val tag: String
    )

    private val recommendations = listOf(
        ModelRec("Mistral 7B", "সাধারণ কথোপকথনের জন্য সেরা", "~4GB", "Q4_K_M",
            "https://huggingface.co/TheBloke/Mistral-7B-Instruct-v0.2-GGUF", "💬 Chat"),
        ModelRec("Phi-3 Mini 3.8B", "3GB RAM-এ চমৎকার কাজ করে", "~2.2GB", "Q4_K_M",
            "https://huggingface.co/microsoft/Phi-3-mini-4k-instruct-gguf", "⚡ Fast"),
        ModelRec("Qwen2 1.5B", "সবচেয়ে কম মেমরি লাগে", "~0.9GB", "Q4_0",
            "https://huggingface.co/Qwen/Qwen2-1.5B-Instruct-GGUF", "🪶 Light"),
        ModelRec("CodeLlama 7B", "কোড লেখা ও বোঝার জন্য", "~3.8GB", "Q4_K_M",
            "https://huggingface.co/TheBloke/CodeLlama-7B-Instruct-GGUF", "💻 Code"),
        ModelRec("LLaVA 7B", "ছবি বিশ্লেষণ করতে পারে (multimodal)", "~4.1GB", "Q4_K_M",
            "https://huggingface.co/mys/ggml_llava-v1.5-7b", "🖼️ Vision"),
        ModelRec("SD 1.5 (GGUF)", "ছবি তৈরির জন্য Stable Diffusion", "~2.5GB", "Q8_0",
            "https://huggingface.co/leejet/stable-diffusion-1.5-gguf", "🎨 Image Gen"),
    )

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentExploreBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val rec = ModelManager(requireContext()).getRecommendedSettings()
        binding.tvDeviceRec.text = "📱 আপনার ডিভাইস: ${rec.note}\n✅ প্রস্তাবিত: ${rec.recommendedQuant}"

        setupModelCards()

        binding.btnHuggingFace.setOnClickListener {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://huggingface.co/models?library=gguf&sort=downloads")))
        }
    }

    private fun setupModelCards() {
        val container = binding.modelCardsContainer
        container.removeAllViews()

        for (model in recommendations) {
            val card = layoutInflater.inflate(
                com.haxad.ai.R.layout.item_model_recommendation,
                container, false
            )
            card.findViewById<android.widget.TextView>(com.haxad.ai.R.id.tvRecName).text = "${model.tag} ${model.name}"
            card.findViewById<android.widget.TextView>(com.haxad.ai.R.id.tvRecDesc).text = model.desc
            card.findViewById<android.widget.TextView>(com.haxad.ai.R.id.tvRecSize).text = "💾 ${model.size} • ${model.quant}"
            card.findViewById<android.widget.TextView>(com.haxad.ai.R.id.btnDownload).setOnClickListener {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(model.hfUrl)))
            }
            container.addView(card)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
