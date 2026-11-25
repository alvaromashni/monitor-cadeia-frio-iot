package com.alvinho.coldchain.alerta;

import com.alvinho.coldchain.dispositivo.Dispositivo;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlertaRepository extends JpaRepository<Alerta, UUID> {

    Optional<Alerta> findFirstByDispositivoAndTipoAndResolvidoEmIsNull(Dispositivo dispositivo, TipoAlerta tipo);

    List<Alerta> findByResolvidoEmIsNullOrderByCriadoEmDesc();

    List<Alerta> findTop50ByOrderByCriadoEmDesc();
}
