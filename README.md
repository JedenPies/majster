Majster

Lokalny system wieloagentowy (Multi-Agent Orchestrator) zbudowany w oparciu o Spring Boot i Spring AI, wykorzystujący Discord jako główny interfejs konwersacyjny (ChatOps) do zlecania i monitorowania zadań.

Projekt powstał jako środowisko do praktycznej eksploracji wzorców agentowych (pętle ReAct, wywoływanie narzędzi, ustrukturyzowane wyjścia, separacja ról oraz pamięć kontekstowa) oraz stopniowej automatyzacji codziennych zadań (m.in. research ofert w e-commerce, weryfikacja specyfikacji sprzętowych, logistyka domowa).

Założenia architektoniczne

System rozdziela warstwę komunikacji z użytkownikiem od logiki orkiestracji i wyspecjalizowanych agentów:

Interfejs (Adapter komunikatora):

Na pierwszym etapie: Discord (biblioteka JDA). Każdy kanał lub wątek (Thread) mapowany jest na osobne conversationId, co zapewnia naturalną izolację kontekstu dla niezależnych zadań.

Architektura portu/adaptera pozwala w przyszłości podpiąć inne kanały (np. WhatsApp bridge, REST API, webhooki Home Assistanta) bez zmian w logice agentów.

Orkiestrator (Spring AI):

Zarządza przepływem zadań, stanem sesji oraz wyborem odpowiedniego modelu LLM (routing przez OpenRouter – tańsze modele do prostego parsowania, modele czołowe do planowania i złożonej analizy).

Wymusza twarde kontrakty między krokami przy użyciu Structured Output (mapowanie odpowiedzi modeli bezpośrednio na rekordy Javy).

Zespół wyspecjalizowanych agentów i narzędzi (@Tool):

Search / Fetcher: Integracje z zewnętrznymi API (np. Allegro REST API) pobierające surowe dane.

Extractor / Normalizer: Wyciąganie ustrukturyzowanych parametrów technicznych z nieuporządkowanych opisów i wykrywanie niespójności (red flags).

Evaluator / Reviewer: Krytyczna ocena zebranych danych względem zdefiniowanych kryteriów użytkownika (wzorzec świeżego kontekstu bez historii prób i błędów autora).

Planowany stos technologiczny

Język: Java 21+

Framework: Spring Boot + Spring AI

Bramka LLM: OpenRouter (API kompatybilne z OpenAI)

Komunikator: Discord (JDA – Java Discord API)

Docelowe środowisko uruchomieniowe: Lokalny serwer homelab (Proxmox VE / Docker)

Roadmapa

[x] Inicjalizacja repozytorium i założenia architektoniczne

[ ] Etap 1 (MVP): Szkielet Spring Boot + Spring AI (OpenRouter) spięty z botem Discorda (JDA) oraz pamięcią per kanał/wątek

[ ] Etap 2 (Narzędzia): Implementacja pierwszych narzędzi (@Tool) i test wywoływania funkcji zewnętrznych

[ ] Etap 3 (Allegro Research): Integracja z Allegro REST API oraz wieloetapowy potok Wyszukiwanie -> Ekstrakcja specyfikacji -> Ocena opłacalności

[ ] Etap 4 (Automatyzacja i kolejne kanały): Cykliczne zadania w tle, powiadomienia oraz opcjonalny adapter pod Home Assistant / WhatsApp

Uruchomienie (docelowe)

Projekt wymaga zdefiniowania następujących zmiennych środowiskowych:

DISCORD_BOT_TOKEN=twoj_token_bota_discord
DISCORD_ALLOWED_USER_ID=twoje_id_uzytkownika
OPENROUTER_API_KEY=twoj_klucz_openrouter
