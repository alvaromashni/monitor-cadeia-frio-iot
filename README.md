# Monitor IoT da cadeia de frio de vacinas

Protótipo de Internet das Coisas que vigia um refrigerador de vacinas, que precisa ficar entre
**+2 °C e +8 °C**. Um ESP32 lê a temperatura (DS18B20) e a porta (sensor magnético), toca um
alarme e liga uma refrigeração de emergência sozinho, sem depender da internet, e envia tudo
por **MQTT** para um servidor em Java/Spring Boot que guarda o histórico, registra as excursões
de temperatura e avisa quando o dispositivo para de se comunicar.

Trabalho da disciplina Objetos Inteligentes Conectados — Análise e Desenvolvimento de Sistemas,
Universidade Presbiteriana Mackenzie. Alinhado ao ODS 3, meta 3.b (acesso a vacinas).

- 🎥 Vídeo de demonstração: **https://youtu.be/uM30Vcn2hjQ**
- 🧪 Simulação no Wokwi: **https://wokwi.com/projects/481686085739890689**
- 📄 Artigo: [`artigo/`](artigo/)

![Arquitetura](docs/imagens/arquitetura.png)

## Como funciona

1. A cada segundo o ESP32 lê a temperatura e o estado da porta.
2. Regras simples decidem o estado do refrigerador:

   | Estado | Quando | Buzzer | LED verde | Relé |
   |---|---|---|---|---|
   | `NORMAL` | +2 a +8 °C e porta fechada (ou aberta há pouco tempo) | — | aceso | desligado |
   | `PORTA_ABERTA` | porta aberta por 60 s (15 s no modo de teste) | bipes | apagado | desligado |
   | `TEMP_ALTA` | acima de +8 °C por 5 min (20 s); sai em +7,5 °C | contínuo | apagado | **ligado** |
   | `TEMP_BAIXA` | abaixo de +2 °C por 5 min (20 s); sai em +2,5 °C | contínuo | apagado | desligado (resfriar mais congelaria as vacinas) |

   Uma abertura rápida de porta para tirar uma dose não gera alarme, e a margem de 0,5 °C
   (histerese) evita que o alarme fique ligando e desligando perto do limite.
3. O ESP32 publica telemetria a cada 5 s e um evento a cada mudança de estado, e aceita
   comandos de teste dos atuadores pelo MQTT.
4. O servidor grava as leituras no PostgreSQL, abre e fecha excursões e alertas, detecta
   perda de comunicação e mostra tudo em um painel web.

![Fluxograma do firmware](docs/imagens/fluxograma.png)

Detalhes: [hardware](docs/hardware.md) · [protocolos, tópicos e mensagens MQTT](docs/comunicacao.md)

## Estrutura

```
firmware/        código do ESP32 e projeto do Wokwi
  sketch.ino       programa principal (sensores, atuadores, Wi-Fi, MQTT, comandos)
  regras.h/.cpp    máquina de estados (sem dependência do Arduino, testável no PC)
  config.h         pinos, limites, tempos e tópicos
  diagram.json     circuito do Wokwi
  libraries.txt    bibliotecas do Wokwi
  test/            testes das regras (g++)
backend/         servidor Spring Boot (Java 21)
medicoes/        scripts de medição dos tempos de resposta e geração dos gráficos
docs/            hardware, comunicação e imagens
artigo/          artigo final
docker-compose.yml  PostgreSQL (e Mosquitto local opcional)
```

## Como reproduzir

### 1. Dispositivo no Wokwi (sem hardware)

1. Abra https://wokwi.com/projects/new/esp32 (entre com sua conta para poder salvar).
2. Substitua o conteúdo de `sketch.ino` e `diagram.json` pelos arquivos da pasta `firmware/`.
3. Crie as abas `config.h`, `regras.h`, `regras.cpp` e `libraries.txt` (botão ▾ ao lado das
   abas → *New file*) e cole o conteúdo de cada uma.
4. Clique em ▶. O monitor serial mostra a conexão ao Wi-Fi e ao broker e cada mudança de estado.
5. Para testar: clique no DS18B20 e mova a temperatura; mova a chave deslizante (direita = porta aberta).

Para conferir as mensagens sem o servidor, use um cliente MQTT (por exemplo o MQTT Explorer ou o
cliente web da HiveMQ) conectado a `broker.hivemq.com:1883`, assinando `coldchain-alvinho/#`.

### 2. Servidor

Requisitos: Java 21, Maven e Docker.

```bash
docker compose up -d                 # PostgreSQL
cd backend
mvn spring-boot:run                  # ou rode ColdChainApplication pelo IntelliJ
```

Abra http://localhost:8080. Assim que o ESP32 publicar a primeira telemetria, o painel mostra a
temperatura, o estado, os alertas, as excursões e os botões de comando.

Configuração por variáveis de ambiente (valores padrão em `application.yml`):
`MQTT_URL` (padrão `tcp://broker.hivemq.com:1883`), `DB_URL`, `DB_USER`, `DB_PASSWORD`,
`LIMITE_SILENCIO_S` (padrão 20 s, modo de teste).

Broker local, sem o Wokwi: `docker compose --profile local up -d` e `MQTT_URL=tcp://localhost:1883`.

### 3. Medições de tempo de resposta

Pelo painel:
1. Clique em **Limpar medições**.
2. Clique 4 vezes em cada botão **Testar relé / buzzer / LED** (espere o teste de 2 s terminar).
3. No Wokwi, mude a temperatura 4 vezes (variações de 0,5 °C ou mais) e abra/feche a porta 4 vezes.
4. Clique em **Baixar CSV** e gere a tabela e os gráficos:

```bash
cd medicoes
pip install -r requirements.txt
python graficos.py ~/Downloads/medicoes.csv --saida dados/
```

Ou, sem o servidor: `python medir.py` (envia os comandos e escuta as latências pelo broker).

Como cada tempo é medido está explicado em [docs/comunicacao.md](docs/comunicacao.md#como-os-tempos-de-resposta-são-medidos).

## Testes

```bash
# regras do firmware, no computador
cd firmware/test && g++ -std=c++17 -I.. teste_regras.cpp ../regras.cpp -o teste && ./teste

# servidor
cd backend && mvn test
```

## Modo de teste x uso real

`MODO_TESTE` em `firmware/config.h` reduz os tempos para que cada cenário leve segundos
(porta 15 s, temperatura 20 s). Com `MODO_TESTE 0`, valem os tempos de uso real (60 s e 5 min).
No servidor, ajuste `LIMITE_SILENCIO_S` (20 s nos testes, 60 s em uso real).

## Limitações

- Protótipo acadêmico, sem certificação para uso em saúde.
- O broker público não tem autenticação; uso real exige broker próprio com TLS.
- Validado em simulação: o sinal simulado não tem ruído elétrico nem falhas de contato reais.

## Licença

MIT — veja [LICENSE](LICENSE). Autor: Álvaro Mashni.
