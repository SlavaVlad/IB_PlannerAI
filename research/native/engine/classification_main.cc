#include "runtime/engine/nli/classification_engine.h"
#include <fstream>
#include <iomanip>
#include <iostream>
#include <string>

int main(int argc, char** argv) {
  if (argc != 4) {
    std::cerr << "Usage: classification_main MODEL TOKENIZER_JSON PAIRS_TEXT\n";
    return 2;
  }
  auto created = litert::lm::ClassificationEngine::Create(argv[1], argv[2]);
  if (!created.ok()) { std::cerr << created.status() << '\n'; return 1; }
  auto engine = std::move(*created);
  std::ifstream file(argv[3], std::ios::binary);
  if (!file) return 2;
  std::string premise, hypothesis;
  size_t count = 0;
  std::cout << std::setprecision(10);
  while (std::getline(file, premise)) {
    if (!std::getline(file, hypothesis)) return 2;
    auto result = engine->Classify(premise, hypothesis);
    if (!result.ok()) { std::cerr << result.status() << '\n'; return 1; }
    std::cout << count++;
    for (float value : result->logits) std::cout << ' ' << value;
    std::cout << " ids";
    for (int id : result->input_ids) std::cout << ' ' << id;
    std::cout << std::endl;
  }
  return count > 0 && file.eof() ? 0 : 2;
}
