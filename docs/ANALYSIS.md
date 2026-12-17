# Analisi e piano

Il repository originale `MCLauncher` è un launcher TUI per Git Bash: avvia una versione Minecraft già installata, conserva le istanze in `Minecraft/instances`, gestisce nome giocatore, memoria e server tramite impostazioni locali e include script separati per download/mod. Non esponeva una separazione applicativa forte né una GUI.

Questa implementazione Java mantiene la filosofia offline-first e la directory portabile, ma separa configurazione, rete, installazioni, runtime Java e interfaccia JavaFX. Gli URL Minecraft usati dal core sono esclusivamente quelli ufficiali del manifest Mojang; l’integrazione Modrinth usa il dominio API pubblico documentato.

## Stato delle fasi

- **Fase 1**: analisi completata.
- **Fase 2-4**: progetto Maven Java 21, JavaFX/FXML/CSS, configurazione JSON, installazioni e JavaManager implementati.
- **Fase 5**: manifest ufficiale e download del client con verifica SHA-1 implementati; librerie/assets sono il prossimo incremento.
- **Fase 6**: avvio locale con `ProcessBuilder` e argomenti JVM predisposti; autenticazione Microsoft non simulata.
- **Fase 7**: client Modrinth con ricerca pubblica predisposto nella schermata Mods.
- **Fase 8**: compilazione Maven e test di regressione da estendere.
