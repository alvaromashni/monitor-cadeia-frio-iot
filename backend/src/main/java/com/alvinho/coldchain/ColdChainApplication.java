package com.alvinho.coldchain;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Servidor do monitor IoT da cadeia de frio: assina o broker MQTT, guarda o histórico e gera alertas. */
@SpringBootApplication
@EnableScheduling
@ConfigurationPropertiesScan
public class ColdChainApplication {

    public static void main(String[] args) {
        SpringApplication.run(ColdChainApplication.class, args);
    }
}
