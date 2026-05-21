-- DCS TCC — Dados de Demonstração
-- V4: Carga inicial para testes

INSERT INTO flights (flight_number, airline, origin, destination, scheduled_dep, gate, aircraft, total_seats, status)
VALUES
  ('LA3456', 'LATAM', 'GRU', 'GIG', NOW() + INTERVAL '2 hours', 'C12', 'A320', 150, 'CHECK_IN_OPEN'),
  ('G31234', 'GOL',   'GRU', 'BSB', NOW() + INTERVAL '4 hours', 'B07', 'B737', 189, 'SCHEDULED'),
  ('AD5678', 'AZUL',  'VCP', 'SSA', NOW() + INTERVAL '1 hour',  'A03', 'E195', 118, 'BOARDING'),
  ('LA7890', 'LATAM', 'GRU', 'FOR', NOW() + INTERVAL '6 hours', 'C08', 'A321', 185, 'SCHEDULED')
ON CONFLICT DO NOTHING;

-- Gerar assentos para LA3456 (150 lugares, A320)
INSERT INTO seats (flight_number, seat_number, seat_class)
SELECT 'LA3456', r || c,
       CASE WHEN r::int <= 2 THEN 'FIRST'
            WHEN r::int <= 8 THEN 'BUSINESS'
            ELSE 'ECONOMY' END
FROM generate_series(1,25) r,
     unnest(ARRAY['A','B','C','D','E','F']) c
ON CONFLICT DO NOTHING;

INSERT INTO passengers (id, last_name, first_name, document_number, document_type, nationality, pnr, ticket_number, date_of_birth)
VALUES
  ('P001', 'SILVA',    'JOAO',   '12345678901', 'CPF', 'BR', 'ABC123', '9572345678901', '1985-03-15'),
  ('P002', 'SANTOS',   'MARIA',  '98765432100', 'CPF', 'BR', 'DEF456', '9572345678902', '1990-07-22'),
  ('P003', 'COSTA',    'PEDRO',  'AB123456',    'PASSAPORTE', 'BR', 'GHI789', '9572345678903', '1978-11-03'),
  ('P004', 'OLIVEIRA', 'ANA',    '11122233344', 'CPF', 'BR', 'JKL012', '9572345678904', '1995-01-30'),
  ('P005', 'FERREIRA', 'CARLOS', '55566677788', 'CPF', 'BR', 'MNO345', '9572345678905', '1982-09-14')
ON CONFLICT DO NOTHING;

-- Check-in P001 e P002 em LA3456
INSERT INTO boarding_passes (passenger_id, passenger_name, flight_number, origin, destination,
    departure, gate, seat, seat_class, sequence_number, pnr)
VALUES
  ('P001', 'SILVA/JOAO',   'LA3456', 'GRU', 'GIG', NOW() + INTERVAL '2 hours', 'C12', '14A', 'ECONOMY', '0001', 'ABC123'),
  ('P002', 'SANTOS/MARIA', 'LA3456', 'GRU', 'GIG', NOW() + INTERVAL '2 hours', 'C12', '14B', 'ECONOMY', '0002', 'DEF456')
ON CONFLICT DO NOTHING;

UPDATE seats SET passenger_id = 'P001' WHERE flight_number = 'LA3456' AND seat_number = '14A';
UPDATE seats SET passenger_id = 'P002' WHERE flight_number = 'LA3456' AND seat_number = '14B';

-- Bagagens
INSERT INTO baggage (tag_number, passenger_id, flight_number, weight_kg, status)
VALUES
  ('1000000001', 'P001', 'LA3456', 23.0, 'CHECKED_IN'),
  ('1000000002', 'P001', 'LA3456', 12.5, 'CHECKED_IN'),
  ('1000000003', 'P002', 'LA3456', 20.0, 'CHECKED_IN')
ON CONFLICT DO NOTHING;
