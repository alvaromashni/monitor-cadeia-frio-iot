package com.alvinho.coldchain.comando;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Pedido de comando vindo da página web: testar um atuador ou silenciar o buzzer. */
public record ComandoRequest(
        @NotBlank @Pattern(regexp = "rele|buzzer|led") String atuador,
        @NotBlank @Pattern(regexp = "testar|silenciar") String acao) {
}
