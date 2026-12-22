# Norme sulla privacy — AA Mirror

Ultimo aggiornamento: 22 dicembre 2026

AA Mirror è un'applicazione sperimentale per uso personale che duplica lo
schermo del telefono sul display Android Auto del veicolo.

## Dati raccolti

AA Mirror **non raccoglie alcun dato personale** e non contiene analytics,
pubblicità né SDK di terze parti di tracciamento. Oltre ai siti aperti
dall'utente, l'app comunica con il servizio del meteo e, solo quando si usa la
mappa, con i servizi di OpenStreetMap, nei limiti descritti sotto.

## Registrazione dello schermo

Il contenuto dello schermo viene acquisito tramite l'API MediaProjection di
Android **solo dopo il consenso esplicito dell'utente**, richiesto dal sistema
operativo a ogni avvio della duplicazione. I fotogrammi sono inoltrati
esclusivamente al display dell'auto collegato via USB e non vengono salvati né
inviati altrove.

## Servizio di accessibilità

AA Mirror utilizza un servizio di accessibilità, attivato manualmente
dall'utente nelle impostazioni di Android, al solo scopo di inoltrare al
telefono i comandi impartiti dal display dell'auto (tocchi, scorrimenti,
pulsanti indietro/home). Il servizio non legge il contenuto dello schermo, non
registra input dell'utente e non raccoglie alcuna informazione.

## Dati del veicolo e posizione

L'app mostra sul display dell'auto velocità, carburante, quota, direzione,
pendenza, consumo stimato e spesa del viaggio. Legge dal veicolo, tramite Android
Auto e solo se l'auto li condivide, modello, velocità, carburante,
contachilometri, posizione, bussola e sensori di movimento; dal telefono, GPS e
barometro. Velocità, carburante, contachilometri e posizione richiedono il
consenso dell'utente. Questi dati restano sul telefono, tranne la posizione
approssimata usata per il meteo e quella usata per la mappa, come spiegato sotto.

Il GPS è usato solo mentre l'app è aperta sul display dell'auto, con qualunque
modalità, o mentre il cruscotto è avviato nella scheda multimediale accanto a
Maps, per contare i chilometri del viaggio: in quel momento il telefono mostra
una notifica. Le posizioni servono al calcolo del momento e **non vengono
mai salvate**. Sul telefono restano soltanto i totali dell'ultimo
viaggio (chilometri, litri, tempo in marcia, velocità massima), che si azzerano
dal cruscotto.

## Meteo

Mentre il cruscotto è sul display dell'auto, ogni 10 minuti circa l'app chiede
temperatura e cielo a Open-Meteo (open-meteo.com) e gli invia la posizione
**arrotondata a circa 1 km**, senza nome, account o identificativi del telefono.
Come ogni sito, il servizio vede anche l'indirizzo internet da cui arriva la
richiesta. Il meteo si disattiva sul telefono, in "Configura il cruscotto": da
quel momento non viene inviato più nulla.

## Mappa e navigazione

La mappa sul display dell'auto usa i dati di OpenStreetMap. Mentre è aperta, l'app
scarica da OpenFreeMap (openfreemap.org) i riquadri della zona mostrata. Quando si
sceglie una destinazione, invia posizione di partenza, eventuale direzione di
marcia e destinazione al server dei percorsi dell'associazione FOSSGIS
(routing.openstreetmap.de), che le conserva nel proprio registro delle richieste;
lo stesso accade se si cambia strada. Non vengono inviati nome, account o
identificativi del telefono; come ogni sito, i due servizi vedono l'indirizzo
internet da cui arriva la richiesta. Le indicazioni a voce sono lette dalla
sintesi vocale del telefono. Per trovare un indirizzo
l'app usa il servizio di ricerca dei luoghi di Android, che lo invia ai server di
Google; un link breve di Google Maps condiviso viene aperto una volta per
leggerne il posto. Le ultime cinque destinazioni restano sul telefono, per
sceglierle di nuovo dall'auto.

## App del telefono

L'elenco delle app installate serve solo a scegliere quali mostrare nel menu
dell'auto e non lascia il telefono.

## Siti web

Il browser e la modalità YouTube aprono i siti scelti dall'utente, che trattano
i dati secondo le proprie norme. Cookie e accessi ai siti restano sul telefono.

## Contatti

Per domande su queste norme: ialias@live.it
