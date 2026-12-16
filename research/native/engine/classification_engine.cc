#include "runtime/engine/nli/classification_engine.h"
#include <cstdint>
#include "absl/status/status.h"

namespace litert::lm {
absl::StatusOr<std::unique_ptr<ClassificationEngine>> ClassificationEngine::Create(
    const std::string& model_path, const std::string& tokenizer_path,
    int num_threads) {
  auto tokenizer = support::HuggingFaceTokenizer::CreateFromFile(tokenizer_path);
  if (!tokenizer.ok()) return tokenizer.status();
  auto executor = NliExecutor::Create(model_path, num_threads);
  if (!executor) return absl::InternalError(executor.Error().Message());
  return std::unique_ptr<ClassificationEngine>(new ClassificationEngine(
      std::move(*executor), std::move(*tokenizer)));
}

absl::StatusOr<NliResponse> ClassificationEngine::Classify(
    const std::string& premise, const std::string& hypothesis) {
  std::lock_guard<std::mutex> lock(mutex_);
  const std::string text = "Premise: " + premise + "\nHypothesis: " + hypothesis;
  auto ids = tokenizer_->TextToTokenIds(text);
  if (!ids.ok()) return ids.status();
  if (ids->empty() || ids->size() > executor_->sequence_length()) {
    return absl::InvalidArgumentError("NLI input exceeds fixed model bucket or is empty; truncation is forbidden");
  }
  const int vocab_size = tokenizer_->GetVocabSize();
  for (int id : *ids) {
    if (id < 0 || id >= vocab_size) return absl::InvalidArgumentError("Token ID outside tokenizer vocabulary");
  }
  std::vector<int32_t> input(ids->begin(), ids->end());
  std::vector<int32_t> mask(input.size(), 1);
  auto logits = executor_->Classify(input, mask);
  if (!logits) return absl::InternalError(logits.Error().Message());
  return NliResponse{*logits, std::move(*ids)};
}
}
