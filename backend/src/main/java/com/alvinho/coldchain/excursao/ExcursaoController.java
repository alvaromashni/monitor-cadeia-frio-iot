package com.alvinho.coldchain.excursao;

import com.alvinho.coldchain.dispositivo.DispositivoService;
import java.time.Instant;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dispositivos/{externalId}/excursoes")
public class ExcursaoController {

    private final DispositivoService dispositivos;
    private final ExcursaoService excursoes;

    public ExcursaoController(DispositivoService dispositivos, ExcursaoService excursoes) {
        this.dispositivos = dispositivos;
        this.excursoes = excursoes;
    }

    @GetMapping
    public List<ExcursaoResposta> listar(@PathVariable String externalId) {
        return excursoes.listar(dispositivos.buscar(externalId)).stream().map(ExcursaoResposta::de).toList();
    }

    public record ExcursaoResposta(TipoExcursao tipo, Instant inicio, Instant fim, Double tempExtrema, Long duracaoS) {
        static ExcursaoResposta de(Excursao e) {
            return new ExcursaoResposta(e.getTipo(), e.getInicio(), e.getFim(), e.getTempExtrema(), e.getDuracaoS());
        }
    }
}
