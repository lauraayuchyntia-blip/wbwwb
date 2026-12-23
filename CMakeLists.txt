cmake_minimum_required(VERSION 3.18)
project(wbwwb_cpp_id VERSION 1.0.0 LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

include(FetchContent)
set(BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(BUILD_GAMES OFF CACHE BOOL "" FORCE)

if(ANDROID)
    set(PLATFORM "Android" CACHE STRING "" FORCE)
    set(OPENGL_VERSION "ES 2.0" CACHE STRING "" FORCE)
    set(CMAKE_SHARED_LINKER_FLAGS "${CMAKE_SHARED_LINKER_FLAGS} -u ANativeActivity_onCreate")
else()
    set(PLATFORM "Desktop" CACHE STRING "" FORCE)
endif()

FetchContent_Declare(
    raylib
    GIT_REPOSITORY https://github.com/raysan5/raylib.git
    GIT_TAG 5.5
    GIT_SHALLOW TRUE
)
FetchContent_MakeAvailable(raylib)

if(ANDROID)
    add_library(wbwwb_cpp_id SHARED
        src/main.cpp
    )
    target_link_libraries(wbwwb_cpp_id PRIVATE
        raylib
        android
        log
        EGL
        GLESv2
        OpenSLES
        m
    )
else()
    add_executable(wbwwb_cpp_id
        src/main.cpp
    )
    target_link_libraries(wbwwb_cpp_id PRIVATE raylib)
endif()

target_include_directories(wbwwb_cpp_id PRIVATE src)
target_compile_options(wbwwb_cpp_id PRIVATE -O2 -Wall -Wextra -Wno-missing-field-initializers -Wno-unused-parameter)
