package com.alvinho.coldchain.telemetria;

/** Mensagem do tópico telemetria, publicada pelo ESP32 a cada 5 s. tempC é nulo se a leitura falhou. */
public record TelemetriaPayload(String deviceId, Double tempC, boolean portaAberta, String estado,
                                boolean releLigado, long seq, long tsMs) {
}
