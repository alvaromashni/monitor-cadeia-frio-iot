# Roteiro de testes — monitor da cadeia de frio

## Objetivo e preparação

Validar firmware, MQTT, persistência e painel, mantendo os contratos de `context.md` e
`docs/comunicacao.md`. Executar no protótipo simulado, em modo de teste.

1. Executar `mvn test` em `backend/`. Guardar o resultado e a data da execução.
2. Executar os testes C++ de `firmware/test/` quando houver g++ disponível.
3. Manter PostgreSQL e backend ativos; abrir `http://localhost:8080/` no Chrome.
4. Abrir `https://wokwi.com/projects/481686085739890689` no Chrome e conferir os arquivos
   publicados contra `firmware/` antes de atribuir resultados à revisão local.
5. Manter apenas uma simulação publicando como `geladeira-01`. Duas instâncias no mesmo
   tópico invalidam a correlação entre sensor, painel e comando.
6. Iniciar com porta fechada e temperatura de 5 °C. Confirmar Wi-Fi e MQTT no serial.
7. Registrar a última leitura, os alertas, excursões e contagens de medições existentes.
   Exportar o CSV anterior. Não apagar dados existentes como parte da preparação automática.

### Relógios e evidências

- Os limites de 15 s (porta), 20 s (temperatura), 2 s (teste de atuador) e 5 min
  (silenciamento) usam o relógio do ESP32. Anotar os milissegundos no monitor serial.
- O watchdog usa o relógio do servidor: mais de 20 s sem contato, verificado a cada 5 s.
- O Wokwi pode rodar abaixo de 100% ou desacelerar em aba oculta. Não equiparar segundos
  simulados a segundos reais; manter a simulação visível durante as esperas.
- A leitura térmica ocorre aproximadamente a cada 1 s; a telemetria, a cada 5 s;
  o painel consulta o backend a cada 2 s. Considerar esses intervalos e o transporte MQTT.
- Guardar estado inicial, ação, horário serial, estado final do painel, alerta/excursão e
  resultado. Diferenciar aprovação completa, aprovação parcial, falha e não executado.
- Uma confirmação MQTT não prova, sozinha, que a carga física ou o buzzer funcionou.

## Casos funcionais

| ID | Procedimento | Resultado esperado |
|---|---|---|
| T01 | Iniciar a simulação em 5 °C, porta fechada; observar várias leituras. | Wi-Fi e MQTT conectados; painel online, NORMAL, porta fechada, relé desligado; LED verde aceso; histórico atualizado. |
| T02 | Abrir a porta por aproximadamente 6–8 s simulados e fechar. | Detecções de abertura e fechamento; nenhum PORTA_ABERTA, alerta ou excursão novos. |
| T03 | Abrir e manter por mais de 15 s simulados; fechar após observar o alarme. | Antes do limite permanece NORMAL; depois PORTA_ABERTA, bipes, LED verde apagado, relé desligado; alerta e excursão abertos. Ao fechar: NORMAL, alerta resolvido, excursão encerrada. |
| T04 | Partindo de NORMAL, elevar a 9–10 °C por menos de 20 s simulados e retornar a 5 °C. | Pico aparece no histórico, sem alarme de temperatura ou excursão. |
| T05 | Manter 10 °C por mais de 20 s simulados. | TEMP_ALTA, buzzer contínuo, LED verde apagado, relé e LED azul da carga ligados; alerta e excursão de temperatura alta. |
| T06 | Com TEMP_ALTA confirmado, reduzir a 7,8 °C e depois a 7,5 °C. | Em 7,8 °C mantém alarme e relé; em 7,5 °C retorna a NORMAL, desliga o relé e resolve alerta/encerra excursão. |
| T07 | Manter 0 °C por mais de 20 s simulados. | TEMP_BAIXA, buzzer contínuo, LED verde apagado e relé desligado; alerta e excursão de temperatura baixa. |
| T08 | Com TEMP_BAIXA confirmado, elevar a 2,2 °C e depois a 2,5 °C. | Em 2,2 °C mantém alarme; em 2,5 °C retorna a NORMAL, resolve alerta e encerra excursão. |
| T09 | Partindo de NORMAL, manter exatamente 2 °C e depois exatamente 8 °C por mais de 20 s cada. | Ambos os limites inclusivos permanecem NORMAL. |
| T10 | Manter porta aberta e 10 °C até ambos os limites serem ultrapassados; depois reduzir a 5 °C sem fechar a porta. | Temperatura tem prioridade: TEMP_ALTA; após recuperar a temperatura, PORTA_ABERTA; ao fechar, NORMAL. |
| T11 | Em NORMAL, clicar Testar relé, aguardar terminar; repetir para buzzer e LED. | Serial identifica cada comando; relé/carga e buzzer acionados por 2 s simulados; LED inverte por 2 s; cada ACK gera uma medição do componente correspondente. |
| T12 | Em TEMP_ALTA, testar o relé e esperar o término do pulso. | A proteção permanece ativa após os 2 s; teste remoto não desliga a refrigeração. |
| T13 | Em alarme, clicar Silenciar alarme (5 min); manter a condição e esperar a expiração. Repetir, recuperar NORMAL e provocar novo alarme. | Silêncio não muda estado/relé; buzzer retorna após 300 s simulados. A recuperação para NORMAL cancela o silêncio e o novo alarme pode soar. |
| T14 | Parar a única simulação; observar a hora da última telemetria e aguardar o watchdog. | OFFLINE e um alerta aberto SEM_COMUNICACAO; repetir verificações não duplica o alerta. Last will pode antecipar o alerta. |
| T15 | Reiniciar em 5 °C com porta fechada. | Novas leituras aceitas mesmo com reinício do seq; online e alerta SEM_COMUNICACAO resolvido. Verificar também reinício rápido, dentro da janela de deduplicação de 30 s. |
| T16 | Após as mudanças térmicas, conferir gráfico, alertas e excursões. | Histórico coerente; excursões com início, fim, duração e extremo; ausência de duplicações indevidas. |
| T17 | Clicar Baixar CSV e abrir o arquivo exportado. | Download concluído; cabeçalho e linhas coerentes com os componentes, tipos e tempos do painel. |
| T18 | Somente em campanha descartável, após salvar CSV e autorizar exclusão: cancelar e depois confirmar Limpar medições. | Cancelar preserva dados; confirmar limpa as medições; novas medições voltam a aparecer. |

## Verificações complementares

- Validar rejeição de comandos inválidos pela API e roteamento de tópicos fora do prefixo.
- Verificar telemetria repetida e reinício rápido: `seq` reinicia no ESP32 e a deduplicação
  local usa uma janela de 30 s.
- Testar falha do DS18B20: telemetria com `tempC: null`, painel mostrando falha e comportamento
  das proteções; não confundir o tratamento previsto com validação de segurança clínica.
- Testar perda de rede mantendo o firmware em execução. Parar a simulação valida o watchdog,
  mas não demonstra autonomia local das proteções durante queda de rede.
- Conferir a correlação de confirmação no painel quando chegam medições de sensores junto
  com um comando: a confirmação deve pertencer ao comando e ao atuador solicitado.

## Registro da execução — 25/11/2026

Ambiente: Windows, Chrome, Wokwi público e backend em localhost:8080.
Resultados e limitações detalhados em `resultado-testes-2026-11-25.md`.
