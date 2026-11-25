package com.alvinho.coldchain.shared.mqtt;

/** Publica mensagens no broker. Interface separada para que os serviços possam ser testados sem broker. */
public interface PublicadorMqtt {

    void publicar(String topico, String payload, int qos);
}
