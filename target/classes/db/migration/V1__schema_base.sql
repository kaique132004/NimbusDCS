-- DCS TCC — Schema Base
-- V1: Tabelas principais

CREATE TABLE IF NOT EXISTS flights (
    flight_number   VARCHAR(10)  PRIMARY KEY,
    airline         VARCHAR(10)  NOT NULL,
    origin          CHAR(3)      NOT NULL,
    destination     CHAR(3)      NOT NULL,
    scheduled_dep   TIMESTAMP    NOT NULL,
    actual_dep      TIMESTAMP,
    gate            VARCHAR(10),
    aircraft        VARCHAR(20),
    total_seats     INTEGER      NOT NULL,
    status          VARCHAR(30)  NOT NULL DEFAULT 'SCHEDULED',
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS passengers (
    id                   VARCHAR(20)  PRIMARY KEY,
    last_name            VARCHAR(100) NOT NULL,
    first_name           VARCHAR(100) NOT NULL,
    document_number      VARCHAR(50)  NOT NULL,
    document_type        VARCHAR(20)  NOT NULL,
    nationality          VARCHAR(5)   NOT NULL DEFAULT 'BR',
    date_of_birth        DATE,
    pnr                  CHAR(6)      NOT NULL,
    ticket_number        VARCHAR(25),
    frequent_flyer_no    VARCHAR(30),
    -- ANAC Res. 280 — PRM
    is_prm               BOOLEAN      NOT NULL DEFAULT FALSE,
    prm_type             VARCHAR(50),
    prm_notes            TEXT,
    -- ANAC Res. 400 — dados adicionais
    infant_lap           BOOLEAN      NOT NULL DEFAULT FALSE,
    email                VARCHAR(150),
    phone                VARCHAR(30),
    created_at           TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS seats (
    flight_number   VARCHAR(10)  NOT NULL REFERENCES flights(flight_number),
    seat_number     VARCHAR(5)   NOT NULL,
    seat_class      VARCHAR(20)  NOT NULL,
    passenger_id    VARCHAR(20)  REFERENCES passengers(id),
    is_boarded      BOOLEAN      NOT NULL DEFAULT FALSE,
    PRIMARY KEY (flight_number, seat_number)
);

CREATE TABLE IF NOT EXISTS boarding_passes (
    id               SERIAL       PRIMARY KEY,
    passenger_id     VARCHAR(20)  NOT NULL REFERENCES passengers(id),
    passenger_name   VARCHAR(200) NOT NULL,
    flight_number    VARCHAR(10)  NOT NULL REFERENCES flights(flight_number),
    origin           CHAR(3)      NOT NULL,
    destination      CHAR(3)      NOT NULL,
    departure        TIMESTAMP    NOT NULL,
    gate             VARCHAR(10),
    seat             VARCHAR(5)   NOT NULL,
    seat_class       VARCHAR(20)  NOT NULL,
    sequence_number  VARCHAR(10)  NOT NULL,
    pnr              VARCHAR(10)  NOT NULL,
    is_boarded       BOOLEAN      NOT NULL DEFAULT FALSE,
    boarded_at       TIMESTAMP,
    created_at       TIMESTAMP    NOT NULL DEFAULT NOW(),
    UNIQUE (flight_number, passenger_id)
);

CREATE TABLE IF NOT EXISTS baggage (
    tag_number      VARCHAR(25)  PRIMARY KEY,
    passenger_id    VARCHAR(20)  NOT NULL REFERENCES passengers(id),
    flight_number   VARCHAR(10)  NOT NULL REFERENCES flights(flight_number),
    weight_kg       NUMERIC(6,2) NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'CHECKED_IN',
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW()
);
