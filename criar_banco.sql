-- Preparacao local em MySQL 8.4. Execute com uma conta administrativa.
-- A senha de exemplo e destinada a contas da aplicacao restritas a localhost.
-- Contas ja existentes preservam sua senha e suas permissoes anteriores.
CREATE DATABASE IF NOT EXISTS adocao_gatos
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS adocao_gatos_dev
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS adocao_gatos_test
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

CREATE USER IF NOT EXISTS 'adocao_app'@'localhost' IDENTIFIED BY 'root';
CREATE USER IF NOT EXISTS 'adocao_dev'@'localhost' IDENTIFIED BY 'root';
CREATE USER IF NOT EXISTS 'adocao_test'@'localhost' IDENTIFIED BY 'root';

-- O escape de _ restringe o GRANT ao nome exato do banco.
GRANT SELECT, INSERT, UPDATE, DELETE ON `adocao\_gatos`.* TO 'adocao_app'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, DROP, INDEX, REFERENCES
    ON `adocao\_gatos\_dev`.* TO 'adocao_dev'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, DROP, INDEX, REFERENCES
    ON `adocao\_gatos\_test`.* TO 'adocao_test'@'localhost';

USE adocao_gatos;

CREATE TABLE IF NOT EXISTS usuario (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nome_exibicao VARCHAR(100) NOT NULL,
    login_normalizado VARCHAR(60) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL,
    administrador BOOLEAN NOT NULL DEFAULT FALSE,
    senha_hash VARCHAR(100) NOT NULL,
    email_contato VARCHAR(254) NULL,
    autoriza_email BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    CONSTRAINT uk_usuario_login_normalizado UNIQUE (login_normalizado),
    CONSTRAINT chk_usuario_nome_exibicao CHECK (CHAR_LENGTH(TRIM(nome_exibicao)) > 0),
    CONSTRAINT chk_usuario_login CHECK (CHAR_LENGTH(TRIM(login_normalizado)) > 0),
    CONSTRAINT chk_usuario_contato CHECK (email_contato IS NULL OR CHAR_LENGTH(TRIM(email_contato)) > 0),
    CONSTRAINT chk_usuario_consentimento CHECK (email_contato IS NOT NULL OR autoriza_email = FALSE)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS gato (
    id BIGINT NOT NULL AUTO_INCREMENT,
    usuario_id BIGINT NOT NULL,
    nome VARCHAR(80) NOT NULL,
    descricao TEXT NOT NULL,
    disponibilidade VARCHAR(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL DEFAULT 'INDISPONIVEL',
    especie VARCHAR(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL,
    contato VARCHAR(254) NULL,
    autoriza_contato BOOLEAN NOT NULL DEFAULT FALSE,
    faixa_etaria VARCHAR(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NULL,
    sexo VARCHAR(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NULL,
    data_cadastro DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_gato_catalogo (disponibilidade, data_cadastro, id),
    INDEX idx_gato_usuario (usuario_id, id),
    CONSTRAINT fk_gato_usuario FOREIGN KEY (usuario_id)
        REFERENCES usuario (id)
        ON DELETE RESTRICT
        ON UPDATE RESTRICT,
    CONSTRAINT chk_gato_especie
        CHECK (especie IN ('GATO', 'CAO', 'COELHO', 'AVE_DOMESTICA', 'OUTRO')),
    CONSTRAINT chk_gato_contato
        CHECK (contato IS NULL OR REGEXP_LIKE(contato, '[^[:space:]]')),
    CONSTRAINT chk_gato_consentimento
        CHECK (autoriza_contato = FALSE OR (autoriza_contato = TRUE AND contato IS NOT NULL)),
    CONSTRAINT chk_gato_publicacao
        CHECK (disponibilidade <> 'DISPONIVEL' OR autoriza_contato = TRUE),
    CONSTRAINT chk_gato_nome CHECK (CHAR_LENGTH(TRIM(nome)) > 0),
    CONSTRAINT chk_gato_descricao CHECK (CHAR_LENGTH(TRIM(descricao)) BETWEEN 1 AND 4000),
    CONSTRAINT chk_gato_disponibilidade CHECK (disponibilidade IN ('DISPONIVEL', 'INDISPONIVEL')),
    CONSTRAINT chk_gato_faixa_etaria CHECK (faixa_etaria IS NULL OR faixa_etaria IN ('FILHOTE', 'ADULTO', 'IDOSO')),
    CONSTRAINT chk_gato_sexo CHECK (sexo IS NULL OR sexo IN ('MACHO', 'FEMEA'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS carga_demo (
    versao SMALLINT PRIMARY KEY,
    aplicada BOOLEAN NOT NULL DEFAULT FALSE
) ENGINE=InnoDB;
INSERT INTO carga_demo (versao) VALUES (1)
ON DUPLICATE KEY UPDATE versao = 1;

CREATE TABLE IF NOT EXISTS foto_anuncio (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    gato_id BIGINT NOT NULL UNIQUE,
    conteudo MEDIUMBLOB NOT NULL,
    CONSTRAINT fk_foto_anuncio_gato FOREIGN KEY (gato_id) REFERENCES gato(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS interesse (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    gato_id BIGINT NOT NULL,
    usuario_id BIGINT NOT NULL,
    criado_em DATETIME(6) NOT NULL,
    encerrado_em DATETIME(6),
    usuario_ativo BIGINT GENERATED ALWAYS AS (IF(encerrado_em IS NULL, usuario_id, NULL)) STORED,
    CONSTRAINT uk_interesse_ativo UNIQUE (gato_id, usuario_ativo),
    CONSTRAINT fk_interesse_gato FOREIGN KEY (gato_id) REFERENCES gato(id),
    CONSTRAINT fk_interesse_usuario FOREIGN KEY (usuario_id) REFERENCES usuario(id)
) ENGINE=InnoDB;

-- Compatibilidade com a instalação anterior à inclusão da coluna administrador.
SET @sql_papel = IF(EXISTS(SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'usuario' AND column_name = 'administrador'),
    'SELECT 1', 'ALTER TABLE usuario ADD COLUMN administrador BOOLEAN NOT NULL DEFAULT FALSE');
PREPARE migrar_papel FROM @sql_papel;
EXECUTE migrar_papel;
DEALLOCATE PREPARE migrar_papel;
