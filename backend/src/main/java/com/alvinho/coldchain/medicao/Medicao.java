package com.alvinho.coldchain.medicao;

import com.alvinho.coldchain.dispositivo.Dispositivo;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Uma medição de tempo de resposta, usada na tabela e nos gráficos da seção de Resultados. */
@Entity
@Table(name = "medicao")
public class Medicao {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dispositivo_id")
    private Dispositivo dispositivo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoMedicao tipo;

    @Column(nullable = false)
    private String componente;

    @Column(name = "tempo_ms", nullable = false)
    private double tempoMs;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    protected Medicao() {
    }

    public static Medicao registrar(Dispositivo dispositivo, TipoMedicao tipo, String componente,
                                    double tempoMs, Instant agora) {
        Medicao m = new Medicao();
        m.id = UUID.randomUUID();
        m.dispositivo = dispositivo;
        m.tipo = tipo;
        m.componente = componente;
        m.tempoMs = tempoMs;
        m.criadoEm = agora;
        return m;
    }

    public UUID getId() { return id; }
    public Dispositivo getDispositivo() { return dispositivo; }
    public TipoMedicao getTipo() { return tipo; }
    public String getComponente() { return componente; }
    public double getTempoMs() { return tempoMs; }
    public Instant getCriadoEm() { return criadoEm; }
}
