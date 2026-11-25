package com.alvinho.coldchain.medicao;

import com.alvinho.coldchain.dispositivo.Dispositivo;
import com.alvinho.coldchain.dispositivo.DispositivoService;
import com.alvinho.coldchain.shared.mqtt.LeitorJson;
import com.alvinho.coldchain.shared.mqtt.ManipuladorMqtt;
import org.springframework.stereotype.Component;

/**
 * Tópico latencia: o ESP32 publica aqui o tempo entre a detecção de um sensor e o
 * recebimento da própria mensagem de volta do broker (medido com o relógio do ESP32).
 */
@Component
public class LatenciaHandler implements ManipuladorMqtt {

    private final LeitorJson json;
    private final DispositivoService dispositivos;
    private final MedicaoService medicoes;

    public LatenciaHandler(LeitorJson json, DispositivoService dispositivos, MedicaoService medicoes) {
        this.json = json;
        this.dispositivos = dispositivos;
        this.medicoes = medicoes;
    }

    @Override
    public String sufixo() {
        return "latencia";
    }

    @Override
    public void tratar(String deviceId, String payload) {
        LatenciaPayload p = json.ler(payload, LatenciaPayload.class);
        Dispositivo dispositivo = dispositivos.registrarContato(deviceId);
        medicoes.registrar(dispositivo, TipoMedicao.SENSOR, p.componente(), p.ms());
    }

    public record LatenciaPayload(String deviceId, String tipo, String componente, long id, double ms) {
    }
}
