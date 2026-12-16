load("@rules_cc//cc:cc_library.bzl", "cc_library")
load("@rules_cc//cc:cc_binary.bzl", "cc_binary")

package(default_visibility = ["//visibility:public"])

cc_library(
    name = "classification_engine",
    srcs = ["classification_engine.cc"],
    hdrs = ["classification_engine.h"],
    deps = [
        "//runtime/executor/nli:nli_executor",
        "//support/tokenizer:huggingface_tokenizer",
        "@com_google_absl//absl/status",
        "@com_google_absl//absl/status:statusor",
    ],
)

cc_binary(
    name = "openjev_nli_jni",
    srcs = ["nli_jni.cc"],
    linkshared = True,
    linkstatic = True,
    deps = [":classification_engine"] + select({
        "@platforms//os:android": [],
        "//conditions:default": ["@rules_java//toolchains:jni"],
    }),
)

cc_binary(
    name = "classification_main",
    srcs = ["classification_main.cc"],
    deps = [":classification_engine"],
)
