-- DCS TCC — V5: Configuração de Aeronaves e Regras de Negócio de Companhias Aéreas
-- ANAC Res. 400/2016 | IATA AHM 562 | RBAC 121

-- ── Configuração física de aeronaves ─────────────────────────────────────────
CREATE TABLE IF NOT EXISTS aircraft_config (
    iata_type           VARCHAR(10)  PRIMARY KEY,
    display_name        VARCHAR(80)  NOT NULL,
    column_layout       VARCHAR(20)  NOT NULL, -- ex: "3,3" ou "2,2" ou "3,4,3"
    physical_rows       INT          NOT NULL,
    exit_rows           VARCHAR(50)  NOT NULL, -- ex: "1,14,24,30"
    physical_capacity   INT          NOT NULL
);

-- ── Regras de negócio de companhias aéreas por tipo de aeronave ───────────────
CREATE TABLE IF NOT EXISTS airline_business_rules (
    id                          SERIAL       PRIMARY KEY,
    airline_code                VARCHAR(5)   NOT NULL,
    airline_name                VARCHAR(100) NOT NULL,
    iata_numeric_prefix         VARCHAR(3)   NOT NULL DEFAULT '000',  -- Res. 740 bag tag
    aircraft_type               VARCHAR(10)  NOT NULL,
    max_passengers              INT          NOT NULL,  -- LIMITE OPERACIONAL DA CIA
    first_class_rows            INT          NOT NULL DEFAULT 0,
    business_class_rows         INT          NOT NULL DEFAULT 3,
    hand_luggage_max_kg         DECIMAL(5,1) NOT NULL DEFAULT 10.0,
    hand_luggage_max_linear_cm  INT          NOT NULL DEFAULT 115,
    min_umnr_age                INT          NOT NULL DEFAULT 5,
    max_umnr_age                INT          NOT NULL DEFAULT 14,
    checkin_deadline_domestic   INT          NOT NULL DEFAULT 30,  -- minutos antes decolagem
    checkin_deadline_intl       INT          NOT NULL DEFAULT 60,
    boarding_deadline_min       INT          NOT NULL DEFAULT 15,
    UNIQUE (airline_code, aircraft_type)
);

-- ── Franquias de bagagem por classe ──────────────────────────────────────────
CREATE TABLE IF NOT EXISTS baggage_allowance (
    id                        SERIAL      PRIMARY KEY,
    airline_business_rules_id INT         NOT NULL REFERENCES airline_business_rules(id),
    seat_class                VARCHAR(10) NOT NULL CHECK (seat_class IN ('FIRST','BUSINESS','ECONOMY')),
    free_pieces               INT         NOT NULL DEFAULT 1,
    max_weight_kg_per_piece   DECIMAL(5,1) NOT NULL,
    max_linear_cm_per_piece   INT         NOT NULL DEFAULT 158,
    extra_piece_fee_brl       DECIMAL(8,2) NOT NULL DEFAULT 0.00,
    overweight_fee_per_kg_brl DECIMAL(8,2) NOT NULL DEFAULT 0.00
);

-- ── Grupos de embarque ────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS boarding_group_config (
    id                        SERIAL      PRIMARY KEY,
    airline_business_rules_id INT         NOT NULL REFERENCES airline_business_rules(id),
    priority                  INT         NOT NULL, -- 0 = pré-embarque
    group_code                VARCHAR(10) NOT NULL,
    group_name                VARCHAR(60) NOT NULL,
    group_description         VARCHAR(200)
);

-- ── UMNR (Menor Desacompanhado) ───────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS umnr_records (
    id                          SERIAL      PRIMARY KEY,
    passenger_id                VARCHAR(20) NOT NULL REFERENCES passengers(id),
    date_of_birth               DATE        NOT NULL,
    guardian_name_origin        VARCHAR(100) NOT NULL,
    guardian_phone_origin       VARCHAR(30) NOT NULL,
    guardian_relation_origin    VARCHAR(30),
    guardian_name_destination   VARCHAR(100) NOT NULL,
    guardian_phone_destination  VARCHAR(30) NOT NULL,
    guardian_relation_dest      VARCHAR(30),
    has_connecting_flight       BOOLEAN     NOT NULL DEFAULT FALSE,
    notes                       TEXT,
    registered_at               TIMESTAMP   NOT NULL DEFAULT NOW()
);

-- ── Dados de demonstração — aeronaves ──────────────────────────────────────────
INSERT INTO aircraft_config VALUES
  ('319', 'Airbus A319',       '3,3', 24, '1,11,24',       144),
  ('320', 'Airbus A320-200',   '3,3', 30, '1,14,24,30',    180),
  ('321', 'Airbus A321',       '3,3', 35, '1,16,26,35',    210),
  ('73H', 'Boeing 737-800',    '3,3', 32, '1,13,22,32',    192),
  ('E75', 'Embraer E175',      '2,2', 22, '1,11,22',        88),
  ('E90', 'Embraer E190',      '2,2', 28, '1,14,28',       112),
  ('E95', 'Embraer E195',      '2,2', 30, '1,15,30',       120)
ON CONFLICT DO NOTHING;

-- ── Dados de demonstração — regras de CIA (genérico, sem branding específico) ─
-- Operador DCS em A320 (limite 150 de 180 físicos)
INSERT INTO airline_business_rules
  (airline_code, airline_name, iata_numeric_prefix, aircraft_type, max_passengers,
   first_class_rows, business_class_rows)
VALUES
  ('DCS', 'DCS Demo Airline', '001', '320', 150, 2, 4),
  ('DCS', 'DCS Demo Airline', '001', '73H', 140, 0, 4),
  ('DCS', 'DCS Demo Airline', '001', 'E95', 118, 0, 3),
  -- Exemplo de limite restritivo: CIA "XX" em B737 com apenas 79 pax
  ('XX',  'Example Regional', '002', '73H',  79, 0, 2)
ON CONFLICT DO NOTHING;
