package com.alvinho.coldchain.telemetria;

import com.alvinho.coldchain.dispositivo.Dispositivo;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeituraRepository extends JpaRepository<Leitura, UUID> {

    List<Leitura> findByDispositivoAndRecebidoEmAfterOrderByRecebidoEmAsc(Dispositivo dispositivo, Instant desde);

    boolean existsByDispositivoAndSeqAndRecebidoEmAfter(Dispositivo dispositivo, long seq, Instant desde);
}
