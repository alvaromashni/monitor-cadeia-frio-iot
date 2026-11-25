"""
Gera a tabela e os gráficos de tempo de resposta da seção de Resultados do artigo.

Entrada: o CSV exportado pelo painel (botão "Baixar CSV" ou GET /api/medicoes/csv),
         ou o CSV gravado por medir.py. Colunas: criado_em,dispositivo,tipo,componente,tempo_ms

Uso:
    python graficos.py dados/medicoes.csv            # saídas em dados/
    python graficos.py dados/medicoes.csv --saida resultados/

Saídas:
    tabela_artigo.csv   -> tabela no formato pedido pelo professor (Núm. medida | Sensor/atuador | Tempo)
    resumo.csv          -> média, desvio-padrão, mínimo e máximo por componente
    grafico_medidas.png -> as quatro medidas de cada componente
    grafico_medias.png  -> média e desvio-padrão por componente
"""
import argparse
import csv
import statistics
from collections import OrderedDict
from pathlib import Path

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt  # noqa: E402
from matplotlib.patches import Patch  # noqa: E402

NOMES = {
    "temperatura": "Sensor de temperatura DS18B20",
    "porta": "Sensor de porta MC-38",
    "rele": "Módulo relé",
    "buzzer": "Buzzer",
    "led": "LED",
}
ROTULOS = {
    "temperatura": "Temperatura\n(DS18B20)",
    "porta": "Porta\n(MC-38)",
    "rele": "Relé",
    "buzzer": "Buzzer",
    "led": "LED",
}
ORDEM = ["temperatura", "porta", "rele", "buzzer", "led"]
MEDIDAS_POR_COMPONENTE = 4


def ler(caminho: Path):
    grupos = OrderedDict((c, []) for c in ORDEM)
    tipos = {}
    with caminho.open(encoding="utf-8") as f:
        for linha in csv.DictReader(f):
            comp = linha["componente"].strip()
            grupos.setdefault(comp, []).append(float(linha["tempo_ms"]))
            tipos[comp] = linha["tipo"].strip()
    # usa as quatro primeiras medidas de cada componente, como pede o enunciado
    return {c: v[:MEDIDAS_POR_COMPONENTE] for c, v in grupos.items() if v}, tipos


def salvar_tabelas(grupos, tipos, saida: Path):
    with (saida / "tabela_artigo.csv").open("w", newline="", encoding="utf-8") as f:
        w = csv.writer(f)
        w.writerow(["Núm. medida", "Sensor/atuador", "Tempo de resposta (ms)"])
        for comp, valores in grupos.items():
            for i, v in enumerate(valores, start=1):
                w.writerow([i, NOMES.get(comp, comp), f"{v:.0f}"])
            w.writerow(["Média", NOMES.get(comp, comp), f"{statistics.mean(valores):.0f}"])

    with (saida / "resumo.csv").open("w", newline="", encoding="utf-8") as f:
        w = csv.writer(f)
        w.writerow(["componente", "tipo", "n", "media_ms", "desvio_ms", "min_ms", "max_ms"])
        for comp, valores in grupos.items():
            desvio = statistics.stdev(valores) if len(valores) > 1 else 0.0
            w.writerow([comp, tipos.get(comp, ""), len(valores), f"{statistics.mean(valores):.1f}",
                        f"{desvio:.1f}", f"{min(valores):.1f}", f"{max(valores):.1f}"])


def grafico_medidas(grupos, saida: Path):
    fig, ax = plt.subplots(figsize=(8, 4.2))
    largura = 0.18
    componentes = list(grupos)
    cinzas = ["#3b3b3b", "#6b6b6b", "#9a9a9a", "#c4c4c4"]
    for i in range(MEDIDAS_POR_COMPONENTE):
        xs, ys = [], []
        for j, comp in enumerate(componentes):
            if i < len(grupos[comp]):
                xs.append(j + (i - 1.5) * largura)
                ys.append(grupos[comp][i])
        ax.bar(xs, ys, largura, label=f"Medida {i + 1}", color=cinzas[i], edgecolor="black", linewidth=0.5)
    ax.set_xticks(range(len(componentes)))
    ax.set_xticklabels([ROTULOS.get(c, c) for c in componentes], fontsize=8)
    ax.set_ylabel("Tempo de resposta (ms)")
    ax.legend(fontsize=8, ncol=4, loc="upper center", bbox_to_anchor=(0.5, -0.2), frameon=False)
    ax.grid(axis="y", linestyle=":", alpha=0.6)
    ax.set_axisbelow(True)
    fig.tight_layout()
    fig.savefig(saida / "grafico_medidas.png", dpi=300)
    plt.close(fig)


def grafico_medias(grupos, tipos, saida: Path):
    fig, ax = plt.subplots(figsize=(8, 3.8))
    componentes = list(grupos)
    medias = [statistics.mean(grupos[c]) for c in componentes]
    desvios = [statistics.stdev(grupos[c]) if len(grupos[c]) > 1 else 0 for c in componentes]
    cores = ["#8c8c8c" if tipos.get(c) == "SENSOR" else "#3b3b3b" for c in componentes]
    barras = ax.bar(range(len(componentes)), medias, yerr=desvios, capsize=4, color=cores,
                    edgecolor="black", linewidth=0.5)
    for b, m, d in zip(barras, medias, desvios):
        ax.annotate(f"{m:.0f} ms", (b.get_x() + b.get_width() / 2, m + d), xytext=(0, 4),
                    textcoords="offset points", ha="center", va="bottom", fontsize=8)
    ax.set_xticks(range(len(componentes)))
    ax.set_xticklabels([ROTULOS.get(c, c) for c in componentes], fontsize=8)
    ax.set_ylabel("Tempo médio (ms)")
    ax.legend(handles=[Patch(facecolor="#8c8c8c", edgecolor="black", label="Sensor: detecção → entrega MQTT"),
                       Patch(facecolor="#3b3b3b", edgecolor="black", label="Atuador: comando → confirmação")],
              fontsize=8, ncol=2, loc="upper center", bbox_to_anchor=(0.5, -0.18), frameon=False)
    ax.margins(y=0.12)
    ax.grid(axis="y", linestyle=":", alpha=0.6)
    ax.set_axisbelow(True)
    fig.tight_layout()
    fig.savefig(saida / "grafico_medias.png", dpi=300)
    plt.close(fig)


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("csv", type=Path)
    ap.add_argument("--saida", type=Path, default=None)
    args = ap.parse_args()
    saida = args.saida or args.csv.parent
    saida.mkdir(parents=True, exist_ok=True)

    grupos, tipos = ler(args.csv)
    faltando = [c for c in ORDEM if len(grupos.get(c, [])) < MEDIDAS_POR_COMPONENTE]
    if faltando:
        print("Atenção: menos de 4 medidas para:", ", ".join(faltando))
    salvar_tabelas(grupos, tipos, saida)
    grafico_medidas(grupos, saida)
    grafico_medias(grupos, tipos, saida)
    for comp, v in grupos.items():
        print(f"{NOMES.get(comp, comp):32s} {' / '.join(f'{x:.0f}' for x in v):30s} média {statistics.mean(v):.0f} ms")
    print(f"Arquivos gerados em {saida.resolve()}")


if __name__ == "__main__":
    main()
