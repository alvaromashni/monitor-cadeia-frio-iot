// config.h — todos os parâmetros do dispositivo em um só lugar.
#pragma once

// ---------------- modo de teste ----------------
// 1 = tempos reduzidos, usados nos testes e no vídeo (o artigo informa os dois).
// 0 = tempos de uso real.
#define MODO_TESTE 1

// ---------------- pinos (Tabela 3 do artigo) ----------------
#define PINO_DS18B20 4    // dados 1-Wire, pull-up de 4,7 kOhm para 3,3 V
#define PINO_PORTA   18   // reed switch MC-38 (chave deslizante no Wokwi), INPUT_PULLUP
#define PINO_BUZZER  19   // buzzer piezoelétrico passivo
#define PINO_RELE    23   // entrada IN do módulo relé (nível alto = ligado)
#define PINO_LED     2    // LED verde de estado normal

// Nível lógico que liga o relé. O módulo especificado e o "npn" do Wokwi são ativos em nível alto
// (confirmado na simulação). Só troque para LOW se o seu módulo FÍSICO for ativo em nível baixo.
#define RELE_LIGADO   HIGH
#define RELE_DESLIGADO LOW

// ---------------- regras de alerta ----------------
#define TEMP_MIN_C   2.0f    // Manual de Rede de Frio do PNI: +2 a +8 °C
#define TEMP_MAX_C   8.0f
#define HISTERESE_C  0.5f    // sai de TEMP_ALTA em 7,5 °C e de TEMP_BAIXA em 2,5 °C

#if MODO_TESTE
  #define PORTA_ABERTA_MS  15000UL   // 15 s
  #define TEMP_FORA_MS     20000UL   // 20 s
#else
  #define PORTA_ABERTA_MS  60000UL   // 60 s
  #define TEMP_FORA_MS     300000UL  // 5 min
#endif

// ---------------- tempos do laço ----------------
#define LEITURA_MS        1000UL  // leitura dos sensores
#define TELEMETRIA_MS     5000UL  // publicação de telemetria
#define DEBOUNCE_PORTA_MS 50UL    // filtro contra oscilação do contato da porta
#define CONVERSAO_MS      750UL   // conversão do DS18B20 com 12 bits
#define VARIACAO_TEMP_C   0.5f    // variação que conta como "nova detecção" de temperatura

// ---------------- atuadores ----------------
#define BUZZER_HZ_PORTA     2000  // bipes intermitentes
#define BUZZER_HZ_TEMP      2500  // tom contínuo
#define BIPE_LIGADO_MS      200UL
#define BIPE_PERIODO_MS     1000UL
#define TESTE_ATUADOR_MS    2000UL   // duração do acionamento por comando "testar"
#define SILENCIO_MS         300000UL // comando "silenciar": 5 min sem som

// ---------------- rede e MQTT ----------------
#define WIFI_SSID     "Wokwi-GUEST"
#define WIFI_SENHA    ""
#define WIFI_CANAL    6           // acelera a conexão no Wokwi
#define NTP_SERVIDOR  "pool.ntp.org"

#define MQTT_HOST       "broker.hivemq.com"
#define MQTT_PORTA      1883
#define MQTT_KEEPALIVE_S 60   // folga para o Wokwi, que roda mais devagar que o tempo real
#define DISPOSITIVO_ID  "geladeira-01"
#define TOPICO_BASE     "coldchain-alvinho/" DISPOSITIVO_ID "/"

// Tópicos publicados pelo dispositivo
#define T_TELEMETRIA  TOPICO_BASE "telemetria"    // a cada 5 s, QoS 0
#define T_EVENTOS     TOPICO_BASE "eventos"       // a cada mudança de estado, QoS 1*
#define T_SENSOR      TOPICO_BASE "sensor"        // a cada detecção dos sensores
#define T_LATENCIA    TOPICO_BASE "latencia"      // resultado das medições de tempo
#define T_ACK         TOPICO_BASE "comandos/ack"  // confirmação de comando
#define T_STATUS      TOPICO_BASE "status"        // "online"/"offline" (retido, last will)
// Tópicos assinados pelo dispositivo
#define T_COMANDOS    TOPICO_BASE "comandos"
// (*) a biblioteca PubSubClient publica sempre com QoS 0; o QoS 1 vale para as assinaturas.
