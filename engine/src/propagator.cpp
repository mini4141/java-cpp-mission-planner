// REQ-001 REQ-002: orbit propagation and visibility windows served over gRPC.
#include "propagator.h"

#include <algorithm>
#include <cmath>

namespace mp {
namespace {

constexpr double kPi = 3.14159265358979323846;
constexpr double kStepS = 10.0; // coarse scan step; window edges are refined by bisection

double rad(double deg) { return deg * kPi / 180.0; }
double deg(double r) { return r * 180.0 / kPi; }
double norm(const Vec3 &v) { return std::sqrt(v.x * v.x + v.y * v.y + v.z * v.z); }

Vec3 target_eci(double lat_deg, double lon_deg, double t_s) {
  const double lat = rad(lat_deg);
  const double lon = rad(lon_deg) + kEarthRate * t_s;
  return {kEarthRadius * std::cos(lat) * std::cos(lon), kEarthRadius * std::cos(lat) * std::sin(lon),
          kEarthRadius * std::sin(lat)};
}

} // namespace

double period_s(const Orbit &orbit) {
  const double a = kEarthRadius + orbit.altitude_km;
  return 2.0 * kPi * std::sqrt(a * a * a / kMu);
}

Vec3 satellite_eci(const Orbit &orbit, double t_s) {
  const double a = kEarthRadius + orbit.altitude_km;
  const double n = std::sqrt(kMu / (a * a * a));
  const double u = rad(orbit.phase0_deg) + n * t_s;
  const double inc = rad(orbit.inclination_deg);
  const double raan = rad(orbit.raan_deg);
  // orbital plane -> tilt by inclination about x -> rotate by RAAN about z
  const double px = a * std::cos(u);
  const double py = a * std::sin(u) * std::cos(inc);
  const double pz = a * std::sin(u) * std::sin(inc);
  return {px * std::cos(raan) - py * std::sin(raan), px * std::sin(raan) + py * std::cos(raan), pz};
}

GeoPoint subpoint(const Orbit &orbit, double t_s) {
  const Vec3 s = satellite_eci(orbit, t_s);
  const double th = kEarthRate * t_s; // ECI -> Earth-fixed
  const double x = s.x * std::cos(th) + s.y * std::sin(th);
  const double y = -s.x * std::sin(th) + s.y * std::cos(th);
  double lon = deg(std::atan2(y, x));
  return {deg(std::asin(s.z / norm(s))), lon};
}

double elevation_deg(const Orbit &orbit, double lat_deg, double lon_deg, double t_s) {
  const Vec3 s = satellite_eci(orbit, t_s);
  const Vec3 g = target_eci(lat_deg, lon_deg, t_s);
  const Vec3 d{s.x - g.x, s.y - g.y, s.z - g.z};
  const double up = (d.x * g.x + d.y * g.y + d.z * g.z) / kEarthRadius;
  return deg(std::asin(up / norm(d)));
}

std::vector<Window> find_windows(const Orbit &orbit, double lat_deg, double lon_deg, int64_t from_epoch_s,
                                 int64_t to_epoch_s, double min_elevation_deg) {
  auto el = [&](double t) { return elevation_deg(orbit, lat_deg, lon_deg, t) - min_elevation_deg; };
  // bisection between a point below and a point above the threshold
  auto crossing = [&](double lo, double hi) {
    const bool lo_visible = el(lo) >= 0.0;
    for (int i = 0; i < 12; ++i) {
      const double mid = 0.5 * (lo + hi);
      ((el(mid) >= 0.0) == lo_visible ? lo : hi) = mid;
    }
    return 0.5 * (lo + hi);
  };

  std::vector<Window> windows;
  const double t0 = static_cast<double>(from_epoch_s - kEpoch);
  const double t1 = static_cast<double>(to_epoch_s - kEpoch);
  bool visible = el(t0) >= 0.0;
  double start = t0, peak = visible ? el(t0) + min_elevation_deg : 0.0;
  auto close = [&](double end) {
    // round inwards so the integer window is always fully visible
    windows.push_back({kEpoch + static_cast<int64_t>(std::ceil(start)), kEpoch + static_cast<int64_t>(std::floor(end)), peak});
  };
  for (double t = t0 + kStepS; t <= t1 + kStepS; t += kStepS) {
    const double tc = std::min(t, t1);
    const bool now = el(tc) >= 0.0;
    if (now && !visible) {
      start = crossing(tc - kStepS, tc);
      peak = 0.0;
    } else if (!now && visible) {
      close(crossing(tc - kStepS, tc));
    }
    if (now) peak = std::max(peak, el(tc) + min_elevation_deg);
    visible = now;
    if (tc >= t1) break;
  }
  if (visible) close(t1);
  windows.erase(std::remove_if(windows.begin(), windows.end(),
                               [](const Window &w) { return w.end_epoch_s <= w.start_epoch_s; }),
                windows.end());
  return windows;
}

std::vector<TrackSample> ground_track(const Orbit &orbit, int64_t from_epoch_s, int64_t to_epoch_s,
                                      int64_t step_s) {
  std::vector<TrackSample> track;
  for (int64_t t = from_epoch_s; t <= to_epoch_s; t += std::max<int64_t>(step_s, 1)) {
    track.push_back({t, subpoint(orbit, static_cast<double>(t - kEpoch))});
  }
  return track;
}

} // namespace mp
