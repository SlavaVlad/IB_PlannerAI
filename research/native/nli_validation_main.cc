#include "runtime/executor/nli/nli_executor.h"
#include <iostream>
#include <vector>

int main(int argc, char** argv) {
  if (argc != 2) return 2;
  auto created = litert::lm::NliExecutor::Create(argv[1]);
  if (!created) { std::cerr << created.Error() << '\n'; return 1; }
  auto executor = std::move(*created);
  const size_t length = executor->sequence_length();
  const std::vector<std::pair<std::vector<int32_t>, std::vector<int32_t>>> invalid = {
      {{}, {}}, {{1}, {}}, {{1}, {0}}, {{1}, {2}}, {{-1}, {1}},
      {{1, 2}, {0, 1}}, {{1, 2, 3}, {1, 0, 1}},
      {std::vector<int32_t>(length + 1, 1), std::vector<int32_t>(length + 1, 1)}};
  for (size_t i = 0; i < invalid.size(); ++i) {
    auto result = executor->Classify(invalid[i].first, invalid[i].second);
    if (result || result.Error().StatusCC() != litert::Status::kErrorInvalidArgument) {
      std::cerr << "Invalid input accepted or wrong error, case " << i << '\n';
      return 1;
    }
  }
  std::cout << "PASS: " << invalid.size() << " invalid-input cases rejected\n";
  return 0;
}
