# Hardware

![Componentes](imagens/componentes.png)

## Plataforma

**ESP32 DevKit V1** (Espressif ESP32, 2 núcleos de até 240 MHz, 520 KB de RAM, Wi-Fi e
Bluetooth integrados, lógica de 3,3 V), programado com o núcleo Arduino. Foi escolhido em vez
do Arduino UNO (sem Wi-Fi, exigiria shield) e do NodeMCU/ESP8266 (não suportado pelo Wokwi).

## Lista de materiais

| Qtd. | Componente | Especificação | Função |
|---|---|---|---|
| 1 | ESP32 DevKit V1 | 30 pinos, Wi-Fi 802.11 b/g/n | controle e comunicação MQTT |
| 1 | Cabo USB de dados | micro-USB | alimentação e gravação |
| 1 | Sensor DS18B20 | sonda inox à prova d'água, 1 m, 3 fios; −55 a +125 °C, ±0,5 °C | temperatura interna |
| 1 | Resistor 4,7 kΩ | 1/4 W | pull-up do barramento 1-Wire |
| 1 | Sensor magnético MC-38 | reed switch + ímã | abertura da porta |
| 1 | Buzzer piezoelétrico | passivo, acionado por PWM | alarme local |
| 1 | LED verde 5 mm + resistor 220 Ω | — | indicação de estado normal |
| 1 | Módulo relé 1 canal | bobina 5 V (SRD-05VDC-SL-C), entrada compatível com 3,3 V | refrigeração de emergência |
| 1 | Ventoinha 5 V | — | carga do relé (representa a refrigeração de emergência) |
| 1 | Protoboard | 830 pontos | montagem sem solda |
| ~20 | Jumpers | macho-macho e macho-fêmea | ligações |
| 1 | Fonte USB | 5 V, 1 A | alimentação na instalação |

Não há peças impressas em 3D nem caixa: o protótipo foi validado em simulação e em protoboard.

## Ligações

| Componente | Pino do ESP32 | Observação |
|---|---|---|
| DS18B20 (dados, fio amarelo) | GPIO 4 | pull-up de 4,7 kΩ para 3,3 V |
| DS18B20 (vermelho / preto) | 3V3 / GND | |
| Sensor de porta MC-38 | GPIO 18 e GND | `INPUT_PULLUP`: fechada = 0, aberta = 1; filtro de 50 ms |
| Buzzer (+ / −) | GPIO 19 / GND | PWM: bipes de 2 kHz (porta) ou tom contínuo de 2,5 kHz (temperatura) |
| LED verde | GPIO 2 → 220 Ω → LED → GND | aceso no estado normal |
| Módulo relé IN | GPIO 23 | nível alto liga (`RELE_LIGADO` em `config.h`) |
| Módulo relé VCC / GND | VIN (5 V) / GND | |
| Ventoinha | relé COM = 5 V, NO = ventoinha +, ventoinha − = GND | |

![Modelo de montagem](imagens/montagem.png)

![Esquema elétrico](imagens/esquema.png)

## Diferenças na simulação (Wokwi)

| Componente real | No Wokwi |
|---|---|
| Reed switch MC-38 | chave deslizante (`wokwi-slide-switch`): esquerda = porta fechada, direita = aberta |
| Ventoinha 5 V | LED azul "Ventoinha (carga)" ligado ao contato NO do relé |
| Relé e carga alimentados pelo VIN (5 V) | relé e carga alimentados pelo 3V3, que é garantidamente alimentado na simulação (com o VIN, o LED da carga não acendia) |
| Sonda DS18B20 | `wokwi-ds18b20`: clique no sensor e use o controle deslizante para mudar a temperatura |

O Wokwi simula a oscilação mecânica (bouncing) da chave, o que testa o filtro de 50 ms do firmware.
