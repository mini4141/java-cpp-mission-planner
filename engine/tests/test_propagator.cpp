#include <gtest/gtest.h>

#include <cmath>

#include "propagator.h"

namespace {

const mp::Orbit kOrbit;                                    // sample orbit, invented
constexpr int64_t kFrom = mp::kEpoch;                      // planning day starts at the epoch
constexpr int64_t kTo = mp::kEpoch + 24 * 3600;

TEST(Propagator, Req001_OrbitalPeriodMatchesKepler) {
  // 600 km circular orbit: about 96.7 minutes
  EXPECT_NEAR(mp::period_s(kOrbit) / 60.0, 96.7, 0.2);
}

TEST(Propagator, Req001_SatelliteSeesItsOwnSubpointStraightUp) {
  const mp::GeoPoint p = mp::subpoint(kOrbit, 1234.0);
  EXPECT_NEAR(mp::elevation_deg(kOrbit, p.lat_deg, p.lon_deg, 1234.0), 90.0, 0.01);
}

TEST(Propagator, Req001_KnownCaseWindowCount) {
  // Invented mid-latitude target, one day, 10 degree mask: regression value of the model.
  const auto windows = mp::find_windows(kOrbit, 48.0, 2.0, kFrom, kTo, 10.0);
  EXPECT_EQ(windows.size(), static_cast<size_t>(5));
}

TEST(Propagator, Req001_WindowsAreOrderedAndAboveTheMask) {
  const auto windows = mp::find_windows(kOrbit, 48.0, 2.0, kFrom, kTo, 10.0);
  int64_t previous_end = kFrom;
  for (const auto &w : windows) {
    EXPECT_GT(w.end_epoch_s, w.start_epoch_s);
    EXPECT_GE(w.start_epoch_s, previous_end);
    EXPECT_GE(mp::elevation_deg(kOrbit, 48.0, 2.0, 0.5 * (w.start_epoch_s + w.end_epoch_s) - mp::kEpoch), 10.0);
    previous_end = w.end_epoch_s;
  }
}

} // namespace
