package mx.edu.itch.eventoitch.qr.repository;

import mx.edu.itch.eventoitch.qr.entity.CodigoQr;
import mx.edu.itch.eventoitch.qr.entity.EstadoRegistro;
import mx.edu.itch.eventoitch.qr.exception.RecursoNoEncontradoException;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;

public interface CodigoQrRepository extends JpaRepository<CodigoQr, Long> {

    Optional<CodigoQr> findByIdAndEstatus(Long id, EstadoRegistro estatus);

    Optional<CodigoQr> findByCodigoHashAndEstatus(String codigoHash, EstadoRegistro estatus);

    Optional<CodigoQr> findFirstByInscripcionIdAndEstatusOrderByFechaGeneracionDesc(Long inscripcionId,
                                                                                  EstadoRegistro estatus);

    default CodigoQr buscarActivo(Long id) {
        return findByIdAndEstatus(id, EstadoRegistro.ACTIVO)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el código QR con id " + id));
    }

    /**
     * Da de baja los códigos activos de una inscripción para que solo el más reciente sea válido.
     */
    @Modifying
    @Query("update CodigoQr c set c.estatus = mx.edu.itch.eventoitch.qr.entity.EstadoRegistro.INACTIVO "
            + "where c.inscripcionId = :inscripcionId and c.estatus = mx.edu.itch.eventoitch.qr.entity.EstadoRegistro.ACTIVO")
    int desactivarPorInscripcion(Long inscripcionId);

    /**
     * Indica si la inscripción ya registró su entrada con alguno de sus códigos, activo o no.
     */
    boolean existsByInscripcionIdAndFueUsadoTrue(Long inscripcionId);

    /**
     * Marca el código como usado solo si nadie lo usó antes; devuelve 0 si otra petición se adelantó, lo
     * que evita registrar dos entradas con el mismo QR.
     */
    @Modifying(clearAutomatically = true)
    @Query("update CodigoQr c set c.fueUsado = true, c.fechaUso = :momento where c.id = :id and c.fueUsado = false")
    int marcarUsado(Long id, Instant momento);
}
