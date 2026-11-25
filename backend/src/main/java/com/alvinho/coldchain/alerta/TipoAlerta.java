package com.alvinho.coldchain.alerta;

import java.util.Optional;

public enum TipoAlerta {
    PORTA_ABERTA,
    TEMP_ALTA,
    TEMP_BAIXA,
    SEM_COMUNICACAO;

    /** Converte o nome de estado enviado pelo ESP32; NORMAL não é alerta. */
    public static Optional<TipoAlerta> doEstado(String estado) {
        if (estado == null) {
            return Optional.empty();
        }
        return switch (estado) {
            case "PORTA_ABERTA" -> Optional.of(PORTA_ABERTA);
            case "TEMP_ALTA" -> Optional.of(TEMP_ALTA);
            case "TEMP_BAIXA" -> Optional.of(TEMP_BAIXA);
            default -> Optional.empty();
        };
    }
}
