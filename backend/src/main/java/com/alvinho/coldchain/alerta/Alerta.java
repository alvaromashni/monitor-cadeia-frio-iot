package com.alvinho.coldchain.alerta;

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

/** Aviso remoto à equipe. Fica aberto até a condição terminar. */
@Entity
@Table(name = "alerta")
public class Alerta {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dispositivo_id")
    private Dispositivo dispositivo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoAlerta tipo;

    @Column(nullable = false)
    private String mensagem;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    @Column(name = "resolvido_em")
    private Instant resolvidoEm;

    protected Alerta() {
    }

    public static Alerta abrir(Dispositivo dispositivo, TipoAlerta tipo, String mensagem, Instant agora) {
        Alerta a = new Alerta();
        a.id = UUID.randomUUID();
        a.dispositivo = dispositivo;
        a.tipo = tipo;
        a.mensagem = mensagem;
        a.criadoEm = agora;
        return a;
    }

    public void resolver(Instant agora) {
        if (resolvidoEm == null) {
            resolvidoEm = agora;
        }
    }

    public boolean aberto() {
        return resolvidoEm == null;
    }

    public UUID getId() { return id; }
    public Dispositivo getDispositivo() { return dispositivo; }
    public TipoAlerta getTipo() { return tipo; }
    public String getMensagem() { return mensagem; }
    public Instant getCriadoEm() { return criadoEm; }
    public Instant getResolvidoEm() { return resolvidoEm; }
}
