CREATE TABLE IF NOT EXISTS auditoria_pendente (
    id VARCHAR(36) PRIMARY KEY,
    ocorrido_em VARCHAR(40) NOT NULL,
    usuario VARCHAR(80) NOT NULL,
    metodo VARCHAR(10) NOT NULL,
    recurso VARCHAR(255) NOT NULL,
    detalhes VARCHAR(1000) NOT NULL,
    status_http INT NOT NULL
);
