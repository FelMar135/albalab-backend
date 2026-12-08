--liquibase formatted sql

--changeset albalab:usuarios-1
CREATE TABLE IF NOT EXISTS usuarios (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(150) NOT NULL,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(30) NOT NULL DEFAULT 'USER',
    fecha_creacion DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_usuarios_email UNIQUE (email)
);
--rollback DROP TABLE usuarios;

--changeset albalab:usuarios-2
INSERT INTO usuarios (email, password, role, fecha_creacion)
SELECT 'felipe@gmai.com', '$2y$10$7EDU674nGN3m7A.wxf93j.FH/HJTwdlkb3xL8N.b9/gRvGPeC5rOG', 'USER', CURRENT_TIMESTAMP(6)
WHERE NOT EXISTS (SELECT 1 FROM usuarios WHERE email = 'felipe@gmai.com');

INSERT INTO usuarios (email, password, role, fecha_creacion)
SELECT 'matias@gmail.com', '$2y$10$GqXV5W7sTmNAokq0FOU4ke/3pK66HYnkiiEG5Xsi5urnEkDf/YRWy', 'USER', CURRENT_TIMESTAMP(6)
WHERE NOT EXISTS (SELECT 1 FROM usuarios WHERE email = 'matias@gmail.com');
--rollback DELETE FROM usuarios WHERE email IN ('felipe@gmai.com', 'matias@gmail.com');

--changeset albalab:usuarios-3
ALTER TABLE usuarios ADD COLUMN nombre VARCHAR(80),
    ADD COLUMN reset_hash VARCHAR(64),
    ADD COLUMN reset_expira DATETIME(6),
    ADD CONSTRAINT uk_usuarios_reset_hash UNIQUE (reset_hash);
--rollback ALTER TABLE usuarios DROP INDEX uk_usuarios_reset_hash, DROP COLUMN nombre, DROP COLUMN reset_hash, DROP COLUMN reset_expira;

--changeset albalab:usuarios-4
ALTER TABLE usuarios ADD COLUMN reset_intentos INT NOT NULL DEFAULT 0;
UPDATE usuarios SET reset_hash = NULL, reset_expira = NULL WHERE reset_hash IS NOT NULL;
--rollback ALTER TABLE usuarios DROP COLUMN reset_intentos;
