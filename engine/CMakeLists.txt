cmake_minimum_required(VERSION 3.22)
project(engines C)

# The PureTD engine, used by the Android app through JNI (one library, bgjni) and by host tests:
# PureTD's move generator (MIT, puretd/bg_engine.c) and our own network evaluation, bear-off database
# and search (puretd/ptd.c).

# ptd.c's tiled forward pass is written with vector types: 8 floats where AVX is compiled in (host builds on an x86-64 machine
# that has AVX2), 4 floats elsewhere (NEON on the phones, SSE on x86-64 emulators). The results are the same bit for bit. -mfma
# (when the machine has FMA too) is for the fused multiply-add kernel that searches use (ptd_engine.fused).
set(PTD_SIMD "" CACHE INTERNAL "")
if(NOT ANDROID AND CMAKE_SYSTEM_PROCESSOR MATCHES "x86_64|AMD64" AND EXISTS /proc/cpuinfo)
    file(STRINGS /proc/cpuinfo _cpu_avx2 REGEX "^flags.* avx2" LIMIT_COUNT 1)
    file(STRINGS /proc/cpuinfo _cpu_fma REGEX "^flags.* fma" LIMIT_COUNT 1)
    if(_cpu_avx2 AND _cpu_fma)
        set(PTD_SIMD -mavx2 -mfma CACHE INTERNAL "")
    elseif(_cpu_avx2)
        set(PTD_SIMD -mavx2 CACHE INTERNAL "")
    endif()
endif()

add_library(ptdengine STATIC puretd/ptd.c puretd/bg_engine.c)
target_include_directories(ptdengine PUBLIC ${CMAKE_CURRENT_LIST_DIR}/puretd)
set_target_properties(ptdengine PROPERTIES C_STANDARD 11 POSITION_INDEPENDENT_CODE ON)
# -ffp-contract=off: no fused multiply-add, so that the CPU's arithmetic is the GPU path's bit for bit (vkgames; on arm64 the
# compiler would otherwise fuse, and some GPUs' fma() rounds differently). Values move by about 1e-6. The fused kernel asks for
# its instructions explicitly, so it does not depend on this flag.
# -fvisibility=hidden: bgjni exports only JNI_OnLoad and Java_* (see bgjni_link_options below).
target_compile_options(ptdengine PRIVATE -O3 ${PTD_SIMD} -ffp-contract=off -fvisibility=hidden -Wall -Wextra -Wno-unused-parameter)

if(NOT ANDROID)
    # Host test: the search's speed-ups give the plain code's results bit for bit (scripts/host-tests.sh runs it).
    add_executable(ptd_check puretd/ptd_check.c)
    target_link_libraries(ptd_check PRIVATE ptdengine)
    set_target_properties(ptd_check PROPERTIES C_STANDARD 11)
endif()

find_package(Threads REQUIRED)
target_link_libraries(ptdengine PUBLIC Threads::Threads)
find_library(MATH_LIB m)
if(MATH_LIB)
    target_link_libraries(ptdengine PUBLIC ${MATH_LIB})
endif()

# bgjni (the app's library, and its host copy for the JVM tests) exports only JNI_OnLoad and the Java_* functions:
# hidden visibility, a version script, and no exports from the static libraries linked into it.
function(bgjni_link_options target)
    target_compile_options(${target} PRIVATE -fvisibility=hidden)
    target_link_options(${target} PRIVATE
        -Wl,--version-script=${CMAKE_CURRENT_FUNCTION_LIST_DIR}/bgjni.map -Wl,--exclude-libs,ALL)
    set_target_properties(${target} PROPERTIES LINK_DEPENDS ${CMAKE_CURRENT_FUNCTION_LIST_DIR}/bgjni.map)
endfunction()

if(NOT ANDROID)
    # Host-only: a build of the JNI library so the app's JVM unit tests can use the real engine.
    find_package(JNI COMPONENTS JVM)
    if(JNI_FOUND)
        set(JNI_SRC ${CMAKE_CURRENT_LIST_DIR}/../app/src/main/cpp)
        add_library(bgjni SHARED ${JNI_SRC}/ptd_jni.c)
        target_include_directories(bgjni PRIVATE ${JNI_INCLUDE_DIRS})
        target_link_libraries(bgjni PRIVATE ptdengine)
        bgjni_link_options(bgjni)
    endif()
endif()

# vkgames (experimental, 0.9.21): T-Roller's played-out games with the network on the GPU (Vulkan 1.1), a library of its own
# (libvkgames.so, loaded only when the GPU path is used). It compiles PureTD's ptd.c into itself (vkgames.c includes it).
function(add_vkgames jni_includes)
    add_library(vkgames SHARED vkgames/vkg_selftest.c vkgames/vk_mlp.c puretd/bg_engine.c)
    set_target_properties(vkgames PROPERTIES C_STANDARD 11)
    target_compile_definitions(vkgames PRIVATE VKG_JNI NDEBUG)
    target_include_directories(vkgames PRIVATE ${CMAKE_CURRENT_LIST_DIR}/puretd ${CMAKE_CURRENT_LIST_DIR}/vkgames ${jni_includes})
    target_compile_options(vkgames PRIVATE -O3 ${PTD_SIMD} -ffp-contract=off -fvisibility=hidden -Wno-unused-parameter -Wno-unused-function)
    target_link_libraries(vkgames PRIVATE Threads::Threads)
    if(MATH_LIB)
        target_link_libraries(vkgames PRIVATE ${MATH_LIB})
    endif()
    # It contains the engine too: the same exports as bgjni (JNI entry points only).
    bgjni_link_options(vkgames)
endfunction()

if(ANDROID)
    if(ANDROID_ABI MATCHES "arm64-v8a|x86_64")
        add_vkgames("")
        target_link_libraries(vkgames PRIVATE vulkan)
    endif()
else()
    find_library(VULKAN_LIB NAMES vulkan libvulkan.so.1)
    if(VULKAN_LIB AND JNI_FOUND)
        add_vkgames("${JNI_INCLUDE_DIRS};${CMAKE_CURRENT_LIST_DIR}/vkgames/include")
        target_link_libraries(vkgames PRIVATE ${VULKAN_LIB})
    endif()
endif()
