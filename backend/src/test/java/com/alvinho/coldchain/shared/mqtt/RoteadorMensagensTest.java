package com.alvinho.coldchain.shared.mqtt;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class RoteadorMensagensTest {

    static class ManipuladorDeTeste implements ManipuladorMqtt {
        final String sufixo;
        final List<String> recebidas = new ArrayList<>();
        ManipuladorDeTeste(String sufixo) { this.sufixo = sufixo; }
        @Override public String sufixo() { return sufixo; }
        @Override public void tratar(String deviceId, String payload) { recebidas.add(deviceId + ":" + payload); }
    }

    private final ManipuladorDeTeste telemetria = new ManipuladorDeTeste("telemetria");
    private final ManipuladorDeTeste ack = new ManipuladorDeTeste("comandos/ack");
    private final RoteadorMensagens roteador = new RoteadorMensagens(
            new MqttProperties("tcp://x:1883", "coldchain-alvinho", "t"), List.of(telemetria, ack));

    @Test
    void deveEncaminharMensagemParaOManipuladorDoSufixo() {
        roteador.rotear("coldchain-alvinho/geladeira-01/telemetria", "{}");
        roteador.rotear("coldchain-alvinho/geladeira-01/comandos/ack", "{\"id\":\"a\"}");

        assertThat(telemetria.recebidas).containsExactly("geladeira-01:{}");
        assertThat(ack.recebidas).containsExactly("geladeira-01:{\"id\":\"a\"}");
    }

    @Test
    void deveIgnorarTopicoDeOutroPrefixo() {
        roteador.rotear("outro/geladeira-01/telemetria", "{}");

        assertThat(telemetria.recebidas).isEmpty();
    }

    @Test
    void deveListarUmTopicoComCuringaPorManipulador() {
        assertThat(roteador.topicosAssinados()).containsExactlyInAnyOrder(
                "coldchain-alvinho/+/telemetria", "coldchain-alvinho/+/comandos/ack");
    }
}
