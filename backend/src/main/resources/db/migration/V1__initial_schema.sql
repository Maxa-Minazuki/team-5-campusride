-- CampusRide initial schema.
-- Business invariants are duplicated as CHECK / UNIQUE constraints so that the
-- database stays consistent even if application code has a bug.

CREATE EXTENSION IF NOT EXISTS postgis;

CREATE TABLE faculties (
    id       BIGSERIAL PRIMARY KEY,
    code     VARCHAR(32)  NOT NULL UNIQUE,
    name_kk  VARCHAR(150) NOT NULL,
    name_ru  VARCHAR(150) NOT NULL
);

CREATE TABLE users (
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    full_name     VARCHAR(120) NOT NULL,
    phone         VARCHAR(20),
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('PASSENGER', 'DRIVER', 'ADMIN')),
    faculty_id    BIGINT REFERENCES faculties (id),
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE vehicles (
    id           BIGSERIAL PRIMARY KEY,
    owner_id     BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    make         VARCHAR(50) NOT NULL,
    model        VARCHAR(50) NOT NULL,
    color        VARCHAR(30) NOT NULL,
    plate_number VARCHAR(15) NOT NULL UNIQUE,
    seats        SMALLINT    NOT NULL CHECK (seats BETWEEN 1 AND 8),
    active       BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_vehicles_owner ON vehicles (owner_id);

CREATE TABLE trips (
    id                  BIGSERIAL PRIMARY KEY,
    driver_id           BIGINT           NOT NULL REFERENCES users (id),
    vehicle_id          BIGINT           NOT NULL REFERENCES vehicles (id),
    origin_address      VARCHAR(255)     NOT NULL,
    origin_lat          DOUBLE PRECISION NOT NULL CHECK (origin_lat BETWEEN -90 AND 90),
    origin_lng          DOUBLE PRECISION NOT NULL CHECK (origin_lng BETWEEN -180 AND 180),
    destination_address VARCHAR(255)     NOT NULL,
    destination_lat     DOUBLE PRECISION NOT NULL CHECK (destination_lat BETWEEN -90 AND 90),
    destination_lng     DOUBLE PRECISION NOT NULL CHECK (destination_lng BETWEEN -180 AND 180),
    departure_time      TIMESTAMPTZ      NOT NULL,
    total_seats         SMALLINT         NOT NULL CHECK (total_seats BETWEEN 1 AND 8),
    available_seats     SMALLINT         NOT NULL,
    price_per_seat      INTEGER          NOT NULL CHECK (price_per_seat BETWEEN 0 AND 100000),
    notes               VARCHAR(500),
    status              VARCHAR(20)      NOT NULL
        CHECK (status IN ('OPEN', 'FULL', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
    created_at          TIMESTAMPTZ      NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ      NOT NULL DEFAULT now(),
    origin_point        GEOGRAPHY(POINT, 4326)
        GENERATED ALWAYS AS (ST_SetSRID(ST_MakePoint(origin_lng, origin_lat), 4326)::geography) STORED,
    destination_point   GEOGRAPHY(POINT, 4326)
        GENERATED ALWAYS AS (ST_SetSRID(ST_MakePoint(destination_lng, destination_lat), 4326)::geography) STORED,
    CONSTRAINT chk_trips_seats CHECK (available_seats BETWEEN 0 AND total_seats),
    CONSTRAINT chk_trips_full CHECK (status <> 'FULL' OR available_seats = 0)
);
CREATE INDEX idx_trips_status_departure ON trips (status, departure_time);
CREATE INDEX idx_trips_driver ON trips (driver_id);
CREATE INDEX idx_trips_origin_point ON trips USING GIST (origin_point);
CREATE INDEX idx_trips_destination_point ON trips USING GIST (destination_point);

-- Booking is the association entity of the many-to-many relation between users (passengers) and trips.
CREATE TABLE bookings (
    id           BIGSERIAL PRIMARY KEY,
    trip_id      BIGINT      NOT NULL REFERENCES trips (id),
    passenger_id BIGINT      NOT NULL REFERENCES users (id),
    seats        SMALLINT    NOT NULL CHECK (seats BETWEEN 1 AND 8),
    status       VARCHAR(20) NOT NULL CHECK (status IN ('PENDING', 'CONFIRMED', 'REJECTED', 'CANCELLED')),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_bookings_trip ON bookings (trip_id);
CREATE INDEX idx_bookings_passenger ON bookings (passenger_id);
-- A passenger can hold at most one active booking per trip.
CREATE UNIQUE INDEX uq_bookings_active_per_passenger
    ON bookings (trip_id, passenger_id) WHERE status IN ('PENDING', 'CONFIRMED');

CREATE TABLE chat_messages (
    id         BIGSERIAL PRIMARY KEY,
    trip_id    BIGINT        NOT NULL REFERENCES trips (id),
    sender_id  BIGINT REFERENCES users (id),
    content    VARCHAR(1000) NOT NULL,
    system     BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT chk_chat_sender CHECK (system OR sender_id IS NOT NULL)
);
CREATE INDEX idx_chat_messages_trip ON chat_messages (trip_id, created_at);

CREATE TABLE ratings (
    id         BIGSERIAL PRIMARY KEY,
    trip_id    BIGINT      NOT NULL REFERENCES trips (id),
    rater_id   BIGINT      NOT NULL REFERENCES users (id),
    ratee_id   BIGINT      NOT NULL REFERENCES users (id),
    score      SMALLINT    NOT NULL CHECK (score BETWEEN 1 AND 5),
    comment    VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_ratings_once UNIQUE (trip_id, rater_id, ratee_id),
    CONSTRAINT chk_ratings_not_self CHECK (rater_id <> ratee_id)
);
CREATE INDEX idx_ratings_ratee ON ratings (ratee_id);

CREATE TABLE notifications (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    type       VARCHAR(40)  NOT NULL,
    trip_id    BIGINT REFERENCES trips (id),
    actor_name VARCHAR(120),
    is_read    BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_notifications_user ON notifications (user_id, is_read, created_at DESC);
