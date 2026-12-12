#pragma once
#include <cstdint>
#include <vector>

// Simplified orbit model: circular Keplerian orbit, spherical Earth that rotates at a constant rate.
// Not a real ephemeris; the sample orbit is invented.
namespace mp {

constexpr double kMu = 398600.4418;         // km^3/s^2
constexpr double kEarthRadius = 6378.137;   // km
constexpr double kEarthRate = 7.2921159e-5; // rad/s
constexpr int64_t kEpoch = 1767225600;      // 2026-01-01T00:00:00Z, t = 0 of the model

struct Orbit {
  double altitude_km = 600.0;
  double inclination_deg = 97.8;
  double raan_deg = 40.0;
  double phase0_deg = 0.0; // argument of latitude at the epoch
};

struct Vec3 {
  double x, y, z;
};

struct GeoPoint {
  double lat_deg, lon_deg;
};

struct Window {
  int64_t start_epoch_s, end_epoch_s;
  double max_elevation_deg;
};

struct TrackSample {
  int64_t epoch_s;
  GeoPoint point;
};

double period_s(const Orbit &orbit);
Vec3 satellite_eci(const Orbit &orbit, double t_s); // t_s = seconds since kEpoch
GeoPoint subpoint(const Orbit &orbit, double t_s);
double elevation_deg(const Orbit &orbit, double lat_deg, double lon_deg, double t_s);

// Time windows in [from, to] (epoch seconds) where the target is above min_elevation_deg.
std::vector<Window> find_windows(const Orbit &orbit, double lat_deg, double lon_deg, int64_t from_epoch_s,
                                 int64_t to_epoch_s, double min_elevation_deg);

std::vector<TrackSample> ground_track(const Orbit &orbit, int64_t from_epoch_s, int64_t to_epoch_s,
                                      int64_t step_s);

} // namespace mp
