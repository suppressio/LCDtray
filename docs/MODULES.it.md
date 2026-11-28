🌐 [English](MODULES.md) | **Italiano**

# Scrivere un modulo

> Come si scrive un modulo che mostra una propria schermata sull'LCD accanto a quelle di `lcdproc`. Aggiornato per il formato dei moduli; LCDtray trova e avvia i moduli, mentre la lista nella tab *Client Custom* arriva in una versione successiva. Le scelte di progetto sono nella [issue LCD#27](https://github.com/suppressio/LCDtray/issues/27).

Un modulo è un client LCDproc a sé: un programma qualsiasi, in qualsiasi linguaggio, che si collega a LCDd e aggiunge le sue schermate. LCDd mescola e fa già ruotare le schermate di tutti i suoi client, quindi LCDtray si limita a trovare i moduli, ad avviarli ciascuno come servizio utente systemd e a modificarne le impostazioni.

## Dove stanno i moduli

Ogni modulo è una cartella con il nome del suo id, che contiene il manifest `module.conf` e il programma:

| Cartella | Chi ce lo mette |
|---|---|
| `~/.local/share/lcdtray/modules/<id>/` | l'utente, copiando la cartella |
| `/usr/share/lcdtray/modules/<id>/` | un pacchetto `.deb`, ad esempio dell'app che il modulo descrive |

Le cartelle seguono la XDG Base Directory Specification (`$XDG_DATA_HOME`, poi ogni voce di `$XDG_DATA_DIRS`). A parità di id vince la cartella dell'utente, quindi una copia nella home sostituisce un modulo installato. Per rimuovere un modulo si cancella la sua cartella.

L'id può contenere lettere, cifre, `-` e `_`, e inizia con una lettera o una cifra: diventa parte del nome di un servizio e di un file.

## Il manifest: `module.conf`

Un file INI, come `/etc/lcdproc.conf`:

```ini
[Module]
Name=Clock
Exec=./clock

[Setting FORMAT]
Label=Time format (date +FORMAT)
Type=string
Default=%H:%M:%S
```

- `[Module]`
  - `Name`: il nome che LCDtray mostra. Se manca vale l'id.
  - `Exec`: il comando da avviare. Se la prima parola inizia con `./` o `../` è un percorso dentro la cartella del modulo; altrimenti è un percorso assoluto o un comando che systemd trova da solo (es. `python3 clock.py`). Obbligatorio.
- `[Setting KEY]`: una sezione per ogni impostazione che LCDtray lascia cambiare all'utente. `KEY` contiene lettere, cifre e `_`.
  - `Label`: il testo accanto al campo. Se manca vale `KEY`.
  - `Type`: `string`, `bool` (`true`/`false`) o `int`. Se manca vale `string`; un tipo sconosciuto è trattato come `string`.
  - `Default`: il valore finché l'utente non lo cambia. Se manca è vuoto.

Una cartella il cui manifest non ha `Exec`, o ha un id o una chiave non validi, viene saltata; il motivo è scritto sullo standard error di LCDtray.

## Come gira un modulo

LCDtray scrive `~/.config/systemd/user/lcdtray-module-<id>.service` e lo controlla con `systemctl --user`, senza root, come il client `lcdproc`:

- Il programma gira nella cartella del modulo.
- Viene riavviato 5 secondi dopo che è terminato, senza limiti (`Restart=always`, `StartLimitIntervalSec=0`). All'accesso LCDd può non essere ancora attivo: un modulo che non riesce a collegarsi termina e basta, e systemd riprova.
- *All'accesso* vuol dire `systemctl --user enable`.

Un modulo quindi non deve riprovare né ricollegarsi da solo: basta che termini a ogni errore. L'output va nel journal utente: `journalctl --user -u lcdtray-module-<id>`.

## Impostazioni

La variabile d'ambiente `LCDTRAY_MODULE_CONFIG` contiene il percorso del file di impostazioni del modulo, `~/.config/lcdtray/modules/<id>.conf`. Prima di avviare il modulo LCDtray scrive ogni impostazione dichiarata nella sezione `[Settings]`, quindi il modulo le trova sempre tutte:

```ini
[Settings]
FORMAT=%H:%M:%S
```

LCDtray tocca solo le chiavi dichiarate dentro `[Settings]`. Il resto del file appartiene al modulo e resta com'è: un modulo può tenerci impostazioni che LCDtray non gestisce, come liste o altre sezioni. Dopo che l'utente ha salvato le impostazioni LCDtray riavvia il modulo, quindi un modulo legge il file solo all'avvio.

## Parlare con LCDd

LCDd usa un protocollo testuale sulla porta TCP 13666 (`localhost`); si prova con `telnet localhost 13666`. Il protocollo completo è nella [guida per sviluppatori di LCDproc](https://lcdproc.sourceforge.net/docs/current-dev.html). L'essenziale:

1. `hello` → LCDd risponde `connect LCDproc … wid 20 hgt 4 …` con le dimensioni del display.
2. `client_set -name <nome>`, poi `screen_add <schermata>` e `widget_add <schermata> <widget> string`.
3. `widget_set <schermata> <widget> <x> <y> "<testo>"` ogni volta che il testo cambia.
4. Leggere le risposte di LCDd (`success`, oppure `huh?` con l'errore), o scartarle; lasciarle non lette riempie col tempo il buffer del socket.

Un modulo Java può usare la libreria `lcdjava`, già vendorizzata in questo repo; gli altri linguaggi parlano il protocollo direttamente.

### Priorità e durata

`screen_set <schermata> -priority <classe> -duration <n>`:

- `info` (predefinita): la schermata ruota con quelle di `lcdproc` e degli altri moduli. Usare questa.
- `hidden`: quando non c'è niente da mostrare (es. nessun audio in riproduzione), così la schermata esce dalla rotazione.
- `foreground` solo per brevi avvisi: LCDd mostra solo la classe più alta presente, quindi una schermata `foreground` nasconde tutte le `info`.
- `-duration` è in ottavi di secondo (`32` = 4 secondi). Senza, LCDd usa `WaitTime` di `LCDd.conf`, 4 secondi di default.

## Esempio: un orologio

La cartella [`examples/clock/`](examples/clock/) è un modulo completo in bash, senza dipendenze: il [`module.conf`](examples/clock/module.conf) qui sopra e [`clock`](examples/clock/clock), che si collega con `/dev/tcp` di bash, aggiunge una schermata e aggiorna l'ora ogni secondo nel formato dell'impostazione `FORMAT`.

Per provarlo:

```bash
mkdir -p ~/.local/share/lcdtray/modules
cp -r docs/examples/clock ~/.local/share/lcdtray/modules/
```

A quel punto LCDtray trova il modulo `clock`. Finché la tab *Client Custom* non elenca i moduli ([LCD#33](https://github.com/suppressio/LCDtray/issues/33)), si può avviare a mano, con il formato predefinito:

```bash
LCDTRAY_MODULE_CONFIG=/dev/null ~/.local/share/lcdtray/modules/clock/clock
```
