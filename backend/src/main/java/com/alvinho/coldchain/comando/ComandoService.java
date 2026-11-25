package com.alvinho.coldchain.comando;

import com.alvinho.coldchain.dispositivo.Dispositivo;
import com.alvinho.coldchain.dispositivo.DispositivoService;
import com.alvinho.coldchain.medicao.MedicaoService;
import com.alvinho.coldchain.medicao.TipoMedicao;
import com.alvinho.coldchain.shared.mqtt.LeitorJson;
import com.alvinho.coldchain.shared.mqtt.MqttProperties;
import com.alvinho.coldchain.shared.mqtt.PublicadorMqtt;
import java.time.Clock;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

/**
 * Envia comandos ao ESP32 pelo tópico comandos e mede, com o relógio do servidor,
 * o tempo até a confirmação chegar em comandos/ack. Esse tempo de ida e volta é o
 * "tempo entre o envio do comando e a ação do atuador" relatado no artigo.
 */
@Service
public class ComandoService {

    static final long VALIDADE_MS = 30_000;

    private final PublicadorMqtt publicador;
    private final MqttProperties props;
    private final LeitorJson json;
    private final DispositivoService dispositivos;
    private final MedicaoService medicoes;
    private final Clock clock;
    private final Map<String, Pendente> pendentes = new ConcurrentHashMap<>();

    public ComandoService(@Lazy PublicadorMqtt publicador, MqttProperties props, LeitorJson json,
                          DispositivoService dispositivos, MedicaoService medicoes, Clock clock) {
        this.publicador = publicador;
        this.props = props;
        this.json = json;
        this.dispositivos = dispositivos;
        this.medicoes = medicoes;
        this.clock = clock;
    }

    public ComandoEnviado enviar(String externalId, ComandoRequest pedido) {
        descartarVencidos();
        String id = UUID.randomUUID().toString().substring(0, 8);
        String payload = json.escrever(Map.of("id", id, "atuador", pedido.atuador(), "acao", pedido.acao()));
        pendentes.put(id, new Pendente(externalId, pedido.atuador(), clock.millis()));
        publicador.publicar(props.topico(externalId, "comandos"), payload, 1);
        return new ComandoEnviado(id, pedido.atuador(), pedido.acao());
    }

    /** Chamado quando o ack chega. Retorna o tempo de ida e volta, se o comando era conhecido. */
    public Optional<Double> confirmar(String externalId, AckPayload ack) {
        Pendente p = pendentes.remove(ack.id());
        if (p == null || !p.externalId().equals(externalId)) {
            return Optional.empty();
        }
        double ms = clock.millis() - p.enviadoEmMs();
        if (ack.ok() && "testar".equals(ack.acao())) {
            Dispositivo d = dispositivos.registrarContato(externalId);
            medicoes.registrar(d, TipoMedicao.ATUADOR, p.atuador(), ms);
        }
        return Optional.of(ms);
    }

    private void descartarVencidos() {
        long agora = clock.millis();
        pendentes.values().removeIf(p -> agora - p.enviadoEmMs() > VALIDADE_MS);
    }

    record Pendente(String externalId, String atuador, long enviadoEmMs) {
    }

    public record ComandoEnviado(String id, String atuador, String acao) {
    }
}
