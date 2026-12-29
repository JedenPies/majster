# 🛠️ Igor

![Java](https://img.shields.io/badge/Java-21%2B-ED8B00?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.2-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![Spring AI](https://img.shields.io/badge/Spring_AI-2.1-6DB33F?style=flat-square&logo=spring&logoColor=white)
![Discord](https://img.shields.io/badge/Discord-JDA_6.7-5865F2?style=flat-square&logo=discord&logoColor=white)
![Status](https://img.shields.io/badge/Status-In_Development-blue?style=flat-square)

> Lokalny system wieloagentowy (**Multi-Agent Orchestrator**) zbudowany w oparciu o **Spring Boot** i **Spring AI**, wykorzystujący **Discord** jako główny interfejs konwersacyjny (*ChatOps*) do zlecania i monitorowania zadań.

Projekt powstał jako środowisko do praktycznej eksploracji wzorców agentowych (pętle ReAct, wywoływanie narzędzi `@Tool`, *Structured Output*, separacja ról oraz pamięć kontekstowa) oraz stopniowej automatyzacji codziennych zadań — m.in. researchu ofert w e-commerce, weryfikacji specyfikacji sprzętowych czy logistyki domowej.

---

## 🏗️ Założenia architektoniczne

System rozdziela warstwę komunikacji z użytkownikiem od logiki orkiestracji i wyspecjalizowanych agentów w oparciu o architekturę **portów i adapterów**:

```text
[ Discord (JDA) ] ──▶ [ Orchestrator (Spring AI) ] ──┬──▶ [ Agent: Search / Fetcher ] ──▶ Allegro API
                                                     ├──▶ [ Agent: Spec Extractor ]
                                                     └──▶ [ Agent: Evaluator / QA ]
```

1. **Interfejs (Adapter komunikatora):**
   * **Na pierwszym etapie — Discord (JDA):** Każdy kanał lub wątek (`Thread`) mapowany jest na osobne `conversationId`, co zapewnia naturalną izolację kontekstu dla niezależnych zadań.
   * **Rozszerzalność:** Odseparowanie logiki domenowej pozwala w przyszłości podpiąć kolejne kanały (np. WhatsApp bridge, REST API, webhooki Home Assistanta) bez ingerencji w rdzeń agentów.
2. **Orkiestrator (Spring AI):**
   * Zarządza przepływem zadań, stanem sesji oraz wyborem odpowiedniego modelu LLM (routing przez **OpenRouter** — tańsze modele do prostego parsowania, modele czołowe do planowania i złożonej analizy).
   * Wymusza twarde kontrakty między krokami przy użyciu *Structured Output* (mapowanie odpowiedzi modeli bezpośrednio na rekordy Javy).
3. **Zespół wyspecjalizowanych agentów i narzędzi (`@Tool`):**
   * **Search / Fetcher:** Integracje z zewnętrznymi API (np. Allegro REST API) pobierające surowe dane.
   * **Extractor / Normalizer:** Wyciąganie ustrukturyzowanych parametrów technicznych z nieuporządkowanych opisów i wykrywanie niespójności (*red flags*).
   * **Evaluator / Reviewer:** Krytyczna ocena zebranych danych względem zdefiniowanych kryteriów użytkownika (wzorzec świeżego kontekstu bez historii prób i błędów autora).

---

## 🧰 Planowany stos technologiczny

| Warstwa | Technologia | Rola w systemie |
| :--- | :--- | :--- |
| **Język** | `Java 21+` | Rekordy, pattern matching, wirtualne wątki |
| **Framework** | `Spring Boot 4.2` | Rdzeń aplikacji, konfiguracja, harmonogramy |
| **Warstwa AI** | `Spring AI 2.1` | `ChatClient`, Session API, `@Tool`, *Structured Output* |
| **Bramka LLM** | `OpenRouter` | Dostęp do wielu modeli przez API kompatybilne z OpenAI |
| **Komunikator** | `Discord (JDA)` | Interfejs konwersacyjny (ChatOps) i izolacja wątków |
| **Infrastruktura** | `Proxmox VE` / `Docker` | Docelowe środowisko uruchomieniowe w domowym homelabie |

---

## 🗺️ Roadmapa

- [x] **Etap 0:** Inicjalizacja repozytorium i założenia architektoniczne
- [x] **Etap 1 (MVP):** Szkielet Spring Boot + Spring AI (OpenRouter) spięty z botem Discorda (JDA) oraz pamięcią per kanał/wątek
- [x] **Etap 2 (Narzędzia):** Implementacja pierwszych narzędzi (`@Tool`) i test wywoływania funkcji zewnętrznych
- [ ] **Etap 3 (Allegro Research):** Integracja z Allegro REST API oraz wieloetapowy potok *Wyszukiwanie → Ekstrakcja specyfikacji → Ocena opłacalności*
- [ ] **Etap 4 (Automatyzacja i kolejne kanały):** Cykliczne zadania w tle, powiadomienia oraz opcjonalny adapter pod Home Assistant / WhatsApp

---

## 🚀 Uruchomienie (docelowe)

> [!IMPORTANT]
> Bot filtruje przychodzące wiadomości na podstawie `DISCORD_ALLOWED_USER_IDS`, aby zablokować dostęp osobom nieuprawnionym do wykonywania narzędzi (`@Tool`). Zmienna przyjmuje listę ID rozdzielonych przecinkami, dzięki czemu bot może nasłuchiwać więcej niż jednego użytkownika Discorda.

### 1. Zmienne środowiskowe

Przed uruchomieniem aplikacji zdefiniuj wymagane zmienne środowiskowe (lub zapisz je w lokalnym pliku `.env` ignorowanym przez Gita):

```bash
export DISCORD_BOT_TOKEN="twoj_token_bota_discord"
export DISCORD_ALLOWED_USER_IDS="id_uzytkownika_1,id_uzytkownika_2"
export OPENROUTER_API_KEY="twoj_klucz_openrouter"
# Opcjonalnie: ID kanału "domowy", na który Igor może wysyłać wiadomości (narzędzie DiscordMessagingTool)
export DISCORD_HOME_CHANNEL_ID="id_kanalu_domowego"
```

> [!NOTE]
> Gdy `DISCORD_BOT_TOKEN` jest pusty lub ma wartość domyślną (`twoj_token_bota_discord`), aplikacja startuje **bez** integracji z Discordem (bez beana JDA, listenera i narzędzi wysyłających wiadomości).

### 2. Start aplikacji

```bash
./mvnw spring-boot:run
```