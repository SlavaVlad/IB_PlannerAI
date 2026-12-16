load("@rules_cc//cc:cc_library.bzl", "cc_library")
load("@rules_cc//cc:cc_binary.bzl", "cc_binary")

package(default_visibility = ["//visibility:public"])

cc_library(
    name = "nli_executor",
    srcs = ["nli_executor.cc"],
    hdrs = ["nli_executor.h"],
    deps = [
        "@litert//litert/cc:litert_compiled_model",
        "@litert//litert/cc:litert_environment",
        "@litert//litert/cc:litert_expected",
        "@litert//litert/cc:litert_tensor_buffer",
        "@litert//litert/cc:litert_element_type",
        "@litert//litert/cc:litert_macros",
        "@litert//litert/cc:litert_options",
    ],
)

cc_binary(
    name = "nli_benchmark_main",
    srcs = ["nli_benchmark_main.cc"],
    deps = [":nli_executor"],
)

cc_binary(
    name = "nli_main",
    srcs = ["nli_main.cc"],
    deps = [":nli_executor"],
)

cc_binary(
    name = "nli_validation_main",
    srcs = ["nli_validation_main.cc"],
    deps = [":nli_executor"],
)
