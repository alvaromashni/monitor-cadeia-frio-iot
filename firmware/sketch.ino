// =============================================================================
// Monitor IoT da cadeia de frio de vacinas — firmware do ESP32
// Álvaro Mashni — Objetos Inteligentes Conectados, Universidade Presbiteriana Mackenzie
//
// O que este programa faz:
//   1. Lê a temperatura (DS18B20) e a porta (reed switch MC-38) uma vez por segundo.
//   2. Decide o estado do refrigerador com as regras de regras.cpp.
//   3. Aciona buzzer, LED e relé de acordo com o estado — sem depender da rede.
//   4. Publica telemetria, eventos e detecções via MQTT e recebe comandos de teste.
//   5. Mede o tempo de entrega das detecções dos sensores (eco MQTT).
// =============================================================================
#include <WiFi.h>
#include <PubSubClient.h>
#include <OneWire.h>
#include <DallasTemperature.h>
#include <ArduinoJson.h>
#include <sys/time.h>
#include "config.h"
#include "regras.h"

// ---------------- objetos globais ----------------
OneWire barramento(PINO_DS18B20);
DallasTemperature sensorTemp(&barramento);
WiFiClient redeTcp;
PubSubClient mqtt(redeTcp);
Regras regras({TEMP_MIN_C, TEMP_MAX_C, HISTERESE_C, PORTA_ABERTA_MS, TEMP_FORA_MS});

// ---------------- estado do dispositivo ----------------
Estado estadoAtual = Estado::NORMAL;
float temperaturaC = NAN;
bool temperaturaValida = false;
float ultimaTempDetectada = NAN;    // última temperatura publicada como detecção
bool portaAberta = false;           // estado da porta depois do filtro
bool portaLeituraBruta = false;
uint32_t portaMudouEm = 0;

uint32_t seq = 0;                   // número sequencial de todas as mensagens
uint32_t idMedicao = 0;             // identificador das detecções de sensor
uint32_t ultimaLeitura = 0, ultimaTelemetria = 0, ultimaTentativaMqtt = 0;
uint32_t esperaReconexao = 1000;

// acionamentos por comando remoto (somente teste e silêncio)
uint32_t testeReleAte = 0, testeBuzzerAte = 0, testeLedAte = 0, silencioAte = 0;
bool releLigado = false, ledLigado = false;
int buzzerHzAtual = 0;

// detecções aguardando o eco do broker
struct Pendente { bool ativa; uint32_t id; uint32_t inicio; char sensor[12]; };
Pendente pendentes[6];

// ---------------- utilitários ----------------
static bool ativo(uint32_t ate, uint32_t agora) { return ate != 0 && (int32_t)(ate - agora) > 0; }

static unsigned long long agoraEpochMs() {
  struct timeval tv;
  gettimeofday(&tv, nullptr);
  if (tv.tv_sec < 1700000000) return 0;  // NTP ainda não sincronizado
  return (unsigned long long)tv.tv_sec * 1000ULL + tv.tv_usec / 1000;
}

static void registrar(const char* msg) {
  Serial.printf("[%10lu ms] %s\n", (unsigned long)millis(), msg);
}

static void publicar(const char* topico, const char* json, bool retido = false) {
  if (mqtt.connected()) mqtt.publish(topico, json, retido);
}

// ---------------- atuadores ----------------
// Define buzzer, LED e relé a partir do estado e dos comandos de teste.
// Só escreve nos pinos quando algo muda.
void aplicarAtuadores(uint32_t agora) {
  bool rele = (estadoAtual == Estado::TEMP_ALTA) || ativo(testeReleAte, agora);
  if (rele != releLigado) { releLigado = rele; digitalWrite(PINO_RELE, rele ? RELE_LIGADO : RELE_DESLIGADO); }

  bool led = (estadoAtual == Estado::NORMAL);
  if (ativo(testeLedAte, agora)) led = !led;  // teste: inverte o LED por 2 s
  if (led != ledLigado) { ledLigado = led; digitalWrite(PINO_LED, led ? HIGH : LOW); }

  int hz = 0;
  if (ativo(testeBuzzerAte, agora)) {
    hz = BUZZER_HZ_TEMP;
  } else if (!ativo(silencioAte, agora)) {
    if (estadoAtual == Estado::TEMP_ALTA || estadoAtual == Estado::TEMP_BAIXA) {
      hz = BUZZER_HZ_TEMP;                                   // tom contínuo
    } else if (estadoAtual == Estado::PORTA_ABERTA) {
      hz = (agora % BIPE_PERIODO_MS) < BIPE_LIGADO_MS ? BUZZER_HZ_PORTA : 0;  // bipes
    }
  }
  if (hz != buzzerHzAtual) {
    buzzerHzAtual = hz;
    if (hz > 0) tone(PINO_BUZZER, hz); else noTone(PINO_BUZZER);
  }
}

// ---------------- mensagens MQTT ----------------
void publicarTelemetria() {
  char json[256];
  char temp[12];
  if (temperaturaValida) snprintf(temp, sizeof temp, "%.2f", temperaturaC); else strcpy(temp, "null");
  snprintf(json, sizeof json,
           "{\"deviceId\":\"%s\",\"tempC\":%s,\"portaAberta\":%s,\"estado\":\"%s\","
           "\"releLigado\":%s,\"seq\":%lu,\"tsMs\":%llu}",
           DISPOSITIVO_ID, temp, portaAberta ? "true" : "false", nomeEstado(estadoAtual),
           releLigado ? "true" : "false", (unsigned long)++seq, agoraEpochMs());
  publicar(T_TELEMETRIA, json);
}

void publicarEvento(Estado de, Estado para) {
  char json[256];
  snprintf(json, sizeof json,
           "{\"deviceId\":\"%s\",\"de\":\"%s\",\"para\":\"%s\",\"tempC\":%.2f,"
           "\"portaAberta\":%s,\"seq\":%lu,\"tsMs\":%llu}",
           DISPOSITIVO_ID, nomeEstado(de), nomeEstado(para), temperaturaValida ? temperaturaC : 0.0f,
           portaAberta ? "true" : "false", (unsigned long)++seq, agoraEpochMs());
  publicar(T_EVENTOS, json);
}

// Publica uma detecção de sensor e guarda o instante, para medir o tempo
// até a mensagem voltar do broker (o dispositivo também assina T_SENSOR).
void publicarDeteccao(const char* sensor, const char* valor) {
  uint32_t id = ++idMedicao;
  for (auto& p : pendentes) {
    if (!p.ativa) {
      p.ativa = true; p.id = id; p.inicio = millis();
      strncpy(p.sensor, sensor, sizeof p.sensor - 1); p.sensor[sizeof p.sensor - 1] = 0;
      break;
    }
  }
  char json[200];
  snprintf(json, sizeof json, "{\"deviceId\":\"%s\",\"id\":%lu,\"sensor\":\"%s\",\"valor\":%s,\"tsMs\":%llu}",
           DISPOSITIVO_ID, (unsigned long)id, sensor, valor, agoraEpochMs());
  publicar(T_SENSOR, json);
}

void tratarEcoSensor(JsonDocument& doc) {
  uint32_t id = doc["id"] | 0;
  for (auto& p : pendentes) {
    if (p.ativa && p.id == id) {
      uint32_t ms = millis() - p.inicio;
      p.ativa = false;
      char json[160];
      snprintf(json, sizeof json, "{\"deviceId\":\"%s\",\"tipo\":\"SENSOR\",\"componente\":\"%s\",\"id\":%lu,\"ms\":%lu}",
               DISPOSITIVO_ID, p.sensor, (unsigned long)id, (unsigned long)ms);
      publicar(T_LATENCIA, json);
      char msg[96];
      snprintf(msg, sizeof msg, "Latencia do sensor %s (deteccao %lu): %lu ms", p.sensor, (unsigned long)id, (unsigned long)ms);
      registrar(msg);
      return;
    }
  }
}

// Comandos aceitos (somente teste e manutenção; nunca desligam uma proteção):
//   {"id":"c1","atuador":"rele|buzzer|led","acao":"testar"}
//   {"id":"c2","atuador":"buzzer","acao":"silenciar"}
void tratarComando(JsonDocument& doc) {
  uint32_t recebidoUs = micros();
  uint32_t agora = millis();
  const char* id = doc["id"] | "";
  const char* atuador = doc["atuador"] | "";
  const char* acao = doc["acao"] | "";
  bool ok = true;

  if (strcmp(acao, "testar") == 0 && strcmp(atuador, "rele") == 0)        testeReleAte = agora + TESTE_ATUADOR_MS;
  else if (strcmp(acao, "testar") == 0 && strcmp(atuador, "buzzer") == 0) testeBuzzerAte = agora + TESTE_ATUADOR_MS;
  else if (strcmp(acao, "testar") == 0 && strcmp(atuador, "led") == 0)    testeLedAte = agora + TESTE_ATUADOR_MS;
  else if (strcmp(acao, "silenciar") == 0 && strcmp(atuador, "buzzer") == 0) silencioAte = agora + SILENCIO_MS;
  else ok = false;

  aplicarAtuadores(agora);                 // o atuador muda de estado aqui
  uint32_t processamentoUs = micros() - recebidoUs;

  char json[220];
  snprintf(json, sizeof json,
           "{\"deviceId\":\"%s\",\"id\":\"%s\",\"atuador\":\"%s\",\"acao\":\"%s\",\"ok\":%s,"
           "\"procUs\":%lu,\"estado\":\"%s\",\"tsMs\":%llu}",
           DISPOSITIVO_ID, id, atuador, acao, ok ? "true" : "false", (unsigned long)processamentoUs,
           nomeEstado(estadoAtual), agoraEpochMs());
  publicar(T_ACK, json);
  char msg[120];
  snprintf(msg, sizeof msg, "Comando %s: %s %s (%s, %lu us)", id, acao, atuador, ok ? "ok" : "invalido", (unsigned long)processamentoUs);
  registrar(msg);
}

void aoReceberMensagem(char* topico, byte* payload, unsigned int tamanho) {
  JsonDocument doc;
  if (deserializeJson(doc, (const byte*)payload, tamanho)) { registrar("Mensagem MQTT com JSON invalido ignorada"); return; }
  if (strcmp(topico, T_COMANDOS) == 0) tratarComando(doc);
  else if (strcmp(topico, T_SENSOR) == 0) tratarEcoSensor(doc);
}

// ---------------- conexão ----------------
void manterConexao(uint32_t agora) {
  if (WiFi.status() != WL_CONNECTED || mqtt.connected()) return;
  if (agora - ultimaTentativaMqtt < esperaReconexao) return;   // não bloqueia o laço
  ultimaTentativaMqtt = agora;

  char clientId[48];
  snprintf(clientId, sizeof clientId, "coldchain-%s-%04lx", DISPOSITIVO_ID, (unsigned long)(esp_random() & 0xFFFF));
  registrar("Conectando ao broker MQTT...");
  // Last Will: se a conexão cair sem aviso, o broker publica "offline" no tópico de status.
  if (mqtt.connect(clientId, nullptr, nullptr, T_STATUS, 1, true, "offline")) {
    mqtt.publish(T_STATUS, "online", true);
    mqtt.subscribe(T_COMANDOS, 1);
    mqtt.subscribe(T_SENSOR, 1);
    esperaReconexao = 1000;
    registrar("MQTT conectado");
  } else {
    esperaReconexao = (esperaReconexao * 2 > 30000) ? 30000 : esperaReconexao * 2;
    char msg[64];
    snprintf(msg, sizeof msg, "Falha no MQTT (rc=%d), nova tentativa em %lu ms", mqtt.state(), (unsigned long)esperaReconexao);
    registrar(msg);
  }
}

// ---------------- sensores ----------------
void lerPorta(uint32_t agora) {
  bool bruta = digitalRead(PINO_PORTA) == HIGH;    // HIGH = contato aberto = porta aberta
  if (bruta != portaLeituraBruta) { portaLeituraBruta = bruta; portaMudouEm = agora; }
  if (bruta != portaAberta && agora - portaMudouEm >= DEBOUNCE_PORTA_MS) {
    portaAberta = bruta;
    registrar(portaAberta ? "Porta ABERTA" : "Porta FECHADA");
    publicarDeteccao("porta", portaAberta ? "true" : "false");
  }
}

void lerTemperatura() {
  float t = sensorTemp.getTempCByIndex(0);          // resultado da conversão anterior
  sensorTemp.requestTemperatures();                 // inicia a próxima (não bloqueia)
  temperaturaValida = (t != DEVICE_DISCONNECTED_C);
  if (!temperaturaValida) { registrar("Falha na leitura do DS18B20"); return; }
  temperaturaC = t;
  if (isnan(ultimaTempDetectada) || fabsf(t - ultimaTempDetectada) >= VARIACAO_TEMP_C) {
    ultimaTempDetectada = t;
    char valor[12];
    snprintf(valor, sizeof valor, "%.2f", t);
    publicarDeteccao("temperatura", valor);
  }
}

// ---------------- programa principal ----------------
void setup() {
  Serial.begin(115200);
  pinMode(PINO_PORTA, INPUT_PULLUP);
  pinMode(PINO_RELE, OUTPUT);
  pinMode(PINO_LED, OUTPUT);
  pinMode(PINO_BUZZER, OUTPUT);
  digitalWrite(PINO_RELE, RELE_DESLIGADO);
  digitalWrite(PINO_LED, HIGH);
  ledLigado = true;
  portaLeituraBruta = portaAberta = (digitalRead(PINO_PORTA) == HIGH);

  sensorTemp.begin();
  sensorTemp.setResolution(12);
  sensorTemp.setWaitForConversion(false);
  sensorTemp.requestTemperatures();

  registrar("Conectando ao Wi-Fi...");
  WiFi.mode(WIFI_STA);
  WiFi.begin(WIFI_SSID, WIFI_SENHA, WIFI_CANAL);
  uint32_t inicio = millis();
  while (WiFi.status() != WL_CONNECTED && millis() - inicio < 10000) delay(100);
  registrar(WiFi.status() == WL_CONNECTED ? "Wi-Fi conectado" : "Sem Wi-Fi: seguindo em modo local");

  configTime(-3 * 3600, 0, NTP_SERVIDOR);
  mqtt.setServer(MQTT_HOST, MQTT_PORTA);
  mqtt.setCallback(aoReceberMensagem);
  mqtt.setKeepAlive(MQTT_KEEPALIVE_S);
  mqtt.setBufferSize(512);
}

void loop() {
  uint32_t agora = millis();

  manterConexao(agora);
  mqtt.loop();
  lerPorta(agora);

  if (agora - ultimaLeitura >= LEITURA_MS) {
    ultimaLeitura = agora;
    lerTemperatura();
    Estado anterior = estadoAtual;
    estadoAtual = regras.atualizar(agora, temperaturaC, temperaturaValida, portaAberta);
    if (estadoAtual != anterior) {
      char msg[96];
      snprintf(msg, sizeof msg, "Estado %s -> %s (T=%.2f C, porta %s)", nomeEstado(anterior),
               nomeEstado(estadoAtual), temperaturaC, portaAberta ? "aberta" : "fechada");
      registrar(msg);
      if (estadoAtual == Estado::NORMAL) silencioAte = 0;   // o silêncio termina quando o alerta acaba
      publicarEvento(anterior, estadoAtual);
    }
  }

  aplicarAtuadores(agora);

  if (agora - ultimaTelemetria >= TELEMETRIA_MS) {
    ultimaTelemetria = agora;
    publicarTelemetria();
  }
}
