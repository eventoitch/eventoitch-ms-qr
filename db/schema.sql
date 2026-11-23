-- Esquema de la base de datos de ms-qr (MySQL 8).
CREATE DATABASE IF NOT EXISTS eventoitch_qr
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE eventoitch_qr;

CREATE TABLE IF NOT EXISTS codigos_qr (
  id                BIGINT        NOT NULL AUTO_INCREMENT,
  inscripcion_id    BIGINT        NOT NULL,
  estudiante_id     BIGINT        NOT NULL,
  agenda_id         BIGINT        NOT NULL,
  codigo_hash       VARCHAR(64)   NOT NULL,
  qr_imagen_base64  VARCHAR(8000) NOT NULL,
  fecha_generacion  DATETIME(6)   NOT NULL,
  fecha_expiracion  DATETIME(6)   NOT NULL,
  fue_usado         BOOLEAN       NOT NULL,
  fecha_uso         DATETIME(6)   NULL,
  estatus           TINYINT       NOT NULL DEFAULT 1,
  PRIMARY KEY (id),
  UNIQUE KEY uk_codigos_qr_hash (codigo_hash),
  INDEX idx_codigos_qr_inscripcion (inscripcion_id, estatus)
);
