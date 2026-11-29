🌐 [English](DEVELOPMENT.md) | **Italiano**

# Sviluppo

Come compilare e testare LCDtray dai sorgenti, e come si fanno le release. Per installare e usare l'app, vedi il [README](../README.it.md).

## Build

Un progetto Maven per Linux x86_64 (dipende dalla build GTK di SWT).

```bash
mvn package
```

Produce due jar in `target/`:

- `lcdtray-<versione>.jar`: solo le classi del progetto.
- `lcdtray-<versione>-shaded.jar`: jar autonomo ed eseguibile con tutte le dipendenze incluse (lcdjava, slf4j, SWT). La pipeline CI lo pubblica come `lcdtray-<versione>.jar`.

Si avvia con `java -jar target/lcdtray-<versione>-shaded.jar`. In sviluppo funziona anche `mvn exec:java` (esegue `LCDtray_Main` sul classpath del progetto).

La dipendenza `org.lcdproc.lcdjava:lcdjava:0.6.0-SNAPSHOT` non è pubblicata su nessun repository Maven pubblico. Il suo jar è incluso in `local-repo/` (dichiarato come repository in `pom.xml`), così la build funziona da sola, senza dover prima scaricare e installare il progetto `lcdjava`.

## Test

```bash
mvn test
```

La logica di parsing e formattazione (quali schermate sono attive in `/etc/lcdproc.conf`, il contenuto del file `.desktop` di avvio automatico) ha test unitari veri. Tutto ciò che parla con il sistema reale (il servizio systemd, il processo `lcdproc`, le richieste `pkexec`, l'interfaccia SWT) non ha test unitari: non ha senso simulare un display e un LCDd in esecuzione con più impalcatura dell'app stessa. Si verifica a mano, avviando l'app e guardandola.

## Moduli

Le schermate oltre a quelle di `lcdproc` sono moduli separati, ciascuno un client LCDproc avviato come servizio utente a sé. Come se ne scrive uno: [MODULES.it.md](MODULES.it.md).

## Memoria

Il `.deb` avvia l'app con opzioni della JVM che tengono la memoria piatta (`--java-options` di `jpackage` in `release.yml`; nell'app installata stanno in `/opt/lcdtray/lib/app/LCDtray.cfg`): Serial GC, heap 8–32 MB, solo il JIT C1, code cache da 16 MB, stack dei thread da 256 KB. L'heap vivo dell'app è di circa 7 MB; con le opzioni di default la JVM dimensiona l'heap sulla RAM della macchina e il processo è passato da 117 a 149 MB di RSS in 3 minuti, mentre con queste opzioni resta sui 95 MB. Quasi tutto il resto è la JVM (~50 MB) e GTK attraverso SWT (~50 MB): una finestra SWT vuota con le stesse opzioni occupa 83 MB. Misure nella [issue LCD#36](https://github.com/suppressio/LCDtray/issues/36).

Il jar standalone non riceve queste opzioni (il manifest di un jar non può impostarle): se servono, si passano a mano a `java`.

## Release

`.github/workflows/release.yml` compila l'app su GitHub Actions e pubblica il `.deb` (generato con `jpackage`, runtime Java incluso) e il jar autonomo. Parte quando viene pushato un tag `vX.Y.Z`; si può anche avviare a mano dalla scheda Actions (`workflow_dispatch`) per compilare e controllare i file senza fare una release.
