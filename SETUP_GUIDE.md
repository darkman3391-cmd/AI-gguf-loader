# ⚙️ HaxadAI Setup Guide — llama.cpp Android .aar

## 🔴 প্রথম কাজ: llama-android.aar ডাউনলোড করুন

### Option A — java-llama.cpp (সবচেয়ে সহজ) ✅ RECOMMENDED

1. এই লিংকে যান:
   **https://github.com/kherud/java-llama.cpp/releases**

2. Latest release থেকে **`llama-android.aar`** ডাউনলোড করুন
   (সাইজ ~10-15MB)

3. ফাইলটি এই পথে রাখুন:
   ```
   HaxadAI/
   └── app/
       └── libs/
           └── llama-android.aar   ← এখানে
   ```

4. Android Studio তে:
   - **File → Sync Project with Gradle Files**
   - অথবা Ctrl+Shift+O

---

### Option B — llama.cpp official release

1. https://github.com/ggerganov/llama.cpp/releases
2. Latest release → Assets সেকশন
3. `llama-android.aar` খুঁজুন → ডাউনলোড করুন
4. `app/libs/` ফোল্ডারে রাখুন

---

## 📦 java-llama.cpp API Reference

```kotlin
import de.kherud.llama.LlamaModel
import de.kherud.llama.ModelParameters
import de.kherud.llama.InferenceParameters

// মডেল লোড
val model = LlamaModel(
    ModelParameters()
        .setModelFilePath("/storage/emulated/0/models/phi3.gguf")
        .setNCtx(2048)
        .setNThreads(4)
)

// Streaming inference
val params = InferenceParameters("Hello, who are you?")
    .setTemperature(0.7f)
    .setNPredict(512)

for (output in model.generate(params)) {
    print(output.text)  // token by token
}

// মডেল বন্ধ
model.close()
```

---

## 🛠️ Troubleshooting

| সমস্যা | সমাধান |
|--------|--------|
| `ClassNotFoundException: de.kherud.llama...` | .aar ফাইল `app/libs/` এ নেই, আবার যোগ করুন |
| `UnsatisfiedLinkError` | ARM64 ডিভাইস নয়, অথবা .aar সঠিক না |
| মডেল লোড ব্যর্থ | .gguf ফাইল corrupt বা ভুল path |
| Out of Memory | ছোট মডেল নিন (Q4_0 বা Q3_K_M) |
| Slow generation | nThreads বাড়ান (সর্বোচ্চ 6) |

---

## 📱 প্রস্তাবিত মডেল (3GB RAM)

| মডেল | কোয়ান্ট | RAM | ডাউনলোড |
|------|---------|-----|---------|
| Phi-3 Mini 3.8B | Q4_K_M | ~2.2GB | [Link](https://huggingface.co/microsoft/Phi-3-mini-4k-instruct-gguf) |
| Qwen2 1.5B | Q4_K_M | ~1.1GB | [Link](https://huggingface.co/Qwen/Qwen2-1.5B-Instruct-GGUF) |
| TinyLlama 1.1B | Q4_K_M | ~0.7GB | [Link](https://huggingface.co/TheBloke/TinyLlama-1.1B-Chat-v1.0-GGUF) |
| Mistral 7B | Q4_K_M | ~4.1GB | [Link](https://huggingface.co/TheBloke/Mistral-7B-Instruct-v0.2-GGUF) |

> ⚠️ **3GB RAM-এর জন্য Q4_K_M কোয়ান্টাইজেশন সবচেয়ে ভালো।**
> Mistral 7B Q4_K_M চালাতে হলে অন্য app বন্ধ রাখুন।

---

## 🗂️ .gguf ফাইল কোথায় রাখবেন

```
/storage/emulated/0/
└── LLM/
    ├── phi3-mini-q4.gguf
    ├── qwen2-1.5b-q4.gguf
    └── mistral-7b-q4.gguf
```

HaxadAI অ্যাপ থেকে "মডেল যোগ করুন" বোতাম দিয়ে যেকোনো .gguf ফাইল যোগ করা যাবে।
