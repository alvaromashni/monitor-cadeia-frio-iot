# Execução dos testes — 25/11/2026

Roteiro: [roteiro-testes.md](roteiro-testes.md). Horários civis em America/Sao_Paulo.

## Ambiente e limites

- Windows, Chrome, projeto Wokwi `481686085739890689`, backend local em `localhost:8080`.
- Foram preservadas as alterações locais preexistentes e os dados já armazenados.
- O Wokwi iniciou e conectou ao Wi-Fi (4.253 ms) e ao MQTT (5.336 ms).
- A simulação foi observada aproximadamente entre 33% e 41% da velocidade real;
  em aba oculta chegou a 1%. Os tempos de firmware abaixo são do serial, não do computador.
- Inicialmente havia duas instâncias publicando como `geladeira-01`: Chrome em 5,00 °C
  e outra sequência em 5,19 °C. A API mostrou, por exemplo, `seq=10`, PORTA_ABERTA,
  5,00 °C às 16:40:30 e `seq=36`, NORMAL, 5,19 °C às 16:40:36.
  O usuário confirmou que parou a simulação do Firefox antes dos testes térmicos.
- A equivalência integral entre todos os arquivos publicados no Wokwi e o diretório
  local ainda não foi verificada. Os resultados de navegador referem-se ao projeto publicado.

## Testes automatizados

`mvn test` em `backend/`: **BUILD SUCCESS**, 13 testes, zero falhas, zero erros,
zero ignorados, concluído às 16:38:24.

| Classe | Testes |
|---|---:|
| AlertaServiceTest | 2 |
| WatchdogComunicacaoTest | 2 |
| ComandoServiceTest | 3 |
| ExcursaoServiceTest | 3 |
| RoteadorMensagensTest | 3 |

A primeira execução no sandbox travou após falha de acesso ao pipe de anexação da JVM.
Foi interrompida; a execução fora dessa restrição passou. Isso foi uma limitação do
ambiente, não uma falha de asserção do projeto. Os testes usam mocks e não substituem
a validação de PostgreSQL, broker e firmware em conjunto.

Testes C++: compilados com `g++ -std=c++17` no Ubuntu/WSL e executados em
`/tmp/coldchain-teste-regras-20261125`: **17 verificações aprovadas**. Cobrem estado
normal, abertura curta/prolongada, alta/baixa temperatura, histerese, pico curto,
prioridade de temperatura sobre porta, leitura inválida e overflow de `millis()`.

## Evidências dos cenários

### T01 — inicialização e estado normal

Painel observou NORMAL, online, 5,0 °C, porta fechada e relé desligado. LED verde
aceso no Wokwi. Aprovação inicial parcial, pois ainda havia a segunda instância.

### T02 — abertura curta

Serial: abertura em 14.579 ms, fechamento em 20.415 ms: **5,836 s**.
Nenhuma transição de estado nesse intervalo; LED verde permaneceu aceso.
Painel sem excursões. Firmware aprovado; evidência do painel limitada pela segunda instância.

### T03 — porta aberta e recuperação

Serial: abertura em 29.913 ms; NORMAL → PORTA_ABERTA em 45.407 ms:
**15,494 s** até o alarme. LED verde apagado e animação do buzzer visível.
Painel mostrou PORTA ABERTA, relé desligado, alerta aberto e excursão em andamento
às 16:40:30. Fechamento em 57.456 ms; PORTA_ABERTA → NORMAL em 58.407 ms.
O extremo de 5,2 °C da excursão recebeu dados da outra instância, portanto esse
registro não serve para medir precisão ou duração de uma campanha isolada.
Posteriormente o painel confirmou alerta de porta resolvido e duração de 53 s
(tempo do servidor; não confundir com duração no relógio simulado).

### T05 — temperatura alta

Controle DS18B20 definido em 10 °C. Detecção térmica 6 teve eco em 79.581 ms,
com latência de 171 ms; entrada em TEMP_ALTA em 99.407 ms, compatível com 20 s
desde a leitura que iniciou a contagem. LED verde apagado, animação do buzzer
presente e LED azul da carga aceso. Painel: 10,0 °C, TEMP ALTA, online,
relé LIGADA; alerta e excursão abertos às 16:43:44, extremo de 10,0 °C.
**Aprovado para a simulação**, com evidência visual do buzzer, sem medição acústica.

### T12 — comando de relé durante TEMP_ALTA

Botão Testar relé enviado pelo Chrome. Serial: comando `3166ed18`, aceito em
108.211 ms, processamento de 127 µs. Painel confirmou o relé em 5.580 ms.
Em 116.895 ms simulados (mais de 2 s depois do comando), a carga azul continuava
acesa e o painel exibia TEMP ALTA/relé LIGADA. **Aprovado**.

### T06 — histerese e recuperação de temperatura alta

Em 7,8 °C o painel manteve TEMP ALTA e relé LIGADA. Ao definir 7,5 °C,
o serial registrou TEMP_ALTA → NORMAL em 125.407 ms; LED verde acendeu e carga
azul apagou. Painel confirmou NORMAL, relé desligado, alerta resolvido e
excursão encerrada com 102 s (servidor), extremo 10,0 °C. **Aprovado**.

### T13 — silenciamento parcial

Comando `2795c990`: silenciar buzzer, aceito em 118.978 ms (725 µs).
Em 121.028 ms a animação do buzzer estava ausente, com carga azul ainda ligada
e temperatura em 7,8 °C. Recuperação para NORMAL ocorreu em 125.407 ms.
A expiração após 300 s simulados ainda não foi executada; não aprovar essa parte.
O alarme de TEMP_BAIXA posterior voltou a exibir a animação do buzzer, antes
de vencerem os 300 s: a passagem por NORMAL cancelou o silêncio como previsto.

### T07 — temperatura baixa

DS18B20 definido em 0 °C. Eco da detecção 8 em 131.547 ms, latência 137 ms;
NORMAL → TEMP_BAIXA em 151.407 ms. LED verde e carga azul apagados, animação
do buzzer presente. Servidor abriu alerta e excursão às 16:46:34, extremo 0,0 °C.
A primeira consulta ao painel ainda exibia a telemetria NORMAL anterior,
recebida às 16:46:32, com o alerta novo já aberto: considerar o intervalo
de 5 s simulados da telemetria antes de avaliar o cartão de estado.

## Defeito reproduzido — validação de combinação de comando

Na API local, `POST /api/dispositivos/geladeira-01/comandos`:

| Corpo | HTTP observado | Avaliação |
|---|---:|---|
| `{"atuador":"motor","acao":"testar"}` | 400 | Rejeição correta. |
| `{"atuador":"rele","acao":"desligar"}` | 400 | Rejeição correta. |
| `{"atuador":"rele","acao":"silenciar"}` | 202, id `a5e6c505` | Combinação inválida aceita pelo servidor. |

O contrato permite silenciar apenas o buzzer. `ComandoRequest` valida os dois
campos separadamente, sem validar a combinação. O firmware registrou
`Comando a5e6c505: silenciar rele (invalido, 126 us)` em 149.144 ms, preservando
o comportamento local. Corrigir a validação cruzada no servidor e cobrir essa
combinação com teste; não houve alteração de código funcional nesta campanha.

### Observação de ambiente — watchdog durante simulação ativa

Houve alertas SEM_COMUNICACAO resolvidos enquanto a simulação seguia ativa,
por exemplo às 16:45:07. A baixa velocidade e a desaceleração em aba oculta
podem tornar o intervalo real entre telemetrias superior a 20 s. Atrasos do
broker também podem contribuir; não atribuir esses registros a defeito do
watchdog sem isolar o relógio e a rede.

## Continuação — 26/11/2026

Simulação única reiniciada pelo Wokwi; serial confirmou Wi-Fi e MQTT conectados.
Consulta à API mostrou `geladeira-01` online, contato às 17:16:37Z.
T14 recuperação/online: **aprovado**.

T17 exportação: `GET /api/medicoes/csv` respondeu HTTP 200, `text/csv; charset=UTF-8`;
cópia temporária continha cabeçalho `criado_em,dispositivo,tipo,componente,tempo_ms`
e dados coerentes, 45 linhas incluindo cabeçalho. **Aprovada pela API**; clique em
Baixar CSV no painel ainda não foi validado pelo navegador.

Painel reaberto no Chrome em `localhost:8080`: 5,0 °C, NORMAL, porta fechada,
relé desligado e conexão online.

Comandos T11 em NORMAL: clique em “Testar buzzer” às 14:17:30. A medição do
ACK só apareceu após repetição às 14:18:14: 26.213 ms; o painel tinha marcado
offline temporariamente. Clique em “Testar LED” às 14:17:47 recebeu confirmação
duas vezes, cada uma em 9.602 ms; o painel
voltou online. Como o ACK LED foi duplicado e não há ACK do buzzer, registrar
como falha/intermitência do fluxo de comandos, não aprovação dos dois atuadores.
Suspeita: cadência lenta da simulação/broker público; reproduzir em broker local
antes de concluir defeito do servidor.

T11: buzzer recebeu ACK tardio; LED recebeu ACK duplicado. O painel mostra
associação incorreta de ACK quando comandos consecutivos coexistem: reproduzir
com broker local para distinguir fila do broker público de defeito do cliente.
O botão “Limpar medições” não foi usado, pois apagaria dados históricos preexistentes.


### T08 — histerese e recuperação de temperatura baixa

Em 2,2 °C painel manteve TEMP BAIXA e relé desligado. Ao elevar a 2,5 °C, serial registrou TEMP_BAIXA → NORMAL em 168.407 ms. Painel depois confirmou alerta resolvido e excursão encerrada (53 s do relógio servidor), extremo 0,0 °C. Aprovado.

### T14 — perda de comunicação

Após encerrar a simulação, painel mostrou OFFLINE e alerta SEM_COMUNICACAO aberto às 16:47:58, sem duplicação visível. Reiniciar e confirmar retorno online continua pendente. T11 e T17 permanecem pendentes. CSV ainda não baixado.

