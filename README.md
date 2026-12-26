# Bingo Giudici — App Android (Offline)

App Android (Kotlin + WebView, CSS 100% locale) per gestire punteggi, timer in background e conferme WhatsApp del **Bingo Trieste Challenge** senza dipendenza da rete internet o installazioni sul PC.

## Funzionalità incluse
- **100% offline:** nessun CDN esterno, CSS e dati impacchettati nell'APK.
- **Timer 1h 15 in background (`TimerForegroundService`):** notifica silenziosa continua con tempo residuo + **suono, vibrazione e notifica ad alta priorità** a **`-15 min`**, **`-5 min`** e **`00:00 STOP`**, anche mentre sei su WhatsApp.
- **Invio diretto su WhatsApp (`💬 WhatsApp`):** apre direttamente WhatsApp (con fallback a WhatsApp Business o condivisione Android) con il messaggio `✅ Squadra - #N Luogo VALIDATA (...)` già pronto.
- **Dashboard completa:** classifica 2×2, tabellone 5×5 compatto, ritardo a step di `1 pt`, bottom-sheet con qualità `-5..+5`, matrice 4 squadre, log cronologico spareggio, scheda **`⚙ Impostazioni`** (nomi squadre, durata, `2×`, punteggi, backup JSON).

## Come ottenere il file `.apk` in 3 passaggi (gratis con GitHub Actions)

1. **Crea un repository su GitHub** (anche privato) e carica tutti i file di questa cartella (inclusa la cartella nascosta `.github/workflows/build-apk.yml`).
2. **Apri la scheda `Actions`** del repository: il workflow **`Build Android APK`** parte automaticamente (oppure puoi cliccare **Run workflow**). Attendi ~1–2 minuti.
3. **Scarica e installa:** clicca sulla run completata → sezione **Artifacts** → scarica **`BingoTriesteGiudici-debug`**, estrai il `.zip` e apri **`BingoTriesteGiudici-debug.apk`** sullo smartphone Android (consentendo *Installa app sconosciute* quando richiesto).

> Al primo avvio consenti le **Notifiche** così gli avvisi `-15 min`, `-5 min` e `STOP` suoneranno e vibreranno anche a schermo bloccato.
