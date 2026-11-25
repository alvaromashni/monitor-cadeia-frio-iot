// regras.h — máquina de estados do monitor de cadeia de frio.
//
// Este arquivo não depende do Arduino: recebe o tempo atual, a temperatura e o
// estado da porta e devolve o estado do refrigerador. Isso permite testar as
// regras no computador (ver test/teste_regras.cpp) antes de rodar no ESP32.
#pragma once
#include <stdint.h>

enum class Estado : uint8_t {
  NORMAL,
  PORTA_ABERTA,
  TEMP_ALTA,
  TEMP_BAIXA
};

const char* nomeEstado(Estado e);

struct Limites {
  float tempMinC;          // abaixo disso: risco de congelamento
  float tempMaxC;          // acima disso: aquecimento
  float histereseC;        // margem para sair de um alerta de temperatura
  uint32_t portaAbertaMs;  // tempo mínimo de porta aberta para alertar
  uint32_t tempForaMs;     // tempo mínimo fora da faixa para alertar
};

class Regras {
 public:
  explicit Regras(const Limites& limites);

  // Chamada a cada leitura. Retorna o estado resultante.
  // temperaturaValida = false ignora a temperatura (falha de leitura) e mantém
  // os temporizadores de temperatura como estavam.
  Estado atualizar(uint32_t agoraMs, float temperaturaC, bool temperaturaValida, bool portaAberta);

  Estado estado() const { return estado_; }

 private:
  Limites lim_;
  Estado estado_ = Estado::NORMAL;

  bool altaEmContagem_ = false;   // temperatura acima do limite, ainda sem alerta
  uint32_t inicioAltaMs_ = 0;
  bool altaConfirmada_ = false;   // alerta de temperatura alta ativo

  bool baixaEmContagem_ = false;
  uint32_t inicioBaixaMs_ = 0;
  bool baixaConfirmada_ = false;

  bool portaEmContagem_ = false;
  uint32_t inicioPortaMs_ = 0;
};
