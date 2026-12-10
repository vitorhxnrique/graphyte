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

CREATE TABLE IF NOT EXISTS conversas (
    id BIGSERIAL PRIMARY KEY,
    titulo VARCHAR(60) NOT NULL,
    dono_id BIGINT NOT NULL REFERENCES usuarios (id) ON DELETE CASCADE,
    atualizada_em TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_conversas_dono ON conversas (dono_id, atualizada_em);

ALTER TABLE pedidos ADD COLUMN IF NOT EXISTS conversa_id BIGINT REFERENCES conversas (id) ON DELETE CASCADE;

CREATE INDEX IF NOT EXISTS idx_pedidos_conversa ON pedidos (conversa_id);

INSERT INTO conversas (titulo, dono_id, atualizada_em)
SELECT 'perguntas antigas', autor_id, MAX(criado_em)
FROM pedidos
WHERE conversa_id IS NULL AND status <> 'APAGADO'
GROUP BY autor_id;

UPDATE pedidos
SET conversa_id = (
    SELECT MAX(c.id) FROM conversas c
    WHERE c.dono_id = pedidos.autor_id AND c.titulo = 'perguntas antigas'
)
WHERE conversa_id IS NULL AND status <> 'APAGADO';

UPDATE pedidos
SET status = 'ERRO', mensagem_erro = 'O Graphyte foi desligado antes de responder.'
WHERE status IN ('AGUARDANDO', 'EM_ANDAMENTO');
