package mx.edu.itch.eventoitch.qr.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Optional;

/**
 * Cliente de ms-inscripciones resuelto por Eureka. Reenvía el JWT del usuario (ver
 * {@link InscripcionesClientConfig}); un 404 remoto llega como {@link Optional#empty()}.
 * PENDIENTE: confirmar la ruta con el contrato de ms-inscripciones.
 */
@FeignClient(name = "ms-inscripciones", path = "/api/inscripciones",
        configuration = InscripcionesClientConfig.class, dismiss404 = true)
public interface InscripcionesClient {

    @GetMapping("/{id}")
    Optional<InscripcionRemota> buscar(@PathVariable Long id);
}
