package mx.edu.itch.eventoitch.qr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Código QR de acceso a un evento (entidad Código QR del documento del proyecto). El contenido del QR no
 * se guarda: solo su hash SHA-256, que es lo que se busca al validar. Además de los atributos del PDF
 * guarda el estudiante dueño de la inscripción para autorizar las consultas sin llamar a ms-inscripciones.
 */
@Entity
@Table(name = "codigos_qr")
@Getter
@Setter
@NoArgsConstructor
public class CodigoQr {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "inscripcion_id", nullable = false)
    private Long inscripcionId;

    @Column(name = "estudiante_id", nullable = false)
    private Long estudianteId;

    /** Agenda del evento que define cuándo se puede validar el código; se consulta en vivo en ms-agenda. */
    @Column(name = "agenda_id", nullable = false)
    private Long agendaId;

    @Column(name = "codigo_hash", nullable = false, unique = true, length = 64)
    private String codigoHash;

    /** Imagen PNG del QR en Base64, sin el prefijo {@code data:}. */
    @Column(name = "qr_imagen_base64", nullable = false, length = 8000)
    private String qrImagenBase64;

    @Column(name = "fecha_generacion", nullable = false)
    private Instant fechaGeneracion;

    @Column(name = "fecha_expiracion", nullable = false)
    private Instant fechaExpiracion;

    @Column(name = "fue_usado", nullable = false)
    private boolean fueUsado;

    @Column(name = "fecha_uso")
    private Instant fechaUso;

    @Convert(converter = EstadoRegistroConverter.class)
    @Column(nullable = false, columnDefinition = "TINYINT")
    private EstadoRegistro estatus = EstadoRegistro.ACTIVO;

    public boolean expiroEn(Instant momento) {
        return !momento.isBefore(fechaExpiracion);
    }
}
