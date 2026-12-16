#ifndef LITERT_LM_RUNTIME_EXECUTOR_NLI_NLI_EXECUTOR_H_
#define LITERT_LM_RUNTIME_EXECUTOR_NLI_NLI_EXECUTOR_H_

#include <array>
#include <cstdint>
#include <memory>
#include <string>
#include <vector>
#include "litert/cc/litert_compiled_model.h"
#include "litert/cc/litert_environment.h"
#include "litert/cc/litert_expected.h"
#include "litert/cc/litert_tensor_buffer.h"

namespace litert::lm {
class NliExecutor {
 public:
  static Expected<std::unique_ptr<NliExecutor>> Create(const std::string& path,
                                                        int num_threads = 0);
  Expected<std::array<float, 3>> Classify(const std::vector<int32_t>& ids,
                                         const std::vector<int32_t>& mask);
  size_t sequence_length() const { return sequence_length_; }
 private:
  NliExecutor(Environment env, CompiledModel model,
              std::vector<TensorBuffer> inputs,
              std::vector<TensorBuffer> outputs, size_t length)
      : env_(std::move(env)), model_(std::move(model)),
        inputs_(std::move(inputs)), outputs_(std::move(outputs)),
        sequence_length_(length) {}
  Environment env_;
  CompiledModel model_;
  std::vector<TensorBuffer> inputs_;
  std::vector<TensorBuffer> outputs_;
  size_t sequence_length_;
};
}
#endif
