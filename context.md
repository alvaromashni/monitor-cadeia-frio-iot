# context.md — Vaccine cold chain IoT monitor (final delivery)

Read this before changing anything. Prompts and code in English; UI, comments and article in Portuguese.

## What exists
- `firmware/` — ESP32 (Arduino core) for Wokwi. `regras.cpp` is the pure C++ state machine
  (tested with `firmware/test/teste_regras.cpp`, g++). `sketch.ino` does I/O, Wi-Fi, NTP, MQTT,
  commands and the sensor-latency echo. All parameters live in `config.h`.
- `backend/` — Spring Boot 3.3, Java 21, PostgreSQL + Flyway, Eclipse Paho. Package-by-feature:
  `dispositivo`, `telemetria`, `excursao`, `alerta`, `comando`, `medicao`, `shared`.
  Static dashboard at `src/main/resources/static/index.html`.
- `medicoes/` — `graficos.py` (CSV → table + charts for the article) and `medir.py` (standalone
  measurement over MQTT).
- `docs/` — hardware, communication (topics, payloads, REST API), images.

## Contracts (the article describes these — do not change silently)
- Topics `coldchain-alvinho/{deviceId}/{telemetria|eventos|sensor|latencia|comandos|comandos/ack|status}`.
  Payloads in `docs/comunicacao.md`.
- States NORMAL / PORTA_ABERTA / TEMP_ALTA / TEMP_BAIXA; range +2..+8 °C; hysteresis 0.5 °C;
  test times door 15 s, temperature 20 s, silence watchdog 20 s (real: 60 s, 5 min, 60 s).
- Pins: DS18B20 GPIO4, door GPIO18 (INPUT_PULLUP, 50 ms debounce), buzzer GPIO19, relay GPIO23
  (active high), LED GPIO2.
- Remote commands are test/maintenance only (`testar` rele|buzzer|led for 2 s, `silenciar` buzzer
  5 min). They must never switch off a protection.
- Actuator timing = server publish → ack received (server clock). Sensor timing = detection →
  own message echoed back by the broker (ESP32 clock).

## Conventions
Package-by-feature, Java records for payloads/DTOs, UUID keys, Flyway only (`ddl-auto: validate`),
entity factory methods, test names in Portuguese (`deveFazerAlgoQuandoCondicao`).

## Known gaps / verify first
- The backend was written without network access to Maven Central: it was syntax- and
  type-checked against API stubs, but **`mvn test` has not run yet**. Run it first and fix
  anything that fails before changing features.
- The firmware was compile-checked with stub Arduino headers, not with the real ESP32 core.
  First Wokwi run is the real check. If the relay does not switch, flip `RELE_LIGADO` in
  `config.h` or the `transistor` attribute in `diagram.json`.

## Out of scope
ML, auth/accounts, cloud deploy, mobile app, push/SMS/e-mail, multiple fridges.
