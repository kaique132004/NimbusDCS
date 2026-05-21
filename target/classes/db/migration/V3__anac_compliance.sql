-- DCS TCC — Conformidade ANAC
-- V3: Tabelas de regulamentação ANAC

-- Log de verificações de conformidade
CREATE TABLE IF NOT EXISTS compliance_log (
    id              SERIAL        PRIMARY KEY,
    rule_code       VARCHAR(50)   NOT NULL,  -- ex: RBAC121.307, RES400.ART11
    rule_reference  VARCHAR(200)  NOT NULL,  -- descrição da norma
    entity_type     VARCHAR(30)   NOT NULL,  -- FLIGHT | PASSENGER | BAGGAGE
    entity_id       VARCHAR(100)  NOT NULL,
    flight_number   VARCHAR(10),
    result          VARCHAR(10)   NOT NULL,  -- PASS | FAIL | WARNING
    detail          TEXT,
    checked_at      TIMESTAMP     NOT NULL DEFAULT NOW()
);

-- Declaração de Artigos Perigosos — ANAC IS-175 / IATA DGR
CREATE TABLE IF NOT EXISTS dangerous_goods (
    id              SERIAL        PRIMARY KEY,
    passenger_id    VARCHAR(20)   NOT NULL REFERENCES passengers(id),
    flight_number   VARCHAR(10)   NOT NULL REFERENCES flights(flight_number),
    declared        BOOLEAN       NOT NULL DEFAULT FALSE,
    iata_class      VARCHAR(10),   -- Classe IATA DGR (1 a 9)
    un_number       VARCHAR(10),   -- Número ONU
    proper_name     TEXT,
    quantity        VARCHAR(50),
    packaging_group VARCHAR(5),    -- I, II, III
    approved        BOOLEAN,
    approved_by     VARCHAR(100),
    declared_at     TIMESTAMP     NOT NULL DEFAULT NOW()
);

-- Gerenciamento de Overbooking — ANAC Resolução 400, Art. 27-30
CREATE TABLE IF NOT EXISTS overbooking_events (
    id              SERIAL        PRIMARY KEY,
    flight_number   VARCHAR(10)   NOT NULL REFERENCES flights(flight_number),
    passenger_id    VARCHAR(20)   NOT NULL REFERENCES passengers(id),
    -- Resolução 400, Art. 27: voluntário tem prioridade
    is_voluntary    BOOLEAN       NOT NULL DEFAULT FALSE,
    -- Compensações previstas
    compensation_brl NUMERIC(10,2),
    rebooking_flight VARCHAR(10),
    rebooking_date  TIMESTAMP,
    meal_voucher    BOOLEAN       NOT NULL DEFAULT FALSE,
    hotel_voucher   BOOLEAN       NOT NULL DEFAULT FALSE,
    -- Art. 30: comunicação ao passageiro
    notified_at     TIMESTAMP,
    resolved_at     TIMESTAMP,
    created_at      TIMESTAMP     NOT NULL DEFAULT NOW()
);

-- Assistência PRM — ANAC Resolução 280
CREATE TABLE IF NOT EXISTS prm_assistance (
    id              SERIAL        PRIMARY KEY,
    passenger_id    VARCHAR(20)   NOT NULL REFERENCES passengers(id),
    flight_number   VARCHAR(10)   NOT NULL REFERENCES flights(flight_number),
    -- Tipos conforme Res. 280 / IATA SSR codes
    assistance_code VARCHAR(10)   NOT NULL, -- WCHR, WCHS, WCHC, BLIND, DEAF, DPNA
    description     VARCHAR(200),
    pre_boarded     BOOLEAN       NOT NULL DEFAULT FALSE,
    pre_boarded_at  TIMESTAMP,
    equipment_used  VARCHAR(100), -- cadeira de rodas, etc.
    notes           TEXT,
    created_at      TIMESTAMP     NOT NULL DEFAULT NOW()
);

-- Peso & Balanceamento — RBAC 121 Subparte J / RBAC 91
CREATE TABLE IF NOT EXISTS weight_balance (
    id              SERIAL        PRIMARY KEY,
    flight_number   VARCHAR(10)   NOT NULL REFERENCES flights(flight_number),
    -- Pesos padrão ANAC/IATA (kg)
    pax_count       INTEGER,
    avg_pax_weight  NUMERIC(5,2)  DEFAULT 84.0,   -- IATA std adulto
    child_count     INTEGER,
    avg_child_weight NUMERIC(5,2) DEFAULT 35.0,
    infant_count    INTEGER,
    total_pax_weight NUMERIC(10,2),
    total_bag_weight NUMERIC(10,2),
    cargo_weight    NUMERIC(10,2) DEFAULT 0,
    fuel_weight     NUMERIC(10,2),
    -- Limites da aeronave
    max_takeoff_weight NUMERIC(10,2),
    max_zero_fuel_weight NUMERIC(10,2),
    -- CG (Centro de Gravidade)
    cg_percent_mac  NUMERIC(5,2),
    cg_forward_limit NUMERIC(5,2),
    cg_aft_limit    NUMERIC(5,2),
    is_approved     BOOLEAN       NOT NULL DEFAULT FALSE,
    calculated_at   TIMESTAMP     NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_compliance_flight  ON compliance_log(flight_number);
CREATE INDEX IF NOT EXISTS idx_compliance_rule    ON compliance_log(rule_code);
CREATE INDEX IF NOT EXISTS idx_dg_flight          ON dangerous_goods(flight_number);
CREATE INDEX IF NOT EXISTS idx_prm_flight         ON prm_assistance(flight_number);
