package com.alvinho.coldchain.telemetria;

import com.alvinho.coldchain.dispositivo.Dispositivo;
import com.alvinho.coldchain.dispositivo.DispositivoService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dispositivos/{externalId}/leituras")
public class TelemetriaController {

    private final DispositivoService dispositivos;
    private final LeituraRepository leituras;
    private final Clock clock;

    public TelemetriaController(DispositivoService dispositivos, LeituraRepository leituras, Clock clock) {
        this.dispositivos = dispositivos;
        this.leituras = leituras;
        this.clock = clock;
    }

    @GetMapping
    public List<LeituraResposta> listar(@PathVariable String externalId,
                                        @RequestParam(defaultValue = "30") long minutos) {
        Dispositivo d = dispositivos.buscar(externalId);
        Instant desde = Instant.now(clock).minus(Duration.ofMinutes(minutos));
        return leituras.findByDispositivoAndRecebidoEmAfterOrderByRecebidoEmAsc(d, desde).stream()
                .map(LeituraResposta::de).toList();
    }

    public record LeituraResposta(Instant recebidoEm, Double tempC, boolean portaAberta, String estado,
                                  boolean releLigado, long seq) {
        static LeituraResposta de(Leitura l) {
            return new LeituraResposta(l.getRecebidoEm(), l.getTempC(), l.isPortaAberta(), l.getEstado(),
                    l.isReleLigado(), l.getSeq());
        }
    }
}
