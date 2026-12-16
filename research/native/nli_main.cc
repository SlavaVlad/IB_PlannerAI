#include "runtime/executor/nli/nli_executor.h"
#include <chrono>
#include <fstream>
#include <iomanip>
#include <iostream>
#include <vector>

int main(int argc, char** argv) {
  if (argc != 3) { std::cerr << "Usage: nli_main MODEL INPUTS\n"; return 2; }
  auto result = litert::lm::NliExecutor::Create(argv[1]);
  if (!result) { std::cerr << result.Error() << '\n'; return 1; }
  auto executor = std::move(*result);
  std::ifstream input(argv[2]);
  if (!input) { std::cerr << "Cannot open inputs\n"; return 2; }
  size_t length;
  size_t count = 0;
  std::cout << std::setprecision(10);
  while (input >> length) {
    if (length == 0 || length > executor->sequence_length()) return 2;
    std::vector<int32_t> ids(length), mask(length);
    for (auto& value : ids) if (!(input >> value)) return 2;
    for (auto& value : mask) if (!(input >> value)) return 2;
    auto start = std::chrono::steady_clock::now();
    auto logits = executor->Classify(ids, mask);
    if (!logits) { std::cerr << logits.Error() << '\n'; return 1; }
    double seconds = std::chrono::duration<double>(std::chrono::steady_clock::now() - start).count();
    std::cout << count++ << ' ' << (*logits)[0] << ' ' << (*logits)[1] << ' '
              << (*logits)[2] << ' ' << seconds << std::endl;
  }
  return count > 0 && input.eof() ? 0 : 2;
}
