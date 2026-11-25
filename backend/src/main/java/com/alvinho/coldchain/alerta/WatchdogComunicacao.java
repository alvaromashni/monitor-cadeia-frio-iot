package com.alvinho.coldchain.alerta;

import com.alvinho.coldchain.dispositivo.Dispositivo;
import com.alvinho.coldchain.dispositivo.DispositivoRepository;
import java.time.Clock;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Verifica periodicamente se algum dispositivo parou de enviar telemetria.
 * Um dispositivo desligado não consegue avisar que parou, por isso esta
 * verificação só pode ser feita no servidor.
 */
@Component
public class WatchdogComunicacao {

    private final DispositivoRepository dispositivos;
    private final AlertaService alertaService;
    private final Clock clock;
    private final long limiteSegundos;

    public WatchdogComunicacao(DispositivoRepository dispositivos, AlertaService alertaService, Clock clock,
                               @Value("${coldchain.watchdog.limite-silencio-s}") long limiteSegundos) {
        this.dispositivos = dispositivos;
        this.alertaService = alertaService;
        this.clock = clock;
        this.limiteSegundos = limiteSegundos;
    }

    @Scheduled(fixedDelayString = "${coldchain.watchdog.verificacao-ms}")
    @Transactional
    public void verificar() {
        Instant agora = Instant.now(clock);
        for (Dispositivo d : dispositivos.findAll()) {
            if (d.silenciosoDesde(agora, limiteSegundos)) {
                d.marcarOffline();
                alertaService.abrir(d, TipoAlerta.SEM_COMUNICACAO,
                        "Nenhuma leitura recebida há mais de " + limiteSegundos + " s");
            }
        }
    }
}
