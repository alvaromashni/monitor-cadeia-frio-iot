package com.alvinho.coldchain.excursao;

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
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/** Período em que o refrigerador ficou em alerta: início, fim, duração e temperatura extrema. */
@Entity
@Table(name = "excursao")
public class Excursao {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dispositivo_id")
    private Dispositivo dispositivo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoExcursao tipo;

    @Column(nullable = false)
    private Instant inicio;

    private Instant fim;

    @Column(name = "temp_extrema")
    private Double tempExtrema;

    @Column(name = "duracao_s")
    private Long duracaoS;

    protected Excursao() {
    }

    public static Excursao abrir(Dispositivo dispositivo, TipoExcursao tipo, Instant inicio, double temp) {
        Excursao e = new Excursao();
        e.id = UUID.randomUUID();
        e.dispositivo = dispositivo;
        e.tipo = tipo;
        e.inicio = inicio;
        e.tempExtrema = temp;
        return e;
    }

    /** Guarda a maior temperatura (TEMP_ALTA, PORTA_ABERTA) ou a menor (TEMP_BAIXA) vista na excursão. */
    public void considerarTemperatura(double temp) {
        if (tempExtrema == null) {
            tempExtrema = temp;
        } else if (tipo == TipoExcursao.TEMP_BAIXA) {
            tempExtrema = Math.min(tempExtrema, temp);
        } else {
            tempExtrema = Math.max(tempExtrema, temp);
        }
    }

    public void fechar(Instant fim, double temp) {
        considerarTemperatura(temp);
        this.fim = fim;
        this.duracaoS = Duration.between(inicio, fim).toSeconds();
    }

    public boolean aberta() {
        return fim == null;
    }

    public UUID getId() { return id; }
    public TipoExcursao getTipo() { return tipo; }
    public Instant getInicio() { return inicio; }
    public Instant getFim() { return fim; }
    public Double getTempExtrema() { return tempExtrema; }
    public Long getDuracaoS() { return duracaoS; }
}
