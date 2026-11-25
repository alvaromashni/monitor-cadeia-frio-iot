package com.alvinho.coldchain.shared.mqtt;

/**
 * Trata as mensagens de um tipo de tópico. Cada funcionalidade (telemetria, eventos,
 * comandos...) registra o seu manipulador, e o {@link RoteadorMensagens} entrega a
 * mensagem certa a cada um.
 */
public interface ManipuladorMqtt {

    /** Parte final do tópico, depois de prefixo/deviceId/. Ex.: "telemetria", "comandos/ack". */
    String sufixo();

    void tratar(String deviceId, String payload);
}
