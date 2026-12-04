CREATE TABLE auditoria_pendente (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    ocorrido_em VARCHAR(40) NOT NULL,
    usuario VARCHAR(80) NOT NULL,
    metodo VARCHAR(10) NOT NULL,
    recurso VARCHAR(255) NOT NULL,
    detalhes VARCHAR(1000) NOT NULL,
    status_http INT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
