# AA Suite

**Mirroring dello schermo, un browser web, l'interfaccia TV di YouTube, le telecamere EZVIZ e un cruscotto digitale sul display Android Auto dell'auto.**

[![Piattaforma](https://img.shields.io/badge/piattaforma-Android%20Auto-3ddc84)](https://developer.android.com/training/cars)
[![Min SDK](https://img.shields.io/badge/minSdk-26-blue)](https://apilevels.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.x-7f52ff)](https://kotlinlang.org/)
[![Versione](https://img.shields.io/badge/versione-0.18-orange)](#distribuzione)
[![Licenza](https://img.shields.io/badge/licenza-MIT-green)](LICENSE)

[![Offrimi un caffè](https://ko-fi.com/img/githubbutton_sm.svg)](https://ko-fi.com/ialias)

🇬🇧 [Read in English](README.md)

![Un video di YouTube e il cruscotto Toro insieme sullo schermo dell'auto](docs/screenshots/split-thirds.jpg)

Android Auto offre mappe, musica e messaggi. AA Suite aggiunge cinque cose che
lascia deliberatamente fuori: **lo schermo del telefono**, un **browser web
vero**, **YouTube in modalità TV**, che un passeggero comanda dal proprio
telefono con il normale tasto "trasmetti", le **telecamere EZVIZ** e un
**cruscotto** con velocità, consumo e spesa del viaggio, senza adattatori. Due
di queste possono stare sullo schermo **insieme**.

Funziona registrandosi come app auto di categoria *navigazione* — l'unica a cui
viene concesso `ACCESS_SURFACE` — e da lì disegna sulla superficie dell'auto
quello che vuole.

> [!IMPORTANT]
> **Uso personale.** L'app non è pubblicabile sul Play Store: duplicare lo
> schermo del telefono e mostrare contenuti web sul display dell'auto sono
> entrambe cose che le norme Play per Android Auto non consentono in
> distribuzione pubblica. Si installa dal canale **Test interno** di Play
> Console. Vedi [Distribuzione](#distribuzione).

---

## Indice

- [Il menu dell'auto](#il-menu-dellauto)
- [Le cinque modalità](#le-cinque-modalità)
- [Due app insieme](#due-app-insieme)
- [Mappa e cruscotto](#mappa-e-cruscotto)
- [Accanto a Maps](#accanto-a-maps)
- [Condividere un link con l'auto](#condividere-un-link-con-lauto)
- [Impostazioni](#impostazioni)
- [Architettura](#architettura)
- [Requisiti](#requisiti)
- [Compilazione](#compilazione)
- [Configurazione del telefono](#configurazione-del-telefono)
- [Provare senza auto](#provare-senza-auto)
- [Distribuzione](#distribuzione)
- [Test](#test)
- [Limiti noti](#limiti-noti)
- [Licenza](#licenza)

---

## Il menu dell'auto

![Il menu di AA Suite su Android Auto, con le cinque modalità](docs/screenshots/menu.png)

Il menu può essere una **griglia**, come qui, o una **lista**: si cambia dalla
schermata **Impostazioni**, dietro l'icona ⚙ in alto a destra.

---

## Le cinque modalità

### Mirroring schermo

Porta lo schermo del telefono sul display dell'auto.

- `MediaProjection` alimenta un `VirtualDisplay` che scrive nella parte di
  schermo dell'auto riservata al mirroring
- **Tocchi e scorrimenti** fatti sul display auto vengono rimappati in coordinate
  del telefono e riprodotti come gesture reali tramite un servizio di
  accessibilità
- Barra azioni: menu · play/pausa · indietro · home
- Due rese: **aspect-fit** (schermo intero, bande nere) oppure **riempi schermo**
  (center-crop, bordi tagliati)
- Durante il mirroring la luminosità del telefono può scendere al minimo: il
  display dell'auto non ne risente, la batteria sì

### Browser web

Un browser vero e proprio renderizzato sul display dell'auto.

- Una `WebView` vive su un `VirtualDisplay` privato mostrato da una
  `Presentation`, alimentato dalla superficie dell'auto
- I tocchi dell'auto diventano `MotionEvent` iniettati nella gerarchia di view
- **Preferiti** modificati dal telefono e sfogliati dall'auto
- Ricerca Google o URL diretto dalla schermata di ricerca dell'auto
- Dal telefono si può spingere una pagina sul display dell'auto con un tocco
- Toccando un campo di testo si apre la **tastiera dell'auto**; per gli accessi
  c'è **Accedi dal telefono**, che condivide i cookie con il browser dell'auto
- I siti di streaming ricevono la versione per computer (si cambia dalla barra
  azioni), lo schermo intero HTML5 e il DRM del telefono

### YouTube Cast

Il telefono collegato all'auto si comporta come una **smart TV YouTube**.

![Schermata di abbinamento YouTube TV](docs/screenshots/youtube-pairing.png)

- Carica `youtube.com/tv` dietro uno user-agent smart-TV, che restituisce
  l'interfaccia leanback
- Il display dell'auto è più stretto di una TV, quindi la WebView **riduce lo
  zoom** finché la pagina non dispone di un viewport da 1280 px in cui
  comporsi, invece di essere schiacciata
- **Abbinamento una tantum**: sull'auto Impostazioni → *Collega con codice TV*;
  sul telefono del passeggero YouTube → *Guarda sulla TV* → inserisci il codice.
  Passa da internet, quindi non serve una rete comune, e sopravvive ai riavvii
  nei cookie della WebView
- Da quel momento il tasto "trasmetti" del passeggero manda i video all'auto
- L'audio esce dalle casse dell'auto attraverso Android Auto stesso
- **Senza pubblicità**: uno script iniettato prima di quelli della pagina toglie
  la programmazione degli spot dai dati letti dal player, quindi i video partono
  subito

> [!NOTE]
> **Fuori portata:** fare da ricevitore per Netflix, Disney+ o Prime Video.
> Quelle app parlano solo con ricevitori Chromecast certificati con DRM
> hardware — nessuna app di terze parti può sostituirsi a loro.

### Telecamere EZVIZ

Con un tocco apre l'app EZVIZ sul telefono e la riporta sul display dell'auto.

- EZVIZ non offre un player web utilizzabile in una `WebView`, quindi si usa
  **l'app già sul telefono**: accesso già fatto e tutte le telecamere dell'account
- Le telecamere si scelgono toccando il display dell'auto, come nel mirroring
- Servono l'app EZVIZ sul telefono, il servizio di accessibilità e il telefono
  sbloccato

### App del telefono

Le app che usi di più si aprono dal menu dell'auto con un tocco, come EZVIZ.

- Si scelgono sul telefono, in **Scegli le app**
- Compaiono nel menu una per una; se sono più di quante l'auto ne mostra, stanno
  tutte dietro la voce **App**
- Si vedono e si comandano come nel mirroring, quindi servono il servizio di
  accessibilità e il telefono sbloccato

### Cruscotto

Velocità, consumo e spesa del viaggio in dodici cruscotti, senza adattatori: il
pulsante con i tre riquadri li mostra tutti insieme, e si tocca quello che si
vuole. La stessa scelta c'è sul telefono, in **Configura il cruscotto**.

![La schermata di scelta con i dodici cruscotti](docs/screenshots/dashboards.png)

| Elettrica | Toro | Rossa |
|---|---|---|
| ![Cruscotto Elettrica](docs/screenshots/dashboard-elettrica.png) | ![Cruscotto Toro](docs/screenshots/dashboard-toro.png) | ![Cruscotto Rossa](docs/screenshots/dashboard-rossa.png) |

| Cruscotto | Com'è |
|---|---|
| **Analogici** | |
| Spider | Roadster anni Sessanta: strumenti cromati su lamiera rossa, contatori a rulli |
| Giorno | Due lancette su fondo chiaro, per quando c'è il sole |
| **Misti** | |
| Rossa | Supercar italiana: grande strumento giallo tra due display, e un manettino che dice come stai guidando |
| Toro | Tutto spigoli: la velocità accende una fascia di lame, i dati stanno in esagoni con le luci a Y |
| Quadranti | Tre strumenti a lancetta con le cifre al centro: consumo, velocità e spesa |
| Cockpit | Due scale ad angoli che si riempiono attorno alle cifre |
| Rally | Un contagiri da corsa per la velocità e due display con spesa, strada e consumo degli ultimi 10 minuti |
| **Digitali** | |
| Elettrica | Lo schermo di un'auto elettrica: l'auto nella sua corsia, il grafico dei consumi e la scheda del viaggio |
| GT | Display da corsa: la barra si accende con il carburante che stai usando, e ci sono tutti i numeri |
| Cartello | Un cartello stradale: bianco in città, blu fuori, verde in autostrada |
| Tassametro | La spesa in primo piano, che sale mentre vai |
| Notte | Quasi tutto spento: solo la velocità e poche cifre |

Ecco Quadranti, quello predefinito, su Android Auto:

![Il cruscotto Quadranti su Android Auto](docs/screenshots/dashboard-car.png)

| Dato | Da dove arriva |
|---|---|
| Velocità | Android Auto, altrimenti GPS dell'auto o del telefono |
| Carburante e autonomia | Android Auto, **se l'auto li condivide** |
| Quota e direzione | GPS dell'auto o del telefono (la quota da Android 14) |
| Chilometri, tempo in marcia, velocità media e massima | Calcolati dalla velocità; i chilometri si correggono sul contachilometri dell'auto, **se lo condivide** |
| Pendenza | Barometro del telefono, altrimenti la quota del GPS |
| Temperatura e cielo | [Open-Meteo](https://open-meteo.com), ogni 10 minuti |
| Consumo e spesa | **Stimati**, vedi sotto |

- Sul telefono, in **Configura il cruscotto**, si scrivono il prezzo al litro, il
  consumo medio dell'auto e la capienza del serbatoio
- Android Auto non comunica il consumo: l'app lo stima da velocità, accelerazioni
  e pendenza, attorno al consumo medio dell'auto, e ne ricava i centesimi al
  chilometro di quel momento. Se l'auto condivide il livello del carburante, dopo
  un quinto di serbatoio usa la media misurata
- Da 3 °C in giù il cruscotto avvisa che può esserci **ghiaccio**. È la temperatura
  prevista per la zona, non quella misurata dall'auto
- Per il meteo la posizione, arrotondata a circa 1 km, va a Open-Meteo, senza
  nome né account. Si spegne in **Configura il cruscotto**
- Il viaggio si conta con qualunque modalità aperta, e uno nuovo inizia dopo 30
  minuti di sosta o con il pulsante di azzeramento
- Se compare *Apri un attimo AA Suite sul telefono*, Android non ha ancora
  concesso il GPS: basta aprire l'app una volta, poi resta attivo fino alla fine
- Ogni auto condivide dati diversi: **Impostazioni → Dati della tua auto** elenca
  quelli che arrivano davvero da quella collegata

---

## Due app insieme

Due modalità qualsiasi possono stare sullo schermo insieme: YouTube e cruscotto,
mirroring e browser, e così via. Il pulsante dello schermo diviso c'è in ognuna.
Android Auto nasconde i pulsanti dopo qualche secondo: quello con i tre puntini
resta sempre, e toccandolo tornano gli altri.

- Si sceglie la seconda app, poi la disposizione: **sopra e sotto**, **metà e
  metà**, **grande e piccola**, oppure un **riquadro** nell'angolo destro o sinistro
- Accanto a un'altra app il cruscotto ricorda una disposizione sua: di partenza
  è una fascia in basso

| Grande e piccola | Riquadro a sinistra |
|---|---|
| ![Video di YouTube accanto al cruscotto](docs/screenshots/split-thirds.jpg) | ![Video di YouTube in un riquadro sopra il cruscotto Rossa](docs/screenshots/split-corner.jpg) |

- **Scambia** inverte i posti senza ricaricare nulla: il video non si interrompe
- I tocchi arrivano all'app che sta sotto il dito
- Le pagine e il mirroring restano accanto alla barra e ai pulsanti di Android
  Auto, non sotto; con *riempi schermo* usano invece tutto il display
- In poco spazio il cruscotto passa da solo a una versione ridotta, con velocità,
  consumo e spesa
- Vale dentro AA Suite: accanto a Maps Android Auto mostra solo la scheda
  multimediale, vedi sotto

---

## Mappa e cruscotto

Android Auto tiene sullo schermo un solo navigatore alla volta, e Maps non si può
incorporare in un'altra app. Per avere mappa e cruscotto insieme ci sono due vie.

**Dentro AA Suite**, con una mappa di OpenStreetMap: il pulsante della mappa nel
cruscotto apre la mappa con il cruscotto accanto. Non servono chiavi, account né
condizioni da accettare: basta il permesso della posizione.

- Tre disposizioni dal pulsante dello schermo diviso: **cruscotto sotto la
  mappa**, **cruscotto a destra** (grande e piccola) oppure **mappa intera** con il
  cruscotto in un riquadro
- La destinazione si cerca dall'auto (a veicolo fermo, come per ogni tastiera),
  si sceglie tra le ultime cinque, oppure si condivide dal telefono: da Google
  Maps, **Condividi → AA Suite**, o anche solo un indirizzo scritto
- Sopra la mappa la prossima svolta e l'arrivo, disegnati da Android Auto come
  per ogni navigatore; la voce è quella del telefono
- Se cambi strada il percorso si ricalcola da solo
- Trascinando la mappa ci si guarda intorno, un tocco torna sull'auto
- Mappa: [OpenFreeMap](https://openfreemap.org) e
  [MapLibre](https://maplibre.org); percorsi: il server
  [FOSSGIS](https://routing.openstreetmap.de/about.html); dati ©
  [OpenStreetMap](https://www.openstreetmap.org/copyright), dove
  [si correggono gli errori](https://www.openstreetmap.org/fixthemap)

**Accanto a Maps di Android Auto**: nella parte multimediale di AA Suite c'è la
voce **Cruscotto**. Avviata, la scheda accanto alla mappa mostra velocità, spesa
del viaggio, km/l e temperatura, con un piccolo tachimetro come copertina, e si
aggiorna ogni due secondi. Pausa la ferma; un video o una canzone la sostituisce.

---

## Accanto a Maps

Quando un'altra app prende lo schermo (Maps, la telecamera di retromarcia) la
pagina aperta **resta viva**: l'audio continua e al ritorno si riprende da dove
si era.

- AA Suite è anche un'**app multimediale**: titolo, copertina, play/pausa e
  avanti/indietro compaiono nella scheda accanto alla mappa, come per Spotify, e
  rispondono ai tasti sul volante
- C'è anche un **widget** con gli stessi comandi, per le versioni di Android Auto
  che mostrano i widget e per la schermata del telefono
- Lì Android Auto non ammette video: accanto alla mappa si ascolta e si comanda,
  per guardare si torna ad AA Suite
- Google non documenta come il launcher tratti un'app insieme di navigazione e
  multimediale: se l'icona sparisce o non apre più il menu, la parte
  multimediale si spegne dal telefono

---

## Condividere un link con l'auto

**Dal telefono collegato all'auto**: in qualsiasi app, **Condividi → AA Suite**. Se
l'auto non è ancora collegata, il link aspetta e si apre appena lo è.

Un posto condiviso da Google Maps, o un indirizzo, va al navigatore di AA Suite
(vedi [Mappa e cruscotto](#mappa-e-cruscotto)).

I video di YouTube si aprono nella modalità YouTube, tutto il resto nel browser.
Se non hai fatto l'accesso, YouTube prima chiede chi guarda: tocca *Guarda come
ospite* e il video parte.

**Dal telefono di un passeggero** la stessa cosa si fa con AA Share:

```mermaid
sequenceDiagram
    participant P as Telefono ospite (AA Share)
    participant C as Telefono auto (ShareServer :8977)
    participant D as Display auto
    P->>C: POST /open — testo condiviso
    Note over C: estratto il primo URL
    C->>D: apertura nel browser dell'auto
    C-->>P: 200 OK / 400 nessun URL trovato
```

- **AA Share** (modulo `companion/`) è un'app minima che compare nel menu di
  condivisione e invia il testo al telefono dell'auto
- La destinazione è il **gateway DHCP** della rete: lo scenario previsto è
  l'hotspot del telefono dell'auto
- Lato auto `ShareServer` è un server HTTP su socket puri, vivo quanto la
  sessione Android Auto, che estrae il primo URL dal testo e lo apre nel browser

---

## Impostazioni

Dietro l'icona ⚙ del menu principale:

| Voce | Cosa fa |
|---|---|
| **Layout menu** | Griglia o lista |
| **Blocco rotazione orizzontale** | Forza il telefono in orizzontale con una finestra overlay invisibile — utile durante il mirroring |
| **Riempi schermo** | Center-crop dello schermo duplicato; nelle modalità web ritaglia il video perché copra tutto il display |

Layout e riempi-schermo sono salvati e sopravvivono al riavvio. Il blocco
rotazione è volatile per natura: riflette se l'overlay è attivo in quel momento.

---

## Architettura

```mermaid
graph TD
    Host["Host Android Auto (display auto)"] -->|superficie + input| Stage["Stage — VirtualDisplay + Presentation"]
    Stage --> Mirror[MirrorPane]
    Stage --> Web["WebDisplay — WebView (browser, YouTube)"]
    Stage --> Dash["DashboardPane — WebView (cruscotto)"]
    Mirror --> Service["MirrorService — MediaProjection"]
    Mirror --> A11y["Servizio accessibilità — tocchi e swipe"]
    Dash --> Vehicle["VehicleMonitor — dati dell'auto, GPS, barometro"]
    Share["ShareServer :8977"] --> Web
    Companion["AA Share (secondo telefono)"] -->|POST /open| Share
```

Un solo `SurfaceCallback` è registrato per sessione: `Stage` lo possiede e mette
sullo schermo una o due `Pane`, perché l'host non riemette `onSurfaceAvailable`
quando il callback cambia. Le `Pane` sopravvivono alla superficie: quando l'auto
si riprende lo schermo vanno avanti senza.

### Moduli

| Modulo | Contenuto |
|---|---|
| `app/` | L'app principale, installata sul telefono che si collega all'auto |
| `companion/` | **AA Share**, per il telefono del passeggero |

### Package

| Package | Responsabilità |
|---|---|
| `core/` | Logica pura e testabile: calcoli di fit e fill, mappatura dei tocchi, percorso del gesto di scorrimento, viewport web, risoluzione URL, riduttore di stato del mirroring, disposizione delle due app, stima del consumo, pendenza |
| `mirror/` | Servizio in foreground, `MediaProjection`, astrazione `FrameSource`, `MirrorPane` |
| `car/` | Schermate della Car App Library e `Stage`, che divide lo schermo tra le app |
| `browser/` | `WebDisplay`: una WebView sullo schermo dell'auto, con tocco, scorrimento e indietro; sessione multimediale e widget |
| `input/` | Accessibilità (tocco, swipe, indietro, home), tasti media, blocco rotazione, risparmio luminosità |
| `share/` | Condivisione dal telefono, server HTTP per quello del passeggero e parsing del testo ricevuto |
| `setup/` | Activity di configurazione sul telefono, accesso ai siti, preferiti, app del telefono, preferenze |
| `navigation/` | Il navigatore: mappa sull'auto, destinazioni, svolte per Android Auto |
| `vehicle/` | Dati dell'auto e del viaggio: Android Auto, GPS, barometro, meteo; il cruscotto nella scheda multimediale |

I cruscotti sono pagine SVG in `app/src/main/assets/dashboard/`, un file per stile.

### Tre cose che vale la pena sapere

**Lo scorrimento è un dito, non un `scrollBy`.** L'host riporta lo scorrimento
come una raffica di piccole distanze. Riprodurle con `WebView.scrollBy()` muove
solo il documento radice, che una pagina moderna non scorre mai: il contenuto sta
in contenitori con overflow proprio. AA Suite le ripiega invece in **un unico
trascinamento reale**: `ACTION_DOWN` al centro, una scia di `ACTION_MOVE`, e il
dito si stacca 140 ms dopo l'ultimo evento. Così scorre qualunque contenitore si
trovi sotto.

**Il display virtuale non può superare la superficie.** L'host disegna il buffer
pixel per pixel, quindi un `VirtualDisplay` più grande della superficie produce
un ritaglio ingrandito, non più spazio. Per dare a una pagina TV il viewport
largo che si aspetta si cambia lo zoom della WebView, non la risoluzione del
display.

**Il tasto indietro di una TV non è la cronologia del browser.** L'interfaccia TV
di YouTube gestisce da sé la navigazione e lascia vuota la history della WebView,
quindi `goBack()` non ha dove tornare. Il ritorno le arriva come `keydown` con i
codici del tasto back dei telecomandi (Escape, webOS, Tizen), iniettato via
JavaScript: un key event nativo richiederebbe che la WebView abbia il focus, cosa
che dentro una `Presentation` non accade mai.

---

## Requisiti

- Telefono Android 8+ (`minSdk 26`), consigliato 10+
- App **Android Auto** installata sul telefono
- Auto o unità principale con Android Auto via USB — sviluppata e provata su
  Nissan Qashqai J12 e su Desktop Head Unit

## Compilazione

```bash
./gradlew installDebug             # app principale, telefono in debug USB
./gradlew :companion:installDebug  # AA Share, sul telefono del passeggero
./gradlew test                     # test unitari
./gradlew bundleRelease            # AAB firmato per Play Console
```

La firma di release legge `keystore/keystore.properties` e il relativo keystore,
entrambi fuori dal controllo di versione; senza di essi la configurazione di
firma viene semplicemente saltata e le build di debug funzionano comunque.

## Configurazione del telefono

Una tantum:

1. App **Android Auto** → Impostazioni → tocca dieci volte su *Versione* per
   sbloccare la modalità sviluppatore
2. ⋮ → **Impostazioni sviluppatore** → attiva **Fonti sconosciute** (necessario
   per le build installate via adb)
3. Impostazioni → **Personalizza launcher** → attiva **AA Suite**
4. Apri AA Suite sul telefono e concedi: cattura schermo, servizio di
   accessibilità e "Mostra sopra altre app"

## Provare senza auto

Su Windows basta un doppio clic su `prova-su-pc.cmd`: aspetta il telefono
collegato via USB e apre il simulatore d'auto di Google, con velocità, carburante
e contachilometri finti da comandare dalla sua finestra (`speed 20`, `fuel 60`).

A mano:

```bash
# Android Studio → SDK Manager → SDK Tools → Android Auto Desktop Head Unit
# Sul telefono: Android Auto → Impostazioni sviluppatore → Avvia server unità principale
adb forward tcp:5277 tcp:5277
"$LOCALAPPDATA/Android/Sdk/extras/google/auto/desktop-head-unit.exe"
```

L'ordine conta: il server sul telefono deve essere già in ascolto quando parte il
DHU, altrimenti resta fermo su *Waiting for phone*. Un file
`~/.android/headunit.ini` fissa la risoluzione del display emulato, utile prima
di catturare screenshot.

## Distribuzione

Le app Android Auto basate su template **non compaiono sulle auto reali** se non
sono state installate dal Play Store, anche con le fonti sconosciute attive.
Provare in macchina significa quindi caricare l'AAB nel canale **Test interno**
di Play Console e installare da lì.

## Test

I test unitari coprono la logica pura in `core/`, senza dipendenze Android:
geometria di fit e fill, mappatura dei tocchi dall'auto al telefono, percorso del
gesto di scorrimento, zoom del viewport web, riduttore di stato del mirroring,
parsing degli URL condivisi, codifica dei preferiti, gestione HTTP del server di
condivisione, stima del consumo, pendenza, correzione sul contachilometri,
disposizione delle due app, conto del viaggio e del serbatoio, posti nei link di
Google Maps; c'è poi la traduzione delle svolte del navigatore per Android Auto.

```bash
./gradlew test
node app/src/test/js/youtube-adblock.test.js   # il blocco pubblicità di YouTube
node app/src/test/js/web-media.test.js         # i comandi multimediali delle pagine
```

## Limiti noti

- **Pubblicità di YouTube:** gli spot che YouTube inserisce nel flusso video sui
  propri server non si distinguono dal video, e un cambio nel formato dei dati di
  YouTube può far tornare anche gli altri finché lo script non viene aggiornato
- **YouTube Cast, tasto indietro:** servono due pressioni per uscire da un video
  — la causa non è ancora isolata
- **Cruscotto, consumo:** è una stima. Conta le salite, non vento, carico né
  climatizzatore, e vale quanto il consumo medio scritto sul telefono
- **Mappa:** niente traffico in tempo reale né autovelox. Mappa e percorsi
  arrivano da servizi gratuiti e senza garanzie, e senza rete non si caricano
- **Cruscotto accanto a Maps:** la scheda è una sola, quindi la musica e il
  cruscotto non ci stanno insieme. Senza AA Suite aperta in auto almeno una
  volta, velocità e dati dell'auto possono non arrivare
- **Login con Google:** Google può rifiutare l'accesso dentro una WebView
- **Video 16:9 su display 2:1:** restano bande laterali, a meno di attivare
  *riempi schermo*, che in cambio ritaglia l'immagine
- **Ricezione cast da Netflix, Disney+, Prime Video:** impossibile per licenze e
  DRM, non è un difetto in attesa di correzione

## Licenza

[MIT](LICENSE) © 2026 iAlias

Il video nelle schermate è *Big Buck Bunny*, © Blender Foundation, CC BY 3.0.
