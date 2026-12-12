# Build context is the repository root (the engine needs ../proto).
FROM ubuntu:24.04 AS build
RUN apt-get update && apt-get install -y --no-install-recommends \
      build-essential cmake pkg-config protobuf-compiler protobuf-compiler-grpc \
      libgrpc++-dev libprotobuf-dev libgtest-dev \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /src
COPY proto proto
COPY engine engine
RUN cmake -S engine -B build -DCMAKE_BUILD_TYPE=Release && cmake --build build -j"$(nproc)"

FROM build AS test
RUN mkdir -p /out && ./build/engine_tests --gtest_output=xml:/out/gtest.xml | tee /out/gtest.txt

FROM scratch AS test-report
COPY --from=test /out/ /

FROM ubuntu:24.04 AS runtime
RUN apt-get update && apt-get install -y --no-install-recommends libgrpc++1.51t64 libprotobuf32t64 \
    && rm -rf /var/lib/apt/lists/*
COPY --from=build /src/build/engine_server /usr/local/bin/engine_server
EXPOSE 50051
CMD ["engine_server"]
