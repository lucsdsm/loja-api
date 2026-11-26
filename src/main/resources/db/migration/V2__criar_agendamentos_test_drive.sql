CREATE TABLE agendamentos_test_drive (
    id BIGINT NOT NULL AUTO_INCREMENT,
    usuario_id BIGINT NOT NULL,
    veiculo_id BIGINT NOT NULL,
    inicio DATETIME(6) NOT NULL,
    fim DATETIME(6) NOT NULL,
    criado_em DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_agendamentos_test_drive PRIMARY KEY (id),
    CONSTRAINT fk_agendamentos_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id),
    CONSTRAINT fk_agendamentos_veiculo FOREIGN KEY (veiculo_id) REFERENCES veiculos (id),
    INDEX idx_agendamento_veiculo_horario (veiculo_id, inicio, fim),
    INDEX idx_agendamento_usuario (usuario_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
