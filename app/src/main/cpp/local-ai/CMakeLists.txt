cmake_minimum_required(VERSION 3.22.1)

project(legado_local_ai LANGUAGES C CXX)

set(CMAKE_C_STANDARD 11)
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

set(LLAMA_SRC "${CMAKE_CURRENT_LIST_DIR}/third_party/llama.cpp")
if(NOT EXISTS "${LLAMA_SRC}/CMakeLists.txt")
    message(FATAL_ERROR "Pinned llama.cpp source is missing. Run scripts/setup-local-ai-runtime.ps1")
endif()

set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_SERVER OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_COMMON ON CACHE BOOL "" FORCE)
set(LLAMA_OPENSSL OFF CACHE BOOL "" FORCE)
set(GGML_NATIVE OFF CACHE BOOL "" FORCE)
set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
set(GGML_LLAMAFILE ON CACHE BOOL "" FORCE)
set(GGML_BACKEND_DL OFF CACHE BOOL "" FORCE)
set(GGML_CPU_ALL_VARIANTS OFF CACHE BOOL "" FORCE)
if(ANDROID_ABI STREQUAL "arm64-v8a")
    set(GGML_CPU_KLEIDIAI ON CACHE BOOL "" FORCE)
else()
    set(GGML_CPU_KLEIDIAI OFF CACHE BOOL "" FORCE)
endif()

if(ANDROID)
    # Enforce 16 KB ELF PT_LOAD alignment for Android 15-17 (targetSdk = 37)
    add_link_options("-Wl,-z,max-page-size=16384" "-Wl,-z,common-page-size=16384")
endif()

add_subdirectory("${LLAMA_SRC}" llama-build)

add_library(legado_local_ai SHARED local_ai.cpp)
target_include_directories(legado_local_ai PRIVATE
    "${LLAMA_SRC}"
    "${LLAMA_SRC}/include"
    "${LLAMA_SRC}/common"
    "${LLAMA_SRC}/ggml/include"
    "${LLAMA_SRC}/ggml/src"
)
target_compile_options(legado_local_ai PRIVATE -O3 -fvisibility=hidden)
target_link_libraries(legado_local_ai PRIVATE llama llama-common android log)

# Optional Alibaba MNN Transformer LLM JNI bridge (auto-enabled when pinned source is prepared)
set(MNN_SRC "${CMAKE_CURRENT_LIST_DIR}/third_party/MNN")
option(LEGADO_ENABLE_MNN_LLM "Build libmnn_llm_jni.so from pinned Alibaba MNN source" OFF)
if(EXISTS "${MNN_SRC}/CMakeLists.txt" AND LEGADO_ENABLE_MNN_LLM)
    set(MNN_BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
    set(MNN_SEP_BUILD OFF CACHE BOOL "" FORCE)
    set(MNN_BUILD_FOR_ANDROID_COMMAND ON CACHE BOOL "" FORCE)
    set(MNN_BUILD_LLM ON CACHE BOOL "" FORCE)
    set(MNN_BUILD_LLM_OMNI OFF CACHE BOOL "" FORCE)
    set(MNN_LLM_BUILD_DEMO OFF CACHE BOOL "" FORCE)
    set(MNN_LLM_BUILD_TEST OFF CACHE BOOL "" FORCE)
    set(LLM_SUPPORT_HTTP_RESOURCE OFF CACHE BOOL "" FORCE)
    set(MNN_LOW_MEMORY ON CACHE BOOL "" FORCE)
    set(MNN_SUPPORT_TRANSFORMER_FUSE ON CACHE BOOL "" FORCE)
    set(MNN_SME2 OFF CACHE BOOL "" FORCE)
    set(MNN_OPENCL OFF CACHE BOOL "" FORCE)
    set(MNN_VULKAN OFF CACHE BOOL "" FORCE)
    set(MNN_BUILD_OPENCV OFF CACHE BOOL "" FORCE)
    set(MNN_BUILD_AUDIO OFF CACHE BOOL "" FORCE)
    set(MNN_BUILD_TOOLS OFF CACHE BOOL "" FORCE)
    set(MNN_BUILD_DEMO OFF CACHE BOOL "" FORCE)
    set(MNN_BUILD_TEST OFF CACHE BOOL "" FORCE)
    set(MNN_BUILD_CONVERTER OFF CACHE BOOL "" FORCE)
    set(MNN_USE_LOGCAT ON CACHE BOOL "" FORCE)
    add_subdirectory("${MNN_SRC}" mnn-build)
    add_library(mnn_llm_jni SHARED mnn_llm_jni.cpp)
    target_include_directories(mnn_llm_jni PRIVATE
        "${MNN_SRC}/include"
        "${MNN_SRC}/transformers/llm/engine/include"
    )
    target_compile_options(mnn_llm_jni PRIVATE -O3 -fvisibility=hidden)
    # -Wl,-Bsymbolic prevents symbol collisions with prebuilt libMNN.so used by PaddleOCR/SpeechASR.
    target_link_options(mnn_llm_jni PRIVATE "-Wl,-Bsymbolic" "-Wl,-z,max-page-size=16384" "-Wl,-z,common-page-size=16384")
    # With MNN_BUILD_SHARED_LIBS=OFF / MNN_SEP_BUILD=OFF, MNN already embeds $<TARGET_OBJECTS:llm>.
    target_link_libraries(mnn_llm_jni PRIVATE MNN android log)
endif()
