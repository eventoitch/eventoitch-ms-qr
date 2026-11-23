package mx.edu.itch.eventoitch.qr;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class MsQrApplication {

    public static void main(String[] args) {
        SpringApplication.run(MsQrApplication.class, args);
    }
}
