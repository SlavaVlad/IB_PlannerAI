#ifndef LITERT_LM_RUNTIME_ENGINE_NLI_CLASSIFICATION_ENGINE_H_
#define LITERT_LM_RUNTIME_ENGINE_NLI_CLASSIFICATION_ENGINE_H_

#include <array>
#include <memory>
#include <mutex>
#include <string>
#include <vector>
#include "absl/status/statusor.h"
#include "runtime/executor/nli/nli_executor.h"
#include "support/tokenizer/huggingface_tokenizer.h"

namespace litert::lm {
struct NliResponse {
  std::array<float, 3> logits;
  std::vector<int> input_ids;
};

// A separate classification API: no autoregressive session or vocabulary logits.
class ClassificationEngine {
 public:
  static absl::StatusOr<std::unique_ptr<ClassificationEngine>> Create(
      const std::string& model_path, const std::string& tokenizer_path,
      int num_threads = 0);
  absl::StatusOr<NliResponse> Classify(const std::string& premise,
                                     const std::string& hypothesis);
 private:
  ClassificationEngine(std::unique_ptr<NliExecutor> executor,
      std::unique_ptr<support::HuggingFaceTokenizer> tokenizer)
      : executor_(std::move(executor)), tokenizer_(std::move(tokenizer)) {}
  std::mutex mutex_;
  std::unique_ptr<NliExecutor> executor_;
  std::unique_ptr<support::HuggingFaceTokenizer> tokenizer_;
};
}
#endif
