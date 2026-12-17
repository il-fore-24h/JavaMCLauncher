# MCLauncher Java

Launcher Minecraft JavaFX offline-first per Java 21. Dopo il download iniziale di client, librerie, asset e mod, il singleplayer e la LAN non richiedono autenticazione Microsoft né connessione ai server Microsoft.

## Build

```bash
mvn clean test
```

Per generare l’application image Linux:

```bash
bash scripts/package-linux.sh
```

La workflow `Cross-platform package` crea automaticamente artifact nativi per Windows, macOS e Linux tramite `jpackage`. È disponibile da GitHub Actions con `Run workflow` e viene avviata anche quando viene pubblicata una GitHub Release. Gli artifact sono archiviati separatamente come `MCLauncherJava-windows`, `MCLauncherJava-macos` e `MCLauncherJava-linux`.

Se l’applicazione Windows si chiude subito, controllare il file `%USERPROFILE%\\MCLauncherJava-error.log`. Gli errori JavaFX e di classpath vengono salvati lì quando l’application image riesce ad avviare la JVM; gli errori del launcher nativo vengono invece raccolti dallo smoke test della workflow.

## Relay esterno

Il launcher supporta due modalità:

- `SOCKS5`: collegamento diretto a un endpoint SOCKS5 senza autenticazione;
- `HTTPS`: il launcher apre un bridge SOCKS5 locale e incapsula ogni connessione TCP in WebSocket su HTTPS. Questa modalità è adatta agli URL HTTPS di GitHub Codespaces, per esempio `https://...app.github.dev/`.

Nel launcher aprire `Settings`, attivare `Usa relay` e selezionare la modalità.

### SOCKS5

Impostare host e porta del server SOCKS5:

```json
{
  "relayEnabled": true,
  "relayMode": "SOCKS5",
  "relayHost": "HOST_DEL_RELAY",
  "relayPort": 1080
}
```

### HTTPS/WebSocket

Nel repository [MCLauncher-Relay](https://github.com/il-fore-24h/MCLauncher-Relay), avviare il relay sulla porta inoltrata da Codespaces:

```bash
RELAY_BIND=0.0.0.0 \
RELAY_PORT=1080 \
ALLOW_ANY_TARGET=true \
python3 relay.py
```

Nel launcher configurare l’URL HTTPS senza aggiungere manualmente `/tunnel`:

```json
{
  "relayEnabled": true,
  "relayMode": "HTTPS",
  "relayUrl": "https://NOME-1080.app.github.dev/",
  "relayLocalPort": 0
}
```

Il valore `0` sceglie automaticamente una porta locale libera su `127.0.0.1`. Il launcher avvia internamente un proxy SOCKS5 locale e lo usa per download Mojang, API Modrinth e JVM Minecraft. L’URL HTTPS deve inoltrare WebSocket; non va inserito come `relayHost` SOCKS5.

Il relay non implementa autenticazione applicativa. Mantieni la porta Codespaces privata e usa un allowlist quando possibile; `ALLOW_ANY_TARGET=true` su un endpoint pubblico crea un proxy aperto.

## Modalità offline

Il launcher non implementa OAuth Microsoft. Usa un nome locale e un UUID offline deterministico. I server online che richiedono autenticazione non sono supportati intenzionalmente.
