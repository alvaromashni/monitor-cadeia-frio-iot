package com.alvinho.coldchain.excursao;

/** Mensagem do tópico eventos, publicada pelo ESP32 a cada mudança de estado. */
public record EventoPayload(String deviceId, String de, String para, double tempC, boolean portaAberta,
                            long seq, long tsMs) {
}
