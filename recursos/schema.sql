CREATE TABLE IF NOT EXISTS usuarios (
    id BIGSERIAL PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    login VARCHAR(30) NOT NULL UNIQUE,
    senha_hash VARCHAR(100) NOT NULL,
    tipo VARCHAR(20) NOT NULL
);

ALTER TABLE usuarios DROP CONSTRAINT IF EXISTS usuarios_tipo_check;
UPDATE usuarios SET tipo = 'COMUM' WHERE tipo = 'ALUNO';
UPDATE usuarios SET tipo = 'AVANCADO' WHERE tipo = 'PROFESSOR';
ALTER TABLE usuarios ADD CONSTRAINT usuarios_tipo_check CHECK (tipo IN ('COMUM', 'AVANCADO', 'ADMINISTRADOR'));

ALTER TABLE usuarios DROP COLUMN IF EXISTS turma_id;
DROP TABLE IF EXISTS turmas;

CREATE TABLE IF NOT EXISTS workers (
    id BIGSERIAL PRIMARY KEY,
    nome VARCHAR(60) NOT NULL,
    host VARCHAR(255) NOT NULL,
    porta INTEGER NOT NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE (host, porta)
);

ALTER TABLE workers ADD COLUMN IF NOT EXISTS capacidade INTEGER NOT NULL DEFAULT 2;

CREATE TABLE IF NOT EXISTS pedidos (
    id BIGSERIAL PRIMARY KEY,
    pergunta VARCHAR(4000) NOT NULL,
    resposta TEXT,
    mensagem_erro VARCHAR(500),
    status VARCHAR(20) NOT NULL,
    autor_id BIGINT NOT NULL REFERENCES usuarios (id) ON DELETE CASCADE,
    worker_id BIGINT REFERENCES workers (id) ON DELETE SET NULL,
    criado_em TIMESTAMP NOT NULL,
    iniciado_em TIMESTAMP,
    concluido_em TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_pedidos_autor_data ON pedidos (autor_id, criado_em);

CREATE TABLE IF NOT EXISTS preferencias (
    id BIGSERIAL PRIMARY KEY,
    chave VARCHAR(50) NOT NULL UNIQUE,
    valor VARCHAR(255) NOT NULL
);
