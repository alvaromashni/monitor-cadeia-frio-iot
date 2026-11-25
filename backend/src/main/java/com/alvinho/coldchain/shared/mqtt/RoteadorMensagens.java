package com.alvinho.coldchain.shared.mqtt;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Separa o tópico em deviceId e sufixo e encaminha a mensagem ao manipulador correspondente. */
@Component
public class RoteadorMensagens {

    private static final Logger log = LoggerFactory.getLogger(RoteadorMensagens.class);

    private final String prefixo;
    private final Map<String, ManipuladorMqtt> porSufixo;

    public RoteadorMensagens(MqttProperties props, List<ManipuladorMqtt> manipuladores) {
        this.prefixo = props.prefixo() + "/";
        this.porSufixo = manipuladores.stream()
                .collect(Collectors.toMap(ManipuladorMqtt::sufixo, Function.identity()));
    }

    /** Tópicos que o servidor deve assinar, um por manipulador: prefixo/+/sufixo. */
    public List<String> topicosAssinados() {
        return porSufixo.keySet().stream().sorted().map(s -> prefixo + "+/" + s).toList();
    }

    public void rotear(String topico, String payload) {
        Optional<TopicoDividido> partes = dividir(topico);
        if (partes.isEmpty()) {
            log.warn("Tópico fora do padrão ignorado: {}", topico);
            return;
        }
        ManipuladorMqtt manipulador = porSufixo.get(partes.get().sufixo());
        if (manipulador == null) {
            return;
        }
        try {
            manipulador.tratar(partes.get().deviceId(), payload);
        } catch (RuntimeException e) {
            // Uma mensagem com problema não pode derrubar a conexão MQTT.
            log.error("Erro ao tratar mensagem de {}: {}", topico, e.getMessage(), e);
        }
    }

    Optional<TopicoDividido> dividir(String topico) {
        if (!topico.startsWith(prefixo)) {
            return Optional.empty();
        }
        String resto = topico.substring(prefixo.length());
        int barra = resto.indexOf('/');
        if (barra <= 0 || barra == resto.length() - 1) {
            return Optional.empty();
        }
        return Optional.of(new TopicoDividido(resto.substring(0, barra), resto.substring(barra + 1)));
    }

    record TopicoDividido(String deviceId, String sufixo) {
    }
}
