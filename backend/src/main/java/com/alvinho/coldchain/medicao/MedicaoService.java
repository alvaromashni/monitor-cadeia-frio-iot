package com.alvinho.coldchain.medicao;

import com.alvinho.coldchain.dispositivo.Dispositivo;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MedicaoService {

    private static final Logger log = LoggerFactory.getLogger(MedicaoService.class);

    private final MedicaoRepository repository;
    private final Clock clock;

    public MedicaoService(MedicaoRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional
    public Medicao registrar(Dispositivo dispositivo, TipoMedicao tipo, String componente, double tempoMs) {
        log.info("Medição {} {}: {} ms", tipo, componente, String.format(Locale.ROOT, "%.1f", tempoMs));
        return repository.save(Medicao.registrar(dispositivo, tipo, componente, tempoMs, Instant.now(clock)));
    }

    @Transactional(readOnly = true)
    public List<Medicao> listar() {
        return repository.findAllByOrderByCriadoEmAsc();
    }

    /** CSV usado pelo script medicoes/graficos.py para gerar a tabela e os gráficos do artigo. */
    @Transactional(readOnly = true)
    public String exportarCsv() {
        StringBuilder csv = new StringBuilder("criado_em,dispositivo,tipo,componente,tempo_ms\n");
        for (Medicao m : listar()) {
            csv.append(m.getCriadoEm()).append(',')
               .append(m.getDispositivo().getExternalId()).append(',')
               .append(m.getTipo()).append(',')
               .append(m.getComponente()).append(',')
               .append(String.format(Locale.ROOT, "%.3f", m.getTempoMs())).append('\n');
        }
        return csv.toString();
    }

    @Transactional
    public void limpar() {
        repository.deleteAllInBatch();
    }
}
