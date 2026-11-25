package com.alvinho.coldchain.telemetria;

import com.alvinho.coldchain.dispositivo.Dispositivo;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "leitura")
public class Leitura {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dispositivo_id")
    private Dispositivo dispositivo;

    @Column(name = "temp_c")
    private Double tempC;

    @Column(name = "porta_aberta", nullable = false)
    private boolean portaAberta;

    @Column(nullable = false)
    private String estado;

    @Column(name = "rele_ligado", nullable = false)
    private boolean releLigado;

    @Column(nullable = false)
    private long seq;

    /** Horário informado pelo ESP32 (NTP); nulo se o relógio do dispositivo ainda não sincronizou. */
    @Column(name = "device_ts")
    private Instant deviceTs;

    @Column(name = "recebido_em", nullable = false)
    private Instant recebidoEm;

    protected Leitura() {
    }

    public static Leitura de(TelemetriaPayload p, Dispositivo dispositivo, Instant recebidoEm) {
        Leitura l = new Leitura();
        l.id = UUID.randomUUID();
        l.dispositivo = dispositivo;
        l.tempC = p.tempC();
        l.portaAberta = p.portaAberta();
        l.estado = p.estado();
        l.releLigado = p.releLigado();
        l.seq = p.seq();
        l.deviceTs = p.tsMs() > 0 ? Instant.ofEpochMilli(p.tsMs()) : null;
        l.recebidoEm = recebidoEm;
        return l;
    }

    public UUID getId() { return id; }
    public Double getTempC() { return tempC; }
    public boolean isPortaAberta() { return portaAberta; }
    public String getEstado() { return estado; }
    public boolean isReleLigado() { return releLigado; }
    public long getSeq() { return seq; }
    public Instant getDeviceTs() { return deviceTs; }
    public Instant getRecebidoEm() { return recebidoEm; }
}
