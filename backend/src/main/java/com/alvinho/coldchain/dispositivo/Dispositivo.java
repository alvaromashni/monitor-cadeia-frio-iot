package com.alvinho.coldchain.dispositivo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Um refrigerador monitorado, identificado pelo deviceId que o ESP32 usa nos tópicos. */
@Entity
@Table(name = "dispositivo")
public class Dispositivo {

    @Id
    private UUID id;

    @Column(name = "external_id", nullable = false, unique = true)
    private String externalId;

    @Column(nullable = false)
    private boolean online;

    @Column(name = "ultimo_contato_em")
    private Instant ultimoContatoEm;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    protected Dispositivo() {
        // exigido pelo JPA
    }

    public static Dispositivo registrar(String externalId, Instant agora) {
        Dispositivo d = new Dispositivo();
        d.id = UUID.randomUUID();
        d.externalId = externalId;
        d.criadoEm = agora;
        return d;
    }

    public void registrarContato(Instant agora) {
        this.ultimoContatoEm = agora;
        this.online = true;
    }

    public void marcarOffline() {
        this.online = false;
    }

    /** Verdadeiro se a última mensagem chegou há mais de {@code limiteSegundos}. */
    public boolean silenciosoDesde(Instant agora, long limiteSegundos) {
        return ultimoContatoEm == null || ultimoContatoEm.plusSeconds(limiteSegundos).isBefore(agora);
    }

    public UUID getId() { return id; }
    public String getExternalId() { return externalId; }
    public boolean isOnline() { return online; }
    public Instant getUltimoContatoEm() { return ultimoContatoEm; }
    public Instant getCriadoEm() { return criadoEm; }
}
