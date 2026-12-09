# Testing Plan - APEX RIDE

## 1. Automated Unit Tests (`src/test`)
1. **Distance Calculation:**
   - Synthetic GPS coordinate pairs (Haversine formula accuracy).
   - Duplicate sample rejection (same coordinates or timestamps).
   - Accuracy filtering: discard samples with `accuracy > 25.0 meters`.
   - Speed jump rejection: discard impossible jumps where `distance / dt > 70 m/s` (252 km/h).
2. **Speed & Metrics:**
   - Top speed detection with spike filtering.
   - Average speed calculation: `totalDistance / movingDuration`.
   - Speed conversions: SI (m/s) to km/h and mph.
   - Distance conversions: SI (meters) to km and miles.
3. **Ride State Machine:**
   - Transitions: Idle -> Recording -> Paused -> Recording -> Completed.
   - Guard against invalid transitions (e.g. Pause while Idle).
   - Timestamp-based duration calculation excluding paused segments.
4. **Lean Estimator Gating:**
   - Quality states returned as `UNAVAILABLE` when GPS speed is missing or stale.
   - Synthetic yaw-rate and speed cornering scenarios.
5. **Room Database & Repositories:**
   - Cascade deletion: deleting a ride removes all associated samples.
   - Idempotent ride completion.

## 2. Manual & Device Test Checklist
- [ ] Clean install on physical Android device running Android 10+.
- [ ] Notification permission prompt on Android 13+.
- [ ] Fine & Coarse Location permission rationale dialogs.
- [ ] Parked calibration flow with orientation vector graphic.
- [ ] Start ride -> Screen off -> Ride in background for 5 minutes -> Status notification visible.
- [ ] Pause ride -> verify duration freezes.
- [ ] End ride -> confirm dialog -> ride appears in History.
- [ ] Review Ride Detail -> Speed chart and Lean chart render.
- [ ] Share ride summary card -> verify no GPS coordinates are exported.
- [ ] Delete ride -> verify removal from list.
- [ ] Settings: Switch between km/h and mph -> verify instantaneous conversion on all screens.
