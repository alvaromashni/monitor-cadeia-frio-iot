package com.alvinho.coldchain.comando;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.alvinho.coldchain.dispositivo.Dispositivo;
import com.alvinho.coldchain.dispositivo.DispositivoService;
import com.alvinho.coldchain.medicao.MedicaoService;
import com.alvinho.coldchain.medicao.TipoMedicao;
import com.alvinho.coldchain.shared.mqtt.LeitorJson;
import com.alvinho.coldchain.shared.mqtt.MqttProperties;
import com.alvinho.coldchain.shared.mqtt.PublicadorMqtt;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ComandoServiceTest {

    /** Relógio que avança só quando o teste manda. */
    static class RelogioManual extends Clock {
        long ms = 1_000_000;
        @Override public ZoneId getZone() { return ZoneId.of("UTC"); }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return Instant.ofEpochMilli(ms); }
        @Override public long millis() { return ms; }
    }

    private final PublicadorMqtt publicador = mock(PublicadorMqtt.class);
    private final DispositivoService dispositivos = mock(DispositivoService.class);
    private final MedicaoService medicoes = mock(MedicaoService.class);
    private final RelogioManual relogio = new RelogioManual();
    private final ComandoService service = new ComandoService(publicador,
            new MqttProperties("tcp://localhost:1883", "coldchain-alvinho", "teste"),
            new LeitorJson(new ObjectMapper()), dispositivos, medicoes, relogio);

    @Test
    void devePublicarComandoNoTopicoDoDispositivo() {
        service.enviar("geladeira-01", new ComandoRequest("rele", "testar"));

        ArgumentCaptor<String> payload = ArgumentCaptor.forClass(String.class);
        verify(publicador).publicar(eq("coldchain-alvinho/geladeira-01/comandos"), payload.capture(), eq(1));
        assertThat(payload.getValue()).contains("\"atuador\":\"rele\"").contains("\"acao\":\"testar\"");
    }

    @Test
    void deveRegistrarTempoDeRespostaQuandoAckChega() {
        Dispositivo d = Dispositivo.registrar("geladeira-01", Instant.EPOCH);
        when(dispositivos.registrarContato("geladeira-01")).thenReturn(d);
        ComandoService.ComandoEnviado enviado = service.enviar("geladeira-01", new ComandoRequest("buzzer", "testar"));

        relogio.ms += 180;
        Optional<Double> tempo = service.confirmar("geladeira-01",
                new AckPayload("geladeira-01", enviado.id(), "buzzer", "testar", true, 40, "NORMAL", 0));

        assertThat(tempo).contains(180.0);
        verify(medicoes).registrar(d, TipoMedicao.ATUADOR, "buzzer", 180.0);
    }

    @Test
    void deveIgnorarAckDeComandoDesconhecido() {
        Optional<Double> tempo = service.confirmar("geladeira-01",
                new AckPayload("geladeira-01", "naoexiste", "led", "testar", true, 10, "NORMAL", 0));

        assertThat(tempo).isEmpty();
        verify(medicoes, never()).registrar(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                anyString(), org.mockito.ArgumentMatchers.anyDouble());
    }
}
