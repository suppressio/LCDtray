🌐 [English](README.md) | **Italiano**

# <img src="src/main/resources/net/suppressio/lcdtray/icons/lcdtray-64.png" width="40" alt=""> LCDtray

Una piccola app desktop per Linux che gestisce un display [LCDproc](https://lcdproc.org): avvia e ferma il servizio `LCDd` e il client `lcdproc`, e sceglie quali schermate informative (CPU, memoria, dischi, orologio, ...) compaiono sull'LCD, senza modificare a mano `/etc/lcdproc.conf`.

- Interfaccia in italiano e inglese (segue la lingua del sistema).
- Resta nell'area di notifica: chiudendo la finestra continua a funzionare, *Esci* è nel menu dell'icona.
- Può avviarsi da sola all'accesso, con una casella.

---

## Installazione

Serve `lcdproc` (LCDd e il client `lcdproc`: `sudo apt install lcdproc` su Debian/Ubuntu) e una sessione desktop (X11 o Wayland) con un agente polkit, che KDE e GNOME hanno già attivo.

Scarica da [Releases](https://github.com/suppressio/LCDtray/releases):

- **`lcdtray_<versione>_amd64.deb`** (consigliato): include un proprio runtime Java, si installa in `/opt/lcdtray` e aggiunge una voce di menu.

  ```bash
  sudo apt install ./lcdtray_<versione>_amd64.deb
  ```

- **`lcdtray-<versione>.jar`**: un unico jar per qualsiasi Linux x86_64 con Java 11 o successivo: `java -jar lcdtray-<versione>.jar`. Per aggiungere a mano una voce di menu:

  ```bash
  mkdir -p ~/.local/share/applications ~/.local/share/icons/hicolor/256x256/apps
  unzip -p /percorso/di/lcdtray-<versione>.jar net/suppressio/lcdtray/icons/lcdtray-256.png \
    > ~/.local/share/icons/hicolor/256x256/apps/lcdtray.png
  cat > ~/.local/share/applications/lcdtray.desktop <<EOF
  [Desktop Entry]
  Type=Application
  Name=LCDtray
  Comment=GUI per LCDd/LCDproc
  Exec=java -jar /percorso/di/lcdtray-<versione>.jar
  Icon=$HOME/.local/share/icons/hicolor/256x256/apps/lcdtray.png
  Terminal=false
  Categories=System;
  EOF
  ```

## Uso

La finestra ha tre schede.

**Stato**
- **Servizio LCDd**: se il servizio systemd è attivo e abilitato all'avvio, da quando, con *Avvia*, *Ferma* e *Riavvia*.
- **Client lcdproc**: il programma che disegna davvero le schermate sull'LCD. Gira come servizio utente systemd (`lcdtray-client.service`), quindi resta attivo anche a LCDtray chiuso. Un pulsante per avviarlo o fermarlo, e *Avvia il client automaticamente all'accesso*: con questa spunta l'LCD mostra le schermate dopo l'accensione senza aprire LCDtray. Un client avviato fuori da LCDtray viene indicato come tale, e *Avvia* ne prende il controllo.
- **Avvio automatico**: lancia LCDtray automaticamente all'accesso.
- **Moduli attivi**: accende o spegne le schede *Client lcdproc* e *Client Custom*; LCDtray ricorda la scelta.

**Client lcdproc**
- Una casella per schermata (CPU, CPU SMP, grafico CPU, carico, memoria, dimensione dei processi, dischi, interfacce di rete, batteria, data e ora, orologi, uptime, crediti); passando sopra una casella compare la descrizione.
- *Ricarica* rilegge `/etc/lcdproc.conf`, *Salva* lo scrive. Il client legge la configurazione solo all'avvio, quindi dopo il salvataggio LCDtray propone di riavviarlo.
- *Connessione...*: server e porta di LCDd, e le impostazioni di esecuzione del client (livello di report, syslog, primo piano, file PID, nome del display).

**Client Custom**: i moduli installati, schermate in più che ruotano sull'LCD insieme a quelle di lcdproc. Un modulo è una cartella in `~/.local/share/lcdtray/modules/` (oppure installata da un pacchetto); come se ne scrive uno: [docs/MODULES.it.md](docs/MODULES.it.md).
- Ogni modulo gira come servizio utente systemd a sé, come il client: *Avvia*/*Ferma* e *Avvia il modulo selezionato all'accesso*.
- *Impostazioni...* (o un doppio clic) apre le impostazioni del modulo; al salvataggio il modulo si riavvia, se è in esecuzione.
- *Ricarica* trova i moduli copiati o rimossi mentre LCDtray è aperto.

Controllare il servizio e salvare `/etc/lcdproc.conf` richiedono root: LCDtray lo chiede tramite `pkexec`, quindi compare la solita richiesta grafica della password.

---

## Sviluppo

Build dai sorgenti, test e pipeline di release: [docs/DEVELOPMENT.it.md](docs/DEVELOPMENT.it.md).

## Licenza

[MIT](LICENSE) © 2022 Daniele 'suppressio'.
