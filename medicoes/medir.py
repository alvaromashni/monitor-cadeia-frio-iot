"""
Mede os tempos de resposta direto pelo broker MQTT, sem precisar do servidor Java.
(O painel do servidor faz as mesmas medições; use este script se preferir a linha de comando.)

  Atuadores: publica 4 comandos "testar" para cada atuador (relé, buzzer, LED) no tópico
             .../comandos e mede, com o relógio deste computador, quanto tempo leva até a
             confirmação chegar em .../comandos/ack (tempo de ida e volta).
  Sensores:  escuta o tópico .../latencia, onde o ESP32 publica o tempo entre a detecção
             e o recebimento da própria mensagem de volta do broker. Enquanto o script
             espera, mova o controle de temperatura do DS18B20 e a chave da porta no Wokwi.

Uso:
    pip install -r requirements.txt
    python medir.py                    # atuadores e sensores
    python medir.py --so-atuadores
    python medir.py --broker broker.hivemq.com --dispositivo geladeira-01
"""
import argparse
import csv
import json
import threading
import time
import uuid
from datetime import datetime, timezone
from pathlib import Path

import paho.mqtt.client as mqtt

ATUADORES = ["rele", "buzzer", "led"]
SENSORES = ["temperatura", "porta"]
MEDIDAS = 4
INTERVALO_S = 4.0     # o teste do atuador dura 2 s; espera ele terminar antes do próximo
TIMEOUT_ACK_S = 10.0


class Medidor:
    def __init__(self, broker, porta, prefixo, dispositivo):
        self.base = f"{prefixo}/{dispositivo}/"
        self.dispositivo = dispositivo
        self.linhas = []
        self.pendente = None            # (id, atuador, instante de envio)
        self.ack_recebido = threading.Event()
        self.sensores = {s: [] for s in SENSORES}
        self.cliente = mqtt.Client(mqtt.CallbackAPIVersion.VERSION2, client_id=f"medidor-{uuid.uuid4().hex[:6]}")
        self.cliente.on_connect = self._ao_conectar
        self.cliente.on_message = self._ao_receber
        self.conectado = threading.Event()
        self.cliente.connect(broker, porta, keepalive=30)
        self.cliente.loop_start()
        if not self.conectado.wait(10):
            raise SystemExit(f"Não foi possível conectar ao broker {broker}:{porta}")

    def _ao_conectar(self, cliente, _u, _f, codigo, _p):
        cliente.subscribe(self.base + "comandos/ack", qos=1)
        cliente.subscribe(self.base + "latencia", qos=1)
        self.conectado.set()

    def _ao_receber(self, _c, _u, msg):
        agora = time.perf_counter()
        try:
            dados = json.loads(msg.payload)
        except ValueError:
            return
        if msg.topic.endswith("comandos/ack") and self.pendente and dados.get("id") == self.pendente[0]:
            ms = (agora - self.pendente[2]) * 1000
            self._registrar("ATUADOR", self.pendente[1], ms)
            print(f"  {self.pendente[1]:7s} medida: {ms:7.1f} ms  (processamento no ESP32: {dados.get('procUs', '?')} us)")
            self.ack_recebido.set()
        elif msg.topic.endswith("latencia") and dados.get("tipo") == "SENSOR":
            comp = dados.get("componente")
            if comp in self.sensores and len(self.sensores[comp]) < MEDIDAS:
                self.sensores[comp].append(dados["ms"])
                self._registrar("SENSOR", comp, float(dados["ms"]))
                print(f"  {comp:12s} medida {len(self.sensores[comp])}: {dados['ms']} ms")

    def _registrar(self, tipo, componente, ms):
        self.linhas.append([datetime.now(timezone.utc).isoformat(), self.dispositivo, tipo, componente, f"{ms:.3f}"])

    def medir_atuadores(self):
        print("\nAtuadores: enviando comandos de teste...")
        for atuador in ATUADORES:
            for _ in range(MEDIDAS):
                cid = uuid.uuid4().hex[:8]
                self.ack_recebido.clear()
                self.pendente = (cid, atuador, time.perf_counter())
                carga = json.dumps({"id": cid, "atuador": atuador, "acao": "testar"})
                self.cliente.publish(self.base + "comandos", carga, qos=1)
                if not self.ack_recebido.wait(TIMEOUT_ACK_S):
                    print(f"  {atuador}: sem confirmação em {TIMEOUT_ACK_S:.0f} s (o ESP32 está conectado?)")
                time.sleep(INTERVALO_S)
        self.pendente = None

    def medir_sensores(self, limite_s):
        print(f"\nSensores: mova o controle de temperatura e a chave da porta no Wokwi ({MEDIDAS} vezes cada).")
        fim = time.time() + limite_s
        while time.time() < fim and any(len(v) < MEDIDAS for v in self.sensores.values()):
            time.sleep(0.2)

    def salvar(self, caminho: Path):
        caminho.parent.mkdir(parents=True, exist_ok=True)
        novo = not caminho.exists()
        with caminho.open("a", newline="", encoding="utf-8") as f:
            w = csv.writer(f)
            if novo:
                w.writerow(["criado_em", "dispositivo", "tipo", "componente", "tempo_ms"])
            w.writerows(self.linhas)
        print(f"\n{len(self.linhas)} medições gravadas em {caminho}")


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--broker", default="broker.hivemq.com")
    ap.add_argument("--porta", type=int, default=1883)
    ap.add_argument("--prefixo", default="coldchain-alvinho")
    ap.add_argument("--dispositivo", default="geladeira-01")
    ap.add_argument("--saida", type=Path, default=Path("dados/medicoes.csv"))
    ap.add_argument("--so-atuadores", action="store_true")
    ap.add_argument("--so-sensores", action="store_true")
    ap.add_argument("--tempo-sensores", type=float, default=300, help="tempo máximo esperando os sensores (s)")
    args = ap.parse_args()

    m = Medidor(args.broker, args.porta, args.prefixo, args.dispositivo)
    try:
        if not args.so_sensores:
            m.medir_atuadores()
        if not args.so_atuadores:
            m.medir_sensores(args.tempo_sensores)
    finally:
        m.salvar(args.saida)
        m.cliente.loop_stop()
        m.cliente.disconnect()


if __name__ == "__main__":
    main()
