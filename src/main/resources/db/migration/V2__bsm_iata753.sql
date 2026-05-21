-- DCS TCC — BSM e IATA Resolution 753
-- V2: Rastreamento de bagagem e mensagens BSM/BPM

-- Mensagens BSM (Baggage Source Message) — IATA Res. 740/753
CREATE TABLE IF NOT EXISTS bsm_messages (
    id              SERIAL       PRIMARY KEY,
    tag_number      VARCHAR(25)  NOT NULL REFERENCES baggage(tag_number),
    message_type    VARCHAR(10)  NOT NULL,  -- BSM, BPM, BUM, BNS
    version         INTEGER      NOT NULL DEFAULT 1,
    airline         VARCHAR(10),
    flight_number   VARCHAR(10),
    departure_date  DATE,
    origin          CHAR(3),
    destination     CHAR(3),
    passenger_name  VARCHAR(200),
    pnr             VARCHAR(10),
    seat            VARCHAR(5),
    seat_class      CHAR(1),
    sequence_number VARCHAR(10),
    -- Dados específicos BPM
    bpm_reason      VARCHAR(50),  -- THEFT, DAMAGE, MISSING, FOUND
    bpm_location    VARCHAR(100),
    -- Conteúdo raw da mensagem no formato IATA Type-B
    raw_message     TEXT         NOT NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- Pontos de scan IATA Resolution 753 (4 pontos obrigatórios)
CREATE TABLE IF NOT EXISTS baggage_scan_events (
    id              SERIAL       PRIMARY KEY,
    tag_number      VARCHAR(25)  NOT NULL REFERENCES baggage(tag_number),
    -- Pontos conforme IATA Res. 753
    event_type      VARCHAR(40)  NOT NULL,
    -- CHECK_IN_ACCEPTANCE | LOADED_TO_AIRCRAFT | TRANSFER_DELIVERY | FINAL_DELIVERY
    location        VARCHAR(100) NOT NULL,
    flight_number   VARCHAR(10),
    operator_id     VARCHAR(50),
    operator_name   VARCHAR(100),
    device_id       VARCHAR(50),
    latitude        NUMERIC(10,7),
    longitude       NUMERIC(10,7),
    scanned_at      TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- Log de erros de BSM (parse failures, validation errors)
CREATE TABLE IF NOT EXISTS bsm_error_log (
    id              SERIAL       PRIMARY KEY,
    raw_input       TEXT         NOT NULL,
    error_type      VARCHAR(50),
    error_detail    TEXT,
    logged_at       TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_bsm_tag       ON bsm_messages(tag_number);
CREATE INDEX IF NOT EXISTS idx_bsm_flight    ON bsm_messages(flight_number);
CREATE INDEX IF NOT EXISTS idx_scan_tag      ON baggage_scan_events(tag_number);
CREATE INDEX IF NOT EXISTS idx_scan_type     ON baggage_scan_events(event_type);
