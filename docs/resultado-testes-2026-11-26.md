# Execução dos testes — 26/11/2026 (Wokwi + backend local)

Roteiro: [roteiro-testes.md](roteiro-testes.md). Complementa
[resultado-testes-2026-11-25.md](resultado-testes-2026-11-25.md).
Horários em **UTC** (o painel mostra America/Sao_Paulo, UTC−3). Os tempos em ms entre
colchetes vêm do monitor serial do Wokwi (`millis()` do ESP32, relógio simulado).
Nenhum código foi alterado, nada foi commitado e as medições existentes não foram apagadas.

## Ambiente

- Windows 11, backend Spring Boot em `localhost:8080` (já em execução), PostgreSQL
  `coldchain-postgres` (Docker, healthy), broker público `broker.hivemq.com:1883`.
- Projeto Wokwi `481686085739890689`, sem login, em um **Chromium local
  (Playwright chromium-1194) controlado por DevTools Protocol**, janela visível de
  1920×1040, com `--disable-background-timer-throttling`, `--disable-renderer-backgrounding`
  e `--disable-backgrounding-occluded-windows`. Motivo: a extensão do Chrome não estava
  conectada a este PC (só havia um navegador macOS pareado), então não foi possível usar o
  Chrome do usuário. Consequência: a simulação rodou como usuário anônimo do Wokwi.
- Simulação única: antes do Play a API mostrava `geladeira-01` offline desde 17:17:56Z; a
  única simulação iniciada foi a do Chromium. Nenhuma outra sequência de `seq`/temperatura
  apareceu na API ou no cliente MQTT durante a campanha.
- Temperatura alterada pelo controle deslizante do DS18B20 do Wokwi; porta pela chave
  deslizante (clique). Comandos pelos botões do painel.
- Evidências auxiliares em `medicoes/dados/logs-2026-11-26/`: `poll.log` (API consultada a
  cada 1 s, mudanças registradas em UTC) e `hivemq-mensagens.txt` (161 mensagens recebidas
  pelo cliente web da HiveMQ assinando `coldchain-alvinho/geladeira-01/#`).

### Velocidade da simulação

Play às 17:30:39,9Z; relógio simulado chegou a 186 s às 17:39:02,9Z → **37 %** do tempo real
em média. O indicador do Wokwi variou entre **23 % e 39 %** ao longo da campanha. Por isso
a telemetria (5 s simulados) chegou ao servidor a cada ~13–14 s reais.

Inicialização: Wi-Fi conectado em 3.852 ms, MQTT em 4.829 ms; primeira detecção de
temperatura com eco em 173 ms.

## Cenários (Tabela 10) — uma execução de cada

| ID | Ação (UTC real) | Serial (ms simulados) | Estado final / servidor | Resultado |
|---|---|---|---|---|
| C1 | 5 °C, porta fechada, de 4,8 s a 186 s simulados (~3 min) | sem transições | 37 telemetrias, todas NORMAL, 5,0 °C, porta fechada, relé desligado; nenhum alerta novo | **Aprovado** |
| C2 | Porta aberta 17:39:11,0 e fechada 17:39:32,4 | ABERTA 189.073; FECHADA 196.908 → **7,835 s** | Telemetria mostrou porta aberta (17:39:14) e fechada (17:39:41), estado NORMAL; sem alerta nem excursão | **Aprovado** |
| C3 | Porta aberta 17:40:27,1, fechada 17:41:36,1 | ABERTA 217.105; NORMAL→PORTA_ABERTA 232.899 (**15,794 s**); FECHADA 242.243; →NORMAL 242.900 | Alerta PORTA_ABERTA aberto 17:41:10,226, resolvido 17:41:38,425; excursão 28 s (relógio do servidor), extremo 5,0 °C | **Aprovado** |
| C4 | 10 °C às 17:41:50,1 | eco da detecção 6 em 248.075 (172 ms); NORMAL→TEMP_ALTA 267.900 (**≈20,0 s** após a leitura) | Alerta TEMP_ALTA 17:42:46,580; telemetria 17:42:52 TEMP_ALTA, relé ligado; LED azul aceso, LED verde apagado, buzzer animado (fig09) | **Aprovado** |
| C4 (histerese) | 7,8 °C às 17:43:08,2; 7,5 °C às 17:44:32,0 | detecção 7 em 276.041; manteve TEMP_ALTA até 302 s (~26 s simulados); TEMP_ALTA→NORMAL 302.899 | Telemetria 7,81 °C TEMP_ALTA/relé ligado; alerta resolvido 17:44:34,011; excursão 107 s, extremo 10,0 °C | **Aprovado** |
| C5 | 9 °C às 17:45:26,3; 5 °C às 17:45:55,6 | detecções 9 (323.075) e 10 (334.075) → **≈11 s** simulados em 9 °C | Telemetria 9,0 °C com estado NORMAL (17:45:34); nenhum alerta nem excursão | **Aprovado** |
| C6 | 0 °C às 17:47:28,7 | detecção 11 em 368.075; NORMAL→TEMP_BAIXA 387.899 (**≈20,0 s**) | Alerta TEMP_BAIXA 17:48:24,022; relé desligado; LEDs verde e azul apagados, buzzer animado (fig_c6) | **Aprovado** |
| C6 (histerese) | 2,2 °C às 17:49:05,6; 2,5 °C às 17:49:46,6 | detecção 12 em 402.041; manteve TEMP_BAIXA; TEMP_BAIXA→NORMAL 415.899 | Telemetria 2,19 °C TEMP_BAIXA; alerta resolvido 17:49:48,988; excursão 84 s, extremo 0,0 °C | **Aprovado** |
| C7 | Stop às **17:54:16,645** | — | ver abaixo | **Aprovado** |

Observações:
- A mudança 7,8 → 7,5 °C (0,3 °C) não gerou nova “detecção” no serial, pois o limiar de
  detecção é 0,5 °C (`VARIACAO_TEMP_C`); a transição de estado ocorreu normalmente.
- As durações de excursão (28/107/84 s) são do relógio do servidor e incluem a lentidão
  da simulação; não equivalem a segundos simulados.
- Bipes/tom do buzzer foram verificados apenas pela animação do Wokwi (sem medição acústica).

### C7 — perda de comunicação (watchdog)

| Evento | Horário UTC | Δ |
|---|---|---|
| Última telemetria recebida (`ultimoContatoEm`) | 17:54:07,975 | — |
| Clique em Stop | 17:54:16,645 | — |
| Alerta SEM_COMUNICACAO aberto (“Nenhuma leitura recebida há mais de 20 s”) | 17:54:30,416 | **22,4 s** após o último contato; 13,8 s após o Stop |
| API passou a `online:false` (consulta a cada 1 s) | 17:54:30,534 | junto com o alerta |
| Last will `status = offline` (QoS 1) visto no cliente HiveMQ | 17:55:38 | ~82 s após o Stop (keepalive 60 s × 1,5 contado do último pacote) |
| Play novamente | 17:55:44,3 | — |
| MQTT conectado (serial 11.906 ms; Wi-Fi levou 10.753 ms) | ≈17:55:57,7 | — |
| API `online:true` e alerta resolvido | 17:55:57,816 / 17:55:57,819 | ~13,5 s após o Play |

O last will chegou com o alerta já aberto e **não duplicou** o alerta (um único
SEM_COMUNICACAO aberto até a reconexão). Painel em OFFLINE com o alerta aberto:
`fig_c7_offline.png`. Depois do reinício, as leituras com `seq` reiniciado foram aceitas.

## Medições (Tabela 11)

**Início: 2026-11-26 17:50:28 UTC** (fim: 17:52:47,9 UTC). Arquivo completo:
`medicoes/dados/medicoes-2026-11-26.csv` (HTTP 200, `text/csv;charset=UTF-8`, 80 linhas de
dados + cabeçalho; as 47 anteriores foram preservadas — filtrar por `criado_em >= 2026-11-26T17:50:28Z`).
Nesse intervalo há exatamente 20 linhas novas:

| Componente | Tipo | n | Medidas (ms) | Média (ms) | Processamento no ESP32 (µs, serial) |
|---|---|---:|---|---:|---|
| relé | atuador | 4 | 673 / 643 / 737 / 841 | 723,5 | 139 / 139 / 139 / 139 |
| buzzer | atuador | 4 | 640 / 688 / 630 / 649 | 651,8 | 1030 / 883 / 1021 / 1026 |
| LED | atuador | 4 | 637 / 708 / 670 / 635 | 662,5 | 145 / 134 / 145 / 145 |
| temperatura | sensor | 4 | 171 / 272 / 171 / 173 | 196,8 | — |
| porta | sensor | 4 | 163 / 171 / 130 / 170 | 158,5 | — |

- Atuador = publicação do servidor → ACK recebido (relógio do servidor). Sensor = detecção →
  eco da própria mensagem pelo broker (relógio do ESP32). Cada clique teve confirmação no
  painel antes do seguinte; intervalo ≥ 5 s reais entre cliques (≈ 2–2,4 s simulados).
- Comandos (id → serial): relé 4bfaf964 (432.471), bb1e16f2 (437.038), 2291c050 (439.471),
  3a5532ad (441.915); buzzer 8ac64f82 (444.239), 3b342787 (446.339), a43281fa (448.439),
  67de0326 (450.539); LED 5edcf766 (454.638), bd61150f (456.937), 159cbfd4 (459.338),
  a17ac738 (461.671). Todos `ok`, todos com um único ACK e componente correto — a
  duplicação/atraso de ACK de 26/11 manhã não se repetiu.
- Temperatura: 5→6→7→6→5 °C (detecções 14–17). Porta: abrir/fechar/abrir/fechar
  (detecções 18–21), sem atingir 15 s abertos.
- Como 5 s reais ≈ 2 s simulados, alguns testes de relé chegaram perto do fim do pulso de
  2 s do teste anterior; o firmware aceitou todos.

## Prints (`docs/imagens/artigo/`)

| Arquivo | Conteúdo |
|---|---|
| `fig08_wokwi_normal.png` | Wokwi em NORMAL, DS18B20 em 5,0 °C, chave à esquerda, LED verde aceso, LED azul apagado; serial com Wi-Fi e MQTT conectados (sim 00:36) |
| `fig09_wokwi_temp_alta.png` | Wokwi em 10,0 °C, serial com `NORMAL -> TEMP_ALTA`, LED azul (carga) e LED do relé acesos, LED verde apagado, buzzer animado |
| `fig10_mqtt.png` | **Cliente web da HiveMQ** (MQTT Explorer não está instalado), conectado a `broker.hivemq.com`, assinatura `coldchain-alvinho/geladeira-01/#`, telemetrias/sensor/latência em JSON |
| `fig10b_mqtt_comandos.png` | Mesmo cliente com `comandos` (QoS 1) e `comandos/ack` (com `procUs`) e telemetria |
| `fig10c_mqtt_eventos.png` | Mesmo cliente com `eventos` (NORMAL→TEMP_BAIXA e TEMP_BAIXA→NORMAL) |
| `fig11_painel.png` | Painel completo: gráfico com subida acima de 8 °C e descida abaixo de 2 °C, alertas, excursões e quadro de tempos de resposta |
| `fig_c6_temp_baixa.png` (extra) | Wokwi em 0,0 °C, TEMP_BAIXA, LEDs apagados, buzzer animado |
| `fig_c7_offline.png` (extra) | Painel OFFLINE com SEM_COMUNICACAO aberto |

Notas sobre os prints: no cliente HiveMQ foi aplicado CSS local (só na visualização) para
alargar a coluna de mensagens e não truncar os tópicos; o conteúdo das mensagens não foi
alterado. Ele não tem visão em árvore como o MQTT Explorer. Os prints foram capturados pelo
DevTools (`Page.captureScreenshot`) em resolução 1:1 (1904×893 no Wokwi; página inteira
1889×1535 no painel).

## Problemas encontrados e contornos

1. **Chrome do usuário inacessível** (extensão pareada só com um navegador macOS). Contorno:
   Chromium local com DevTools, sem login no Wokwi.
2. **Quadro “Tempos de resposta medidos” do painel mistura campanhas**: as médias incluem
   valores antigos (ex.: temperatura 135.091 ms, buzzer 26.213 ms, LED 9.602 ms), então a
   média exibida (ex.: temperatura 4.813 ms) não representa esta rodada. Visível em
   `fig11_painel.png`. Para o artigo, usar o CSV filtrado pelo horário de início.
3. **Log de comandos do painel sem quebras de linha**: as entradas aparecem emendadas na
   caixa escura (o texto usa `\n`, mas o elemento não preserva quebras). Apenas visual.
4. Tópico `eventos` chegou com QoS 0 ao assinante (assinatura QoS 2), ou seja, foi publicado
   com QoS 0 — coerente com o asterisco em `config.h` (PubSubClient só publica QoS 0).
5. O alerta de last will só chega ~80–90 s após a queda (keepalive de 60 s); o watchdog do
   servidor (20 s) é quem detecta primeiro.
6. O log serial anterior ao reinício do C7 foi perdido pelo próprio Wokwi ao reiniciar; os
   valores de ms acima foram copiados do serial durante a execução.

## Pendências

- Silêncio de 5 min (T13 expiração), T09, T10, T15 em reinício rápido e T18 não foram executados.
- Execução única por cenário; repetir para estatística se o artigo pedir.
- A simulação foi deixada em execução no Chromium ao final (publicando NORMAL, 5 °C).
