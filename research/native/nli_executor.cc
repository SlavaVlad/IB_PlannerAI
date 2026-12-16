#include "runtime/executor/nli/nli_executor.h"
#include <cmath>
#include "litert/cc/litert_element_type.h"
#include "litert/cc/litert_macros.h"
#include "litert/cc/litert_options.h"

namespace litert::lm {
Expected<std::unique_ptr<NliExecutor>> NliExecutor::Create(const std::string& path,
                                                         int num_threads) {
  if (num_threads < 0 || num_threads > 16) {
    return Unexpected(kLiteRtStatusErrorInvalidArgument, "CPU threads must be 0 (default) or 1..16");
  }
  LITERT_ASSIGN_OR_RETURN(auto env, Environment::Create({}));
  Options options;
  LITERT_RETURN_IF_ERROR(options.SetHardwareAccelerators(HwAccelerators::kCpu));
  if (num_threads > 0) {
    LITERT_ASSIGN_OR_RETURN(auto& cpu, options.GetCpuOptions());
    LITERT_RETURN_IF_ERROR(cpu.SetNumThreads(num_threads));
  }
  LITERT_ASSIGN_OR_RETURN(auto model, CompiledModel::Create(env, path, options));
  LITERT_ASSIGN_OR_RETURN(auto names, model.GetSignatureInputNames());
  LITERT_ASSIGN_OR_RETURN(auto out_names, model.GetSignatureOutputNames());
  if (names.size() != 2 || names[0] != "args_0" || names[1] != "args_1" ||
      out_names.size() != 1 || out_names[0] != "output_0") {
    return Unexpected(kLiteRtStatusErrorInvalidArgument, "Unexpected NLI signature");
  }
  LITERT_ASSIGN_OR_RETURN(auto a, model.GetInputTensorType(size_t{0}, size_t{0}));
  LITERT_ASSIGN_OR_RETURN(auto b, model.GetInputTensorType(size_t{0}, size_t{1}));
  LITERT_ASSIGN_OR_RETURN(auto c, model.GetOutputTensorType(size_t{0}, size_t{0}));
  auto dims = a.Layout().Dimensions();
  auto out = c.Layout().Dimensions();
  if (a.ElementType() != ElementType::Int32 || a != b || dims.size() != 2 ||
      dims[0] != 1 || dims[1] < 1 || c.ElementType() != ElementType::Float32 ||
      out.size() != 2 || out[0] != 1 || out[1] != 3) {
    return Unexpected(kLiteRtStatusErrorInvalidArgument, "Expected int32 [1,L] inputs and float32 [1,3] logits");
  }
  const size_t length = dims[1];
  LITERT_ASSIGN_OR_RETURN(auto inputs, model.CreateInputBuffers());
  LITERT_ASSIGN_OR_RETURN(auto outputs, model.CreateOutputBuffers());
  return std::unique_ptr<NliExecutor>(new NliExecutor(std::move(env), std::move(model),
      std::move(inputs), std::move(outputs), length));
}

Expected<std::array<float, 3>> NliExecutor::Classify(
    const std::vector<int32_t>& ids, const std::vector<int32_t>& mask) {
  if (ids.empty() || ids.size() != mask.size() || ids.size() > sequence_length_) {
    return Unexpected(kLiteRtStatusErrorInvalidArgument, "Invalid input length; truncation is forbidden");
  }
  bool padding = false;
  size_t tokens = 0;
  for (size_t i = 0; i < ids.size(); ++i) {
    if (ids[i] < 0 || (mask[i] != 0 && mask[i] != 1) || (padding && mask[i] == 1)) {
      return Unexpected(kLiteRtStatusErrorInvalidArgument, "Expected nonnegative IDs and right-padded binary mask");
    }
    padding |= mask[i] == 0;
    tokens += mask[i];
  }
  if (tokens == 0) return Unexpected(kLiteRtStatusErrorInvalidArgument, "Empty attention mask");
  auto padded_ids = ids;
  auto padded_mask = mask;
  padded_ids.resize(sequence_length_, 0);
  padded_mask.resize(sequence_length_, 0);
  LITERT_RETURN_IF_ERROR(inputs_[0].Write<int32_t>({padded_ids.data(), padded_ids.size()}));
  LITERT_RETURN_IF_ERROR(inputs_[1].Write<int32_t>({padded_mask.data(), padded_mask.size()}));
  LITERT_RETURN_IF_ERROR(model_.Run(inputs_, outputs_));
  std::array<float, 3> logits;
  LITERT_RETURN_IF_ERROR(outputs_[0].Read<float>({logits.data(), logits.size()}));
  for (float value : logits) {
    if (!std::isfinite(value)) return Unexpected(kLiteRtStatusErrorRuntimeFailure, "Nonfinite NLI output");
  }
  return logits;
}
}
