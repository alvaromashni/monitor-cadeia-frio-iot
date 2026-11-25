package com.alvinho.coldchain.excursao;

import com.alvinho.coldchain.dispositivo.Dispositivo;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExcursaoRepository extends JpaRepository<Excursao, UUID> {

    Optional<Excursao> findFirstByDispositivoAndFimIsNullOrderByInicioDesc(Dispositivo dispositivo);

    List<Excursao> findTop50ByDispositivoOrderByInicioDesc(Dispositivo dispositivo);
}
