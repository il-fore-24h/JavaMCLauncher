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

Se l’applicazione Windows si chiude subito, controllare il file `%USERPROFILE%\\MCLauncherJava-error.log`: gli errori JavaFX e di classpath vengono salvati lì anche quando l’application image è stata avviata con doppio clic.

## Relay esterno SOCKS5

Il launcher supporta il relay SOCKS5 del repository [MCLauncher-Relay](https://github.com/il-fore-24h/MCLauncher-Relay). Il relay può essere eseguito in GitHub Codespaces o su un server separato.

Nel launcher aprire `Settings`, attivare `Usa relay SOCKS5`, inserire host e porta del Codespace e premere `Testa relay`. Se il test ha esito positivo, salvare le impostazioni e riavviare il launcher: il relay viene applicato ai download Mojang, alle API Modrinth e alla JVM di Minecraft.

Configurazione JSON equivalente:

```json
{
  "relayEnabled": true,
  "relayHost": "HOST_DEL_CODESPACE",
  "relayPort": 1080
}
```

Il relay deve essere un endpoint SOCKS5 senza autenticazione, come quello attuale di `MCLauncher-Relay`. Mantieni la porta Codespaces con visibilità `Private`; non esporre un relay configurato con `ALLOW_ANY_TARGET=true` su Internet come proxy pubblico.

## Modalità offline

Il launcher non implementa OAuth Microsoft. Usa un nome locale e un UUID offline deterministico. I server online che richiedono autenticazione non sono supportati intenzionalmente.
