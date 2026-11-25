package com.alvinho.coldchain.excursao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.alvinho.coldchain.alerta.AlertaService;
import com.alvinho.coldchain.alerta.TipoAlerta;
import com.alvinho.coldchain.dispositivo.Dispositivo;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ExcursaoServiceTest {

    private static final Instant T0 = Instant.parse("2026-11-20T12:00:00Z");

    private ExcursaoRepository repository;
    private AlertaService alertas;
    private Dispositivo dispositivo;

    @BeforeEach
    void preparar() {
        repository = mock(ExcursaoRepository.class);
        alertas = mock(AlertaService.class);
        dispositivo = Dispositivo.registrar("geladeira-01", T0);
    }

    private ExcursaoService servicoEm(Instant agora) {
        return new ExcursaoService(repository, alertas, Clock.fixed(agora, ZoneOffset.UTC));
    }

    private static EventoPayload evento(String de, String para, double temp) {
        return new EventoPayload("geladeira-01", de, para, temp, false, 1, 0);
    }

    @Test
    void deveAbrirExcursaoEAlertaQuandoEstadoMudaParaTempAlta() {
        when(repository.findFirstByDispositivoAndFimIsNullOrderByInicioDesc(dispositivo)).thenReturn(Optional.empty());

        servicoEm(T0).processarEvento(dispositivo, evento("NORMAL", "TEMP_ALTA", 8.4));

        ArgumentCaptor<Excursao> salva = ArgumentCaptor.forClass(Excursao.class);
        verify(repository).save(salva.capture());
        assertThat(salva.getValue().getTipo()).isEqualTo(TipoExcursao.TEMP_ALTA);
        assertThat(salva.getValue().getInicio()).isEqualTo(T0);
        assertThat(salva.getValue().aberta()).isTrue();
        verify(alertas).abrir(eq(dispositivo), eq(TipoAlerta.TEMP_ALTA), anyString());
    }

    @Test
    void deveFecharExcursaoComDuracaoQuandoVoltaAoNormal() {
        Excursao aberta = Excursao.abrir(dispositivo, TipoExcursao.TEMP_ALTA, T0, 8.4);
        aberta.considerarTemperatura(10.2);
        when(repository.findFirstByDispositivoAndFimIsNullOrderByInicioDesc(dispositivo)).thenReturn(Optional.of(aberta));

        servicoEm(T0.plusSeconds(95)).processarEvento(dispositivo, evento("TEMP_ALTA", "NORMAL", 7.5));

        assertThat(aberta.aberta()).isFalse();
        assertThat(aberta.getDuracaoS()).isEqualTo(95);
        assertThat(aberta.getTempExtrema()).isEqualTo(10.2);
        verify(alertas).resolver(dispositivo, TipoAlerta.TEMP_ALTA);
        verify(repository, never()).save(any());
    }

    @Test
    void deveGuardarAMenorTemperaturaNaExcursaoDeCongelamento() {
        Excursao congelamento = Excursao.abrir(dispositivo, TipoExcursao.TEMP_BAIXA, T0, 1.8);
        congelamento.considerarTemperatura(0.4);
        congelamento.considerarTemperatura(1.1);

        assertThat(congelamento.getTempExtrema()).isEqualTo(0.4);
    }
}
