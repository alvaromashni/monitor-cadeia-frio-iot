# -*- coding: utf-8 -*-
"""Preenche o artigo com os resultados da campanha de 26/11/2026.
Uso: python preencher_artigo.py ARTIGO_ENTRADA.docx ARTIGO_SAIDA.docx RAIZ_DO_PROJETO
Requer: python-docx, matplotlib. Lê medicoes/dados/medicoes-2026-11-26.csv e docs/imagens/artigo/*.png.
"""
import csv, statistics, subprocess, sys, copy
from pathlib import Path
import docx
from docx.shared import Cm
from docx.enum.text import WD_ALIGN_PARAGRAPH

ent, sai, raiz = Path(sys.argv[1]), Path(sys.argv[2]), Path(sys.argv[3])
INICIO = "2026-11-26T17:50:28"
IMG = raiz / "docs" / "imagens" / "artigo"
DADOS = raiz / "medicoes" / "dados"
SAIDA_G = DADOS / "artigo-2026-11-26"
SAIDA_G.mkdir(parents=True, exist_ok=True)

# 1) CSV filtrado (só a rodada limpa) + gráficos pelo graficos.py do repositório
linhas = list(csv.DictReader((DADOS / "medicoes-2026-11-26.csv").open(encoding="utf-8")))
filtr = [l for l in linhas if l["criado_em"] >= INICIO]
csv_f = SAIDA_G / "medicoes-rodada-2026-11-26.csv"
with csv_f.open("w", newline="", encoding="utf-8") as f:
    w = csv.DictWriter(f, fieldnames=list(linhas[0].keys())); w.writeheader(); w.writerows(filtr)
subprocess.run([sys.executable, str(raiz / "medicoes" / "graficos.py"), str(csv_f), "--saida", str(SAIDA_G)], check=True)

ORDEM = ["temperatura", "porta", "rele", "buzzer", "led"]
g = {c: [float(l["tempo_ms"]) for l in filtr if l["componente"] == c][:4] for c in ORDEM}
for c in ORDEM:
    assert len(g[c]) == 4, f"{c}: {len(g[c])} medidas (esperado 4)"
med = {c: statistics.mean(v) for c, v in g.items()}
X = round(statistics.mean([med["rele"], med["buzzer"], med["led"]]))
Y = round(statistics.mean([med["temperatura"], med["porta"]]))
print("componentes:", {c: v for c, v in g.items()}, "X=", X, "Y=", Y)

def br(n, casas=0):
    s = f"{n:,.{casas}f}"
    return s.replace(",", "X").replace(".", ",").replace("X", ".")

d = docx.Document(str(ent))
HL = lambda r: r.font.highlight_color is not None

def set_run(r, txt):
    r.text = txt; r.font.highlight_color = None

def troca(p, mapa):
    """mapa: lista de (texto_destacado_original, novo). Troca na ordem de ocorrência."""
    fila = list(mapa)
    for r in p.runs:
        if HL(r) and fila and r.text.strip() == fila[0][0]:
            set_run(r, fila.pop(0)[1])
    assert not fila, f"não encontrado: {fila} em: {p.text[:80]}"

def par(inicio):
    for p in d.paragraphs:
        if p.text.startswith(inicio):
            return p
    raise KeyError(inicio)

def substitui_texto(p, novo):
    p.runs[0].text = novo; p.runs[0].font.highlight_color = None
    for r in p.runs[1:]:
        r._r.getparent().remove(r._r)

# Resumo / Abstract
troca(par("Abstract."), [("the seven scenarios behaved as expected", "the seven scenarios behaved as expected"), ("X", str(X)), ("Y", str(Y))])
troca(par("Resumo."), [("os sete cenários se comportaram como esperado", "os sete cenários se comportaram como esperado"), ("X", str(X)), ("Y", str(Y))])

# 2.14 - quantidade de execuções
p = par("A verificação foi feita em três níveis")
for i, r in enumerate(p.runs):
    if HL(r) and r.text.strip() == "cinco":
        set_run(r, "uma vez na campanha final, em 26/11/2026 (C1 a C4 e C6 já tinham sido executados também em 25/11/2026),")
        nx = p.runs[i + 1]; nx.text = nx.text.replace(" vezes com os mesmos parâmetros", " com os mesmos parâmetros", 1)

# 3.1 - descrição das figuras
troca(par("O protótipo final é composto"), [
    ("descrever o que aparece na imagem: temperatura de +5 °C no DS18B20, chave da porta à esquerda, LED verde aceso, LED azul (ventoinha) apagado e o monitor serial mostrando a conexão ao Wi-Fi e ao broker",
     "o DS18B20 em +5 °C, a chave da porta à esquerda (porta fechada), o LED verde aceso, o LED azul que representa a ventoinha apagado e o monitor serial mostrando a conexão ao Wi-Fi e ao broker MQTT"),
    ("descrever: temperatura elevada a +10 °C, LED verde apagado, relé acionado com o LED azul aceso e a mensagem de mudança para TEMP_ALTA no monitor serial",
     "a temperatura elevada a +10 °C, o LED verde apagado, o relé acionado com o LED azul aceso e, no monitor serial, a mudança de NORMAL para TEMP_ALTA cerca de 20 s depois da leitura que iniciou a contagem")])
p = par("A Figura 10 mostra as mensagens")
for r in p.runs:
    if not HL(r) and "vistas no cliente MQTT Explorer" in r.text:
        r.text = r.text.replace("vistas no cliente MQTT Explorer", "vistas no cliente web da HiveMQ assinando coldchain-alvinho/geladeira-01/#")
troca(p, [
    ("descrever: a árvore de tópicos coldchain-alvinho/geladeira-01 com telemetria, eventos, comandos e comandos/ack, e o conteúdo JSON de uma mensagem de telemetria",
     "as mensagens recebidas nos tópicos telemetria, eventos, comandos e comandos/ack do dispositivo geladeira-01, com o conteúdo JSON de uma telemetria (temperatura, estado da porta, estado do alarme, relé, número sequencial e horário)"),
    ("descrever: o gráfico de temperatura com a excursão acima de +8 °C, a lista de alertas com o alerta aberto e depois resolvido, e o quadro de tempos de resposta",
     "com o gráfico de temperatura mostrando a excursão acima de +8 °C, a lista de alertas com os alertas abertos e depois resolvidos, o registro de comandos e o quadro de tempos de resposta")])
p = par("Figura 10. Mensagens trocadas")
for r in p.runs:
    r.text = r.text.replace("vistas no MQTT Explorer", "vistas no cliente web da HiveMQ")

# 3.2 - testes
troca(par("Os testes automatizados das regras de alerta"), [("N", "13"), ("também passaram", "também passaram, sem falhas, erros ou testes ignorados (mvn test, 26/11/2026)")])
substitui_texto(par("Comentar os resultados da Tabela 10"),
    "Todos os sete cenários tiveram o resultado esperado e nenhum gerou alarme falso: a abertura de porta por 7,8 s (C2) e o pico de +9 °C por cerca de 11 s (C5) não mudaram o estado. "
    "Os tempos até o alarme local ficaram próximos dos limites configurados, 15,8 s para a porta e 20,0 s para a temperatura; a diferença vem do intervalo de leitura de cerca de 1 s "
    "e do filtro de 50 ms da chave. A histerese também funcionou: em +7,8 °C e em +2,2 °C o alarme foi mantido, e o estado só voltou a NORMAL em +7,5 °C e em +2,5 °C. "
    "No C7, o alerta de falta de comunicação foi aberto 22,4 s depois do último contato, dentro do esperado para o limite de 20 s com verificação a cada 5 s; a mensagem de última vontade "
    "chegou depois, cerca de 82 s após a parada, por causa do keepalive de 60 s, e não duplicou o alerta. Os tempos dos cenários C1 a C6 são do relógio do ESP32 no monitor serial; "
    "o simulador rodou em média a cerca de 37% da velocidade real, de modo que os segundos simulados não equivalem a segundos de relógio.")

# Tabela 10
T10 = {"C1": ("Permaneceu NORMAL por cerca de 3 min, 37 telemetrias, sem alertas", "–"),
       "C2": ("Porta aberta 7,8 s; nenhum alerta", "–"),
       "C3": ("PORTA_ABERTA; alerta aberto e resolvido ao fechar", "15,8 s"),
       "C4": ("TEMP_ALTA, relé e LED azul ligados; mantido em +7,8 °C; NORMAL em +7,5 °C", "20,0 s"),
       "C5": ("Permaneceu NORMAL; nenhum alerta", "–"),
       "C6": ("TEMP_BAIXA, relé desligado; NORMAL em +2,5 °C", "20 s"),
       "C7": ("SEM_COMUNICACAO e dispositivo offline; resolvido ao reiniciar", "22,4 s")}
for t in d.tables:
    if t.rows[0].cells[0].text.strip() == "Cenário" and len(t.columns) == 4:
        for row in t.rows[1:]:
            k = row.cells[0].text.strip()[:2]
            if k in T10:
                for ci, val in ((2, T10[k][0]), (3, T10[k][1])):
                    runs = row.cells[ci].paragraphs[0].runs
                    set_run(runs[0], val)
                    for r in runs[1:]: r._r.getparent().remove(r._r)
    if t.rows[0].cells[0].text.strip() == "Núm. medida":
        nomes = {"Sensor de temperatura DS18B20": "temperatura", "Sensor de porta MC-38": "porta", "Módulo relé": "rele", "Buzzer": "buzzer", "LED": "led"}
        for row in t.rows[1:]:
            c = nomes[row.cells[1].text.strip()]; n = row.cells[0].text.strip()
            v = med[c] if n == "Média" else g[c][int(n) - 1]
            runs = row.cells[2].paragraphs[0].runs
            set_run(runs[0], br(v, 1 if n == "Média" and v != round(v) else 0))
            for r in runs[1:]: r._r.getparent().remove(r._r)

# 3.3 - comentário dos tempos
proc_max = 1030
substitui_texto(par("Comentar os números"),
    f"O tempo médio dos atuadores foi de {X} ms (relé {br(med['rele'],1)} ms, buzzer {br(med['buzzer'],1)} ms e LED {br(med['led'],1)} ms) e o dos sensores foi de {Y} ms "
    f"(temperatura {br(med['temperatura'],1)} ms e porta {br(med['porta'],1)} ms). O tempo de processamento dentro do ESP32, informado na confirmação, ficou entre 134 e {br(proc_max)} µs, "
    "ou seja, abaixo de 1,1 ms, o que mostra que quase todo o tempo medido é gasto na rede e no broker público. O tempo do atuador é maior porque inclui duas passagens pelo broker "
    "(comando e confirmação) e a assinatura com QoS 1. A variação entre as medidas se deve à rede do simulador e à carga do broker público; em uma rede local com broker próprio, "
    "os tempos tendem a ser menores. As medidas foram feitas em uma rodada única, iniciada às 17:50:28 UTC de 26/11/2026, e todos os 12 comandos receberam exatamente uma confirmação do atuador correto.")

# 3.4 - problemas reais
substitui_texto(par("Acrescentar aqui qualquer outro problema real"),
    "Nos testes apareceram ainda três problemas práticos. Primeiro, duas simulações abertas ao mesmo tempo, em navegadores diferentes, publicavam como geladeira-01 e misturavam leituras "
    "no servidor; a solução foi manter uma única simulação durante as medições. Segundo, o Wokwi desacelera quando a aba fica oculta, e o intervalo real entre telemetrias passou dos 20 s, "
    "gerando alertas de falta de comunicação com a simulação ainda ativa; a aba passou a ficar visível durante os testes, e os tempos foram sempre lidos no relógio do ESP32. "
    "Terceiro, o servidor aceitava a combinação de comando silenciar relé, que o contrato não permite; o firmware rejeitou o comando e manteve o comportamento local, e a validação cruzada "
    "dos dois campos foi registrada como correção a fazer no servidor. Também se observou que o quadro de tempos da página web calcula a média de todas as medições armazenadas, por isso "
    "a Tabela 11 foi montada a partir do CSV exportado, filtrado pelo horário da rodada.")

# Conclusões
troca(par("Os objetivos propostos"), [("foram alcançados", "foram alcançados"),
    ("os sete cenários tiveram o resultado esperado e nenhuma abertura curta de porta gerou alarme falso", "os sete cenários tiveram o resultado esperado e nenhuma abertura curta de porta gerou alarme falso"),
    ("X", str(X)), ("Y", str(Y))])

# Figuras: troca as tabelas-marcador pela imagem
FIG = {"Inserir print do Wokwi: circuito no estado NORMAL": IMG / "fig08_wokwi_normal.png",
       "Inserir print do Wokwi: temperatura a +10 °C": IMG / "fig09_wokwi_temp_alta.png",
       "Inserir print do MQTT Explorer": IMG / "fig10_mqtt.png",
       "Inserir print da página web do servidor": IMG / "fig11_painel.png",
       "Inserir medicoes/dados/grafico_medidas.png": SAIDA_G / "grafico_medidas.png",
       "Inserir medicoes/dados/grafico_medias.png": SAIDA_G / "grafico_medias.png"}
feitas = 0
for t in list(d.tables):
    txt = t.rows[0].cells[0].text.strip()
    for chave, img in FIG.items():
        if txt.startswith(chave):
            assert img.exists(), f"falta {img}"
            novo = d.add_paragraph()
            novo.alignment = WD_ALIGN_PARAGRAPH.CENTER
            novo.paragraph_format.keep_with_next = True
            novo.add_run().add_picture(str(img), width=Cm(15.5))
            t._tbl.addprevious(novo._p)
            t._tbl.getparent().remove(t._tbl)
            feitas += 1
assert feitas == 6, f"figuras inseridas: {feitas}"

d.save(str(sai))
# destaques restantes (devem sobrar só os itens do autor)
d2 = docx.Document(str(sai))
for p in d2.paragraphs:
    hl = [r.text for r in p.runs if HL(r) and r.text.strip()]
    if hl: print("AINDA EM AMARELO:", hl)
print("OK ->", sai)
