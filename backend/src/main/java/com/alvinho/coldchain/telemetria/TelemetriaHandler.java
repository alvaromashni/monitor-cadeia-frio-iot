package com.alvinho.coldchain.telemetria;

import com.alvinho.coldchain.dispositivo.Dispositivo;
import com.alvinho.coldchain.dispositivo.DispositivoService;
import com.alvinho.coldchain.excursao.ExcursaoService;
import com.alvinho.coldchain.shared.mqtt.LeitorJson;
import com.alvinho.coldchain.shared.mqtt.ManipuladorMqtt;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Grava cada leitura recebida e atualiza a temperatura extrema da excursão aberta, se houver. */
@Component
public class TelemetriaHandler implements ManipuladorMqtt {

    private final LeitorJson json;
    private final DispositivoService dispositivos;
    private final LeituraRepository leituras;
    private final ExcursaoService excursoes;
    private final Clock clock;

    public TelemetriaHandler(LeitorJson json, DispositivoService dispositivos, LeituraRepository leituras,
                             ExcursaoService excursoes, Clock clock) {
        this.json = json;
        this.dispositivos = dispositivos;
        this.leituras = leituras;
        this.excursoes = excursoes;
        this.clock = clock;
    }

    @Override
    public String sufixo() {
        return "telemetria";
    }

    @Override
    @Transactional
    public void tratar(String deviceId, String payload) {
        TelemetriaPayload p = json.ler(payload, TelemetriaPayload.class);
        Dispositivo dispositivo = dispositivos.registrarContato(deviceId);
        if (leituras.existsByDispositivoAndSeq(dispositivo, p.seq())) {
            return; // mensagem repetida
        }
        leituras.save(Leitura.de(p, dispositivo, Instant.now(clock)));
        if (p.tempC() != null) {
            excursoes.atualizarExtremo(dispositivo, p.tempC());
        }
    }
}
