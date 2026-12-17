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

Il launcher è volutamente offline-first: non implementa OAuth Microsoft e non contatta i server Microsoft durante l’avvio. Usa un UUID deterministico derivato dal nome locale e un token locale compatibile con gli argomenti del client. Dopo l’installazione iniziale di client, librerie e asset, il singleplayer e la LAN non richiedono connessione; i server online che richiedono autenticazione non rientrano nell’obiettivo del progetto.

È disponibile anche un relay SOCKS5 esterno opzionale. Quando configurato, il relay viene applicato alle richieste HTTP del launcher, alle API Modrinth e alla JVM di Minecraft tramite `socksProxyHost`, `socksProxyPort` e `socksProxyVersion=5`. Il server relay deve essere gestito separatamente dall’utente; il launcher non memorizza credenziali SOCKS5 e non implementa un server proxy interno.
