package com.alvinho.coldchain.alerta;

import java.time.Instant;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/alertas")
public class AlertaController {

    private final AlertaService service;

    public AlertaController(AlertaService service) {
        this.service = service;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<AlertaResposta> listar(@RequestParam(defaultValue = "false") boolean abertos) {
        return service.listar(abertos).stream().map(AlertaResposta::de).toList();
    }

    public record AlertaResposta(String dispositivo, TipoAlerta tipo, String mensagem,
                                 Instant criadoEm, Instant resolvidoEm) {
        static AlertaResposta de(Alerta a) {
            return new AlertaResposta(a.getDispositivo().getExternalId(), a.getTipo(), a.getMensagem(),
                    a.getCriadoEm(), a.getResolvidoEm());
        }
    }
}
