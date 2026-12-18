-- Demo data for the prototypes (Pilotregion Friedrichshafen).
-- The search position used in the test scenarios is 47.6550 / 9.4800.
-- Bearings and distances below are measured from that position.

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- Demo accounts, password for both: menumatch
INSERT INTO gastronom (id, name, email, passwort_hash) VALUES
    (1, 'Anna Wirt',   'wirt@seegarten.example',  crypt('menumatch', gen_salt('bf', 10))),
    (2, 'Bernd Koch',  'koch@hafenkiste.example', crypt('menumatch', gen_salt('bf', 10)));
SELECT setval('gastronom_id_seq', 2);

INSERT INTO restaurant (id, kennung, gastronom_id, name, adresse, breite, laenge, oeffnungszeiten, status) VALUES
    -- R1: north, ~200 m, bearing 0
    (1, '11111111-1111-1111-1111-111111111111', 1, 'Seegarten Veggie', 'Karlstrasse 10, 88045 Friedrichshafen',
        47.6568, 9.4800, 'Mo-So 11:00-22:00', 'AKTIV'),
    -- R2: north east, ~300 m, bearing ~30
    (2, '22222222-2222-2222-2222-222222222222', 1, 'Zeppelin Grill', 'Friedrichstrasse 5, 88045 Friedrichshafen',
        47.65733, 9.48200, 'Di-So 12:00-23:00', 'AKTIV'),
    -- R3: south, ~200 m, bearing 180
    (3, '33333333-3333-3333-3333-333333333333', 2, 'Hafenkiste', 'Seestrasse 1, 88045 Friedrichshafen',
        47.6532, 9.4800, 'Mo-Sa 10:00-20:00', 'AKTIV'),
    -- R4: north, ~800 m, outside the 500 m range
    (4, '44444444-4444-4444-4444-444444444444', 2, 'Weit Weg Wirtschaft', 'Ailinger Strasse 80, 88046 Friedrichshafen',
        47.66219, 9.4800, 'Mo-So 11:00-21:00', 'AKTIV'),
    -- R5: north, ~150 m, permanently closed
    (5, '55555555-5555-5555-5555-555555555555', 2, 'Geschlossenes Bistro', 'Karlstrasse 3, 88045 Friedrichshafen',
        47.6563, 9.4795, 'Mo-Fr 08:00-14:00', 'GESCHLOSSEN'),
    -- R6: south, ~300 m, bearing ~170
    (6, '66666666-6666-6666-6666-666666666666', 2, 'Thai am See', 'Uferstrasse 7, 88045 Friedrichshafen',
        47.65235, 9.48069, 'Mo-So 17:00-22:00', 'AKTIV');
SELECT setval('restaurant_id_seq', 6);

INSERT INTO speisekarte (id, restaurant_id, bezeichnung, version, aktuell) VALUES
    (1, 1, 'Standardkarte', 1, TRUE),
    (2, 2, 'Standardkarte', 1, TRUE),
    (3, 3, 'Standardkarte', 1, TRUE),
    (4, 4, 'Standardkarte', 1, TRUE),
    (5, 5, 'Standardkarte', 1, TRUE),
    (6, 6, 'Standardkarte', 1, TRUE);
SELECT setval('speisekarte_id_seq', 6);

INSERT INTO essensangebot (id, speisekarte_id, bezeichnung, beschreibung, preis, ernaehrungsart, allergenangabe_vollstaendig) VALUES
    -- R1 Seegarten Veggie
    (1,  1, 'Buddha Bowl',          'Quinoa, Gemuese, Tahini',   8.90, 'VEGAN',             TRUE),
    (2,  1, 'Erdnuss-Curry',        'Rotes Curry mit Erdnuessen', 11.50, 'VEGAN',            TRUE),
    (3,  1, 'Pizza Margherita',     NULL,                         9.50, 'VEGETARISCH',       TRUE),
    -- R2 Zeppelin Grill
    (4,  2, 'Schnitzel mit Pommes', NULL,                        14.90, 'NICHT_VEGETARISCH', TRUE),
    (5,  2, 'Gruener Salat',        'Allergene noch nicht vollstaendig erfasst', 7.50, 'VEGAN', FALSE),
    (6,  2, 'Pommes Frites',        'Preis noch nicht hinterlegt', NULL, 'VEGAN',             TRUE),
    -- R3 Hafenkiste
    (7,  3, 'Fischbroetchen',       'Bodenseefelchen',            5.50, 'NICHT_VEGETARISCH', TRUE),
    (8,  3, 'Erdnuss-Satay-Tofu',   NULL,                         9.90, 'VEGAN',             TRUE),
    -- R4 Weit Weg Wirtschaft
    (9,  4, 'Kaesspaetzle',         NULL,                        12.50, 'VEGETARISCH',       TRUE),
    -- R5 Geschlossenes Bistro
    (10, 5, 'Veganer Wrap',         NULL,                         6.90, 'VEGAN',             TRUE),
    -- R6 Thai am See
    (11, 6, 'Pad Thai',             'Reisnudeln mit Erdnuessen', 10.90, 'VEGAN',             TRUE),
    (12, 6, 'Gruenes Curry Huhn',   NULL,                        13.90, 'NICHT_VEGETARISCH', TRUE);
SELECT setval('essensangebot_id_seq', 12);

INSERT INTO essensangebot_allergen (essensangebot_id, allergen) VALUES
    (1, 'SESAM'),
    (2, 'ERDNUESSE'), (2, 'SOJA'),
    (3, 'GLUTEN'), (3, 'MILCH'),
    (4, 'GLUTEN'), (4, 'EIER'),
    (7, 'FISCHE'), (7, 'GLUTEN'),
    (8, 'ERDNUESSE'), (8, 'SOJA'),
    (9, 'GLUTEN'), (9, 'MILCH'), (9, 'EIER'),
    (10, 'GLUTEN'),
    (11, 'ERDNUESSE'), (11, 'SOJA'),
    (12, 'FISCHE');

INSERT INTO essensangebot_merkmal (essensangebot_id, merkmal_code) VALUES
    (1, 'BIO'), (1, 'REGIONAL'),
    (2, 'SCHARF'), (2, 'ASIATISCH'), (2, 'KORIANDER'),
    (3, 'ITALIENISCH'), (3, 'KNOBLAUCH'),
    (4, 'DEUTSCH'), (4, 'FLEISCH'),
    (5, 'BIO'),
    (7, 'FISCH'), (7, 'REGIONAL'),
    (8, 'ASIATISCH'),
    (9, 'DEUTSCH'), (9, 'REGIONAL'),
    (11, 'ASIATISCH'), (11, 'KORIANDER'),
    (12, 'ASIATISCH'), (12, 'SCHARF'), (12, 'FLEISCH');
