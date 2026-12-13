cmake_minimum_required(VERSION 3.22.1)
project(botcore_native)

include(FetchContent)

# llama.cpp: local GGUF chat inference.
set(LLAMA_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_SERVER OFF CACHE BOOL "" FORCE)
set(GGML_NATIVE OFF CACHE BOOL "" FORCE)
set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
set(GGML_VULKAN OFF CACHE BOOL "" FORCE)
set(GGML_OPENCL OFF CACHE BOOL "" FORCE)
set(GGML_METAL OFF CACHE BOOL "" FORCE)
FetchContent_Declare(llama_cpp
    GIT_REPOSITORY https://github.com/ggml-org/llama.cpp.git
    GIT_TAG master
    GIT_SHALLOW TRUE
)
FetchContent_MakeAvailable(llama_cpp)

# MNN Diffusion: local Stable Diffusion 1.5 image generation.
set(MNN_BUILD_SHARED_LIBS ON CACHE BOOL "" FORCE)
set(MNN_SEP_BUILD ON CACHE BOOL "" FORCE)
set(MNN_BUILD_TEST OFF CACHE BOOL "" FORCE)
set(MNN_BUILD_TOOLS OFF CACHE BOOL "" FORCE)
set(MNN_BUILD_DEMO OFF CACHE BOOL "" FORCE)
set(MNN_BUILD_DIFFUSION ON CACHE BOOL "" FORCE)
set(MNN_BUILD_LLM ON CACHE BOOL "" FORCE)
set(MNN_BUILD_OPENCV ON CACHE BOOL "" FORCE)
set(MNN_IMGCODECS ON CACHE BOOL "" FORCE)
set(MNN_LOW_MEMORY ON CACHE BOOL "" FORCE)
set(MNN_OPENCL OFF CACHE BOOL "" FORCE)
set(MNN_VULKAN OFF CACHE BOOL "" FORCE)
set(MNN_BUILD_FOR_ANDROID ON CACHE BOOL "" FORCE)
FetchContent_Declare(mnn
    GIT_REPOSITORY https://github.com/alibaba/MNN.git
    GIT_TAG 052fca7c26dc63138d83aabf77a94a99e4f4f4ae
    GIT_SHALLOW FALSE
)
FetchContent_MakeAvailable(mnn)

add_library(botcore_native SHARED botcore_jni.cpp image_diffusion_jni.cpp)
target_compile_features(botcore_native PRIVATE cxx_std_17)
target_include_directories(botcore_native PRIVATE
    ${llama_cpp_SOURCE_DIR}/include
    ${mnn_SOURCE_DIR}/include
    ${mnn_SOURCE_DIR}/transformers/diffusion/engine/include
)
find_library(log-lib log)
find_library(android-lib android)
target_link_libraries(botcore_native PRIVATE llama MNN diffusion ${log-lib} ${android-lib})
