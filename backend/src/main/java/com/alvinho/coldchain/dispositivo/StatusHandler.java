package com.alvinho.coldchain.dispositivo;

import com.alvinho.coldchain.shared.mqtt.ManipuladorMqtt;
import org.springframework.stereotype.Component;

/** Tópico status: "online" ao conectar; "offline" publicado pelo broker (last will) quando o ESP32 cai. */
@Component
public class StatusHandler implements ManipuladorMqtt {

    private final DispositivoService service;

    public StatusHandler(DispositivoService service) {
        this.service = service;
    }

    @Override
    public String sufixo() {
        return "status";
    }

    @Override
    public void tratar(String deviceId, String payload) {
        if ("offline".equalsIgnoreCase(payload.trim())) {
            service.marcarOffline(deviceId);
        } else {
            service.registrarContato(deviceId);
        }
    }
}
