cmake_minimum_required(VERSION 3.22)
project(engine LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
add_compile_options(-Wall -Wextra)

find_package(PkgConfig REQUIRED)
pkg_check_modules(GRPCPP REQUIRED IMPORTED_TARGET grpc++)
pkg_check_modules(PROTOBUF REQUIRED IMPORTED_TARGET protobuf)
find_program(PROTOC protoc REQUIRED)
find_program(GRPC_CPP_PLUGIN grpc_cpp_plugin REQUIRED)

set(PROTO_DIR ${CMAKE_CURRENT_SOURCE_DIR}/../proto)
set(GEN ${CMAKE_CURRENT_BINARY_DIR})
add_custom_command(
  OUTPUT ${GEN}/engine.pb.cc ${GEN}/engine.pb.h ${GEN}/engine.grpc.pb.cc ${GEN}/engine.grpc.pb.h
  COMMAND ${PROTOC} --proto_path=${PROTO_DIR} --cpp_out=${GEN} --grpc_out=${GEN}
          --plugin=protoc-gen-grpc=${GRPC_CPP_PLUGIN} ${PROTO_DIR}/engine.proto
  DEPENDS ${PROTO_DIR}/engine.proto)

add_library(orbit src/propagator.cpp)
target_include_directories(orbit PUBLIC src)

add_executable(engine_server src/server.cpp ${GEN}/engine.pb.cc ${GEN}/engine.grpc.pb.cc)
target_include_directories(engine_server PRIVATE ${GEN})
target_link_libraries(engine_server orbit PkgConfig::GRPCPP PkgConfig::PROTOBUF)

enable_testing()
find_package(GTest REQUIRED)
add_executable(engine_tests tests/test_propagator.cpp)
target_link_libraries(engine_tests orbit GTest::gtest_main)
add_test(NAME engine_tests COMMAND engine_tests)
