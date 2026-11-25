package com.alvinho.coldchain.medicao;

import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/medicoes")
public class MedicaoController {

    private final MedicaoService service;

    public MedicaoController(MedicaoService service) {
        this.service = service;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<MedicaoResposta> listar() {
        return service.listar().stream().map(MedicaoResposta::de).toList();
    }

    @GetMapping(value = "/csv", produces = "text/csv")
    public ResponseEntity<String> csv() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=medicoes.csv")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(service.exportarCsv());
    }

    /** Apaga as medições antes de uma nova campanha de testes. */
    @DeleteMapping
    public ResponseEntity<Void> limpar() {
        service.limpar();
        return ResponseEntity.noContent().build();
    }

    public record MedicaoResposta(Instant criadoEm, String dispositivo, TipoMedicao tipo, String componente,
                                  double tempoMs) {
        static MedicaoResposta de(Medicao m) {
            return new MedicaoResposta(m.getCriadoEm(), m.getDispositivo().getExternalId(), m.getTipo(),
                    m.getComponente(), m.getTempoMs());
        }
    }
}
