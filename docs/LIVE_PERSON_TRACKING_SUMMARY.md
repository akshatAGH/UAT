# Live Person Tracking Feature - Implementation Summary

## Overview

Implemented a comprehensive live person tracking feature based on Attendance with location logging at 1-minute intervals
and automatic cleanup after 7 days.

## Implementation Date

January 21, 2026

## Components Created

### 1. Entity Layer

#### AttendanceLocationLog Entity

**Path:** `src/main/java/com/upheadmanagment/millmitra/entity/features/broker_app/attendance/AttendanceLocationLog.java`

**Features:**

- Stores location tracking logs with GPS coordinates
- Linked to user and attendance records
- Includes additional metadata: accuracy, speed, altitude
- Indexed for optimal query performance
- Automatic timestamp logging

**Fields:**

- `userId` - User being tracked
- `attendanceId` - Reference to attendance record
- `latitude` & `longitude` - GPS coordinates
- `locationAddress` - Human-readable address
- `loggedAt` - Timestamp of the log
- `accuracy`, `speed`, `altitude` - Additional GPS metadata

#### Updated Attendance Entity

**Path:** `src/main/java/com/upheadmanagment/millmitra/entity/features/broker_app/attendance/Attendance.java`

**Added Fields:**

- `latitude` - Check-in/out location latitude
- `longitude` - Check-in/out location longitude

### 2. Repository Layer

#### AttendanceLocationLogRepo

**Path:**
`src/main/java/com/upheadmanagment/millmitra/repository/features/broker_app/goal_planning/AttendanceLocationLogRepo.java`

**Key Methods:**

- `findByUserIdAndTimeRange()` - Get location history for a user
- `findByAttendanceId()` - Get all locations for an attendance record
- `findLatestByUserId()` - Get the most recent location for a user
- `findLatestLocationsByUserIds()` - Get latest locations for multiple users (for live tracking dashboard)
- `deleteLogsOlderThan()` - Cleanup method for scheduled deletion
- `countByUserIdAndTimeRange()` - Count logs within a time period

### 3. DTO Layer

#### Request DTOs

**LocationLogRequest**
**Path:**
`src/main/java/com/upheadmanagment/millmitra/dto/features/broker_app/request/attendance/LocationLogRequest.java`

Fields for logging location every minute:

- `attendanceId` (optional)
- `latitude` & `longitude` (required)
- `locationAddress`
- `accuracy`, `speed`, `altitude`

**Updated CheckInRequest**
**Path:** `src/main/java/com/upheadmanagment/millmitra/dto/features/broker_app/request/attendance/CheckInRequest.java`

Added fields:

- `latitude`
- `longitude`

#### Response DTOs

**LocationLogResponse**
**Path:**
`src/main/java/com/upheadmanagment/millmitra/dto/features/broker_app/response/attendance/LocationLogResponse.java`

Complete location log information with user details.

**LiveLocationResponse**
**Path:**
`src/main/java/com/upheadmanagment/millmitra/dto/features/broker_app/response/attendance/LiveLocationResponse.java`

Optimized for live tracking dashboard:

- User information (name, phone, role)
- Current location and timestamp
- Attendance status
- GPS metadata

**Updated AttendanceResponse**
**Path:**
`src/main/java/com/upheadmanagment/millmitra/dto/features/broker_app/response/attendance/AttendanceResponse.java`

Added fields:

- `latitude`
- `longitude`

### 4. Service Layer

#### AttendanceLocationService

**Path:**
`src/main/java/com/upheadmanagment/millmitra/service/features/broker_app/attendance/AttendanceLocationService.java`

**Key Features:**

1. **Location Logging**
    - `logLocation()` - Called every 1 minute from mobile app
    - Automatically captures userId and timestamp
    - Links to attendance record if provided

2. **Location History**
    - `getLocationHistory()` - Get historical location data
    - Supports date range filtering
    - Paginated results
    - Role-based access control (users see own data, admins/sales heads see all)

3. **Live Tracking**
    - `getLiveLocations()` - Get current locations for specific users
    - Returns locations updated within last 5 minutes
    - Includes user and attendance information
    - For real-time tracking dashboards

4. **Mill-Level Tracking**
    - `getLiveLocationsForMill()` - Track all active users in a mill
    - Filtered by mill assignment
    - Shows currently active users only

5. **Attendance-Linked Logs**
    - `getLocationsByAttendance()` - Get all locations for a specific attendance record
    - Useful for reviewing an employee's route during the day

6. **Automated Cleanup**
    - `cleanupOldLocationLogs()` - Scheduled task running daily at 2 AM
    - Automatically deletes logs older than 7 days
    - Uses soft delete (sets deleted flag)
    - Logs deletion count for auditing

### 5. Controller Layer

#### AttendanceLocationController

**Path:**
`src/main/java/com/upheadmanagment/millmitra/controllers/features/broker_app/attendance/AttendanceLocationController.java`

**Endpoints:**

1. **POST** `/api/v1/feature/attendance/location/log`
    - Log location (called every 1 minute from mobile)
    - Authenticated user only
    - Request body: `LocationLogRequest`

2. **GET** `/api/v1/feature/attendance/location/history`
    - Get location history
    - Query params: `userId`, `startTime`, `endTime`, `page`, `size`
    - Role-based filtering

3. **POST** `/api/v1/feature/attendance/location/live`
    - Get live locations for specific users
    - Request body: List of user IDs
    - Admin/Sales Head only

4. **GET** `/api/v1/feature/attendance/location/live/mill/{millId}`
    - Get live locations for all active users in a mill
    - Path param: `millId`
    - Admin/Sales Head only

5. **GET** `/api/v1/feature/attendance/location/by-attendance/{attendanceId}`
    - Get all locations for a specific attendance record
    - Path param: `attendanceId`
    - Query params: `page`, `size`

## Mobile App Integration

### Location Tracking Flow

1. **On Check-In:**
    - User submits attendance with current location (latitude, longitude)
    - Location is saved in Attendance record

2. **Continuous Tracking:**
    - Mobile app sends location update every 1 minute
    - Endpoint: `POST /api/v1/feature/attendance/location/log`
    - Request includes GPS coordinates and optional metadata
    - Links location to today's attendance record

3. **On Check-Out:**
    - User submits check-out
    - Final location is updated in Attendance record

### Sample Mobile Request (Every 1 Minute)

```json
{
  "attendanceId": 123,
  "latitude": 23.0225,
  "longitude": 72.5714,
  "locationAddress": "Ahmedabad, Gujarat, India",
  "accuracy": 10.5,
  "speed": 5.2,
  "altitude": 53.0
}
```

## Security & Access Control

### Role-Based Permissions

1. **Regular Users:**
    - Can log their own location
    - Can view their own location history
    - Cannot view others' locations

2. **Sales Head:**
    - Can view all locations for users in their assigned mills
    - Can track live locations
    - Can view historical data for their team

3. **Admin:**
    - Full access to all location data
    - Can view any user's location history
    - Can track all users across all mills

## Database Considerations

### Table: `attendance_location_log`

**Indexes:**

- `idx_user_id` - For user-specific queries
- `idx_attendance_id` - For attendance-linked queries
- `idx_logged_at` - For time-based queries and cleanup
- `idx_user_logged_at` - Composite index for efficient user history queries

**Estimated Storage:**

- Per log entry: ~200 bytes
- Per user per day (1440 logs): ~280 KB
- 100 users for 7 days: ~196 MB
- Automatic cleanup ensures storage doesn't grow indefinitely

### Migration Required

A database migration will be needed to create the `attendance_location_log` table and add latitude/longitude columns to
the `attendance` table.

**SQL Migration (Example):**

```sql
-- Add columns to attendance table
ALTER TABLE attendance
    ADD COLUMN latitude  DOUBLE,
    ADD COLUMN longitude DOUBLE;

-- Create attendance_location_log table
CREATE TABLE attendance_location_log
(
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id             BIGINT   NOT NULL,
    attendance_id       BIGINT,
    latitude            DOUBLE   NOT NULL,
    longitude           DOUBLE   NOT NULL,
    location_address    TEXT,
    logged_at           DATETIME NOT NULL,
    accuracy            DOUBLE,
    speed               DOUBLE,
    altitude            DOUBLE,
    created_at          DATETIME,
    updated_at          DATETIME,
    created_by          BIGINT,
    updated_by          BIGINT,
    deleted             BOOLEAN DEFAULT FALSE,
    record_status       VARCHAR(20),
    associated_mill_ids JSON,
    INDEX idx_user_id (user_id),
    INDEX idx_attendance_id (attendance_id),
    INDEX idx_logged_at (logged_at),
    INDEX idx_user_logged_at (user_id, logged_at)
);
```

## Scheduled Tasks

### Cleanup Job

- **Schedule:** Daily at 2:00 AM (Asia/Kolkata timezone)
- **Cron Expression:** `0 0 2 * * ?`
- **Action:** Soft delete logs older than 7 days
- **Method:** `AttendanceLocationService.cleanupOldLocationLogs()`
- **Logging:** Records number of deleted entries

**Note:** Scheduling is already enabled in `MillMitraApplication` with `@EnableScheduling`

## Usage Examples

### Mobile App - Continuous Location Tracking

```java
// Called every 1 minute in background
function sendLocationUpdate() {
    const location = await getCurrentLocation();
    const request = {
            attendanceId:currentAttendanceId,
            latitude:location.latitude,
            longitude:location.longitude,
            locationAddress:location.address,
            accuracy:location.accuracy,
            speed:location.speed
    }

    fetch('/api/v1/feature/attendance/location/log', {
            method:'POST',
            headers:{
        'Authorization': `Bearer $ {
            token
        }`},
    body:
    JSON.stringify(request)
    });
}

// Start tracking when user checks in
setInterval(sendLocationUpdate, 60000); //
```

### Admin Dashboard - Live Tracking

```javascript
// Get live locations for all active users
function loadLiveTracking() {
    fetch('/api/v1/feature/attendance/location/live/mill/1', {
        headers: {'Authorization': `Bearer ${token}`}
    })
        .then(res => res.json())
        .then(data => {
            // data.data contains array of LiveLocationResponse
            displayOnMap(data.data);
        });
}

// Refresh every 30 seconds
setInterval(loadLiveTracking, 30000);
```

### View User's Route for a Day

```javascript
// Get all locations for a specific attendance record
function viewDayRoute(attendanceId) {
    fetch(`/api/v1/feature/attendance/location/by-attendance/${attendanceId}`, {
        headers: {'Authorization': `Bearer ${token}`}
    })
        .then(res => res.json())
        .then(data => {
            // data.data.responseList contains location history
            drawRouteOnMap(data.data.responseList);
        });
}
```

## Performance Considerations

1. **Batch Processing:** Consider batching location updates if network is unstable
2. **Caching:** Live location data can be cached for 30 seconds to reduce load
3. **Indexing:** Ensure indexes are created for optimal query performance
4. **Archival:** After soft delete, hard delete after additional 30 days if needed

## Testing Checklist

- [ ] Location logging works every 1 minute from mobile
- [ ] Check-in captures initial location
- [ ] Check-out captures final location
- [ ] Location history displays correctly
- [ ] Live tracking shows current positions
- [ ] Role-based access control works
- [ ] Scheduled cleanup runs successfully
- [ ] Logs older than 7 days are deleted
- [ ] Performance acceptable with 100+ concurrent users
- [ ] Database indexes improve query speed

## Future Enhancements

1. **Geofencing:** Alert when user enters/exits specific areas
2. **Route Optimization:** Suggest optimal routes based on historical data
3. **Offline Support:** Queue location updates when network is unavailable
4. **Distance Tracking:** Calculate distance traveled during attendance period
5. **Anomaly Detection:** Flag unusual location patterns
6. **Battery Optimization:** Adaptive tracking frequency based on movement

## Notes

- The feature uses soft delete (sets `deleted = true`) for data integrity
- Location data is automatically cleaned up after 7 days
- All timestamps use Asia/Kolkata timezone
- Mobile app should handle location permissions properly
- Consider battery impact of 1-minute interval tracking
- Ensure HTTPS is used for secure location transmission

## Support

For questions or issues related to this feature, contact the development team.
