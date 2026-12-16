#include <jni.h>
#include <cstdint>
#include <memory>
#include <mutex>
#include <string>
#include <unordered_map>
#include "runtime/engine/nli/classification_engine.h"

namespace {
std::mutex registry_mutex;
std::unordered_map<jlong, std::shared_ptr<litert::lm::ClassificationEngine>> engines;
jlong next_handle = 1;
void Throw(JNIEnv* env, const char* type, const std::string& message) {
  env->ThrowNew(env->FindClass(type), message.c_str());
}
// Java supplies UTF-8 bytes, avoiding JNI modified UTF-8 for Russian/emoji input.
bool Utf8(JNIEnv* env, jbyteArray bytes, std::string& output) {
  if (!bytes) { Throw(env, "java/lang/IllegalArgumentException", "Null UTF-8 input"); return false; }
  const jsize length = env->GetArrayLength(bytes);
  output.resize(length);
  env->GetByteArrayRegion(bytes, 0, length, reinterpret_cast<jbyte*>(output.data()));
  return !env->ExceptionCheck();
}
}

extern "C" JNIEXPORT jlong JNICALL
Java_dev_tishe_openjev_NativeNli_create(JNIEnv* env, jobject, jbyteArray model, jbyteArray tokenizer) {
  std::string model_path, tokenizer_path;
  if (!Utf8(env, model, model_path) || !Utf8(env, tokenizer, tokenizer_path)) return 0;
  auto result = litert::lm::ClassificationEngine::Create(model_path, tokenizer_path, 4);
  if (!result.ok()) { Throw(env, "java/lang/IllegalStateException", result.status().ToString()); return 0; }
  std::shared_ptr<litert::lm::ClassificationEngine> engine = std::move(*result);
  std::lock_guard<std::mutex> lock(registry_mutex);
  const jlong handle = next_handle++;
  engines.emplace(handle, std::move(engine));
  return handle;
}

extern "C" JNIEXPORT jfloatArray JNICALL
Java_dev_tishe_openjev_NativeNli_classify(JNIEnv* env, jobject, jlong handle,
                                        jbyteArray premise, jbyteArray hypothesis) {
  std::shared_ptr<litert::lm::ClassificationEngine> engine;
  {
    std::lock_guard<std::mutex> lock(registry_mutex);
    auto found = engines.find(handle);
    if (found == engines.end()) { Throw(env, "java/lang/IllegalStateException", "Closed NLI engine"); return nullptr; }
    engine = found->second;
  }
  std::string p, h;
  if (!Utf8(env, premise, p) || !Utf8(env, hypothesis, h)) return nullptr;
  auto result = engine->Classify(p, h);
  if (!result.ok()) { Throw(env, "java/lang/IllegalArgumentException", result.status().ToString()); return nullptr; }
  auto output = env->NewFloatArray(3);
  if (output) env->SetFloatArrayRegion(output, 0, 3, result->logits.data());
  return output;
}

extern "C" JNIEXPORT void JNICALL
Java_dev_tishe_openjev_NativeNli_close(JNIEnv*, jobject, jlong handle) {
  std::lock_guard<std::mutex> lock(registry_mutex);
  engines.erase(handle);
}
