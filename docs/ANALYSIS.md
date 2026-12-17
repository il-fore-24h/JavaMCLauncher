# Analisi e piano

Il repository originale `MCLauncher` è un launcher TUI per Git Bash: avvia una versione Minecraft già installata, conserva le istanze in `Minecraft/instances`, gestisce nome giocatore, memoria e server tramite impostazioni locali e include script separati per download/mod. Non esponeva una separazione applicativa forte né una GUI.

Questa implementazione Java mantiene la filosofia offline-first e la directory portabile, ma separa configurazione, rete, installazioni, runtime Java e interfaccia JavaFX. Gli URL Minecraft usati dal core sono esclusivamente quelli ufficiali del manifest Mojang; l’integrazione Modrinth usa il dominio API pubblico documentato.

## Stato delle fasi

- **Fase 1**: analisi completata.
- **Fase 2-4**: progetto Maven Java 21, JavaFX/FXML/CSS, configurazione JSON, installazioni, JavaManager e profili multipli persistenti implementati.
- **Fase 5**: manifest ufficiale, client, librerie e asset con download streaming e verifica SHA-1 implementati.
- **Fase 6**: builder della command line Minecraft, classpath da metadata, regole OS, natives con estrazione sicura e argomenti JVM/game; autenticazione Microsoft non simulata.
- **Fase 7**: client Modrinth con ricerca e versioni filtrate per Minecraft/loader, download verificato, catalogo mod installate e rimozione sicura implementati.
- **Fase 8**: compilazione Maven, test di regressione, manifest eseguibile e packaging Linux con `jpackage` predisposti.

La fase successiva deve completare la costruzione della classpath di avvio per i diversi tipi di versione, l’estrazione dei natives e il flusso OAuth Microsoft ufficiale. Il launcher non finge autenticazione: senza sessione Microsoft valida l’avvio autenticato non viene considerato completo.
