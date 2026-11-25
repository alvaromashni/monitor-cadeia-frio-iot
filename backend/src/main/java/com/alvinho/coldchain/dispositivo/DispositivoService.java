package com.alvinho.coldchain.dispositivo;

import com.alvinho.coldchain.alerta.AlertaService;
import com.alvinho.coldchain.alerta.TipoAlerta;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DispositivoService {

    private final DispositivoRepository repository;
    private final AlertaService alertaService;
    private final Clock clock;

    public DispositivoService(DispositivoRepository repository, AlertaService alertaService, Clock clock) {
        this.repository = repository;
        this.alertaService = alertaService;
        this.clock = clock;
    }

    /**
     * Chamado a cada mensagem do dispositivo: cria o cadastro na primeira vez, atualiza o
     * último contato e encerra um eventual alerta de falta de comunicação.
     */
    @Transactional
    public Dispositivo registrarContato(String externalId) {
        Instant agora = Instant.now(clock);
        Dispositivo dispositivo = repository.findByExternalId(externalId)
                .orElseGet(() -> repository.save(Dispositivo.registrar(externalId, agora)));
        dispositivo.registrarContato(agora);
        alertaService.resolver(dispositivo, TipoAlerta.SEM_COMUNICACAO);
        return dispositivo;
    }

    /** Last will do broker: o dispositivo caiu sem se despedir. */
    @Transactional
    public void marcarOffline(String externalId) {
        repository.findByExternalId(externalId).ifPresent(d -> {
            d.marcarOffline();
            alertaService.abrir(d, TipoAlerta.SEM_COMUNICACAO, "Broker informou que o dispositivo ficou offline (last will)");
        });
    }

    @Transactional(readOnly = true)
    public Dispositivo buscar(String externalId) {
        return repository.findByExternalId(externalId)
                .orElseThrow(() -> new NoSuchElementException("Dispositivo não encontrado: " + externalId));
    }

    @Transactional(readOnly = true)
    public List<Dispositivo> listar() {
        return repository.findAll();
    }
}
