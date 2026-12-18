-- MenuMatch schema (E03: PostgreSQL with PostGIS)
-- Mirrors the domain class model (Fachklassenmodell, chapter 7).

CREATE EXTENSION IF NOT EXISTS postgis;

-- Gastronom: maintains own restaurants, email is unique
CREATE TABLE gastronom (
    id             BIGSERIAL PRIMARY KEY,
    name           VARCHAR(100) NOT NULL,
    email          VARCHAR(254) NOT NULL UNIQUE,
    passwort_hash  VARCHAR(100) NOT NULL
);

-- Restaurant: name + address unique, belongs to exactly one Gastronom
CREATE TABLE restaurant (
    id               BIGSERIAL PRIMARY KEY,
    kennung          UUID         NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    gastronom_id     BIGINT       NOT NULL REFERENCES gastronom(id),
    name             VARCHAR(100) NOT NULL CHECK (length(trim(name)) > 0),
    adresse          VARCHAR(200) NOT NULL CHECK (length(trim(adresse)) > 0),
    breite           DOUBLE PRECISION NOT NULL CHECK (breite BETWEEN -90 AND 90),
    laenge           DOUBLE PRECISION NOT NULL CHECK (laenge BETWEEN -180 AND 180),
    -- Geography point on the WGS84 ellipsoid, derived from breite/laenge (A05)
    standort         GEOGRAPHY(POINT, 4326)
                     GENERATED ALWAYS AS (ST_SetSRID(ST_MakePoint(laenge, breite), 4326)::geography) STORED,
    oeffnungszeiten  VARCHAR(200) NOT NULL CHECK (length(trim(oeffnungszeiten)) > 0),
    status           VARCHAR(20)  NOT NULL DEFAULT 'AKTIV' CHECK (status IN ('AKTIV', 'GESCHLOSSEN')),
    -- Optimistic locking for concurrent write access (A06)
    version          BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uk_restaurant_name_adresse UNIQUE (name, adresse)
);

-- Spatial index for the field of view query
CREATE INDEX idx_restaurant_standort ON restaurant USING GIST (standort);

-- Speisekarte: every save creates a new version, only the newest is searched
CREATE TABLE speisekarte (
    id             BIGSERIAL PRIMARY KEY,
    restaurant_id  BIGINT       NOT NULL REFERENCES restaurant(id) ON DELETE CASCADE,
    bezeichnung    VARCHAR(100) NOT NULL,
    version        INTEGER      NOT NULL CHECK (version >= 1),
    aktuell        BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT uk_speisekarte_version UNIQUE (restaurant_id, version)
);

-- At most one current menu per restaurant
CREATE UNIQUE INDEX uk_speisekarte_aktuell ON speisekarte (restaurant_id) WHERE aktuell;

-- Essensangebot: price optional but > 0 if set
CREATE TABLE essensangebot (
    id                           BIGSERIAL PRIMARY KEY,
    speisekarte_id               BIGINT        NOT NULL REFERENCES speisekarte(id) ON DELETE CASCADE,
    bezeichnung                  VARCHAR(100)  NOT NULL CHECK (length(trim(bezeichnung)) > 0),
    beschreibung                 VARCHAR(500),
    preis                        NUMERIC(8, 2) CHECK (preis IS NULL OR preis > 0),
    ernaehrungsart               VARCHAR(20)   NOT NULL
                                 CHECK (ernaehrungsart IN ('VEGAN', 'VEGETARISCH', 'NICHT_VEGETARISCH')),
    allergenangabe_vollstaendig  BOOLEAN       NOT NULL DEFAULT FALSE
);

-- 14 main allergens according to LMIV
CREATE TABLE essensangebot_allergen (
    essensangebot_id  BIGINT      NOT NULL REFERENCES essensangebot(id) ON DELETE CASCADE,
    allergen          VARCHAR(30) NOT NULL CHECK (allergen IN (
        'GLUTEN', 'KREBSTIERE', 'EIER', 'FISCHE', 'ERDNUESSE', 'SOJA', 'MILCH',
        'SCHALENFRUECHTE', 'SELLERIE', 'SENF', 'SESAM', 'SCHWEFELDIOXID_SULFITE', 'LUPINEN', 'WEICHTIERE')),
    PRIMARY KEY (essensangebot_id, allergen)
);

-- Fixed feature catalogue (Merkmalskatalog) shared with the Basis-App
CREATE TABLE merkmal (
    code         VARCHAR(40)  PRIMARY KEY,
    bezeichnung  VARCHAR(100) NOT NULL,
    kategorie    VARCHAR(40)  NOT NULL,
    CONSTRAINT uk_merkmal_bezeichnung_kategorie UNIQUE (bezeichnung, kategorie)
);

CREATE TABLE essensangebot_merkmal (
    essensangebot_id  BIGINT      NOT NULL REFERENCES essensangebot(id) ON DELETE CASCADE,
    merkmal_code      VARCHAR(40) NOT NULL REFERENCES merkmal(code),
    PRIMARY KEY (essensangebot_id, merkmal_code)
);
