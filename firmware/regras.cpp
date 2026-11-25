// regras.cpp — implementação da máquina de estados (ver regras.h).
#include "regras.h"

const char* nomeEstado(Estado e) {
  switch (e) {
    case Estado::NORMAL:       return "NORMAL";
    case Estado::PORTA_ABERTA: return "PORTA_ABERTA";
    case Estado::TEMP_ALTA:    return "TEMP_ALTA";
    case Estado::TEMP_BAIXA:   return "TEMP_BAIXA";
  }
  return "?";
}

Regras::Regras(const Limites& limites) : lim_(limites) {}

Estado Regras::atualizar(uint32_t agoraMs, float t, bool tValida, bool portaAberta) {
  if (tValida) {
    // ---- temperatura alta, com histerese na saída ----
    if (altaConfirmada_) {
      if (t <= lim_.tempMaxC - lim_.histereseC) {
        altaConfirmada_ = false;
        altaEmContagem_ = false;
      }
    } else if (t > lim_.tempMaxC) {
      if (!altaEmContagem_) {
        altaEmContagem_ = true;
        inicioAltaMs_ = agoraMs;
      }
      if (agoraMs - inicioAltaMs_ >= lim_.tempForaMs) altaConfirmada_ = true;
    } else {
      altaEmContagem_ = false;  // voltou antes do tempo mínimo: pico curto, sem alerta
    }

    // ---- temperatura baixa (congelamento), com histerese na saída ----
    if (baixaConfirmada_) {
      if (t >= lim_.tempMinC + lim_.histereseC) {
        baixaConfirmada_ = false;
        baixaEmContagem_ = false;
      }
    } else if (t < lim_.tempMinC) {
      if (!baixaEmContagem_) {
        baixaEmContagem_ = true;
        inicioBaixaMs_ = agoraMs;
      }
      if (agoraMs - inicioBaixaMs_ >= lim_.tempForaMs) baixaConfirmada_ = true;
    } else {
      baixaEmContagem_ = false;
    }
  }

  // ---- porta: alerta só se ficar aberta além do limite; sai assim que fechar ----
  bool portaConfirmada = false;
  if (portaAberta) {
    if (!portaEmContagem_) {
      portaEmContagem_ = true;
      inicioPortaMs_ = agoraMs;
    }
    portaConfirmada = (agoraMs - inicioPortaMs_ >= lim_.portaAbertaMs);
  } else {
    portaEmContagem_ = false;
  }

  // ---- prioridade: temperatura > porta > normal ----
  if (altaConfirmada_)       estado_ = Estado::TEMP_ALTA;
  else if (baixaConfirmada_) estado_ = Estado::TEMP_BAIXA;
  else if (portaConfirmada)  estado_ = Estado::PORTA_ABERTA;
  else                       estado_ = Estado::NORMAL;
  return estado_;
}
