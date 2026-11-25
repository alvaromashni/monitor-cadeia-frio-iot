package com.alvinho.coldchain.excursao;

import com.alvinho.coldchain.alerta.AlertaService;
import com.alvinho.coldchain.alerta.TipoAlerta;
import com.alvinho.coldchain.dispositivo.Dispositivo;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Transforma os eventos de mudança de estado em excursões e alertas:
 * ao sair de um estado de alerta, fecha a excursão e resolve o alerta;
 * ao entrar em um, abre uma nova excursão e um novo alerta.
 */
@Service
public class ExcursaoService {

    private final ExcursaoRepository repository;
    private final AlertaService alertaService;
    private final Clock clock;

    public ExcursaoService(ExcursaoRepository repository, AlertaService alertaService, Clock clock) {
        this.repository = repository;
        this.alertaService = alertaService;
        this.clock = clock;
    }

    @Transactional
    public void processarEvento(Dispositivo dispositivo, EventoPayload evento) {
        Instant agora = Instant.now(clock);

        TipoAlerta.doEstado(evento.de()).ifPresent(tipo -> alertaService.resolver(dispositivo, tipo));
        repository.findFirstByDispositivoAndFimIsNullOrderByInicioDesc(dispositivo)
                .ifPresent(aberta -> aberta.fechar(agora, evento.tempC()));

        TipoExcursao.doEstado(evento.para()).ifPresent(tipo ->
                repository.save(Excursao.abrir(dispositivo, tipo, agora, evento.tempC())));
        TipoAlerta.doEstado(evento.para()).ifPresent(tipo ->
                alertaService.abrir(dispositivo, tipo, mensagem(tipo, evento.tempC())));
    }

    @Transactional
    public void atualizarExtremo(Dispositivo dispositivo, double tempC) {
        repository.findFirstByDispositivoAndFimIsNullOrderByInicioDesc(dispositivo)
                .ifPresent(e -> e.considerarTemperatura(tempC));
    }

    @Transactional(readOnly = true)
    public List<Excursao> listar(Dispositivo dispositivo) {
        return repository.findTop50ByDispositivoOrderByInicioDesc(dispositivo);
    }

    private static String mensagem(TipoAlerta tipo, double tempC) {
        return switch (tipo) {
            case PORTA_ABERTA -> "Porta aberta além do tempo permitido";
            case TEMP_ALTA -> String.format("Temperatura acima de +8 °C (%.1f °C); refrigeração de emergência ligada", tempC);
            case TEMP_BAIXA -> String.format("Temperatura abaixo de +2 °C (%.1f °C); risco de congelamento", tempC);
            case SEM_COMUNICACAO -> "Dispositivo sem comunicação";
        };
    }
}
