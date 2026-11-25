package com.alvinho.coldchain.comando;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dispositivos/{externalId}/comandos")
public class ComandoController {

    private final ComandoService service;

    public ComandoController(ComandoService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ComandoService.ComandoEnviado enviar(@PathVariable String externalId,
                                                @Valid @RequestBody ComandoRequest pedido) {
        return service.enviar(externalId, pedido);
    }
}
