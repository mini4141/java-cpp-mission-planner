CREATE TABLE target (
    id   BIGSERIAL PRIMARY KEY,
    name TEXT             NOT NULL,
    lat  DOUBLE PRECISION NOT NULL,
    lon  DOUBLE PRECISION NOT NULL
);

CREATE TABLE request (
    id         BIGSERIAL PRIMARY KEY,
    target_id  BIGINT  NOT NULL REFERENCES target (id),
    priority   INTEGER NOT NULL,
    duration_s INTEGER NOT NULL
);

CREATE TABLE plan_item (
    id         BIGSERIAL PRIMARY KEY,
    request_id BIGINT      NOT NULL REFERENCES request (id),
    start_time TIMESTAMPTZ NOT NULL,
    end_time   TIMESTAMPTZ NOT NULL
);
