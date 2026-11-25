package com.alvinho.coldchain.alerta;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.alvinho.coldchain.dispositivo.Dispositivo;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AlertaServiceTest {

    private static final Instant T0 = Instant.parse("2026-11-20T12:00:00Z");

    private final AlertaRepository repository = mock(AlertaRepository.class);
    private final AlertaService service = new AlertaService(repository, Clock.fixed(T0, ZoneOffset.UTC));
    private final Dispositivo dispositivo = Dispositivo.registrar("geladeira-01", T0);

    @Test
    void naoDeveDuplicarAlertaQuandoJaExisteUmAbertoDoMesmoTipo() {
        Alerta existente = Alerta.abrir(dispositivo, TipoAlerta.PORTA_ABERTA, "porta", T0);
        when(repository.findFirstByDispositivoAndTipoAndResolvidoEmIsNull(dispositivo, TipoAlerta.PORTA_ABERTA))
                .thenReturn(Optional.of(existente));

        service.abrir(dispositivo, TipoAlerta.PORTA_ABERTA, "porta de novo");

        verify(repository, never()).save(any());
    }

    @Test
    void deveRegistrarHorarioAoResolverAlerta() {
        Alerta aberto = Alerta.abrir(dispositivo, TipoAlerta.TEMP_BAIXA, "frio", T0.minusSeconds(60));
        when(repository.findFirstByDispositivoAndTipoAndResolvidoEmIsNull(dispositivo, TipoAlerta.TEMP_BAIXA))
                .thenReturn(Optional.of(aberto));

        service.resolver(dispositivo, TipoAlerta.TEMP_BAIXA);

        assertThat(aberto.aberto()).isFalse();
        assertThat(aberto.getResolvidoEm()).isEqualTo(T0);
    }
}
