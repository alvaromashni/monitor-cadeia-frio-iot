package com.alvinho.coldchain.medicao;

public enum TipoMedicao {
    /** Detecção do sensor até a mensagem ser entregue a um assinante (eco medido no ESP32). */
    SENSOR,
    /** Envio do comando pelo servidor até a confirmação do atuador (ida e volta). */
    ATUADOR
}
