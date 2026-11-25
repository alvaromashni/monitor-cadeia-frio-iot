package com.alvinho.coldchain.alerta;

import com.alvinho.coldchain.dispositivo.Dispositivo;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AlertaService {

    private static final Logger log = LoggerFactory.getLogger(AlertaService.class);

    private final AlertaRepository repository;
    private final Clock clock;

    public AlertaService(AlertaRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    /** Abre um alerta, a menos que já exista um aberto do mesmo tipo para o dispositivo. */
    @Transactional
    public void abrir(Dispositivo dispositivo, TipoAlerta tipo, String mensagem) {
        if (repository.findFirstByDispositivoAndTipoAndResolvidoEmIsNull(dispositivo, tipo).isPresent()) {
            return;
        }
        repository.save(Alerta.abrir(dispositivo, tipo, mensagem, Instant.now(clock)));
        log.warn("ALERTA {} em {}: {}", tipo, dispositivo.getExternalId(), mensagem);
    }

    @Transactional
    public void resolver(Dispositivo dispositivo, TipoAlerta tipo) {
        repository.findFirstByDispositivoAndTipoAndResolvidoEmIsNull(dispositivo, tipo).ifPresent(a -> {
            a.resolver(Instant.now(clock));
            log.info("Alerta {} em {} resolvido", tipo, dispositivo.getExternalId());
        });
    }

    @Transactional(readOnly = true)
    public List<Alerta> listar(boolean somenteAbertos) {
        return somenteAbertos
                ? repository.findByResolvidoEmIsNullOrderByCriadoEmDesc()
                : repository.findTop50ByOrderByCriadoEmDesc();
    }
}
