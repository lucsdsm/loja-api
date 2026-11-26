ALTER TABLE agendamentos_test_drive
    DROP FOREIGN KEY fk_agendamentos_usuario,
    DROP FOREIGN KEY fk_agendamentos_veiculo;

ALTER TABLE agendamentos_test_drive
    ADD CONSTRAINT fk_agendamentos_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_agendamentos_veiculo
        FOREIGN KEY (veiculo_id) REFERENCES veiculos (id) ON DELETE CASCADE;
