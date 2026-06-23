# HaxadAI 🤖 — Offline LLM Runner for Android

**সম্পূর্ণ অফলাইন AI অ্যাপ • GGUF মডেল • 3GB RAM অপ্টিমাইজড**

---

## 🚀 Quick Start (3 ধাপ)

### ধাপ ১ — llama-android.aar ডাউনলোড করুন

👉 **https://github.com/kherud/java-llama.cpp/releases**

Latest release থেকে `llama-android.aar` ডাউনলোড করুন।

### ধাপ ২ — .aar ফাইল রাখুন

```
HaxadAI/
└── app/
    └── libs/
        └── llama-android.aar   ← এখানে রাখুন
```

### ধাপ ৩ — Android Studio তে Build করুন

```
File → Open → HaxadAI ফোল্ডার
Ctrl+Shift+O (Sync Gradle)
Build → Make Project
```

---

## 📦 Supported Features

| Feature | Status |
|---------|--------|
| 💬 Text → Text | ✅ Streaming |
| 🖼️ Image → Text | ✅ LLaVA সাপোর্ট |
| 🎨 Text → Image | ✅ Stable Diffusion GGUF |
| 💻 Code Generation | ✅ CodeLlama, DeepSeek |
| 🔒 Fully Offline | ✅ No internet needed |
| ⚡ 3GB RAM Optimized | ✅ Q4_K_M recommended |

## 📋 Supported Prompt Templates

| Template | মডেল |
|----------|------|
| ChatML | Mistral, Qwen, OpenHermes |
| LLaMA-2 | LLaMA-2 Chat |
| LLaMA-3 | LLaMA-3, Meta |
| Phi-3 | Microsoft Phi-3 Mini |
| Gemma | Google Gemma |
| Alpaca | পুরোনো instruction models |
| Plain | Raw completion |

---

## 📱 প্রস্তাবিত মডেল (3GB RAM)

| মডেল | Quant | RAM | Link |
|------|-------|-----|------|
| Phi-3 Mini 3.8B | Q4_K_M | ~2.2GB | [HF](https://huggingface.co/microsoft/Phi-3-mini-4k-instruct-gguf) |
| Qwen2 1.5B | Q4_K_M | ~1.1GB | [HF](https://huggingface.co/Qwen/Qwen2-1.5B-Instruct-GGUF) |
| TinyLlama 1.1B | Q4_K_M | ~0.7GB | [HF](https://huggingface.co/TheBloke/TinyLlama-1.1B-Chat-v1.0-GGUF) |
| Mistral 7B | Q4_K_M | ~4.1GB | [HF](https://huggingface.co/TheBloke/Mistral-7B-Instruct-v0.2-GGUF) |

---

বিস্তারিত: **SETUP_GUIDE.md** দেখুন
