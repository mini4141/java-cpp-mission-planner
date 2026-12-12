// REQ-002: gRPC server with the single Visibility call.
#include <grpcpp/grpcpp.h>
#include <grpcpp/health_check_service_interface.h>

#include <cstdlib>
#include <iostream>
#include <memory>
#include <string>

#include "engine.grpc.pb.h"
#include "propagator.h"

namespace {

constexpr int64_t kMaxSpanS = 7 * 24 * 3600;

class EngineService final : public missionplanner::v1::Engine::Service {
 public:
  grpc::Status Visibility(grpc::ServerContext *, const missionplanner::v1::VisibilityRequest *req,
                          missionplanner::v1::VisibilityResponse *resp) override {
    if (req->to_epoch_s() <= req->from_epoch_s() || req->to_epoch_s() - req->from_epoch_s() > kMaxSpanS) {
      return {grpc::StatusCode::INVALID_ARGUMENT, "span must be between 1 s and 7 days"};
    }
    for (const auto &w : mp::find_windows(orbit_, req->lat_deg(), req->lon_deg(), req->from_epoch_s(),
                                          req->to_epoch_s(), req->min_elevation_deg())) {
      auto *out = resp->add_windows();
      out->set_start_epoch_s(w.start_epoch_s);
      out->set_end_epoch_s(w.end_epoch_s);
      out->set_max_elevation_deg(w.max_elevation_deg);
    }
    if (req->include_track()) {
      const int64_t step = req->track_step_s() > 0 ? req->track_step_s() : 60;
      for (const auto &s : mp::ground_track(orbit_, req->from_epoch_s(), req->to_epoch_s(), step)) {
        auto *out = resp->add_track();
        out->set_epoch_s(s.epoch_s);
        out->set_lat_deg(s.point.lat_deg);
        out->set_lon_deg(s.point.lon_deg);
      }
    }
    std::cout << "{\"level\":\"INFO\",\"service\":\"engine\",\"msg\":\"visibility\",\"lat\":" << req->lat_deg()
              << ",\"lon\":" << req->lon_deg() << ",\"windows\":" << resp->windows_size()
              << ",\"track_points\":" << resp->track_size() << "}" << std::endl;
    return grpc::Status::OK;
  }

 private:
  mp::Orbit orbit_;
};

} // namespace

int main() {
  const char *port = std::getenv("ENGINE_PORT");
  const std::string addr = std::string("0.0.0.0:") + (port ? port : "50051");
  EngineService service;
  grpc::EnableDefaultHealthCheckService(true);
  grpc::ServerBuilder builder;
  builder.AddListeningPort(addr, grpc::InsecureServerCredentials());
  builder.RegisterService(&service);
  std::unique_ptr<grpc::Server> server = builder.BuildAndStart();
  std::cout << "{\"level\":\"INFO\",\"service\":\"engine\",\"msg\":\"listening\",\"addr\":\"" << addr << "\"}" << std::endl;
  server->Wait();
  return 0;
}
