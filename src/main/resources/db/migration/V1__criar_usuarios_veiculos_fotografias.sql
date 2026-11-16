CREATE TABLE usuarios (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nome VARCHAR(120) NOT NULL,
    email VARCHAR(254) NOT NULL,
    senha_hash VARCHAR(255) NOT NULL,
    perfil VARCHAR(20) NOT NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_usuarios PRIMARY KEY (id),
    CONSTRAINT uk_usuarios_email UNIQUE (email),
    CONSTRAINT ck_usuarios_perfil
        CHECK (perfil IN ('ADMIN', 'CLIENTE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE veiculos (
    id BIGINT NOT NULL AUTO_INCREMENT,
    marca VARCHAR(80) NOT NULL,
    modelo VARCHAR(120) NOT NULL,
    ano_fabricacao SMALLINT NOT NULL,
    ano_modelo SMALLINT NOT NULL,
    cor VARCHAR(50) NOT NULL,
    quilometragem INT NOT NULL,
    combustivel VARCHAR(30) NOT NULL,
    transmissao VARCHAR(30) NOT NULL,
    preco DECIMAL(15, 2) NOT NULL,
    descricao TEXT NOT NULL,
    situacao VARCHAR(20) NOT NULL DEFAULT 'DISPONIVEL',
    criado_em DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    atualizado_em DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_veiculos PRIMARY KEY (id),
    CONSTRAINT ck_veiculos_quilometragem
        CHECK (quilometragem >= 0),
    CONSTRAINT ck_veiculos_preco
        CHECK (preco > 0),
    CONSTRAINT ck_veiculos_situacao
        CHECK (situacao IN ('DISPONIVEL', 'VENDIDO', 'INATIVO')),

    INDEX idx_veiculos_marca_modelo (marca, modelo),
    INDEX idx_veiculos_situacao_preco (situacao, preco),
    INDEX idx_veiculos_ano_modelo (ano_modelo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE fotografias_veiculo (
    id BIGINT NOT NULL AUTO_INCREMENT,
    veiculo_id BIGINT NOT NULL,
    nome_armazenado VARCHAR(255) NOT NULL,
    tipo_conteudo VARCHAR(100) NOT NULL,
    tamanho_bytes BIGINT NOT NULL,
    principal BOOLEAN NOT NULL DEFAULT FALSE,
    criado_em DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_fotografias_veiculo PRIMARY KEY (id),
    CONSTRAINT uk_fotografias_nome UNIQUE (nome_armazenado),
    CONSTRAINT fk_fotografias_veiculo
        FOREIGN KEY (veiculo_id)
        REFERENCES veiculos (id),
    CONSTRAINT ck_fotografias_tamanho
        CHECK (tamanho_bytes > 0),

    INDEX idx_fotografias_veiculo (veiculo_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;