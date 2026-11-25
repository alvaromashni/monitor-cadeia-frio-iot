package com.alvinho.coldchain.alerta;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.alvinho.coldchain.dispositivo.Dispositivo;
import com.alvinho.coldchain.dispositivo.DispositivoRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class WatchdogComunicacaoTest {

    private static final Instant T0 = Instant.parse("2026-11-20T12:00:00Z");

    private final DispositivoRepository repository = mock(DispositivoRepository.class);
    private final AlertaService alertas = mock(AlertaService.class);

    private WatchdogComunicacao watchdogEm(Instant agora) {
        return new WatchdogComunicacao(repository, alertas, Clock.fixed(agora, ZoneOffset.UTC), 20);
    }

    @Test
    void deveCriarAlertaSemComunicacaoQuandoDispositivoFicaSilencioso() {
        Dispositivo d = Dispositivo.registrar("geladeira-01", T0);
        d.registrarContato(T0);
        when(repository.findAll()).thenReturn(List.of(d));

        watchdogEm(T0.plusSeconds(25)).verificar();

        verify(alertas).abrir(eq(d), eq(TipoAlerta.SEM_COMUNICACAO), anyString());
    }

    @Test
    void naoDeveCriarAlertaQuandoDispositivoComunicouDentroDoLimite() {
        Dispositivo d = Dispositivo.registrar("geladeira-01", T0);
        d.registrarContato(T0);
        when(repository.findAll()).thenReturn(List.of(d));

        watchdogEm(T0.plusSeconds(10)).verificar();

        verify(alertas, never()).abrir(eq(d), eq(TipoAlerta.SEM_COMUNICACAO), anyString());
    }
}
