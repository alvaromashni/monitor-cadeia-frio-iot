package com.alvinho.coldchain.shared.mqtt;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import jakarta.annotation.PreDestroy;

/**
 * Mantém a conexão do servidor com o broker MQTT (cliente Eclipse Paho).
 * Conecta quando a aplicação sobe, assina os tópicos de todos os manipuladores,
 * reconecta sozinho se a conexão cair e oferece {@link #publicar} aos serviços.
 */
@Component
public class MqttConexao implements MqttCallbackExtended, PublicadorMqtt {

    private static final Logger log = LoggerFactory.getLogger(MqttConexao.class);
    private static final int QOS_ASSINATURA = 1;

    private final MqttProperties props;
    private final RoteadorMensagens roteador;
    private MqttClient cliente;

    public MqttConexao(MqttProperties props, RoteadorMensagens roteador) {
        this.props = props;
        this.roteador = roteador;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void conectar() throws MqttException {
        String clientId = props.clientId() + "-" + Long.toHexString(System.nanoTime() & 0xFFFF);
        cliente = new MqttClient(props.url(), clientId, new MemoryPersistence());
        cliente.setCallback(this);

        MqttConnectOptions opcoes = new MqttConnectOptions();
        opcoes.setAutomaticReconnect(true);
        opcoes.setCleanSession(true);
        opcoes.setKeepAliveInterval(30);
        opcoes.setConnectionTimeout(10);

        log.info("Conectando ao broker MQTT {} como {}", props.url(), clientId);
        cliente.connect(opcoes);
    }

    @Override
    public void connectComplete(boolean reconexao, String servidor) {
        List<String> topicos = roteador.topicosAssinados();
        try {
            for (String topico : topicos) {
                cliente.subscribe(topico, QOS_ASSINATURA);
            }
            log.info("{} ao broker {}; tópicos assinados: {}", reconexao ? "Reconectado" : "Conectado", servidor, topicos);
        } catch (MqttException e) {
            log.error("Falha ao assinar os tópicos: {}", e.getMessage(), e);
        }
    }

    @Override
    public void connectionLost(Throwable causa) {
        log.warn("Conexão MQTT perdida ({}); o Paho tentará reconectar", causa == null ? "?" : causa.getMessage());
    }

    @Override
    public void messageArrived(String topico, MqttMessage mensagem) {
        roteador.rotear(topico, new String(mensagem.getPayload(), StandardCharsets.UTF_8));
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken token) {
        // nada a fazer: as confirmações de comando chegam pelo tópico comandos/ack
    }

    @Override
    public void publicar(String topico, String payload, int qos) {
        if (cliente == null || !cliente.isConnected()) {
            throw new IllegalStateException("Servidor não está conectado ao broker MQTT");
        }
        try {
            MqttMessage mensagem = new MqttMessage(payload.getBytes(StandardCharsets.UTF_8));
            mensagem.setQos(qos);
            cliente.publish(topico, mensagem);
        } catch (MqttException e) {
            throw new IllegalStateException("Falha ao publicar em " + topico + ": " + e.getMessage(), e);
        }
    }

    @PreDestroy
    public void desconectar() {
        try {
            if (cliente != null && cliente.isConnected()) {
                cliente.disconnect();
            }
        } catch (MqttException e) {
            log.warn("Erro ao desconectar do broker: {}", e.getMessage());
        }
    }
}
