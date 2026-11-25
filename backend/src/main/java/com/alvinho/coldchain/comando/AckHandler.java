package com.alvinho.coldchain.comando;

import com.alvinho.coldchain.shared.mqtt.LeitorJson;
import com.alvinho.coldchain.shared.mqtt.ManipuladorMqtt;
import org.springframework.stereotype.Component;

@Component
public class AckHandler implements ManipuladorMqtt {

    private final LeitorJson json;
    private final ComandoService comandos;

    public AckHandler(LeitorJson json, ComandoService comandos) {
        this.json = json;
        this.comandos = comandos;
    }

    @Override
    public String sufixo() {
        return "comandos/ack";
    }

    @Override
    public void tratar(String deviceId, String payload) {
        comandos.confirmar(deviceId, json.ler(payload, AckPayload.class));
    }
}
