package mx.edu.itch.eventoitch.qr.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;
import java.util.Optional;

/**
 * Cliente de ms-agenda. Solo devuelve agendas activas: una agenda dada de baja responde 404, que llega como
 * {@link Optional#empty()}.
 */
@FeignClient(name = "ms-agenda", path = "/api/agenda", dismiss404 = true)
public interface AgendasClient {

    /**
     * @return agendas activas del evento, ordenadas por fecha y hora de inicio; vacía si no tiene
     */
    @GetMapping("/evento/{eventoId}")
    List<AgendaRemota> buscarPorEvento(@PathVariable Long eventoId);

    @GetMapping("/{idAgenda}")
    Optional<AgendaRemota> buscar(@PathVariable Long idAgenda);
}
