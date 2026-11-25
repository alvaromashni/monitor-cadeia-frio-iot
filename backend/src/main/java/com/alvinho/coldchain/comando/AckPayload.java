package com.alvinho.coldchain.comando;

/** Confirmação publicada pelo ESP32 em comandos/ack logo depois de acionar o atuador. */
public record AckPayload(String deviceId, String id, String atuador, String acao, boolean ok, long procUs,
                         String estado, long tsMs) {
}
