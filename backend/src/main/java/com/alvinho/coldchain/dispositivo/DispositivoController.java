package com.alvinho.coldchain.dispositivo;

import java.time.Instant;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dispositivos")
public class DispositivoController {

    private final DispositivoService service;

    public DispositivoController(DispositivoService service) {
        this.service = service;
    }

    @GetMapping
    public List<DispositivoResposta> listar() {
        return service.listar().stream().map(DispositivoResposta::de).toList();
    }

    public record DispositivoResposta(String externalId, boolean online, Instant ultimoContatoEm) {
        static DispositivoResposta de(Dispositivo d) {
            return new DispositivoResposta(d.getExternalId(), d.isOnline(), d.getUltimoContatoEm());
        }
    }
}
