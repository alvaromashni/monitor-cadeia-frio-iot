package com.alvinho.coldchain.excursao;

import java.util.Optional;

public enum TipoExcursao {
    PORTA_ABERTA,
    TEMP_ALTA,
    TEMP_BAIXA;

    public static Optional<TipoExcursao> doEstado(String estado) {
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
