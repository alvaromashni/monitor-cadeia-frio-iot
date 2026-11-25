// Testes das regras de alerta, executados no computador (sem Arduino).
//   g++ -std=c++17 -I.. teste_regras.cpp ../regras.cpp -o teste && ./teste
#include <cstdio>
#include <cstdlib>
#include "regras.h"

static int falhas = 0;
#define CONFERE(cond, msg) do { if (!(cond)) { std::printf("FALHOU: %s\n", msg); falhas++; } else { std::printf("ok: %s\n", msg); } } while (0)

static Limites limitesDeTeste() { return {2.0f, 8.0f, 0.5f, 15000, 20000}; }

// Avança o tempo de segundo em segundo, aplicando a mesma leitura.
static Estado simular(Regras& r, uint32_t& t, uint32_t duracaoMs, float temp, bool porta) {
  Estado e = r.estado();
  for (uint32_t i = 0; i < duracaoMs; i += 1000) { t += 1000; e = r.atualizar(t, temp, true, porta); }
  return e;
}

int main() {
  {  // C1: operação normal
    Regras r(limitesDeTeste()); uint32_t t = 0;
    CONFERE(simular(r, t, 180000, 5.0f, false) == Estado::NORMAL, "C1 normal permanece NORMAL");
  }
  {  // C2: abertura curta para reposição
    Regras r(limitesDeTeste()); uint32_t t = 0;
    CONFERE(simular(r, t, 8000, 5.0f, true) == Estado::NORMAL, "C2 porta aberta 8 s nao alerta");
    CONFERE(simular(r, t, 5000, 5.0f, false) == Estado::NORMAL, "C2 porta fechada volta ao normal");
  }
  {  // C3: porta esquecida aberta
    Regras r(limitesDeTeste()); uint32_t t = 0;
    CONFERE(simular(r, t, 14000, 5.0f, true) == Estado::NORMAL, "C3 antes de 15 s ainda NORMAL");
    CONFERE(simular(r, t, 2000, 5.0f, true) == Estado::PORTA_ABERTA, "C3 apos 15 s PORTA_ABERTA");
    CONFERE(simular(r, t, 1000, 5.0f, false) == Estado::NORMAL, "C3 ao fechar volta a NORMAL");
  }
  {  // C4: falha de refrigeração com histerese
    Regras r(limitesDeTeste()); uint32_t t = 0;
    CONFERE(simular(r, t, 19000, 10.0f, false) == Estado::NORMAL, "C4 antes de 20 s ainda NORMAL");
    CONFERE(simular(r, t, 2000, 10.0f, false) == Estado::TEMP_ALTA, "C4 apos 20 s TEMP_ALTA");
    CONFERE(simular(r, t, 5000, 7.8f, false) == Estado::TEMP_ALTA, "C4 histerese: 7,8 C mantem TEMP_ALTA");
    CONFERE(simular(r, t, 1000, 7.5f, false) == Estado::NORMAL, "C4 7,5 C volta a NORMAL");
  }
  {  // C5: pico curto
    Regras r(limitesDeTeste()); uint32_t t = 0;
    simular(r, t, 10000, 9.0f, false);
    CONFERE(simular(r, t, 30000, 5.0f, false) == Estado::NORMAL, "C5 pico de 10 s nao alerta");
  }
  {  // C6: congelamento
    Regras r(limitesDeTeste()); uint32_t t = 0;
    CONFERE(simular(r, t, 21000, 0.0f, false) == Estado::TEMP_BAIXA, "C6 0 C por 20 s TEMP_BAIXA");
    CONFERE(simular(r, t, 1000, 2.2f, false) == Estado::TEMP_BAIXA, "C6 histerese: 2,2 C mantem TEMP_BAIXA");
    CONFERE(simular(r, t, 1000, 2.5f, false) == Estado::NORMAL, "C6 2,5 C volta a NORMAL");
  }
  {  // prioridade: temperatura vence porta
    Regras r(limitesDeTeste()); uint32_t t = 0;
    CONFERE(simular(r, t, 25000, 10.0f, true) == Estado::TEMP_ALTA, "prioridade TEMP_ALTA sobre PORTA_ABERTA");
  }
  {  // leitura inválida não zera a contagem
    Regras r(limitesDeTeste()); uint32_t t = 0;
    simular(r, t, 15000, 10.0f, false);
    t += 1000; r.atualizar(t, -127.0f, false, false);
    CONFERE(simular(r, t, 5000, 10.0f, false) == Estado::TEMP_ALTA, "leitura invalida e ignorada");
  }
  {  // contador de millis() reiniciando (overflow de 32 bits)
    Regras r(limitesDeTeste()); uint32_t t = 0xFFFFFFFFu - 10000;
    CONFERE(simular(r, t, 21000, 10.0f, false) == Estado::TEMP_ALTA, "overflow do millis() tratado");
  }
  std::printf(falhas ? "\n%d teste(s) falharam\n" : "\nTodos os testes passaram\n", falhas);
  return falhas ? EXIT_FAILURE : EXIT_SUCCESS;
}
