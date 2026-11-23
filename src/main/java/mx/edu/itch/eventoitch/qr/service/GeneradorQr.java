package mx.edu.itch.eventoitch.qr.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import mx.edu.itch.eventoitch.qr.config.QrProperties;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;

/**
 * Crea el contenido aleatorio de cada código, su hash y la imagen PNG con ZXing.
 */
@Component
public class GeneradorQr {

    private static final int BYTES_CODIGO = 32;
    private static final Map<EncodeHintType, Object> OPCIONES = Map.of(
            EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN, 2);

    private final SecureRandom aleatorio = new SecureRandom();
    private final int tamano;

    public GeneradorQr(QrProperties properties) {
        this.tamano = properties.tamanoImagen();
    }

    /**
     * 256 bits aleatorios en Base64 URL: imposibles de adivinar y seguros dentro de un QR.
     */
    public String nuevoCodigo() {
        byte[] bytes = new byte[BYTES_CODIGO];
        aleatorio.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public String hash(String codigo) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(codigo.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no está disponible en la JVM", e);
        }
    }

    /**
     * @return imagen PNG del QR en Base64
     */
    public String imagenBase64(String codigo) {
        try (ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            BitMatrix matriz = new QRCodeWriter().encode(codigo, BarcodeFormat.QR_CODE, tamano, tamano, OPCIONES);
            MatrixToImageWriter.writeToStream(matriz, "PNG", salida);
            return Base64.getEncoder().encodeToString(salida.toByteArray());
        } catch (WriterException e) {
            throw new IllegalStateException("No se pudo generar la imagen del código QR", e);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
