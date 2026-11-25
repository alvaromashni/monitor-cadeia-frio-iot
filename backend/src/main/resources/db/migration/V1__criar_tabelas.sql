-- Esquema inicial do servidor da cadeia de frio.

CREATE TABLE dispositivo (
    id                 UUID PRIMARY KEY,
    external_id        VARCHAR(64)  NOT NULL UNIQUE,
    online             BOOLEAN      NOT NULL DEFAULT FALSE,
    ultimo_contato_em  TIMESTAMPTZ,
    criado_em          TIMESTAMPTZ  NOT NULL
);

CREATE TABLE leitura (
    id              UUID PRIMARY KEY,
    dispositivo_id  UUID         NOT NULL REFERENCES dispositivo (id),
    temp_c          DOUBLE PRECISION,
    porta_aberta    BOOLEAN      NOT NULL,
    estado          VARCHAR(20)  NOT NULL,
    rele_ligado     BOOLEAN      NOT NULL,
    seq             BIGINT       NOT NULL,
    device_ts       TIMESTAMPTZ,
    recebido_em     TIMESTAMPTZ  NOT NULL
);
CREATE INDEX idx_leitura_dispositivo_recebido ON leitura (dispositivo_id, recebido_em);

CREATE TABLE excursao (
    id              UUID PRIMARY KEY,
    dispositivo_id  UUID         NOT NULL REFERENCES dispositivo (id),
    tipo            VARCHAR(20)  NOT NULL,
    inicio          TIMESTAMPTZ  NOT NULL,
    fim             TIMESTAMPTZ,
    temp_extrema    DOUBLE PRECISION,
    duracao_s       BIGINT
);
CREATE INDEX idx_excursao_dispositivo_inicio ON excursao (dispositivo_id, inicio);

CREATE TABLE alerta (
    id              UUID PRIMARY KEY,
    dispositivo_id  UUID         NOT NULL REFERENCES dispositivo (id),
    tipo            VARCHAR(20)  NOT NULL,
    mensagem        VARCHAR(255) NOT NULL,
    criado_em       TIMESTAMPTZ  NOT NULL,
    resolvido_em    TIMESTAMPTZ
);
CREATE INDEX idx_alerta_aberto ON alerta (dispositivo_id, tipo) WHERE resolvido_em IS NULL;

CREATE TABLE medicao (
    id              UUID PRIMARY KEY,
    dispositivo_id  UUID         NOT NULL REFERENCES dispositivo (id),
    tipo            VARCHAR(10)  NOT NULL,
    componente      VARCHAR(20)  NOT NULL,
    tempo_ms        DOUBLE PRECISION NOT NULL,
    criado_em       TIMESTAMPTZ  NOT NULL
);
