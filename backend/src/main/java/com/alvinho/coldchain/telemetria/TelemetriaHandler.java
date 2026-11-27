package com.alvinho.coldchain.telemetria;

import com.alvinho.coldchain.dispositivo.Dispositivo;
import com.alvinho.coldchain.dispositivo.DispositivoService;
import com.alvinho.coldchain.excursao.ExcursaoService;
import com.alvinho.coldchain.shared.mqtt.LeitorJson;
import com.alvinho.coldchain.shared.mqtt.ManipuladorMqtt;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Grava cada leitura recebida e atualiza a temperatura extrema da excursão aberta, se houver. */
@Component
public class TelemetriaHandler implements ManipuladorMqtt {

    private static final Duration JANELA_REPETICAO = Duration.ofSeconds(30);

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
        Instant agora = Instant.now(clock);
        // Só considera repetida a mensagem com o mesmo número nos últimos 30 s: quando a
        // simulação reinicia, o ESP32 volta a contar do 1 e essas leituras são novas.
        if (leituras.existsByDispositivoAndSeqAndRecebidoEmAfter(dispositivo, p.seq(), agora.minus(JANELA_REPETICAO))) {
            return;
        }
        leituras.save(Leitura.de(p, dispositivo, agora));
        if (p.tempC() != null) {
            excursoes.atualizarExtremo(dispositivo, p.tempC());
        }
    }
}
