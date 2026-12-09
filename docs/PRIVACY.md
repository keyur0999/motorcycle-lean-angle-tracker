# Privacy & Data Retention Policy - APEX RIDE

## 1. Core Principles
- **100% Offline-First:** APEX RIDE has no user accounts, no login screens, no cloud synchronization, and no analytics or advertising SDKs.
- **Local Storage Only:** All ride statistics, GPS coordinates, and sensor samples are saved exclusively to the device's private SQLite database via Room.
- **No Third-Party Transmission:** No data is transmitted across the internet.

## 2. Location Data Usage
- Location data is collected exclusively when the user explicitly taps "Start Ride".
- Location data is used strictly to calculate trip speed, elapsed distance, and trajectory.
- When the ride is stopped or paused, location updates are paused or detached.

## 3. Summary Sharing
- The share function generates an image or text summary containing:
  - Ride Title
  - Date & Time
  - Total Duration
  - Distance Traveled
  - Top Speed & Average Speed
  - Max Left & Right Lean Angles (with experimental disclaimer)
- **Precise GPS coordinates, start/end addresses, and full route maps are omitted by default** to safeguard user privacy.

## 4. User Data Control
- Users can delete any individual ride and all its associated samples directly from the Ride Detail screen.
- Users can delete all saved rides and wipe local preferences at any time in Settings ("Delete All Ride Data").
- Uninstalling the app permanently purges all stored databases and preferences.
