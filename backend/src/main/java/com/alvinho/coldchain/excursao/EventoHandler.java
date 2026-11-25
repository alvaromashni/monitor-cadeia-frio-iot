package com.alvinho.coldchain.excursao;

import com.alvinho.coldchain.dispositivo.Dispositivo;
import com.alvinho.coldchain.dispositivo.DispositivoService;
import com.alvinho.coldchain.shared.mqtt.LeitorJson;
import com.alvinho.coldchain.shared.mqtt.ManipuladorMqtt;
import org.springframework.stereotype.Component;

@Component
public class EventoHandler implements ManipuladorMqtt {

    private final LeitorJson json;
    private final DispositivoService dispositivos;
    private final ExcursaoService excursoes;

    public EventoHandler(LeitorJson json, DispositivoService dispositivos, ExcursaoService excursoes) {
        this.json = json;
        this.dispositivos = dispositivos;
        this.excursoes = excursoes;
    }

    @Override
    public String sufixo() {
        return "eventos";
    }

    @Override
    public void tratar(String deviceId, String payload) {
        EventoPayload evento = json.ler(payload, EventoPayload.class);
        Dispositivo dispositivo = dispositivos.registrarContato(deviceId);
        excursoes.processarEvento(dispositivo, evento);
    }
}
