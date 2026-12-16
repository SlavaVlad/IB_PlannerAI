#include "runtime/executor/nli/nli_executor.h"
#include <sys/resource.h>
#include <chrono>
#include <fstream>
#include <iomanip>
#include <iostream>
#include <sstream>
#include <string>
#include <vector>

using Clock = std::chrono::steady_clock;
double Seconds(Clock::time_point start) {
  return std::chrono::duration<double>(Clock::now() - start).count();
}
void Memory() {
  std::ifstream status("/proc/self/status");
  std::string line;
  long rss = -1, hwm = -1;
  while (std::getline(status, line)) {
    if (line.rfind("VmRSS:", 0) == 0) std::istringstream(line.substr(6)) >> rss;
    if (line.rfind("VmHWM:", 0) == 0) std::istringstream(line.substr(6)) >> hwm;
  }
  rusage usage{};
  getrusage(RUSAGE_SELF, &usage);
  std::cout << ",\"rss_kib\":" << rss << ",\"hwm_kib\":" << hwm
            << ",\"ru_maxrss_kib\":" << usage.ru_maxrss;
}
int main(int argc, char** argv) {
  if (argc < 3 || argc > 5) { std::cerr << "Usage: nli_benchmark_main MODEL INPUTS [THREADS [ROUNDS]]\n"; return 2; }
  int threads = 0, rounds = 3;
  try {
    if (argc >= 4) threads = std::stoi(argv[3]);
    if (argc >= 5) rounds = std::stoi(argv[4]);
  } catch (...) { return 2; }
  if (threads < 0 || threads > 16 || rounds < 1 || rounds > 3) return 2;
  std::ifstream input(argv[2]);
  std::vector<std::vector<int32_t>> ids, masks;
  size_t sequence_length = 0;
  for (int row = 0; row < 5; ++row) {
    size_t length;
    if (!(input >> length) || (length != 512 && length != 4096)) return 2;
    if (row == 0) sequence_length = length;
    if (length != sequence_length) return 2;
    ids.emplace_back(length); masks.emplace_back(length);
    for (auto& v : ids.back()) if (!(input >> v) || v < 0) return 2;
    for (auto& v : masks.back()) if (!(input >> v) || v != 1) return 2;
  }
  std::string extra;
  if (input >> extra) return 2;
  std::cout << std::setprecision(10);
  std::cout << "{\"event\":\"start\",\"tokens\":" << sequence_length << ",\"options\":5,\"rounds\":" << rounds
            << ",\"threads\":" << threads << ",\"warmup\":0";
  Memory(); std::cout << '}' << std::endl;
  auto start = Clock::now();
  auto created = litert::lm::NliExecutor::Create(argv[1], threads);
  if (!created) { std::cerr << created.Error() << '\n'; return 1; }
  auto executor = std::move(*created);
  const double load = Seconds(start);
  if (executor->sequence_length() != sequence_length) return 2;
  std::cout << "{\"event\":\"loaded\",\"seconds\":" << load;
  Memory(); std::cout << '}' << std::endl;
  for (int round = 0; round < rounds; ++round) {
    auto series = Clock::now();
    double inference_sum = 0;
    for (int option = 0; option < 5; ++option) {
      start = Clock::now();
      auto logits = executor->Classify(ids[option], masks[option]);
      double seconds = Seconds(start);
      if (!logits) { std::cerr << logits.Error() << '\n'; return 1; }
      inference_sum += seconds;
      std::cout << "{\"event\":\"forward\",\"round\":" << round << ",\"option\":" << option
                << ",\"seconds\":" << seconds << ",\"logits\":[" << (*logits)[0] << ','
                << (*logits)[1] << ',' << (*logits)[2] << ']';
      Memory(); std::cout << '}' << std::endl;
    }
    std::cout << "{\"event\":\"series\",\"round\":" << round << ",\"wall_seconds\":"
              << Seconds(series) << ",\"inference_seconds\":" << inference_sum;
    Memory(); std::cout << '}' << std::endl;
  }
}
