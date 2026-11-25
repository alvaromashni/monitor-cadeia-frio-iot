# Interfaces, protocolos e módulo de comunicação

## Módulo de comunicação

O projeto não usa módulo de comunicação separado. O **ESP32 DevKit V1** já tem rádio Wi-Fi
802.11 b/g/n integrado no mesmo chip do microcontrolador, então ele próprio é o módulo de
comunicação: conecta-se à rede sem fio, abre uma conexão TCP/IP com o broker e fala MQTT
diretamente, sem Arduino UNO, Firmata ou ponte serial-USB.

| Camada | O que é usado |
|---|---|
| Física / enlace | Wi-Fi 802.11 b/g/n do ESP32 (no Wokwi, a rede virtual `Wokwi-GUEST`, com acesso real à internet) |
| Rede / transporte | TCP/IP, porta 1883 |
| Aplicação | MQTT 3.1.1 — biblioteca PubSubClient no ESP32 e Eclipse Paho no servidor |
| Formato das mensagens | JSON (UTF-8) |
| Hora | NTP (`pool.ntp.org`), para o campo `tsMs` |

## Broker

- **Wokwi e testes do artigo:** broker público `broker.hivemq.com:1883` (sem usuário e senha).
  Por ser público, todos os tópicos começam com o prefixo exclusivo `coldchain-alvinho`.
  Serve só para testes: qualquer pessoa pode ler esses tópicos.
- **Testes locais sem o Wokwi:** Eclipse Mosquitto do `docker-compose.yml` (perfil `local`).
- **Uso real:** broker próprio com usuário, senha e TLS (porta 8883).

## Tópicos

Formato: `coldchain-alvinho/{deviceId}/{tipo}`. O `deviceId` do protótipo é `geladeira-01`.

| Tópico | Quem publica → quem assina | Quando | QoS | Retido |
|---|---|---|---|---|
| `…/telemetria` | ESP32 → servidor | a cada 5 s | 0 | não |
| `…/eventos` | ESP32 → servidor | a cada mudança de estado | 0 | não |
| `…/sensor` | ESP32 → ESP32 (eco) | a cada detecção de sensor | 0 (assinatura QoS 1) | não |
| `…/latencia` | ESP32 → servidor, `medir.py` | ao receber o eco de uma detecção | 0 | não |
| `…/comandos` | servidor, `medir.py` → ESP32 | ao clicar em um botão do painel | 1 | não |
| `…/comandos/ack` | ESP32 → servidor, `medir.py` | logo após executar um comando | 0 | não |
| `…/status` | ESP32 / broker → servidor | `online` ao conectar; `offline` pelo *last will* | 1 | sim |

A biblioteca PubSubClient só publica com QoS 0. Para compensar, toda mensagem do ESP32 leva um
número sequencial (`seq`), e o servidor descarta repetidas e percebe as que faltam.

![Sequência das mensagens MQTT](imagens/sequencia-mqtt.png)

## Mensagens

### telemetria
```json
{"deviceId":"geladeira-01","tempC":5.31,"portaAberta":false,"estado":"NORMAL",
 "releLigado":false,"seq":812,"tsMs":1763650000000}
```
`tempC` é `null` se a leitura do DS18B20 falhar. `tsMs` é `0` enquanto o NTP não sincroniza.

### eventos
```json
{"deviceId":"geladeira-01","de":"NORMAL","para":"TEMP_ALTA","tempC":8.44,
 "portaAberta":false,"seq":813,"tsMs":1763650021000}
```
Estados: `NORMAL`, `PORTA_ABERTA`, `TEMP_ALTA`, `TEMP_BAIXA`.

### sensor (detecção)
```json
{"deviceId":"geladeira-01","id":17,"sensor":"porta","valor":true,"tsMs":1763650030000}
```
Publicada quando a porta abre ou fecha (depois do filtro de 50 ms) ou quando a temperatura varia
0,5 °C ou mais desde a última detecção.

### latencia
```json
{"deviceId":"geladeira-01","tipo":"SENSOR","componente":"porta","id":17,"ms":212}
```

### comandos
```json
{"id":"a1b2c3d4","atuador":"rele","acao":"testar"}
{"id":"e5f6a7b8","atuador":"buzzer","acao":"silenciar"}
```
| `atuador` | `acao` | Efeito no ESP32 |
|---|---|---|
| `rele` | `testar` | liga o relé por 2 s |
| `buzzer` | `testar` | toca o buzzer por 2 s |
| `led` | `testar` | inverte o LED por 2 s |
| `buzzer` | `silenciar` | silencia o alarme por 5 min (ou até o alerta acabar) |

Os comandos remotos servem para teste e manutenção. Nenhum deles desliga uma proteção: o
relé continua ligando sozinho em `TEMP_ALTA`, e o alarme volta quando o silêncio expira.

### comandos/ack
```json
{"deviceId":"geladeira-01","id":"a1b2c3d4","atuador":"rele","acao":"testar","ok":true,
 "procUs":38,"estado":"NORMAL","tsMs":1763650040000}
```
`procUs` é o tempo, em microssegundos, entre o ESP32 receber o comando e mudar o pino do atuador.

## Como os tempos de resposta são medidos

Cada medição usa um único relógio, para não depender da sincronização entre computadores.

- **Atuador (comando → ação):** o servidor (ou `medir.py`) anota o instante em que publica o
  comando e o instante em que recebe o `comandos/ack`. O ESP32 publica o ack logo depois de
  mudar o pino do atuador, então a diferença é o tempo de ida e volta: comando chegando ao
  ESP32, atuador acionado e confirmação voltando. É um limite superior do tempo até a ação.
- **Sensor (detecção → recebimento no MQTT):** o ESP32 anota o instante da detecção, publica a
  mensagem em `…/sensor` e, como também assina esse tópico, recebe a própria mensagem de volta
  do broker. A diferença mostra quanto tempo a detecção leva para chegar a qualquer assinante
  da plataforma MQTT. O resultado é publicado em `…/latencia`.

## API REST do servidor

| Método | Caminho | Descrição |
|---|---|---|
| GET | `/api/dispositivos` | dispositivos conhecidos, online/offline e último contato |
| GET | `/api/dispositivos/{id}/leituras?minutos=30` | histórico de leituras |
| GET | `/api/dispositivos/{id}/excursoes` | excursões com início, fim, duração e temperatura extrema |
| POST | `/api/dispositivos/{id}/comandos` | envia comando. Corpo: `{"atuador":"rele","acao":"testar"}` |
| GET | `/api/alertas?abertos=true` | alertas (abertos ou os 50 mais recentes) |
| GET | `/api/medicoes` | medições de tempo de resposta |
| GET | `/api/medicoes/csv` | as mesmas medições em CSV, para `medicoes/graficos.py` |
| DELETE | `/api/medicoes` | apaga as medições antes de uma nova campanha |
