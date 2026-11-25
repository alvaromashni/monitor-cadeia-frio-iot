package com.alvinho.coldchain.shared.mqtt;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuração da conexão MQTT.
 *
 * @param url      endereço do broker, por exemplo tcp://broker.hivemq.com:1883
 * @param prefixo  primeiro nível dos tópicos (coldchain-alvinho)
 * @param clientId identificador deste servidor no broker
 */
@ConfigurationProperties(prefix = "coldchain.mqtt")
public record MqttProperties(String url, String prefixo, String clientId) {

    /** Monta o tópico completo de um dispositivo: prefixo/deviceId/sufixo. */
    public String topico(String deviceId, String sufixo) {
        return prefixo + "/" + deviceId + "/" + sufixo;
    }
}
