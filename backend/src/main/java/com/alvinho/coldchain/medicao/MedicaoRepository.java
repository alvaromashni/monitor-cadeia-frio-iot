package com.alvinho.coldchain.medicao;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MedicaoRepository extends JpaRepository<Medicao, UUID> {

    List<Medicao> findAllByOrderByCriadoEmAsc();
}
