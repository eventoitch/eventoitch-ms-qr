package mx.edu.itch.eventoitch.qr.mapper;

import mx.edu.itch.eventoitch.qr.dto.CodigoQrResponse;
import mx.edu.itch.eventoitch.qr.dto.ValidacionResponse;
import mx.edu.itch.eventoitch.qr.entity.CodigoQr;

public final class CodigoQrMapper {

    private CodigoQrMapper() {
    }

    public static CodigoQrResponse aResponse(CodigoQr codigoQr) {
        return aResponse(codigoQr, null);
    }

    public static CodigoQrResponse aResponse(CodigoQr codigoQr, String codigo) {
        return new CodigoQrResponse(codigoQr.getId(), codigoQr.getInscripcionId(), codigoQr.getEstudianteId(),
                codigoQr.getAgendaId(), codigo, codigoQr.getQrImagenBase64(), codigoQr.getFechaGeneracion(), codigoQr.getFechaExpiracion(),
                codigoQr.isFueUsado());
    }

    public static ValidacionResponse aValidacion(CodigoQr codigoQr) {
        return new ValidacionResponse(codigoQr.getId(), codigoQr.getInscripcionId(), codigoQr.getEstudianteId(),
                codigoQr.getFechaUso());
    }
}
