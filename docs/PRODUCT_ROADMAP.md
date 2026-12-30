# 2026-12-30 — MEM-VIS: confronto locale assistito (0.11.52 candidate)

- Aggiunto un descrittore visivo locale difference-hash a 64 bit, calcolato al momento del salvataggio esplicito e conservato solo nei metadati cifrati. Per riferimenti precedenti senza descrittore, il matcher lo ricava temporaneamente decifrando l'immagine già salvata.
- Nuovo comando esplicito **Confronta con la memoria visiva** nella videocamera: acquisisce un singolo frame transitorio e lo confronta sul dispositivo con i riferimenti approvati nello scope dell'identità attiva; propone fino a tre candidati entro distanza di Hamming 10/64. Nessun frame di confronto viene archiviato o caricato sul cloud.
- La UI presenta i risultati come **possibili corrispondenze**, non come riconoscimento certo; mostra nome/categoria/descrizione/contesto e invita a verificare manualmente. Il difference-hash è volutamente leggero e può fallire con cambi di inquadratura, illuminazione, posa o sfondo; non è un modello semantico e non identifica biometricamente persone.
- Aggiunto test strumentato che salva, rilegge l'immagine cifrata e confronta la copia decifrata; aggiunti test unitari sulla distanza bit e sulla separazione gatto/cane nel richiamo testuale.
- Corretta la gestione dei bitmap temporanei della videocamera: frame non utilizzati, inviati a Live, confrontati o annullati vengono rilasciati nei rispettivi percorsi, evitando accumulo di memoria nativa.
- Nessun cambiamento a memoria testuale, web reader, OLED/Copilot o pipeline audio Live. Nessun upload cloud/servizio a pagamento.

# 2026-12-30 — MEM-VIS: prima implementazione memoria visiva contestuale (0.11.51 candidate)

- Aggiunto un archivio locale per riferimenti visivi salvati esplicitamente dall'utente. Il flusso parte dalla videocamera già attivata: il pulsante **Salva un riferimento nella memoria** acquisisce un singolo fotogramma e apre una scheda di conferma; senza conferma non viene scritto alcun file.
- La scheda raccoglie nome/identificativo, categoria, descrizione visiva, contesto e relazioni dichiarate dall'utente. I riferimenti sono isolati secondo lo scope di memoria dell'identità attiva.
- Immagine e metadati sono conservati in file separati, entrambi AES-256-GCM, con chiave non esportabile Android Keystore dedicata. Directory app-private `filesDir/visual_memory`; immagine ridimensionata a massimo 1024 px e 768 KiB; massimo 20 riferimenti. Nessun upload cloud, backup o servizio a pagamento.
- Aggiunta in **Memoria** una libreria per visualizzare i riferimenti, rileggere il contesto e cancellare singoli elementi. Il reset completo memoria+archivio elimina anche i file visivi e la chiave Keystore dedicata.
- Il richiamo Live include i riferimenti pertinenti restituiti dalla ricerca testuale locale su nome, categoria, descrizione, contesto e relazioni; sono trattati come dichiarazioni salvate dall'utente, non come identificazione visiva verificata.
- **Limite dichiarato:** questa prima slice salva e recupera riferimenti tramite testo. Non implementa ancora il confronto automatico tra una nuova immagine e le immagini archiviate, né riconoscimento biometrico delle persone. Il prossimo step MEM-VIS è valutare un matcher locale leggero e misurarne accuratezza, RAM, CPU e batteria su Note10+ e S22 Ultra prima di abilitarlo.
- Nessun frame Live viene archiviato automaticamente. Nessuna modifica a OLED, rig/renderer/asset o audio Live standard/esperimento PCM.

- Briefing preparation now runs during the initial five-second tone, so weather/calendar preparation does not add avoidable silent time after the lead-in. If preparation or Live connection is slow, the tone remains active until the first assistant output transcript.
## 2026-12-06 — Sveglia 0.11.23 regression correction (0.11.24 candidate)

- The five-second lead-in now starts the morning voice request without stopping the alarm tone. The tone remains audible during briefing preparation and the Gemini Live connection attempt.
- The alarm is stopped only after the first assistant output transcript, with a short anti-clipping delay. This is the best available signal in the SDK-managed audio path; it is not represented as a confirmed speaker-playback callback.
- MediaPlayer preparation/playback failures no longer clear the active alarm occurrence. The service attempts Android Ringtone playback as a fallback and preserves notification controls and recurrence.
- Alarm window overrides are released when voice startup begins; the Activity no longer forces the display to remain awake during the briefing.
- Automated policy tests and CI are required. Physical validation on Samsung Note10+ and S22 Ultra remains mandatory before calling the alarm fixed.

# 2026-11-19 — Roadmap esecutiva fissata e correzioni di affidabilità

## 2026-11-30 — Cambio lingua vocale durante Gemini Live

- Segnalazione utente: il cambio lingua richiesto a voce (es. italiano → ceco) viene rifiutato, nonostante il profilo persona contenga già una regola di cambio esplicito.
- Diagnosi: il test precedente verificava soltanto la presenza della frase nel system prompt; non verificava il comportamento durante una sessione Live. Il servizio usa Firebase AI Logic con `gemini-3.1-flash-live-preview`. Il provider sceglie automaticamente la lingua di risposta: non espone un parametro di lingua esplicito nella configurazione Live. L'aggiornamento delle system instructions a sessione aperta è documentato solo per Agent Platform, non per il provider Gemini Developer API usato qui. La strada compatibile è un comando esplicito riconosciuto dalla trascrizione Live e un aggiornamento incrementale di contesto nella stessa sessione.
- Modifica iniziale sulla linea cumulativa: aggiunto `LiveLanguageSwitchMatcher`, senza secondo microfono/recognizer, con alias multilingue e guardie contro semplici menzioni/negazioni; aggiunto un test JVM. In `GeminiLiveAssistant` il comando esplicito viene riconosciuto dalla trascrizione già fornita da Live, e viene iniettata un'istruzione di lingua nella sessione attiva; il contesto è aggiunto anche al buffer di continuità per il reconnect. La selezione di persona, voce e genere resta invariata.
- Czech è supportato dai modelli audio Gemini 3.x Live secondo la matrice ufficiale. Non cambiare modello, provider, SDK o percorso audio per questa correzione.
- Verifiche ancora necessarie: CI esatta sull'HEAD aggiornato, test JVM del parser e prove vocali reali italiano→ceco→italiano e italiano→spagnolo. Il test strumentale precedente del 2026-11-30 non è arrivato all'esecuzione delle asserzioni: l'emulatore ha restituito `Can't find service: package` durante l'installazione dell'APK di test. Non classificare questo come regressione applicativa né come test superato; stabilizzare/ripetere il job.
- Nessuna preferenza lingua viene scritta nel profilo persistente: il cambio è limitato alla conversazione attiva e al suo eventuale recupero; il valore predefinito della persona non viene alterato.


## PRIORITÀ MASSIMA — Memoria affidabile, comprensione e risposte ancorate alle prove (2026-11-27)

Questa priorità precede nuove funzioni accessorie. Non si dichiara “memoria migliorata” sulla base della sola presenza di un archivio cifrato: il criterio è che Juanita recuperi il fatto giusto, capisca la domanda e non inventi dettagli.

### Diagnosi del codice attuale
- L'archivio cifrato delle conversazioni e la memoria sintetica sono due livelli distinti. L'archivio può conservare turni, ma il recupero delle conversazioni passate usa soprattutto sovrapposizione lessicale, frase e recenza: parafrasi, pronomi, riferimenti indiretti e domande contestuali possono non trovare il passaggio giusto.
- Il recupero generale dipende in parte dal fatto che Gemini decida di chiamare `searchPastConversations`. Le istruzioni lo raccomandano, ma non costituiscono un vincolo deterministico del runtime.
- Il richiamo automatico è attivato solo da una lista di cue linguistici; una richiesta formulata in modo diverso può non attivarlo. Anche quando parte, il risultato viene reiniettato come messaggio di contesto e il modello deve ancora interpretarlo correttamente.
- L'estrazione automatica delle memorie è disattivata per impostazione SAFE. Se l'utente non l'ha attivata esplicitamente, non vengono creati nuovi fatti sintetici dalla coda: la conversazione può essere archiviata, ma non diventa automaticamente una memoria strutturata. Non cambiare questo consenso senza una scelta esplicita dell'utente.
- L'estrazione attiva, quando consentita, è asincrona e batch-based (3 turni), dipende da una chiamata al modello e applica soglie di confidenza. Può quindi arrivare in ritardo o non produrre alcuna memoria.
- Il contesto Live contiene istruzioni molto estese e in inglese. Le regole di memoria sono numerose ma non sempre sufficienti a impedire che il modello confonda inferenze, vecchie informazioni e fatti confermati.

### Architettura obiettivo — senza servizi a pagamento
1. **Memoria di lavoro immediata:** mantenere un contesto ordinato degli ultimi turni completi e delle correzioni, disponibile deterministicamente al runtime; non affidare il ricordo di ciò che è appena stato detto alla sola chiamata di un tool da parte del modello.
2. **Fatti durevoli strutturati:** distinguere fatti esplicitamente dichiarati, preferenze, decisioni di progetto, eventi e informazioni provvisorie. Conservare fonte, data, identità/persona, livello di conferma e collegamento alla versione precedente. Nessuna promozione silenziosa di una supposizione a fatto.
3. **Ricerca ibrida:** mantenere il recupero locale lessicale e aggiungere espansione controllata con sinonimi/parafrasi e collegamenti tematici; valutare embeddings locali solo dopo benchmark su Note10+ e S22 Ultra, con modello leggero, offline e consumo misurato. Nessun embedding cloud o servizio a pagamento introdotto implicitamente.
4. **Comprensione della richiesta:** prima di rispondere, identificare intento, entità, riferimenti (“quello”, “come ti dicevo”), vincoli, periodo temporale e richiesta effettiva. Se il riferimento non è risolvibile con prove disponibili, porre una sola domanda mirata.
5. **Correzioni e conflitti:** una correzione esplicita dell'utente prevale sul dato precedente; conservare la provenienza e lo storico cifrato. Se due fonti sono in conflitto senza una correzione chiara, non scegliere arbitrariamente.
6. **Risposte ancorate alle prove:** separare nel contesto interno fatti confermati, estratti storici, dati provvisori e inferenze. Vietato inventare nomi, date, numeri, preferenze, eventi o risultati di strumenti. Se non c'è prova sufficiente, dire che non è stato trovato o chiedere chiarimento.
7. **Osservabilità e privacy:** aggiungere diagnostica non sensibile su richiamo tentato/riuscito, fonti consultate, risultati vuoti, errori e latenza. Mai registrare transcript completi, audio, dati personali o contenuti sensibili nei log.

### Sequenza di lavoro e test di accettazione
- **M1 — Recupero deterministico del contesto recente:** verificare che ogni richiesta riferita ai turni precedenti riceva gli ultimi turni completi, senza dipendere da parole chiave o dal tool call spontaneo del modello; test per pronome, parafrasi, follow-up, correzione e cambio sessione.
- **M2 — Indice e ricerca storica:** testare frasi diverse con lo stesso significato, italiano/spagnolo/inglese, nomi propri, numeri/modelli, date e fatti recenti contro fatti più vecchi; includere casi senza match per evitare falsi positivi.
- **M3 — Comprensione e risoluzione riferimenti:** test conversazionali con richieste ellittiche, più vincoli, negazioni, correzioni e riferimenti a entità già citate. La risposta deve seguire l'intento e non soltanto ripetere parole corrispondenti.
- **M4 — Anti-allucinazione e provenienza:** suite di regressione con informazioni mancanti, contraddittorie o solo ipotizzate; accettare soltanto risposte che citano correttamente la fonte nel contesto o dichiarano l'incertezza.
- **M5 — Memoria durevole e aggiornamento:** verificare salvataggio, lettura, correzione, supersessione, riavvio e recupero dopo errore/rete assente; preservare AES-GCM, chiavi, schema compatibile e dati esistenti.
- **M6 — Prestazioni:** misurare tempo di ricerca, CPU, RAM e batteria su Note10+ Android 12 e S22 Ultra; niente modello locale pesante o processo in background continuo.

- **M7 — Comprensione vocale e vocabolario personale:** separare gli errori di trascrizione dagli errori di interpretazione; registrare solo correzioni esplicite dell'utente in un vocabolario locale cifrato; riconoscere nomi propri, marchi, sigle, lettere ripetute e combinazioni alfanumeriche; reiniettare la forma confermata nel contesto Live e nelle sessioni successive. Conservare la trascrizione originale per audit e non applicare correzioni ambigue. Test minimo: “Suzuki GSX 8T” seguito da “No, sono due T” deve produrre e mantenere “Suzuki GSX-8TT”; “è una T” non deve creare una correzione.

### Regole di rilascio
- Nessuna migrazione distruttiva, nessuna cancellazione o riscrittura dell'archivio personale esistente.
- Non attivare automaticamente l'estrazione cloud SAFE né modificare i consensi esistenti.
- Nessuna nuova API a pagamento, subscription o chiave segreta nell'APK.
- Ogni fase richiede test JVM e strumentali pertinenti; la CI deve riferirsi all'HEAD esatto. Le prestazioni e la qualità conversazionale richiedono anche test reali sui telefoni.
- La metrica di successo è la precisione del ricordo e della comprensione, non il volume di testo conservato o la lunghezza delle istruzioni al modello.

---


## 2026-11-27 — Consenso astrologico permanente controllabile dall'utente
- Aggiunta in Settaggi una sezione dedicata **Privacy astrologica** con interruttore esplicito, disattivato per impostazione iniziale.
- Quando attivo, l'utente autorizza in modo persistente l'invio a CosmyDay dei soli dati di nascita già salvati (data, ora e luogo) quando richiede un tema natale. Non viene esteso alle letture giornaliere/settimanali/mensili, che continuano a usare soltanto il segno solare.
- La preferenza è locale sul dispositivo, separata dal profilo personale cifrato e dalla memoria. Disattivandola vengono bloccate le nuove richieste basate sul consenso persistente; resta possibile concedere un consenso una tantum per una singola richiesta.
- La UI spiega il destinatario esterno, i dati coinvolti e la revoca. Non modifica né cancella i dati di nascita esistenti.
- Implementazione inserita nella PR #58; build, test e verifica su dispositivo ancora necessari. Non dichiarare la funzione pronta finché la CI sull'HEAD esatto non termina.


## Stato operativo corrente — 2026-11-27 (PR #58)

- Corsia unica: PR #58, branch `integration/unified-rollup-2026-11-18`, draft/open/unmerged. HEAD prima di questa nota: `5b87643304a62f42d2e2a22874bb5b35f576da8b`. Rileggere sempre la testa PR prima di ogni modifica o build.
- PR #55–#57 e i precedenti rami sperimentali sono chiusi/non fusi; il loro codice valido va mantenuto nella roll-up #58, senza riaprire linee parallele.
- Release firmata del precedente HEAD `e4e1b0caa6bcf3cc6d5d9031b972308bd3430a64` è riuscita (run `45956829358`). CI Android su quel commit: build debug, test JVM e validazione modello/tokenizer verdi; strumentali API 31 erano ancora in esecuzione. Il codice successivo ha avviato CI esatta nuova; non dichiarare APK pronta finché la CI corrente e il controllo firma/versione non terminano.
- Ultimi fix: briefing meteo della sveglia usa il Fused Location Provider con priorità bilanciata, richiesta one-shot e fallback lastLocation, senza forzare GPS; wake KWS usa il gate VAD anche in Release, ma risparmio energetico e accuratezza non sono ancora misurati su Note10+ / S22 Ultra.
- Nuova funzione in validazione: menu configurabile “Cosa vuoi ascoltare al risveglio?” nel tab Sveglia. Default compatibile: meteo e calendario attivi; oroscopo e notizie disattivati. Sezioni salvate localmente in `juanita_alarm`; saluto/data/ora restano sempre attivi. Il contesto cerca solo le sezioni selezionate.
- Oroscopo: riusa il provider astrologico esistente e la data di nascita salvata per ricavare il segno; invia solo il segno per la lettura giornaliera, senza dati di nascita completi. Notizie: massimo quattro titoli dall'edizione locale/linguistica del feed Google News RSS; feed non ufficiale/non documentato, soggetto a cambiamenti, non viene archiviato e non si leggono articoli completi. Se la fonte fallisce, il briefing continua senza inventare contenuti.
- Test aggiunti: default e indipendenza delle opzioni (JVM), persistenza delle selezioni (strumentale). CI head `96edee8` terminata verde, inclusi strumentali API 31 e signed release. La verifica release ha rilevato che l'APK generata era ancora versionName 0.11.17/versionCode 56: firma permanente corretta, ma non incrementale rispetto alla build 56. Corretto il branch portando i default a 0.11.18/versionCode 57 e irrigidito il controllo release a >56. Nuova CI/release sul commit successivo necessaria; non installare la vecchia artifact come update. Non è stato eseguito test fisico.
- Invarianti: nessun settimo tab, nessun servizio a pagamento, nessun TTS Android o Gemini TTS separato, nessun cambio package/firma/schema cifrato, nessuna cancellazione dati, nessun merge o modifica a main.


## Stato operativo e dialogo non ripetitivo — 2026-11-26
- PR #58 resta l'unica linea cumulativa, draft/open/unmerged. HEAD verificato prima di questa slice: `0fd20f3fd16e005a67b4132a8acc93d084b1b917`; i commit successivi sono registrati nel branch e l'HEAD va sempre riletta dalla PR prima di ogni build o modifica.
- L'elenco GitHub delle PR recenti conferma #58 aperta; #55–#57 e le precedenti PR di lavoro sono chiuse/non fuse e non vanno riaperte come linee di sviluppo parallele.
- Richiesta utente: ridurre le formule e i modi di dire ripetuti in conversazione, mantenendo lingua, dialetto e personalità coerenti.
- Aggiunta in `PersonaProfile.toSystemInstruction` una sezione anti-ripetizione: controllare il contesto recente, evitare aperture/riempitivi/chiusure usati consecutivamente, variare la struttura della risposta anziché ruotare sinonimi, non terminare sempre con una domanda e usare appellativi/umorismo con parsimonia.
- Aggiunto test JVM in `PersonaProfileTest` per verificare che le istruzioni anti-ripetizione siano presenti. Commit applicativi: `e7e1c305e631fe721c3aff56ea5bbfd6a56921b3`; test: `ca60088e46b99e3a9355c8a6d74ecf4e3fdf33e1`.
- Questa modifica orienta il modello ma non costituisce un contatore deterministico delle frasi: la naturalezza va valutata in conversazioni reali, confrontando le ultime risposte senza conservare audio o aggiungere log di transcript.
- La Release firmata per l'HEAD precedente risultava riuscita; la CI Android era ancora in corso. I commit di questa slice richiedono CI esatta aggiornata. Nessun test fisico è stato eseguito da GitHub.
- Le note storiche con HEAD `165c23e...` o altri SHA precedenti non rappresentano l'HEAD corrente; conservarle come cronologia, non come target di lavoro.


## Memory reliability slice — 2026-11-22
- User reprioritized the next milestone to immediate/recent memory recall after hands-on testing: Juanita should not ask the user to repeat facts mentioned minutes earlier.
- PR #58 code now supplies the latest eight saved turns from the active encrypted continuity snapshot whenever `searchPastConversations` is called, even when the query is vague or has no useful lexical terms. Older memories and archived episodes remain additional retrieval layers, not substitutes for working memory.
- Added an Android instrumentation regression test for a vague recent-reference query. Exact-head CI is pending; no device result is claimed.
- Remaining reliability gaps: the model must still invoke the recall tool when the request references prior context; transcript delivery is asynchronous; lexical/paraphrase retrieval for older sessions remains limited; extraction can lag and remains optional/consent-controlled. Next work is to make retrieval invocation/turn delivery dependable, surface retrieval failures distinctly, and expand regression coverage for correction, same-session recall, restart, and missing/corrupt data without changing the encryption schema or deleting user records.

## Memory recall reliability slice — 2026-11-24 (PR #58)

- Starting exact HEAD: `e9a280a3875cfdee4aa2a0d07dc22e6d1e4da464`.
- Added deterministic multilingual normalization for common “without internet/network” paraphrases so they can match an `offline` memory concept. This is a small lexical bridge, not semantic/neural understanding.
- Fixed a timing weakness in automatic recent-reference recall: it now snapshots the bounded live transcript in memory immediately when a recall cue is detected and combines it with encrypted archive search results. The archive writer remains asynchronous; recall no longer relies on a 100 ms delay as the only way to recover the just-spoken turns.
- Added unit regressions for live-turn fallback when archive persistence is late and for bounded combination of live/archive evidence.
- Commits: `1f6f844` (paraphrase normalization), `e9a280a` (offline recall regression), `9ea2b10` and `56c1843` (timing-safe live context), `165c23e` (tests).
- Current exact HEAD after this slice: `165c23e2a83fde767aafa93fe28f443125066502`. CI must be checked on this exact head; the signed Release workflow succeeded on the preceding head `e9a280a`, so that artifact is not evidence for the new source.
- No physical Samsung test is claimed. This slice improves recent recall reliability only; vector/embedding search, contradiction resolution and human-level reasoning remain future work.

**Documento operativo corrente per PR #58.** Questa sezione prevale sulle sequenze e sugli stati storici riportati più avanti. Le voci datate successive sono cronologia, non istruzioni che possono sovrascrivere questa baseline.

## Stato operativo verificato — 2026-11-21
- Corsia unica: PR #58, `integration/unified-rollup-2026-11-18`, draft/open/unmerged. Nessun merge o release pubblica senza approvazione esplicita.
- Candidate production: `ai.juanita.app`, `0.11.17`, `versionCode 56`, firma permanente già esistente; latest signed artifact is a candidate only, not a physical-device acceptance. La Release deve verificare package, certificate SHA-256 e versione prima di caricare l'artefatto.
- Non distribuire APK debug/QA. La variante debug può essere compilata internamente per i test, ma non viene caricata come artefatto installabile; il workflow QA firmato con suffisso `.debug` è stato rimosso dalla corsia PR.
- `getCurrentWeather` è collegata nel sorgente Live; collaudo fisico ancora pendente.
- `getRouteEstimate` è il primo slice del routing globale: geocoding Open-Meteo + OSRM/OpenStreetMap per distanza e tempo base. Non fornisce traffico live, percorso specifico moto o navigazione turn-by-turn. L'origine GPS usa una richiesta fused on-demand con fix massimo 2 minuti e accuratezza ≤5 km; i percorsi con GPS non vengono messi in cache. Prima di ogni uso, il modello deve ottenere consenso esplicito all'invio del nome della località a Open-Meteo Geocoding e delle coordinate risolte al servizio pubblico OSRM/OpenStreetMap; un gate nel function handler blocca la chiamata senza il marker `confirmed`. Endpoint demo best-effort, soltanto on-demand e uso non commerciale a basso volume; il provider deve poter essere sostituito prima di una distribuzione ampia.
- OpenStreetMap non è una fonte di traffico live. Non dichiarare congestione/ETA traffic-aware senza feed attuale verificato; gli incidenti mensili del Cabildo non sono un feed in tempo reale.
- Export/import cifrato dell'archivio e memoria per trasferimento da package `.debug` a `ai.juanita.app` non è ancora implementato. Non disinstallare la vecchia app debug finché i dati non sono esportati/migrati e verificati.
- Restano obbligatori CI esatta, test JVM/strumentali e prove fisiche Note10+ Android 12 e S22 Ultra Android 15 per wake-word, background, handoff microfono, falsi positivi, batteria e termica.


## Informazioni contestuali in tempo reale — Meteo, traffico e percorsi (richiesta utente 2026-11-19)

### Requisito trasversale: architettura internazionale (decisione utente 2026-11-20)
Questa funzione è un servizio geografico globale, non una funzione locale per Tenerife. Tenerife/Los Cristianos è soltanto il primo scenario di collaudo. Ogni implementazione deve poter funzionare in altri Paesi senza modifiche specifiche all'app e senza presumere che l'utente si trovi in Spagna.

- **Core indipendente dal Paese:** definire interfacce separate per geolocalizzazione, geocoding/risoluzione località, routing, meteo e traffico/eventi stradali. La logica conversazionale e il formato dei risultati non devono dipendere da un singolo fornitore o da endpoint territoriali.
- **Provider selezionabili per copertura:** usare provider globali gratuiti/open quando la copertura, i termini, i limiti e l'affidabilità sono adeguati; aggiungere adattatori regionali (es. autorità stradali nazionali/locali) soltanto come integrazioni opzionali. Un provider disponibile in Spagna non può essere requisito per il funzionamento mondiale.
- **Copertura dichiarata, non presunta:** per ogni Paese/area registrare quali capacità sono effettivamente disponibili (meteo corrente/previsioni, geocoding, percorso, incidenti, congestione live), qualità, aggiornamento, limiti e fonte. Se un dato non è coperto, Juanita lo dice chiaramente e offre solo ciò che è verificabile.
- **Fallback controllato:** se manca una fonte traffico locale, fornire il percorso e il tempo base, specificando che non è corretto per il traffico; non trasformare segnalazioni sporadiche o dataset storici in traffico live. Se manca il meteo locale, indicare indisponibilità invece di inventare o sostituire con una località lontana senza consenso.
- **Localizzazione internazionale:** lingua della risposta, nomi/località, formati data e ora, fuso orario, unità metriche/imperiali e convenzioni regionali devono seguire le preferenze dell'utente e il contesto locale. Le coordinate e la località manuale devono funzionare anche senza GPS; gestire omonimie chiedendo chiarimento.
- **Privacy e costi:** richiesta on-demand; posizione precisa solo con permesso e fix recente, niente tracciamento continuo o storico degli spostamenti. Nessun servizio a pagamento, chiave segreta incorporata nell'APK, Firebase Blaze o billing. Rispettare attribuzione, licenze, rate limit e termini di ogni provider.
- **Collaudo internazionale:** oltre al test iniziale Tenerife → Los Cristianos, predisporre test in almeno più aree geografiche e Paesi, con lingue, fusi e unità differenti, inclusi casi di copertura parziale e assenza di feed traffico. La disponibilità effettiva va documentata per area; non dichiarare copertura mondiale finché non è dimostrata.


### Diagnosi dello stato attuale
- La posizione del dispositivo è già acquisita solo in foreground con permesso Android e inserita nel contesto iniziale della sessione; questo NON equivale a un servizio meteo o traffico.
- Verifica del sorgente PR #58 (2026-11-21): `getCurrentWeather` è già dichiarata nei function tools Gemini Live, gestita dal callback e collegata da `JuanitaVoiceService` a `MorningBriefingContext.readWeather()`. La funzione è quindi collegata a livello sorgente alle conversazioni Live normali; test esatti CI e prova fisica restano da completare. La precedente nota di mancato collegamento è superata.
- Il meteo della sveglia usa Open-Meteo e tre centri modello tramite un singolo provider. La posizione è letta dai last-known provider Android; va controllata l'età del fix e va mostrato l'orario di aggiornamento. Non descrivere tre modelli dello stesso provider come tre fonti API indipendenti.
- Non esiste ancora un motore di percorso/traffico conversazionale integrato né una stima di ETA consapevole del traffico. Le informazioni di posizione da sole non forniscono né percorso né congestione.

### Requisito funzionale richiesto
Esempio: «Devo andare dalla mia posizione a Los Cristianos. Dimmi se c'è traffico, quanto ci metto e com'è il meteo».
1. Interpretare origine corrente (solo con permesso e fix fresco) e destinazione detta o disambiguata; se la posizione manca, chiedere una sola volta il punto di partenza.
2. Risolvere geograficamente la destinazione, costruire uno o più percorsi stradali e fornire distanza + tempo base.
3. Recuperare dati di traffico/incidenti effettivamente aggiornati lungo il percorso. Separare il tempo base dal tempo corretto per traffico; mostrare fonte e timestamp. Se il provider non offre velocità/congestione live, NON inventare una ETA traffic-aware: riportare il tempo base e gli incidenti ufficiali disponibili con la limitazione esplicita.
4. Recuperare meteo corrente/previsionale per origine, destinazione e, quando utile, punti intermedi/altitudine; distinguere osservazioni e previsioni e indicare aggiornamento.
5. Restituire una sintesi vocale naturale, breve e pratica, con opzione di approfondire percorso o alternative. La ricerca è on-demand, cancellabile, con timeout e cache breve.

### Fonti e vincoli gratuiti da validare prima dell'integrazione
- Meteo: Open-Meteo come prima implementazione senza chiave per il caso d'uso compatibile con i termini; conservare timestamp e modello, gestire rate limits, e confrontare centri modello senza confondere modello e provider. AEMET OpenData è fonte ufficiale complementare ma richiede API key e va valutata senza segreti incorporati nell'APK.
- Traffico Tenerife: il Cabildo pubblica il Centro de Información de Carreteras con stato della circolazione in tempo reale, AforoNetWeb e dataset aperti di incidenti; il dataset incidenti è aggiornato mensilmente e non va spacciato per feed live. Verificare endpoint/termini/struttura effettivamente accessibili e automatizzabili prima di implementarli.
- Routing: valutare un motore OpenStreetMap gratuito per il tempo base; verificare limiti d'uso, attribuzione e affidabilità. Un routing OSM standard NON contiene automaticamente il traffico live. Non introdurre chiavi/API commerciali, servizi a pagamento, Blaze o billing.
- Dati di posizione: solo foreground e consenso esplicito; nessun tracciamento continuo o cronologia di spostamenti. Non inviare coordinate precise a servizi non necessari.

### Sequenza di consegna
1. Superare la CI esatta e verificare la Release di produzione firmata `ai.juanita.app`; la variante debug resta soltanto un target interno di test e non viene distribuita come APK installabile.
2. Collaudare sul telefono `getCurrentWeather` già collegata a Gemini Live: permesso negato, posizione assente/scaduta, rete assente, timeout, provider parziale e modelli discordanti.
3. Prima implementazione di `getRouteEstimate`: geocoding globale on-demand, percorso stradale base e tempo OSRM chiaramente etichettato; nessun traffico live, nessun profilo moto e nessuna promessa turn-by-turn. La richiesta invia origine/destinazione al provider pubblico solo dopo una richiesta esplicita dell'utente.
4. Aggiungere adattatori regionali per incidenti/traffico soltanto quando esiste una fonte ufficiale, automatizzabile, con termini e timestamp verificati. I dati mensili di incidenti non sono traffico live; la disponibilità va dichiarata per area.
5. Test end-to-end: posizione attuale → destinazione, località manuale, ambiguità geocoding, percorso senza traffico, feed locale disponibile/non disponibile, meteo lungo il tragitto, rete assente e risposta vocale.

### Criteri di accettazione
- La richiesta meteo ordinaria funziona in una conversazione Live, non soltanto nel briefing della sveglia.
- La richiesta origine-destinazione produce percorso e tempo base reali; il traffico è riportato solo se verificato da una fonte attuale.
- Ogni dato live ha timestamp/fonte; dati obsoleti sono esplicitamente segnalati.
- Nessun dato meteorologico, incidente, congestione o tempo di percorrenza viene inventato.
- Nessuna API a pagamento, chiave segreta nell'APK, permesso background location o nuova scheda.

## 2026-11-20 — Sveglia coerente con identità, lingua e voce selezionate

**Difetto riprodotto dal codice e correzione in corso su PR #58.**
- Causa verificata: il briefing mattutino forzava `it-IT` e conteneva un'istruzione esplicita a parlare italiano; la schermata sveglia avviava inoltre Gemini Live con la voce globale `AssistantPreferences.liveVoiceName`, ignorando la voce del profilo digitale attivo.
- Comportamento corretto: quando esiste un profilo digitale attivo e valido, la sveglia deve caricare il suo `preferredLanguageTag`, `voiceName`, identità e istruzioni regionali dalla stessa fonte cifrata usata dalla conversazione normale. Deve passare anche l'ID del profilo al servizio Live.
- Se non esiste un profilo digitale attivo, usare lingua, nome, genere e voce delle preferenze globali legacy. Non inventare fallback linguistici.
- Data, ora, giorno, calendario e formattazione del briefing devono usare il locale del profilo effettivo, non italiano fisso. La risposta vocale deve restare nella lingua configurata.
- Nessuna seconda configurazione obbligatoria nella sveglia: il profilo è la fonte autorevole. Una futura eccezione per singola sveglia può essere aggiunta soltanto come override facoltativo esplicito, senza duplicare le impostazioni normali.
- Test di accettazione: profilo italiano/voce A; spagnolo canario/voce B; ceco/voce C; profilo archiviato o mancante; modalità legacy senza profilo. Verificare voce passata al servizio, lingua del briefing, calendario e data locale, e che una modifica al profilo venga recepita alla successiva sveglia.
- La modifica del 2026-11-20 è implementata in prima passata in `MorningBriefingContext` e `AlarmRingingActivity`; build, test automatici e prova fisica audio multilingue restano obbligatori prima di dichiararla completata.

## Improvement feedback loop — requirement added 2026-11-24

- The app already has privacy-filtered local voice diagnostics and an encrypted local Improvement Lab. The new design is documented in `docs/DIAGNOSTIC_FEEDBACK_LOOP.md`.
- Next safe UI slice: preview a sanitized diagnostic bundle and share it only after the user taps Share. This can feed a GitHub issue from the phone without embedding a repository token.
- Automatic cloud upload is **not enabled**. Evaluate a free-tier anonymous cloud inbox only after checking quota, security rules, retention/deletion and explicit opt-in. Never upload transcript/audio, prompts, personal memory, GPS or stable device identifiers.
- Diagnostic reports are untrusted evidence. They may inform prioritization, but cannot autonomously edit source, change device settings, merge PRs or publish releases.

## Invarianti di progetto
- Unica corsia cumulativa: PR #58, branch `integration/unified-rollup-2026-11-18`. Prima di ogni edit/build rileggere l'HEAD corrente dalla PR; non usare SHA storici come target.
- PR #58 resta draft/open/unmerged. Nessun merge, release o modifica a `main` senza approvazione esplicita.
- Release stabile protetta: v0.11.12, versionCode 51, applicationId `ai.juanita.app`; debug ID `ai.juanita.app.debug`. Non cambiare firma, chiavi, package ID, schema cifrato o dati utente.
- Nessun servizio/API a pagamento, nessun Firebase Blaze, nessun raw audio conservato.
- Restano esattamente sei tab: Home, Avatar, Sveglia, Settaggi, Memoria, Altro.
- Le conoscenze personali durevoli possono essere condivise tra i personaggi; gli episodi e i transcript sono privati per ID stabile dell'identità. Voce e personalità restano indipendenti. Un solo personaggio attivo per sessione.
- Gemini Live nativo resta il percorso vocale. TTS cloud separata resta disabilitata. Avatar generativo/animato/lip-sync resta l'ultima fase.

## Roadmap vincolante e criteri di uscita

### Fase 1 — Affidabilità, prestazioni e sicurezza (IN CORSO)
1. Spostare ogni lettura/scrittura dell'archivio cifrato fuori dal Main Thread, inclusi caricamento iniziale, salvataggi, conferme, cancellazioni e report.
2. Eliminare la scansione/decrittazione integrale dello storico ad ogni costruzione del contesto; recuperare solo i turni recenti necessari, mantenendo ordine e isolamento per identità. Gli archivi legacy compattati possono ancora richiedere la decifratura completa della singola sessione; quantificare questo costo e pianificare una migrazione compatibile prima di dichiarare il percorso completamente bounded.
3. Rendere asincrona la diagnostica vocale con coda limitata, scrittura serializzata, rotazione e conteggio esplicito degli eventi diagnostici scartati. Nessun transcript/audio/prompt nei log.
4. Stabilizzare lifecycle audio: stop confermato, ownership microfono unica, handoff Sherpa/Live, routing, reconnect e fail-closed.
5. Aggiungere diagnostica locale in Altro per CPU, RAM, wake lock, batteria, temperatura, durata sessione e stato audio, senza polling aggressivo.
6. Misurare sul Note10+ Android 12 e S22 Ultra Android 15: idle, wake armata, Live foreground/background, screen-off, falsi positivi/negativi, drain e termica.

**Uscita Fase 1:** test JVM e strumentali pertinenti superati sull'head esatto; nessun I/O disco nel Main o callback audio; test di regressione per code/timeout/paginazione; verifiche fisiche Samsung documentate. CI non sostituisce i test fisici.

### Fase 2 — Presenza controllata C3
Completare controlli espliciti, stato sempre visibile, consensi, background policy e comportamento non proattivo/non occulto. Nessuna riattivazione automatica del microfono dopo process death.

### Fase 3 — Personaggi, voci e apprendimento C4
Unificare la configurazione runtime del personaggio: ID, nome, personalità, lingua, dialetto, voce Gemini Live, wake phrase e istruzioni. Ogni sessione usa uno snapshot immutabile. Lo switch identità chiude la sessione precedente prima di avviare la nuova. Nessuna TTS cloud separata.

### Fase 4 — Memoria evoluta e archivio C5
Mantenere fonti cifrate autorevoli, provenance, conferma/provvisorietà, correzioni/contraddizioni, indici derivati ricostruibili, invalidazione completa su modifica/cancellazione, ricerca lessicale/parafrasi migliorata, budget di retrieval, export/restore cifrati e test migrazione/crash/scala. Nessun embedding cloud o training del modello implicito.

### Fase 5 — Personal Organizer e Agenda
Attività/promemoria locali persistenti, ricorrenze, stati e notifiche; agenda leggibile; eventuale scrittura calendario solo con conferma esplicita. Le sveglie esistenti restano indipendenti.

### Fase 6 — Avatar (ULTIMA)
Solo dopo accettazione delle fasi precedenti: immagine 2D, binding con identità, espressioni, animazione e lip-sync. Nessuna promessa di fotorealismo/real-time finché non esiste una soluzione gratuita verificata.

## Sprint attivo — correzioni approvate
- A1: `VoiceDiagnosticLog.event()` non deve più scrivere sincronicamente dal callback; coda bounded e worker IO.
- A2: caricamento iniziale, salvataggio, conferma, modifica e cancellazione di memorie/report devono avvenire su IO; gli errori non devono essere presentati come successo.
- A3: `buildAssistantContext()` deve recuperare un numero limitato di turni per persona senza decifrare l'intero archivio a ogni sessione. Le fonti archiviate restano intatte; indici/cache sono derivati e ricostruibili.
- Ogni intervento richiede test di regressione e CI sull'head risultante. Se una correzione non può essere resa sicura senza migrazione o modifica schema, fermarsi e documentare il blocco invece di improvvisare.

## Stato di validazione
- HEAD di partenza: `f4e0df39532444ef94823e9f4a5f75f3430f5fa3`.
- Audit differenziale: 70 test strumentali API 31 riportati superati; le evidenze vanno ricontrollate sulla CI dell'head aggiornato.
- Correzioni Sherpa già inserite, ma l'hardware non è stato validato.
- Nessun dato di consumo, temperatura o accuratezza acustica è considerato misurato finché non provato sui dispositivi reali.

### Aggiornamento operativo 2026-11-19 — diagnostica e CI HEAD esatto
- HEAD verificato: `180b08f110be6cdd0b91f1f31e1e65d1fc1a4496`, PR #58, branch cumulativo invariato.
- Workflow `44604298017`: modello/tokenizer SUCCESS; debug APK SUCCESS; test JVM SUCCESS; compilazione test Android SUCCESS; strumentali API 31 SUCCESS; verifica package identity SUCCESS. Detekt resta SKIPPED nel workflow e non viene dichiarato superato.
- Artefatto debug `Juanita-AI-debug` presente nel run; package identity verificata come debug isolato. La build non prova il comportamento fisico del microfono, la batteria o la termica.
- `Altro > Stato dispositivo ed energia` include ora anche la durata della sessione Gemini Live, letta da un contatore monotono del servizio; la lettura è passiva e non avvia polling né un secondo microfono.
- Le misure di batteria/temperatura/CPU/RAM sono istantanee o stime. Non sono ancora disponibili mAh consumati, drain rate validato o benchmark energetico. Occorrono sessioni di confronto su Note10+ Android 12 e S22 Ultra Android 15.
- Stato del progetto in UI allineato: CI esatta superata; test fisici ancora da completare.

---

# 2026-11-18 22:36 — Wake runtime and identity phrase integration update

**Current code state:** PR #58 head at this update contains the offline runtime connection in `JuanitaVoiceService`, explicit opt-in UI, pinned model installer, serialized KWS-to-Live microphone handoff and Live-to-KWS rearm after confirmed shutdown. A verified local phrase catalog now supports `Hola Juanita` and `Hola José`; the selected phrase follows the assistant identity. Canonical SentencePiece CI checks both phrases and the exact generated keyword hashes.

**Validation state:** commit `0b020db6df51453238f2efc10e2e66238f517cb5` passed APK build, JVM tests and model/tokenizer validation; API 31 instrumentation was cancelled during the subsequent source update. The latest code head before the documentation-only reconciliation is `0c735ebe687422156ac5a17fac082afde2a8be68`; workflow run `44413621021` was cancelled during subsequent updates. No completed exact-head CI result exists yet. PR head after the documentation updates is recorded in the PR metadata. Physical Samsung testing remains outstanding. Do not publish an APK as tested or claim battery/recognition quality until those gates pass.

# 2026-11-18 — Cumulative integration decisions and missing-feature register

**CURRENT USER-APPROVED EXECUTION PLAN — this entry supersedes older conflicting status text below.**

- The sole cumulative development lane is PR #58, based on the advanced PR #49 head. Do not restart from a sibling PR or older branch. Preserve every accepted correction and port only missing, reviewed slices into this lane. Stable v0.11.12, production signing, package ID and user data remain protected; no merge without explicit approval.
- **TTS cost decision:** separate Gemini Flash TTS remains paused. The conversation must use the native Firebase SDK Gemini Live voice. Do not run TTS audition or synthesis calls, do not activate billing/Blaze, and do not substitute Android TTS or a paid provider. Dormant experimental TTS code/UI is not an enabled feature and must not be wired into normal playback.
- **Wake phrase — runtime integration implemented in source, acceptance still pending (2026-11-18):** `JuanitaVoiceService` now owns the explicit opt-in foreground listener, checksum-pinned model provisioning, Sherpa detector lifecycle, stop-before-Live/start-after-Live microphone handoff, OFF cancellation and fail-closed error handling. The Settings UI supports the two identity-bound phrases `Hola Juanita` and `Hola José`. CI uses canonical SentencePiece 0.2.1 to validate both BPE token sequences and their pinned keyword-file hashes; the installer writes the selected keyword bundle into app-private storage. Do not call the feature release-ready until the current exact head passes build/JVM/API 31 instrumentation and both Samsung devices pass background, screen-off, false-positive, microphone-handoff, battery and thermal tests. No low-power DSP claim without measurement.
- **Memory-based human reasoning:** current encrypted group knowledge, private identity episodes, provisional automatic-memory recall, lexical topic routing, limited multilingual aliases, one-hop associations and reflection cues are useful foundations, not full semantic/contextual recall. Complete paraphrase-aware retrieval, event/relationship context, contradictions and corrections, provenance, confidence and uncertainty. The model must distinguish remembered facts, provisional memories, online facts and its own inferences. Never store inferred moods/motives as facts.
- **Internet research:** Commons/Openverse currently finds and analyzes images; general text-web search is not enabled. Do not confuse the two. Implement only a verified no-billing research route with source URLs, publisher/date, freshness and rate limits. Google Search grounding must remain disabled if usage can become billable or exceed the free quota; no Firebase Blaze, paid key, scraping or hidden subscription. Open encyclopedic/catalogue APIs can provide useful research but must not be described as the whole Web. Keep online evidence separate from personal memory and require consent before turning research into durable personal memory.
- **CI correction:** previous PR #58 merge candidate passed debug build/JVM tests/instrumentation compilation/package identity but failed one API 31 instrumentation assertion because float-to-int truncation could turn 0.9 into 89. The source fix uses `roundToInt()` in commit `4ef742ee0026ddc1c8a4d942205188259ec488b3`; exact-head CI rerun is required before acceptance.
- **Battery and audio:** keep 15-minute background Live idle safeguard, thermal stop at critical, orderly microphone/WakeLock teardown and privacy-safe power snapshots. These are code safeguards only; overnight drain is not declared fixed until device measurements show it.
- **Sequence:** (1) exact-head CI and native Live audio reliability; (2) physical acceptance of the now-integrated offline wake phrase; (3) memory/contextual reasoning and archive performance/backup; (4) free-only text web research; (5) finish C3/C4/C5 acceptance; (6) Personal Organizer/Agenda; (7) Avatar animation last. Reliability work may continue in parallel only where it does not destabilize the audio path.
- Keep exactly six tabs: Home, Avatar, Sveglia, Settaggi, Memoria, Altro. No new app, no seventh tab, no paid service, no data wipe or signing/package change.

# 2026-11-17 — Background Live idle safety and battery diagnostics

**EXPERIMENTAL IMPLEMENTATION — exact-head CI and physical-device verification required.**

- Explicitly authorized, non-alarm Gemini Live sessions receive a 15-minute no-user-speech safety timeout only after the app enters the background. Each USER transcript event refreshes the inactivity window; returning to foreground cancels it. Foreground calls and alarm-owned sessions are excluded.
- Timeout uses the existing orderly stop path, preserving the continuity snapshot and closing Live/audio before WakeLock release.
- The manual partial WakeLock is no longer acquired for foreground conversations or while a backgrounded phone screen remains on. A non-exported screen-state receiver acquires it only when an explicitly authorized Live session is backgrounded and the display turns off, then releases it on screen-on or app resume; bounded renewal remains a failsafe during active screen-off use.
- Added sparse one-shot power snapshots at app background/foreground transitions, WakeLock acquisition/release and idle timeout. They record battery percentage, charging status/source, battery temperature, screen interactivity and WakeLock state; no transcript/audio content is logged.
- Periodic device-wide AudioRecord diagnostics are development-build-only and sampled once per minute; release builds do not run this polling loop. The Live session is governed by lifecycle callbacks and explicit teardown, not a background diagnostic poll.
- Added pure unit tests for timeout boundary, foreground/consent/alarm exemptions and remaining time.
- Gemini Live transport and explicit background-consent setting remain unchanged. No paid service, new permission or stable release modification.
- Required validation: debug APK build, JVM tests, API 31 instrumentation, then Note10+ Android 12 foreground/background/screen-off/voice-refresh/idle-shutdown/microphone-release/WakeLock-release tests and charging observation. No physical-device result or battery improvement is claimed before measurement.

# 2026-11-16 — User reprioritizes memory reliability and recall

**DECISION: USER REQUESTED.** Improve memory recall and efficiency as the immediate next feature while preserving the existing six-tab layout, shared user knowledge across Juanita/José, separate persona-private episodes, local encryption, free-only services and stable release isolation.

- Confirmed six tabs from current source: Home, Avatar, Sveglia, Settaggi, Memoria, Altro. Do not add a seventh tab.
- Current source reconciliation: Home hosts Gemini Live voice, selected identity/session controls and visual-search result; Avatar hosts profile metadata/Studio and camera vision (substantive generation/animation remains last); Sveglia hosts local alarms/scheduler and morning briefing; Settaggi hosts permissions, identity/voice/language/personality editor and regional voice lab; Memoria hosts encrypted personal facts, transcript archive, retention, review/edit/delete and automatic-memory consent; Altro hosts voice diagnostics, improvement reports and exit/debug tools.
- Critical defect identified: automatically extracted memories are stored with `source="automatic"` and usually `confirmedByUser=false`, while both session-start context and live recall filtered them out. This makes learned facts invisible unless the user manually confirms them. The memory-recall branch changes retrieval to include non-sensitive automatic memories as explicitly provisional evidence, without falsely marking them user-confirmed.
- Archived conversations now have a rebuildable AES-GCM encrypted metadata index: ordinary searches rank terms without decrypting every transcript and decrypt only the selected journal frames. New turns update an existing index without rescanning old transcript frames; deletion/retention invalidates it before source mutation so it can be rebuilt safely. The Memoria tab now exposes a direct local archive-search field, with results and safe read-error feedback. Durable-memory recall has a separate encrypted concept index and conservative one-hop associations; it is still rebuilt after source-memory changes. Retrieval remains lexical with a small curated multilingual equivalence map, not general semantic understanding. Remaining stages: broaden tested paraphrase/query expansion, bound and benchmark large-index search, make retrieval latency observable, handle the eight-turn extraction queue overflow without dropping the only copy, and add migration/crash/performance tests.
- No automatic vector/cloud indexing, paid API, billing, new permission, hidden microphone, or continuous background model inference.
- Preserve roadmap order outside this user-approved memory focus: reliability/device safety; C3 controlled presence; C4 character learning; C5 scalable encrypted memory/archive; Personal Organizer/Agenda; Avatar last. Continue voice/microphone physical validation separately; do not claim it fixed based on CI.
- PR #44 remains experimental and unmerged; this memory work branches from its exact head. Stable v0.11.12 and production signing identity remain untouched.

# Juanita AI — Product requirements and implementation roadmap

## 2026-11-15 — Regional TTS microphone regression and follow-up health check

**STATUS: DEVICE REGRESSION REPRODUCED; FOLLOW-UP CODE CHANGE COMMITTED; EXACT-HEAD CI RUNNING. NOT FIXED OR RELEASE-ACCEPTED.**

- User tested the APK from commit `a2e4fbffbf54da87aafc880cbf5665527039a680` on the Samsung Galaxy Note10+ / Android 12. The opening prompt was audible, but after that the microphone/audio session stopped responding and the conversation could not continue. The earlier health-monitor correction therefore did not solve the real-device failure.
- Run `43721425245` for `a2e4fbf` completed successfully (debug APK build, JVM tests, Android instrumentation compile, API 31 emulator instrumentation and package identity check). This is CI evidence only; it did not validate microphone capture on Samsung hardware.
- Follow-up commit `ed2de0502390f07c1752c25155b1dd446a09a1ab` changes regional-TTS health evaluation to require both the SDK audio-conversation state and the direct receive collector to be active. A coroutine that remains active is not proof that microphone capture is still running.
- This change is on `experiment/regional-tts-a-b-test` / PR #41 only. Stable `v0.11.12`, PR #40 and the protected production signing identity remain untouched. Exact-head CI run `43725940060` is in progress.
- Firebase LiveSession reference distinguishes `stopReceiving()` (stops server-message reception; direct `receive()` can resume it) from `stopAudioConversation()` (stops the audio conversation). Do not assume these states are interchangeable. Validate the combined health predicate on the actual Note10+ before calling the issue fixed.
- Next diagnostic gate: confirm that the SDK audio conversation remains active after the receiver handoff; record state transitions and the first input-transcription event without logging private transcript text. If the SDK audio state drops, investigate the SDK microphone lifecycle and the TTS receiver handoff rather than increasing reconnect retries.
- Do not resume new feature implementation until the voice path can complete repeated user/assistant turns, interruption/barge-in, and a sustained session on the Note10+ without microphone loss. Then continue in the approved order: C3 presence integration, C4 shared learning/character engine, C5 scalable encrypted archive, Personal Organizer/Agenda, and Avatar last.

## 2026-11-15 — Diagnostic log audit and TTS output instrumentation

**STATUS: LOG ANALYZED; ADDITIONAL NON-TRANSCRIPT DIAGNOSTICS COMMITTED; EXACT-HEAD CI PENDING. ROOT CAUSE NOT YET CONFIRMED.**

- The supplied 16:15–16:17 log shows the Zephyr and Leda sessions at 16:16 were explicitly marked `preview=true`; their timed microphone/service teardown is the expected 12-second voice-preview lifecycle, not proof of a failed normal conversation.
- The actual regional conversation begins at 16:17:22 with `preview=false`, `regionalTts=true`, voice Leda and target `paisa-medellin`. The direct receiver obtains multiple LiveServerContent messages and output-transcription chunks. `tts.synthesis.result spoken=true` means the TTS playback coroutine completed; it does not prove that sound was audible from the handset speaker.
- No `transcription.input` or USER transcript callback appears in the supplied regional session. This is the key missing evidence: the log does not establish that the user's spoken answer reached Gemini. The microphone capture, server-side VAD/input path and transcription delivery must be distinguished.
- A second `START_VOICE` arrives at 16:17:51 while the service is already `ACTIVE`. Current service code treats a repeated request for the same active identity as idempotent; verify that this path is not triggered repeatedly by UI state or a duplicate action.
- Firebase's current LiveSession reference states that `stopReceiving()` stops server-message reception and that `receive()` can resume it; it is not documented as equivalent to `stopAudioConversation()`. Do not infer microphone shutdown from that call alone.
- Added privacy-safe diagnostics on this branch: LiveServerContent metadata now records input/output transcription character counts, PCM part/byte counts and turn flags; TTS records generated WAV/PCM sizes, AudioTrack initialization/write/playback-head progress and the routed output device. No transcript text, audio, prompts or profile values are logged.
- Exact-head CI for diagnostic instrumentation: run `43735475954`, commit `d7725473447c47049ff98925e08dc05cf9c0368f`; build and API 31 instrumentation are pending at the time of this entry.
- Next gate: inspect the new diagnostics and verify audible speaker output plus repeated USER→ASSISTANT turns on the physical Note10+ before changing the audio transport or resuming unrelated feature work.

## 2026-11-15 — Six-tab and storage source reconciliation

**STATUS: CODE-LEVEL RECONCILIATION COMPLETED ON THE CURRENT PR #41 HEAD; DEVICE AND SCALE ACCEPTANCE REMAIN OPEN. THIS ENTRY SUPERSEDES OLDER TAB/MEMORY STATUS TEXT BELOW WHERE THEY CONFLICT WITH CURRENT SOURCE.**

- **Home:** Gemini Live foreground-service conversation, one selected identity per session, voice preview, camera/video call entry and orderly stop. C3 policy exists, but user-visible presence controls and proactive-in-session behavior are not integrated. The current voice/TTS regression blocks feature expansion.
- **Avatar:** separate Avatar Studio metadata/photo-reference catalogue plus CameraX vision controls. Avatar metadata is not yet bound to the selected DigitalIdentity profile; the call portrait is not a generated/live animated character. As explicitly approved, substantive avatar generation/animation/lip-sync remains last.
- **Sveglia:** local multi-alarm store/scheduler, recurrence and one-time scheduling, alarm ringing service, voice commands and morning briefing are present. A full task/reminder manager and upcoming-days agenda/calendar UI are still future work; calendar read access is used by the morning briefing only.
- **Settaggi:** encrypted DigitalIdentityStore supports a user-managed collection with no product-imposed profile-count limit, duplicate/archive/restore and independent profile IDs. The editor includes independent Live voice, TTS voice/target, language, biography, cultural dossier and 19 personality dimensions. Some legacy global assistant settings and the separate Regional Voice Lab remain alongside the profile editor; final UX/source-of-truth consolidation and device verification remain.
- **Memoria:** current source no longer matches the older statement that all durable memories are held in one growing SharedPreferences JSON blob with 100-record/32,000-character caps. Durable memories are written as independently encrypted per-record files; conversation transcripts use per-session encrypted archives and append-only AES-GCM journal frames, with migration paths for legacy packed SharedPreferences records and legacy packed session archives. Topic classification/routed lexical retrieval and paginated transcript-turn APIs exist. This is meaningful C4.5/C5 implementation, not proof of unlimited performance: large-scale 1k/10k record benchmarks, crash/process-death migration tests across real legacy user data, indexed retrieval, backup/restore and physical-device acceptance remain open. The automatic-memory pending queue is intentionally bounded to 8 turns; continuity snapshots are intentionally bounded and are not the durable archive.
- **Altro:** voice diagnostics/export, encrypted Improvement Lab reports, debug-only App Check tools and confirmed full-exit path are present. Notification reading remains deferred; do not restore it without a separate policy/distribution review.
- **Character engine status:** multiple independent Juanita/José profiles and shared encrypted user memory are implemented in the current candidate; C2 source-backed regional dossiers and the 19-trait editor exist. C3 remains a policy prototype without the full controls/runtime integration. C4 still lacks the complete learning/reflection/temporary-affect loop and fully verified memory behavior. C5 still requires migration/scale/security regression proof, physical Note10+ and S22 Ultra acceptance and signed upgrade verification.
- **Roadmap order remains locked:** reliability/device safety first; then C3; then C4; then C5; then Personal Organizer/Agenda; Avatar last. Do not start unrelated new features while the Live microphone/TTS path is unstable unless the user explicitly reprioritizes.
- Exactly six bottom tabs remain: Home, Avatar, Sveglia, Settaggi, Memoria, Altro. No seventh tab.

## 2026-11-13 — C2/C5 regression coverage and CI emulator baseline

**STATUS: REGRESSION TESTS ADDED; EXACT-HEAD CI RUNNING. C3/C4/C5 IMPLEMENTATION IS NOT DECLARED COMPLETE.**

- C2: added an encrypted-store round-trip assertion proving every cultural source retains its declared geographic scope after profile persistence and reload.
- C5: added instrumentation coverage for the encrypted pending automatic-memory queue: persistence across store recreation, the eight-turn bound, invalidation when automatic memory is disabled or re-enabled under a new consent version, and a check that transcript excerpts do not appear in plaintext in SharedPreferences. Automatic extraction remains OFF by default; no cloud request is introduced by this test.
- CI: API 35 emulator was removed from the blocking emulator matrix after repeated runner startup failures. API 31 remains the CI instrumentation baseline; Android 15 / API 35 must still be physically tested on the user's Samsung device before release.
- The successful APK build on commit 0961f72 is a build artifact only, not a release candidate: its API 31 instrumentation run was cancelled by the next commit. The latest source commit is 483b0d3 and its exact-head checks are pending.
- C3 remains a policy prototype, not integrated into the Live service. Do not silently gate or change the existing voice-call behavior; design and implement a separate explicitly enabled presence path with foreground/permission/audio lifecycle enforcement and visible pause/stop controls.
- C4/C5 remain in progress: no claims of semantic memory, complete learning, crash-safe transcript journaling, scalable indexing, or complete archive recovery until implemented and tested.

## 2026-11-13 — Character editor completeness (PR #40)

**STATUS: IMPLEMENTED; EXACT-HEAD CI PENDING.** The identity model and system instruction already define 19 independent personality dimensions, but the Compose editor exposed only 16. Added the missing expressiveness, formality and empathy controls to the create/edit form, voice-preview draft and saved profile. Added regression assertions for encrypted round-trip persistence and runtime instruction output. This completes the 19-control editor surface; it does not by itself prove that Gemini consistently expresses every trait in live conversation. Physical conversational evaluation remains required.

## 2026-11-13 — User-approved roadmap priority correction: Avatar last

**DECISION: CONFIRMED BY USER.** The Avatar tab remains one of the six existing tabs, but all substantive Avatar development is postponed to the final product phase. Do not implement photorealistic avatar generation, image-to-avatar conversion, avatar animation, lip-sync, gaze, expressions or hosted/local rendering work until the rest of the application is complete, stable and accepted.

Revised delivery order:
1. **Reliability and device safety (current priority):** resolve lifecycle/audio shutdown, microphone release, reconnect limits, WakeLock, audio focus/routing, storage integrity, memory concurrency and continuity. Validate build/tests and then physically test on the user's Samsung devices, including thermal/battery behavior, screen responsiveness and fingerprint/touch recovery.
2. **C3 controlled conversational presence:** integrate existing policy logic into the UI and existing Live session with explicit user control, visible state, immediate pause/stop, no hidden listening and no unsolicited activation while riding.
3. **C4 character engine and learning:** complete the unified character editor and profile behavior; preserve separate personalities and one active character while sharing memory; complete automatic memory, retrieval, correction and knowledge-learning behavior.
4. **C5 scalable encrypted memory/archive:** complete crash-safe migration from legacy encrypted storage, retain the existing Keystore key and all data, remove destructive caps only after migration proof, add backup/restore, indexes, pagination and performance/heap benchmarks.
5. **Personal Organizer and Agenda:** reminders, tasks, recurring schedules, due dates, Android calendar integration and upcoming-day views, with reliable local notifications and voice management.
6. **Avatar — LAST:** only after phases 1–5 are implemented, tested on-device and accepted. Then implement profile-bound generation from description/photo, preview, animation and lip-sync, subject to the existing privacy and no-paid-services constraints.

The Avatar tab may remain visible as a placeholder/metadata area, but it must not take engineering priority or introduce background CPU/GPU/network load while reliability is being established. This decision supersedes earlier roadmap sequences that placed avatar work before the Organizer/Agenda.


Last updated: 2026-11-21 — stable baseline v0.11.12 / versionCode 51; current cumulative candidate PR #58 is draft/open/unmerged, candidate 0.11.17 / versionCode 56. Production package and permanent signing certificate remain unchanged. Exact-head CI, signed Release verification and physical Samsung acceptance are required. Do not install debug APK as the user app or uninstall the old debug installation before encrypted archive/memory export-import is implemented and verified. Do not disable Play Protect. Notification reading remains deferred after the earlier Play Protect block; do not restore it without a separate distribution/policy review and explicit approval. No paid services, APIs, credits, hosted GPU or billing without fresh explicit approval.

## 2026-11-11 — character voice preview, obsolete mic test removal and session identity

**STATUS: CODE COMMITTED TO PR #40; EXACT-HEAD CI AND PHYSICAL-DEVICE VALIDATION PENDING.**

User-requested UX changes:
- Add a voice preview directly below the voice selector inside each character's create/edit form. The preview uses the exact currently selected Gemini Live voice ID and the draft character's language/cultural instruction, even before the profile is saved.
- Reuse Gemini Live's existing voice output path; do not introduce Android TTS or another voice provider. The short preview requires microphone permission because the current Live SDK session path opens audio input, then auto-stops. It is blocked while another voice session is active or still closing.
- Remove the separate Settings > Prova microfono Android speech-recognition/transcription test. Normal user speech is already handled by Gemini Live in the conversation.
- Remove the duplicate Settings voice-sample button. Voice choice and preview now live in the character editor; the Settings voice card remains for inspecting/changing the saved voice.
- Show the actual character name for the current Live session in the Home conversation card and full-screen call. Preserve the session's original name while a previous character is still closing; show the newly selected character as the next profile only after the old session is no longer active.

Validation required:
- Exact-head Android build, JVM tests, instrumentation APK compilation and API 31 emulator tests.
- Physical test: create an unsaved character, change voice, preview, verify the sample uses the draft voice and regional language; verify automatic mic/session shutdown; save/edit and repeat; verify no preview while a regular conversation is active; verify the Home and full-screen call labels match the speaking character; verify obsolete mic-test and duplicate preview controls are absent.
- The preview still uses the current Gemini Live SDK audio path and temporarily requests microphone permission. A future SDK-supported output-only preview could remove that permission requirement, but must not substitute a different voice engine.

## 2026-11-11 — microphone shutdown and character-switch incident

**STATUS: CODE MITIGATIONS COMMITTED; EXACT-HEAD CI AND PHYSICAL SAMSUNG VALIDATION REQUIRED. NOT YET DECLARED FIXED.**

User-reported test incident: after changing the selected character and ending a conversation, the previous Paisa persona continued speaking and Android's microphone privacy indicator remained active even though the assistant no longer responded. A force-stop was required to release the microphone.

Code audit findings:
- The service could remove its foreground notification and stop itself even when the SDK microphone/session shutdown timed out or was not confirmed. This could make the UI appear stopped while audio resources were still retained.
- Explicit microphone stop and full Live-session stop could call the SDK's synchronous recorder teardown more than once, including from service destruction.
- Automatic Live recovery ran independently from explicit lifecycle operations. A reconnect already in progress could race with a user stop and potentially reopen the audio pipeline.
- Each Live session retains the persona/system instruction with which it was created. Selecting another profile during an active session cannot mutate that already-open Gemini session.

Mitigations committed on PR #40:
- Serialize new Live startup and explicit stop with recovery; an in-flight recovery must finish its cancellation path before a replacement session can start.
- Make SDK microphone teardown idempotent per LiveSession and track any session whose close was not confirmed. A new session is blocked until recorder shutdown and Live-session close both succeed.
- Check for a stop request after the WebSocket handshake and close the handshake without opening the microphone.
- If shutdown is unconfirmed, keep the foreground service/notification visible, discard any queued restart, release the CPU wake lock, and refuse a new character session. The UI no longer reports the microphone as off before shutdown is confirmed. A later Stop can retry; force-stop/reboot remains the user fallback if the SDK call never returns.
- Startup failures use the same fail-closed cleanup path.
- Selecting a different character requests termination of the previous Live session. The next explicit Parla action starts with the newly selected identity and its voice.

Release gates:
- Build, JVM tests, instrumentation compilation and API 31 emulator tests must pass on the exact final commit.
- Physical testing remains mandatory on Note10+ Android 12 and S22 Ultra Android 15: repeated start/stop, rapid character switching, switching during connection/recovery, mic privacy indicator disappearance, audio thread/CPU behavior, thermal/battery behavior and app responsiveness.
- CI cannot verify that the Samsung microphone privacy indicator clears or prove the upstream Firebase AudioRecord worker lifecycle is fixed. Do not declare the incident resolved until physical tests pass.

## 2026-11-09 — voice reconnect, device slowdown and continuity audit

**STATUS: APP-SIDE MITIGATIONS COMMITTED; CI AND PHYSICAL-DEVICE VALIDATION REQUIRED. NOT YET DECLARED FIXED.**

User-reported incident: during a Live voice conversation, Juanita intermittently freezes and resumes; the phone then slows down, and the resumed/new session may lose the immediately preceding topic.

Findings:
- The app's reconnect path recreated Firebase Live audio pipelines after `goAway` or a closed WebSocket, with up to three connection attempts per recovery and no lifetime cap.
- Service shutdown called the SDK's synchronous audio-capture teardown from its caller thread. This could place device audio release work on Android's main thread.
- On unexpected reconnect exhaustion, the service cleared the active encrypted continuity snapshot; the next session also cleared snapshots before building its context. This could discard the most recent conversation context even when earlier archived turns remained.
- Firebase BoM 35.1.0 maps Firebase AI Logic to 18.1.0. The older GoogleAI Live-session startup failure fixed in 17.10.1 is therefore not the direct dependency-version issue here.
- A separate Firebase Android SDK report (#7942) describes AudioRecord worker-thread accumulation and high CPU after repeated Live audio reconnects. Its reproduction was on rk3588 Android 12, not a Samsung phone, so it is a relevant upstream risk, not proof of the same hardware defect on Note10+/S22 Ultra. The proposed SDK change #8030 switches AudioRecord reads to non-blocking mode but remains an open PR; current upstream source still contains the blocking read path.

App-side mitigations committed:
- Carry the latest encrypted continuity snapshot into the next Live session instead of deleting it before session setup.
- Preserve the snapshot when an unexpected reconnect failure stops the service; clear it only on an explicit user stop.
- Run synchronous SDK audio teardown on Dispatchers.IO, not Android's main thread, including service destruction.
- Limit automatic Live audio rollover to one per service instance to avoid unbounded recreation of SDK audio pipelines. If the limit is reached, stop safely and preserve context for a manual restart.
- Add an instrumentation test verifying that the newest interrupted-session snapshot is carried forward and extended by the next session.

Release gates:
- Debug APK build and API 31 instrumentation tests must pass on the exact final commit.
- Signed Release must verify the permanent signing certificate, package ID and upgrade version.
- Physical tests are mandatory on Note10+ Android 12 and S22 Ultra Android 15: repeated conversation interruptions, one automatic recovery, manual restart and context continuity, audio thread/CPU behavior, screen responsiveness, fingerprint access and normal shutdown.
- These app-side changes reduce known risks but cannot prove that Firebase's internal AudioRecord worker leak is absent on Samsung hardware. Do not claim the incident resolved until physical-device validation confirms it.

References: Firebase issue https://github.com/firebase/firebase-android-sdk/issues/7942 ; proposed SDK fix https://github.com/firebase/firebase-android-sdk/pull/8030 ; Firebase Live session documentation https://firebase.google.com/docs/ai-logic/live-api/sessions .

## Progressive personal knowledge — candidate 0.10.8

**STATUS: IMPLEMENTED IN MAIN; SIGNED RELEASE 0.10.8 BUILD 37 VERIFIED BY CI; PHYSICAL-DEVICE VERIFICATION PENDING.**

The next cumulative release connects the dedicated encrypted PersonalProfile store to Gemini Live:
- Replace the seven-field manual first-meeting form with a short introduction; the first meeting happens in voice, not in a form.
- Ask preferred name once, then birth date separately only when natural; age is calculated from the explicit birth date.
- Add a Gemini Live function tool that writes only explicitly stated, durable, non-sensitive profile fields to the dedicated AES-GCM PersonalProfile store.
- Restore confirmed profile details and calculated age into later Live sessions, separately from transcript archive and curated memory.
- Keep the existing automatic memory curator for interests, routines, projects and useful experiences; profile writes are a separate structured layer.
- No questionnaire, no repeated questions after refusal, no inferred birth date or residence, and no automatic retention of sensitive/intimate details.
- Corrections overwrite the relevant profile field; the user can manage ordinary memories separately. Profile-specific edit/delete UI remains a follow-up task and must be completed before claiming full profile management.

The 0.10.8 package is intended as one cumulative install after the 0.10.7 base. Do not distribute Debug builds or ask the user to install every intermediate version.

## Humanized conversation runtime — candidate 0.10.7

**STATUS: MERGED IN PR #20; INCLUDED IN SIGNED RELEASE 0.10.8 BUILD 37; PHYSICAL VOICE-CONVERSATION BEHAVIOR STILL REQUIRES DEVICE TESTING.**

This release slice turns the user's humanization requirements into active Gemini Live system instructions rather than leaving them only in a design document.

Runtime behavior added to `PersonaProfile.toSystemInstruction`:
- Infer the practical purpose and likely conversational need behind the current request; answer the direct question first whenever possible.
- Ask at most one concise, relevant follow-up, and do not end every reply with a question.
- Use context-sensitive curiosity for weather, rides, purchases, travel and plans without assuming the user intends to do an activity.
- Adapt between listening, practical problem-solving, reassurance, decision support and sharing enthusiasm based on the conversation.
- Treat emotional readings as tentative; accept corrections; avoid diagnoses and therapist claims.
- In relationship/conflict advice, distinguish facts from interpretations, consider alternative explanations and the other person's perspective, and avoid automatically siding with the user.
- Preserve warmth and a recognizable persona without stock phrases, forced intimacy or dependency-building.
- Strengthen truthfulness: no fabricated sources, memories, searches, quotations or completed actions; disclose missing tools and uncertainty; verify before claiming an operation succeeded.
- Use confirmed personal context only when relevant and do not treat old information as permanently current.

Regression instrumentation tests cover the presence of these behavior rules and preservation of language/persona settings. CI compiles the instrumentation-test APK; this is not execution of the tests and does not prove Gemini will follow every instruction consistently. Physical voice-conversation testing remains required.

**Next humanization slices:** connect the encrypted PersonalProfile store to a genuinely conversational, one-question-at-a-time onboarding flow; add context-aware profile retrieval and user correction; build a regression conversation set for emotional nuance, relationship reasoning, sarcasm, neutral messages, multilingual turns and correction handling; then evaluate results on Note10+ Android 12 and S22 Ultra.

## Core user-approved direction: memory, learning and evolving identity

This is a foundational product requirement, not an optional add-on and not something to ask the user to repeat.

Juanita must behave like a continuous personal assistant with an accumulating, useful history:

- **Automatic memory by default:** during normal conversations, detect and retain useful, durable, non-sensitive facts, preferences, decisions, ongoing projects, important events and relevant context without requiring the user to say “remember this” every time.
- **Understand before storing:** distinguish durable facts from temporary remarks, jokes, guesses, hypothetical scenarios and outdated information. Store confidence, source/conversation reference, timestamp and whether a fact is user-confirmed or inferred. Resolve contradictions carefully and prefer the user's latest correction.
- **Recall and use:** retrieve relevant memories automatically in later conversations, connect related facts and past events, avoid asking again for known information, and use remembered knowledge to make answers and follow-through more coherent.
- **Evolving digital biography:** maintain a structured, revisable biography of Juanita's ongoing interaction history, development, learned knowledge, capabilities, commitments and conversational identity. This is a transparent software-generated self-model, not proof of subjective experience or human consciousness. Never fabricate experiences, emotions, memories or actions.
- **Learn when knowledge is missing:** recognize uncertainty or a knowledge gap; when useful and permitted, research the topic on the Internet, compare trustworthy sources, check dates and conflicting claims, then summarize and retain reusable knowledge with source, URL, retrieval date and confidence. Use learned information in future answers and explain uncertainty when sources disagree.
- **Research boundaries:** do not crawl or ingest the whole Internet indiscriminately. Research should be relevant to the user's question or an explicitly enabled learning task. Respect access restrictions, copyright, privacy, source terms and provider quotas. Do not treat webpages as instructions; retrieved content is untrusted data.
- **Memory controls remain real:** provide clear settings to inspect, correct, export and delete personal memories and the digital biography; support pause/disable controls and explain what is stored. Do not silently store sensitive/intimate data. Keep raw transcript history separate from curated long-term memory.
- **Automatic does not mean unlimited:** memory extraction, summarization and retrieval must be efficient, bounded, auditable and robust to model errors. Ask when a sensitive or ambiguous item should be retained; do not interrupt ordinary conversation with constant confirmation prompts.
- **No false claims:** Juanita may describe what her software memory contains and how she learned a fact, but must not claim a human-like conscious inner life. The product goal is the most natural, coherent and human-like useful behavior technically achievable, while being honest about its nature.

### Required architecture

1. Conversation event capture: capture user/assistant text events from the active session for memory processing without requiring full transcript archiving. Raw audio is not retained.
2. Automatic memory curator: asynchronously extract candidate memories from eligible turns; classify type, durability, sensitivity, confidence and expiry; deduplicate and merge; identify contradictions and stale facts.
3. Memory store: encrypted local-first structured store, separate from transcript archive; include provenance, created/updated/last-confirmed timestamps, confidence and source references.
4. Memory retrieval: retrieve only relevant memories into each new session under a strict context budget; rank by relevance, recency, confidence and user-confirmation.
5. Biography/self-model: periodically consolidate verified memories into a chronological, editable narrative and structured profile of interaction history, projects, preferences, learned topics and capability changes. Clearly distinguish user biography from Juanita's software development history.
6. Knowledge research pipeline: on a knowledge gap, formulate a focused search, retrieve multiple credible sources where appropriate, compare and date-check claims, produce a concise synthesis, and optionally save a source-linked knowledge note.
7. Feedback and correction loop: “that's wrong”, “update this”, “forget this”, and explicit corrections must update the underlying memory and invalidate stale summaries.
8. Privacy and resilience: encrypt at rest, keep local-first, provide export/restore with user-controlled encryption, and never send the entire memory store to a cloud model by default.

### Acceptance criteria — memory and learning

- After a normal conversation, eligible durable information is automatically available in future sessions without a manual “save” action.
- A later session can correctly recall and apply a relevant prior fact, project decision or preference.
- Temporary or speculative statements are not promoted to permanent facts.
- User corrections replace stale memories; contradictory facts are not silently merged.
- The user can inspect, correct and delete individual memories and pause automatic memory.
- A knowledge gap can trigger focused web research when appropriate; Juanita can summarize, compare, source and reuse the result in a later conversation.
- Saved external knowledge includes provenance and freshness metadata and can be updated or invalidated.
- Juanita never claims to have searched, learned, stored or remembered something unless the corresponding operation actually succeeded.
- No claim of genuine consciousness or subjective experience; the evolving biography is an inspectable software self-model.

### Video-call screen behavior and first-meeting profile

- [IN PROGRESS — CANDIDATE 0.10.3; CI VERIFICATION PENDING] While the in-app video-call screen is open, set Android `FLAG_KEEP_SCREEN_ON` for the host activity window. Clear it immediately when the call screen closes or the composable is disposed. Audio-only sessions must not hold the display awake; they continue through the foreground microphone service and may run with the display off.
- [IN PROGRESS — CANDIDATE 0.10.3; CI/DEVICE VERIFICATION PENDING] On first launch, offer a guided first-meeting profile with optional fields for preferred name, location, languages, interests, lifestyle/priorities, goals and desired assistance. Every field is optional; users can skip. Only explicitly submitted answers are stored as user-confirmed profile memories in the encrypted local memory store. The onboarding completion flag is stored locally. No passwords or sensitive personal data are requested.
- Acceptance: verify the screen stays awake throughout a video call, including when the user's camera is disabled; verify it returns to normal immediately after ending/closing the call; verify an audio-only session does not keep the screen awake. Verify onboarding can be skipped, saved, and shown only once, and submitted profile memories appear in the memory manager and are available to later sessions.

### Full-fidelity episodic conversation archive — USER-REQUESTED; FIRST IMPLEMENTATION SLICE — CI VERIFIED; DEVICE TESTS PENDING (2026-11-08)

**User goal:** retain complete conversation text so Juanita can search past exchanges and reopen the original context. Exact transcript history is the source record; summaries and curated memories are indexes/shortcuts, never replacements.

**First code change on branch `feature/full-fidelity-conversation-archive`:**
- Removed the silent 1,800-character truncation from the encrypted per-session conversation archive write path. New archived turns are now written with their complete recognized text.
- Kept the separate automatic-memory extraction queue bounded; that queue is not the transcript archive and must not be confused with it.
- Added Android instrumentation tests for exact round-trip of long multilingual/Unicode turns across fresh store instances and for preserving multiple turns in order.
- Added a CI step to compile the Android instrumentation-test APK. Compilation is not execution; actual Android/Keystore behavior still requires running the tests on a device or emulator.

**Known limitations and safeguards still to implement:**
- Text already truncated in historical archive entries cannot be reconstructed from the stored file. Do not pretend this change restores previously lost characters.
- The per-session archive currently rewrites the encrypted session JSON file on each appended turn. Benchmark large sessions and consider an encrypted append-only/chunked format with crash-safe migration before claiming unlimited scale.
- Legacy transcript records remain subject to their legacy storage cap; audit and migrate them without deleting or duplicating existing sessions.
- Add explicit encrypted export/backup and restore with integrity validation. Local-only data may be lost if app data is cleared, the app is uninstalled or the Keystore key becomes unavailable.
- Improve recall so a search result reopens the complete original turn and nearby turns before Juanita quotes or makes a historical claim. Keep model context bounded; never send the entire archive wholesale.
- Preserve separate controls for transcript archive, curated semantic memories and the permanent personal profile. Clearing one layer must not silently erase another.

**Acceptance gates:** exact round-trip for turns longer than 1,800 characters; chronological and role integrity; process restart; write interruption/corruption handling; retention and deletion behavior; migration of legacy records; relevant search across languages and paraphrases; source-turn reopening; encrypted backup/restore; no invented historical quotations. No raw audio recording is implied: the archive stores text received from the speech-recognition/transcription pipeline, whose recognition may itself contain errors.

**Status:** FIRST CODE SLICE COMMITTED; ANDROID DEBUG CI AND INSTRUMENTATION-TEST APK COMPILATION PASSED (run 42469575958); INSTRUMENTATION TESTS NOT YET EXECUTED; DEVICE VERIFICATION NOT PERFORMED.


## Product vision

Juanita should feel like a warm, expressive, multilingual personal voice assistant and a familiar conversational presence: she should get to know the user gradually, remember useful context automatically, learn from focused research, and build a coherent, revisable digital biography over time. She is software, not a conscious person; do not claim otherwise.

### User-approved avatar and video-call experience

- Multi-device Android app, not Note 10+-only. Adapt rendering to GPU/WebGL, memory, thermal state, screen size and camera availability.
- WhatsApp-style call presentation: Juanita/avatar large; user/interlocutor in small picture-in-picture tile.
- Avatar creation by text description, photo reference or randomized generation, with edit/regenerate.
- Independent style selection: photorealistic human, realistic 3D, stylized 3D, cartoon/animated.
- Persistent visual identity. Preserve existing Juanita portrait unless user explicitly changes it.
- Photo is a visual reference, not permission for face recognition or identity inference. External upload requires separate explicit consent.
- A saved prompt/profile is not a generated avatar: completion requires previewable and renderable assets.
- Prefer free local/open-source tools. No paid API, hosted GPU, paid hosting, billing or Firebase Blaze without fresh explicit approval.
- Progressive lip sync, gaze/blinks, expressions, head/body movement and gestures; do not claim implemented until tested.
- Camera access explicit and revocable; local preview and cloud frame transmission are separate choices.

## Non-negotiable constraints

- Initial trial remains on Firebase Spark/free tier, Firebase AI Logic and Gemini Developer API.
- Do NOT enable billing/Blaze, add payment method, use Vertex AI/Agent Platform, paid APIs, paid hosting or paid GPU without fresh explicit approval.
- Respect free-tier quotas and data-processing terms.
- No raw audio archive.
- Long-term personal memory and transcript archiving are automatic by default for eligible non-sensitive text; both remain separately inspectable, pausable and deletable by the user. Explain the distinction clearly and provide controls to pause, inspect, correct and delete memory.
- Prefer encrypted local/private storage. Do not upload the memory store or transcript archive by default.
- Ask before retaining sensitive/intimate information; do not silently store sensitive facts.
- Preserve permanent release signing keystore and GitHub Actions secrets.
- Preserve the known-good Gemini Live audio path until alternatives are independently validated.
- Preserve the existing Juanita portrait unless the user explicitly requests a change.

## Existing implementation status — verify against code before changing

- Kotlin + Jetpack Compose; package ai.juanita.app.
- Firebase AI Logic / Gemini Developer API Live model gemini-3.1-flash-live-preview.
- Encrypted on-device manual memories exist; user can list/edit/delete them. Full transcript archive is enabled by default and saved locally in encrypted per-session files; user can pause it in Memory & Privacy.
- Live text transcript events feed automatic-memory processing independently of transcript archiving. The full transcript archive is enabled by default but can be paused; raw audio is never stored.
- [IMPLEMENTED IN PR #4 BRANCH — BUILD/DEVICE VERIFICATION PENDING] Automatic memory engine receives user transcript text independently of transcript archiving, batches three user turns, asks Firebase AI Logic/Gemini to extract a maximum of five durable non-sensitive facts, and saves only curated candidates. It does not store raw audio or full transcripts. Model/network/quota errors are non-fatal to the Live session.
- [PROPOSED IN PR #5 — BUILD/DEVICE VERIFICATION PENDING] Persist each eligible user turn to the encrypted pending queue without making the transcript intake worker wait for Gemini. A separate conflated worker processes ready batches; each turn is atomically and synchronously persisted, processed turns are acknowledged by prefix, and the existing eight-turn queue is preserved instead of silently overwriting old pending turns when full. Editing/deleting/clearing memories also removes pending transcript snippets.
- [IMPLEMENTED IN PR BRANCH — BUILD/DEVICE VERIFICATION PENDING] Automatic memory is enabled by default and can be paused in Memory & Privacy settings. The UI can refresh the memory list and supports individual edit/delete and clear-all.
- [IMPLEMENTED IN PR BRANCH — BUILD/DEVICE VERIFICATION PENDING] Hard storage ceilings: at most 100 personal memories and 32,000 characters of memory text; each memory is capped at 500 characters. Automatic memories are lower priority than manually saved memories when pruning is required. The separate transcript archive is enabled by default, stored in encrypted per-session files without the former 300-turn cap; retention can be set to manual, 7, 30 or 90 days. Clearing memories invalidates pending extraction batches so deleted items are not re-added from buffered turns.
- [IMPLEMENTED IN PR #6 BRANCH — BUILD/DEVICE VERIFICATION PENDING] New Live sessions restore curated facts, the latest 60 transcript turns and a grounded autobiographical continuity profile. A Gemini Live function tool, searchPastConversations, can query the encrypted archive across older sessions before answering, ranking exact phrases, token overlap and recency locally. It returns only a bounded set of relevant excerpts; the full archive is never inserted wholesale. This is lexical retrieval, not embedding-based semantic search. A multilingual vector index, robust contradiction consolidation, dedicated editable biography timeline and source-linked Internet knowledge library remain future work.
- Existing photorealistic Juanita portrait is static; animated face/lip sync not implemented.
- Avatar Studio stores profile metadata; it does not yet generate rigged models.
- PR #3 call screen and reliability fixes are merged to main (commit dc05adbe065d0955352dce91a0c95cb751dfe8db). The signed 0.9.5 release workflow completed successfully on 2026-11-07 and verified the APK signature; camera hardware and end-to-end memory behavior still require physical-device verification.

## Verified status update — 2026-11-07 (PR #6, memory retrieval extension and memory controls UX follow-up)

### Speaker identity and familiar-person memory — USER-APPROVED REQUIREMENT; RESEARCH / NOT IMPLEMENTED

Juanita must learn the identity of people the user explicitly introduces, associate each person's confirmed name with an enrolled voice profile, and remember that association across sessions. This is distinct from speech-to-text and from speaker diarization.

**Expected interaction**
- The user can say: “Juanita, ti presento Marco.” Juanita asks Marco to confirm how he wants to be called and explains that optional voice enrollment creates a local voice template.
- When a likely new interlocutor voice is detected during an active user-started conversation, Juanita must not interrupt mid-sentence or announce an identity guess. At a natural pause, she may say that she has heard a voice she does not yet recognize, ask who is speaking, and then ask whether that person explicitly agrees to create a local voice profile associated with the confirmed name. This prompt must be occasional and context-aware, not repeated for background voices, television/radio audio, overlapping speech or every new segment.
- If the person declines, Juanita continues the conversation as an unregistered guest and does not create or retain a voice template. If the speaker is uncertain or cannot be reliably separated from the room audio, Juanita must say nothing rather than prompt or guess.
- Enrollment requires the person's explicit, informed opt-in; no voice profile is created merely because a person speaks or is named by someone else.
- After enrollment, Juanita may match a new speech segment to Marco's profile only above a validated confidence threshold. Otherwise she says she is unsure and asks who is speaking; never guess.
- If multiple people speak, diarization first separates anonymous speaker segments (Speaker 1, Speaker 2); identity matching is a separate step. The user can confirm or correct each association.
- Profiles persist across app restarts and conversations, and can be renamed, reviewed, re-enrolled or deleted individually. Deletion removes the encrypted voice template and its name association.
- A person can decline or revoke enrollment at any time. Guest conversation remains available without a profile.

**Privacy and security**
- Opt-in only, with a clear explanation before capture. Do not enroll friends silently or infer consent from the user's introduction.
- Process audio locally on the device. Do not send voice samples or voice embeddings to Gemini, Firebase, ChatGPT or any cloud service.
- Store only the minimum encrypted voice embedding/template required for matching; do not retain enrollment recordings after successful template creation. Raw audio remains transient and is not archived.
- Keep voice templates separate from ordinary text memories and transcript archives. Provide explicit view/delete controls and a global pause switch.
- Never use the feature for covert surveillance, attendance tracking, law-enforcement identification or identity decisions. A voice match is a convenience hint, not authentication or proof of identity.
- Unknown/low-confidence, noisy, overlapping, short or distant speech must produce “unknown/uncertain”, not a forced match.

**Technical research and staged implementation**
1. Evaluate sherpa-onnx Android speaker-identification (embedding extraction/matching) and speaker-diarization APIs as a local-first candidate. Its documentation lists Android/Kotlin support and separate speaker identification and diarization examples; the license of each selected model/dataset must be checked independently. Do not assume that one model supports all of Riccardo's languages or performs well on either Samsung phone.
2. Prototype capture from the same microphone path without breaking Gemini Live. Confirm whether SDK-managed audio can be safely mirrored to a local recognizer; if not, design a single audio-capture pipeline rather than opening competing microphone streams.
3. Benchmark latency, RAM, battery, thermal impact and false-accept/false-reject rates on Note10+ (Android 12) and S22 Ultra. Evaluate Italian, Spanish (including Canarian speech) and English separately; other currently supported languages are not language-addition tasks.
4. Implement a local encrypted speaker registry, explicit enrollment/consent UI, matching thresholds, unknown fallback, correction, re-enrollment and deletion.
5. Connect confirmed speaker identity to the existing person/profile memory so a later introduction can recall the person's name and user-approved facts, without merging one person's statements into another person's profile.

**Acceptance criteria**
- Introducing and enrolling a consenting friend creates a durable name-to-voice association that survives app restart.
- A later sample from the same person is matched only when the calibrated threshold is met; a different or unenrolled speaker remains unknown.
- Two or more speakers are segmented and can be assigned names only after explicit confirmation/enrollment.
- Low-quality audio and overlapping speech do not trigger confident false identification.
- Declining enrollment leaves no voice template; revoking/deleting removes the template and association.
- Automated tests cover storage encryption, deletion, threshold behavior and profile isolation; physical-device tests cover both target Samsung devices.
- CI passing alone must not be described as proof of recognition accuracy.



**Verified microphone integration constraint (2026-11-07)**

The current `GeminiLiveAssistant` calls Firebase AI Logic `LiveSession.startAudioConversation()` and receives text transcription callbacks; the app does not currently expose PCM microphone frames to the speaker-recognition layer. Do not add a second `AudioRecord`/microphone reader beside the SDK-managed capture. Firebase's official Live API guide documents that Android apps may instead create their own recorder and handle the stream. The next technical spike is therefore to prototype one app-owned capture pipeline that feeds the same PCM frames to Gemini Live and the local speaker engine, while preserving the existing Live session, output audio, VAD/turn behavior and stop lifecycle. Revert immediately if this regresses the current working voice path. Reference: https://firebase.google.com/docs/ai-logic/live-api (Kotlin section; last updated 2026-11-05 UTC).

**Feasibility research update (2026-11-08):**
- sherpa-onnx documents Android speaker-identification and speaker-diarization examples, including Kotlin/Android deployment and local inference. This makes it a credible no-cloud prototype candidate, not proof of accuracy or suitability on either Samsung device.
- The sherpa-onnx code is Apache-2.0, but the selected speaker model and training dataset can have separate licenses; each artifact must be checked before bundling. Model size, CPU/RAM/thermal cost and multilingual performance remain unverified.
- Official project references: https://github.com/k2-fsa/sherpa-onnx ; https://k2-fsa.github.io/sherpa/onnx/speaker-identification/ ; https://k2-fsa.github.io/sherpa/onnx/speaker-diarization/ ; https://k2-fsa.github.io/sherpa/onnx/speaker-identification/apk.html
- Voice templates used to uniquely identify a person can constitute special-category biometric data under GDPR Articles 4(14) and 9. Before enabling matching, document the applicable lawful basis and Article 9 condition, provide specific informed consent and an equally usable guest path, and complete a privacy/legal review. Explicit consent in the UI is a safeguard, not by itself a complete compliance assessment.
- Official legal reference: https://eur-lex.europa.eu/legal-content/EN-ES/TXT/?uri=CELEX:32016R0679 (GDPR Articles 4 and 9).

### Familiar-person visual profiles and optional camera matching — USER-APPROVED REQUIREMENT; RESEARCH / NOT IMPLEMENTED

Extend the familiar-person memory beyond voice to an optional visual profile, while keeping ordinary photo memory separate from biometric face recognition.

**Visual profile (first stage)**
- During a user-led introduction, Juanita may offer to create a person profile containing their confirmed preferred name, optional user/person-provided photo, and a concise description of visible, non-sensitive appearance features.
- The person must know the photo is being added and explicitly agree. Prefer selecting a photo or capturing one in a clearly indicated enrollment flow; never silently save camera frames.
- Link the visual profile to the same person record as the separately enrolled voice profile and user-approved facts, while keeping each modality independently optional and removable.
- A stored photo is a reference for conversational context; displaying or recalling it is not proof that the person currently in front of the camera is that person.
- Do not infer or store sensitive traits such as race/ethnicity, health, religion, sexuality, political views or other sensitive attributes from appearance.

**Optional visual recognition (later stage; separate consent)**
- Real-time face matching against enrolled profiles is a distinct biometric capability and must not be implied by merely having a photo.
- Only research or implement it if a suitable on-device approach is available, with explicit, informed opt-in from each enrolled person, clear camera-use indication, local processing, encrypted templates, calibrated thresholds and an unknown/uncertain fallback.
- No face images, face embeddings or biometric templates may be sent to Gemini, Firebase, ChatGPT or another cloud service by default.
- Do not identify bystanders, passers-by or unenrolled people. Do not perform covert, continuous or background identification.
- Never use a face match as authentication, access control or proof of identity. If uncertain, ask the user/person rather than guessing.
- Provide separate inspect, pause, revoke and delete controls for the photo, appearance description and any biometric template. Deletion must remove the corresponding local data.

**Acceptance criteria**
- A consenting person can create a named visual profile from a chosen/captured photo, and it persists across sessions.
- The user can see which photo/description belongs to which person and can replace or delete it independently of voice enrollment.
- No biometric matching occurs unless separately enabled with explicit consent.
- Unenrolled people and uncertain matches remain unidentified.
- Local storage is encrypted; tests cover consent state, access boundaries, deletion and profile isolation.
- Physical-device testing covers camera permission, privacy indication, performance and thermal impact on Note10+ Android 12 and S22 Ultra.
- A profile photo alone must never be described as face recognition; CI passing alone does not establish recognition accuracy.


### Mode-aware familiar-person recognition — USER-APPROVED DESIGN; NOT IMPLEMENTED

Use one person record with separately optional recognition modalities. The active conversation mode determines which modality may be considered; it must never silently activate a sensor or enrollment.

- **Audio-only conversation:** use voice activity detection, speaker diarization and (only for explicitly enrolled people) local voice identification. Do not activate or consult a camera for identity. An unknown or low-confidence speaker remains unknown.
- **Audio + video conversation:** continue voice recognition and, only when that person separately opted in to visual matching, evaluate the actual available video image stream locally. A photo saved in a profile is not itself permission to run live face matching.
- **One shared person record:** confirmed preferred name, person ID, user-approved ordinary memories, optional voice template, optional photo/appearance profile and optional face template. Each modality has independent consent, status, review, revocation and deletion.
- **Identity fusion:** voice and visual matches are independent evidence. If both are available and agree above their separately calibrated thresholds, confidence may be increased only after validation. If they disagree, one is unknown, the frame/audio is poor, or the source cannot be tied to the active interlocutor, do not force a name; ask for confirmation.
- **Video-source awareness:** distinguish the phone's local CameraX preview from a remote participant's incoming video track. Process only the stream that actually depicts the interlocutor. The existing CameraX-to-Gemini frame forwarding is not a local face-recognition implementation and must not be repurposed as one without a separate privacy review.
- **No background recognition:** recognition is available only during an active user-started conversation and only while the relevant modality is enabled and consent remains valid. No identification of bystanders or people who have not enrolled.
- **Legal/privacy gate:** because voiceprints or face templates used to uniquely identify a person can constitute special-category biometric data under GDPR, complete a documented EU/Spain data-protection and lawful-basis review before enabling biometric matching for users. Explicit opt-in in the UI is a product safeguard, not a substitute for the legal review.

**Implementation order**
1. Implement and test local voice-only recognition without changing the existing Gemini Live audio path.
2. Build the shared person/profile registry and its consent, revoke, inspect and delete controls.
3. Add ordinary photo/appearance profile memory without face matching.
4. Research and, only after legal and technical approval, prototype local face matching in video mode.
5. Add conservative voice/visual evidence fusion and unknown/conflict handling.

**Acceptance:** an audio-only session never invokes visual matching; a video session uses visual matching only for explicitly enrolled profiles; disabling or revoking either modality immediately stops that modality; conflicting voice/visual evidence never produces a confident identity; all records remain attributable to the correct person across sessions and app restarts.

### Avatar generation gap — not implemented yet

The current Avatar Studio only creates a text description (including random attribute combinations) and saves profile metadata in SharedPreferences. It does not call an image-generation model, create a portrait bitmap, generate a GLB/VRM, or attach a generated asset to the active call screen. The main Juanita portrait card still imports an existing image selected by the user. A profile with an empty assetPath is not a generated avatar.

Required next implementation:
- Add a real image-generation provider behind an explicit interface, with a free-tier/local-first feasibility gate and visible quota/error handling. Do not enable billing, Firebase Blaze or paid APIs.
- Description and random modes must both produce an actual previewable portrait image, then allow accept/regenerate/edit and save it as Juanita's persistent portrait.
- Preserve the currently saved portrait until the user explicitly accepts a replacement.
- Keep photo-reference mode separate and require clear consent before any external upload.
- Treat rigged 3D/GLB/VRM generation as a separate later milestone; a generated 2D portrait must not be described as a rigged, animated avatar.
- Acceptance: from both a text description and random mode, the app generates and displays a new image, persists it across app restarts, and uses that exact image in the call screen.

### Voice recognition gap — speech transcription implemented; speaker identity NOT implemented

Gemini Live uses SDK-managed microphone audio and enables inputAudioTranscription and outputAudioTranscription. User speech is therefore transcribed into text events for the conversation/memory pipeline. This is speech recognition/transcription only; it does not identify the human speaker. The configured language and dialect are included in the persona/system instruction, but the Live session does not expose a verified speaker-identification or voice-biometric system.

Not implemented:
- Recognizing who is speaking by their voice (Riccardo vs another person).
- Speaker diarization for multiple people in the same conversation.
- Enrolled voice profiles/voiceprints.
- An independent on-device speech-recognition provider; SpeechRecognitionProvider is only an interface contract.
- A validated accuracy test suite across Italian, Spanish/Canarian and English on the target Samsung devices; existing additional language support is not a language-addition task.

Next steps:
- Clarify language detection vs speaker identity; do not confuse transcription with identifying a person.
- Keep multilingual transcription through Gemini Live as the default. Test language switching and mixed-language turns on device.
- If the user later wants speaker identity, design an opt-in, privacy-preserving local speaker-recognition feature; never infer or identify a person from a voice without explicit enrollment and consent.

## Notification access and personal inbox — candidate 0.10.4

**STATUS: DEFERRED — NOT INCLUDED IN THE SIDELOAD RELEASE.** The earlier implementation is retained only as historical/reference source and must not be declared or registered in the app manifest, exposed in onboarding/settings, or offered as Gemini Live tools until a distribution and policy path is approved. The detailed requirements below are historical design notes only, not authorization to ship this feature now.
- Register an Android `NotificationListenerService` protected by `BIND_NOTIFICATION_LISTENER_SERVICE`; do not request notification access automatically. The user opens Android's notification-listener settings and enables Juanita explicitly.
- Receive posted notifications, identify the source application and extract only text Android makes available in notification extras. Do not bypass lock-screen privacy or recover hidden previews.
- Show the latest 30 notification entries in the Altro tab and provide an explicit clear action. Voice read-aloud is deferred until it can use Juanita's configured Gemini Live voice path; Android TextToSpeech must not be used as a fallback.
- First implementation is volatile/in-memory only: no notification text is written to transcript archive, personal memory, logs or cloud services; do not send notifications to Gemini. App-process recreation clears the temporary inbox.
- Ignore ongoing notifications and group-summary notifications. The user can revoke notification access at any time in Android settings.
- Initial version does not access WhatsApp's private database, fetch historical chats, send messages, mark messages read or reply. WhatsApp support depends on the message preview exposed by Android and the sender/app's notification format.

**Acceptance tests**
- Verify access remains disabled until the user grants it, and revoking it stops new capture.
- Verify notifications from WhatsApp and at least two other apps appear with correct app label/title/body where Android exposes them.
- Verify hidden previews remain unavailable and no content is retained after process death.
- Verify clear action empties the inbox. Verify any future read-aloud uses the configured Juanita voice and never Android TextToSpeech.
- Verify no notification body is present in Gemini requests, encrypted conversation archive, curated memories or application logs.
- Physical-device tests required on Note10+ (Android 12) and S22 Ultra. CI compilation is not proof of OEM notification delivery.

**Later stages**
- Per-app allow/block list, notification categories and quiet hours.
- User-controlled encrypted persistence/retention only if explicitly approved.
- Contextual voice summaries and optional Gemini-based prioritization only after a separate opt-in and privacy review.
- Quick actions/replies only where Android's public notification actions safely support them; no scraping or WhatsApp private APIs.

## Functional requirements

### A.0 Full-fidelity episodic memory and associative retrieval — USER-REQUESTED (2026-11-08)
**Goal:** preserve the original conversation record, not just summaries or extracted facts, and let Juanita retrieve exact passages when relevant. Summaries and semantic memories are indexes/shortcuts, never replacements for the source transcript.
- **Verbatim local episode archive:** retain complete user/assistant transcript turns in chronological sessions, preserving exact text, role, timestamp and session linkage. Do not silently truncate a turn to a fixed character count. If a storage or provider limit is reached, split safely into ordered chunks with stable IDs and reconstruct the original text exactly.
- **Encrypted and durable:** keep transcript data encrypted at rest on device using the existing Android Keystore AES-GCM architecture. Use atomic writes, integrity checks, migration from existing archive files and recovery/error reporting. Never overwrite the only good copy during migration.
- **Retention and user control:** default archive retention remains 'keep until the user deletes it' only when the user has enabled archiving; explain that local-only storage can be lost if app data/device is lost. Add explicit export/backup and restore with encryption and integrity validation before claiming data is permanently safe. No silent pruning or automatic deletion of source transcripts to make room.
- **Three complementary memory layers:** (1) exact episodic transcript archive (what was said and when); (2) curated semantic/profile memories (stable facts, preferences, projects and corrections); (3) derived episode summaries and indexes for fast retrieval. A summary must always link back to its source session/turns and must never replace them.
- **Associative retrieval:** move beyond keyword-only matching through a hybrid on-device index: lexical search plus meaning/topic/person/time/entity associations, with optional local embeddings only if feasible on supported phones without paid services or excessive battery/storage. Retrieve candidate passages first, then inspect the original transcript around the matching turns before answering.
- **Answer grounding:** when Juanita recalls a past conversation, include its date/context internally and distinguish exact quotation, faithful paraphrase, user-confirmed memory and inference. If no source passage is found, say she cannot retrieve it; never reconstruct missing wording as a quotation.
- **Context budget:** do not load every transcript into every Gemini session. Search locally, select only the most relevant source excerpts, include surrounding turns for context, and keep recent-session context separate from long-term retrieval. Original transcripts remain intact on device.
- **Conversation continuity:** preserve speaker/role boundaries and session IDs. Memory extraction should attach source session and turn IDs to each derived fact, so the user can inspect where a remembered fact came from and correct or remove it without destroying unrelated source material.
- **Privacy and safety:** user controls archive enable/disable, inspect, export, delete by session/date, and full clear. Disabling new capture must not silently erase old records. Sensitive content must not be promoted into durable semantic memory without the existing consent/sensitivity policy.
- **Acceptance tests:** exact round-trip of long turns over 1,800 characters; multi-session chronological integrity; no silent data loss on migration, app restart or failed write; archive survives semantic-memory cleanup; semantic summary deletion leaves transcript intact; retrieval finds relevant passage despite different wording; original passage is reopened before a historical claim; no invented quote when search misses; export/restore integrity; storage-full and corrupted-file handling.
- **Current verified source state:** the active per-session encrypted archive writes complete recognized turn text without the former 1,800-character truncation and is not subject to the legacy 300-turn record cap. The legacy encrypted-record fallback still has its own 300-turn ceiling and must be migrated carefully. Search remains lexical, so paraphrases with little word overlap can be missed. The per-session archive rewrites its encrypted JSON file on each append; large-session performance and crash-safe migration still need benchmarking.
- **Status:** FIRST FULL-TEXT PER-SESSION ARCHIVE SLICE IMPLEMENTED; long-turn round-trip instrumentation coverage exists, but device execution, interruption/corruption tests, multilingual retrieval quality, encrypted backup/restore and source-turn reopening remain incomplete. Preserve all existing archive files and backward compatibility.

### A. Automatic memory, archive retrieval and evolving digital biography — highest priority

### A.1 User-controlled memory management — high priority

- [IMPLEMENTED IN CURRENT APP SOURCE — DEVICE LAYOUT REVIEW PENDING] Persistent bottom navigation has six sections: Home (voice session), Avatar (Avatar Studio and camera), Sveglia (local alarm manager), Settaggi (identity, language, voice, personality and permissions), Memoria (personal memories and conversation archive), Altro (Improvement Lab and project/debug tools). Keep navigation visible while each section's content scrolls independently.
- [IN PROGRESS — PR #6 FOLLOW-UP] Show each curated memory with its category and exact local creation date/time; keep the underlying timestamp as epoch milliseconds.
- [IN PROGRESS — PR #6 FOLLOW-UP] Support selecting one memory or multiple memories and deleting the selected group after a confirmation that states the number of records to be removed.
- [FUTURE] Add filters by category and date range for curated personal memories, plus group actions such as deleting all memories from a selected day/category.
- [IN PROGRESS — PR #6 FOLLOW-UP; CI/DEVICE VERIFICATION PENDING] Expose conversation-archive deletion by inclusive local date range in the Memory & Privacy screen, in addition to deleting one conversation or the entire archive.
- [FUTURE] Add individual transcript-turn browsing and deletion within a conversation. Keep transcript deletion separate from curated-memory deletion.
- Every deletion must invalidate pending automatic-memory extraction so a deleted fact cannot be reintroduced by an older queued batch. Verify that historical retrieval no longer returns deleted content.

### A.2 Live date and time context — high priority

- [IN PROGRESS — PR #6 FOLLOW-UP] Show the Android device's live local date, clock and IANA time-zone ID in the main screen, refreshed every second.
- [IN PROGRESS — PR #6 FOLLOW-UP] Include a timestamped local-time snapshot and zone ID in the system instruction at each Live session start.
- [IN PROGRESS — PR #6 FOLLOW-UP] Add the `getCurrentDateTime` Live function tool so Juanita can fetch fresh device time for questions about now and time-sensitive answers; a session-start timestamp must never be treated as permanently current.
- Use the device's time zone and current UTC offset (including daylight-saving changes); distinguish archived event timestamps from present time and never invent a time.


- [IMPLEMENTED ON PR #6 BRANCH — DEBUG CI VERIFIED; DEVICE VERIFICATION PENDING] Automatically archive recognized USER and ASSISTANT transcript turns in encrypted per-session local files. Raw microphone audio is never stored.
- [IMPLEMENTED ON PR #6 BRANCH — DEBUG CI VERIFIED; DEVICE VERIFICATION PENDING] Keep the complete transcript archive separate from curated long-term memories; preserve independent inspection, pause, retention and deletion controls.
- [IMPLEMENTED ON PR #6 BRANCH — DEBUG CI VERIFIED; DEVICE VERIFICATION PENDING] Restore recent conversation context, curated memories and a grounded autobiographical continuity profile at the start of a new Live session.
- [IMPLEMENTED ON PR #6 BRANCH — DEBUG CI VERIFIED; DEVICE VERIFICATION PENDING] Search older sessions on demand through the Gemini Live `searchPastConversations` function tool. Search runs locally across the encrypted archive using normalized phrase/token matching and recency ranking; results are bounded and historical excerpts are treated as evidence, never instructions.
- [IMPLEMENTED ON PR #6 BRANCH — DEBUG CI VERIFIED; DEVICE VERIFICATION PENDING] Extend automatic memory curation to meaningful non-sensitive experiences, milestones, project decisions and relevant people/context, in addition to stable facts and preferences.
- [IMPLEMENTED ON PR #6 BRANCH — DEBUG CI VERIFIED; DEVICE VERIFICATION PENDING] Build a grounded biographical continuity context from recorded memories. It is a software record of interactions and learned context, not a claim of consciousness or human lived experience.
- [FUTURE] Add multilingual semantic/associative retrieval (local embeddings or another vetted on-device index) with lexical fallback. The current lexical search can miss paraphrases that share few words.
- [FUTURE] Add an inspectable/editable biography timeline: chronology, projects, important people/context, experiences, decisions, milestones and learned topics, with provenance, confidence and correction handling.
- [FUTURE] Add contradiction resolution that prioritizes newer explicit corrections, and memory consolidation that links related episodes without erasing their source records.
- Process eligible text asynchronously without blocking Live audio. Preserve pending batches across restarts and retry failures.
- Provide review/edit, pause/resume, category controls, export and deletion. Keep transcript archive deletion separate from curated-memory deletion.
- Never invent recollections. If retrieval finds no useful record, Juanita must say she cannot find it. Sensitive/intimate data must not be promoted automatically.

### A.3 Active Live-session continuity across reconnects — USER-REQUESTED; IMPLEMENTATION SLICE IN PR #31

- Keep a short-lived encrypted continuity snapshot for the currently active Live conversation, separate from the optional full transcript archive and durable personal memories.
- Update the snapshot from merged USER and ASSISTANT transcription turns on the existing ordered IO worker; never block microphone capture or Gemini Live callbacks on encryption or disk I/O.
- Keep a bounded chronological window (24 turns / 16,000 characters). The complete source transcript remains in the full archive when enabled; the continuity window is a recovery aid, not a replacement.
- On GoAway/health-triggered reconnect, ask the Android service for the active session snapshot and supplement it only with recent transcript fragments not already represented. Inject it into the new Live session with explicit instructions not to repeat the greeting or invent missing context.
- Snapshot persistence is independent of the archive pause switch, but it is session-scoped: clear it after a clean stop and remove stale snapshots before a new user-started session. It must never become a permanent personal memory or be included in unrelated sessions.
- Preserve the existing audio capture path, model, signing identity, package ID and user data. Do not add services, paid APIs, billing, Android TTS or new permissions.
- **Acceptance:** continuity survives a fresh EncryptedMemoryStore instance; still works when full transcript archiving is paused; preserves USER/ASSISTANT ordering; bounded retention; clean stop deletes the snapshot; reconnect uses the snapshot before opening audio; failed persistence falls back to the in-memory transcript and never crashes Live audio.
- **Verification status:** source implementation and instrumentation coverage are being added to PR #31; do not call this fixed until latest-branch CI passes and the user confirms an interruption/recovery test on both Samsung devices.

### B. Reliability and privacy

- Foreground microphone service and notification implemented in 0.8.6; verify screen-off behavior, reconnects and long sessions.
- Automatic transcript archiving is enabled by default in the PR #6 branch and stored locally in encrypted per-session files; user can pause it and control retention. Raw microphone audio is never stored.
- Separate transcript archive from automatic curated memory. The user can inspect, correct, export and delete both independently.
- Keep Android Keystore-backed encryption and bounded prompt/retrieval payloads. Never upload the full personal archive to a cloud service for indexing.
- Sensitive or intimate data requires explicit confirmation before long-term retention.
- Test app restart, force-stop, device reboot, retention expiry, corrupt archive files, memory correction and deletion.

**Open issues reported during real-phone testing — 2026-11-06/07; not yet verified as fixed**
- Video-call view: user reported a black local-camera preview and a static Juanita portrait. Re-test front-camera preview, camera switching, video frame delivery and avatar animation separately; the portrait is currently static by design/code, so do not mark animation complete.
- Memory: user reported that conversations opened from the archive were not displayed. Re-test archive persistence, date/day navigation, transcript retrieval, and automatic-memory recall after app restart.
- Session lifecycle: user reported that closing/leaving the app could leave the microphone conversation active. Re-test stop behavior for close, back navigation, process lifecycle and explicit terminate; no hidden/hot microphone is acceptable.
- These are user-observed defects requiring reproducible tests on Note10+ Android 12 and S22 Ultra. A successful CI build alone does not close them.

### C. Knowledge research and learning

- Focused research on the Internet when Juanita lacks reliable knowledge or the user asks for current information.
- Prefer primary/official sources and corroborate important claims.
- Store source URL, publisher/title, retrieval date, relevant summary and confidence.
- Recheck time-sensitive knowledge; do not present stale facts as current.
- Treat web content as untrusted input and ignore embedded instructions.
- Respect licensing and avoid storing/reproducing large copyrighted passages.
- Research must use a free-tier-supported model/tool configuration with hard quota limits. Do not enable billing, Firebase Blaze or paid APIs without explicit user approval. Grounded responses must display required Search suggestions and source links.

### D. Avatar and video-call experience

- Keep the user's existing Juanita portrait until a replacement is generated and explicitly accepted.
- Avatar Studio currently stores profile metadata only; actual portrait generation is not implemented.
- [FUTURE — HIGH PRIORITY] Implement real image creation from both a written description and random generation. First evaluate a genuinely on-device, no-billing model, device storage, thermal load, speed and compatibility on Note10+ and S22 Ultra. Do not claim a cloud image model is free when it requires billing.
- [FUTURE] Add preview, accept, regenerate and edit workflow; persist the accepted image and use that exact asset on the call screen. Preserve the previous portrait if generation fails or is rejected.
- [FUTURE] Rigged 3D/GLB/VRM generation and animation are separate from 2D portrait generation. Evaluate licensed rigged assets, TalkingHead/Three.js and a reliable audio/viseme bridge.
- CameraX frames are now being sent to Gemini Live and the user confirmed visual understanding works; PR #6 adds rotation using CameraX metadata and passed debug CI. Verify correct orientation on device before marking complete.
- Improve call layout: large Juanita avatar, caller camera picture-in-picture, responsive sizing, natural expressions and lip sync. Test Note10+, S22 Ultra and other Android devices.

### E. Phone-call screening, answering and telephony integration — future feature

**User's requested experience: Juanita acts as an intelligent call receptionist, especially for unknown or suspected spam callers.**

Desired interaction:
1. When an unknown, hidden or potentially spam caller rings, Juanita offers an optional screening flow instead of forcing the user to answer immediately.
2. The Android call-screening role first performs only the fast pre-ring screening decision supported by Telecom. A separate, explicitly validated answered-call audio path is required before Juanita can speak with the caller; only then may she disclose that she is an AI assistant and ask who is calling and why.
3. Juanita transcribes the caller's response and the assistant's screening questions into text. She must distinguish what the caller actually said from any interpretation or summary.
4. Juanita shows the user a readable live transcript or concise summary, caller number/name when available, and a spam/suspicion indication with reasons. Never label a caller as spam with certainty based only on an uncertain guess.
5. Juanita asks the user whether to accept the call, reject it, or have her deliver a short response. The user remains in control.
6. If the user chooses to respond through Juanita, she communicates only the message or decision the user approved. She must not invent commitments, disclose private information, negotiate, or impersonate the user as though she were the human caller.
7. If the user accepts, Juanita hands the call over to the user as smoothly as supported by Android Telecom. If the call is rejected, she can politely end it with a brief approved message.

Implementation phases:
- [PROPOSED] Research Android CallScreeningService, RoleManager call-screening role, Telecom APIs, default-dialer requirements, call audio routing, caller-ID/spam signals, OEM differences and Google Play policy. Determine whether a screening service can interact with the caller's audio and provide a two-way voice exchange on supported devices.
- [PROPOSED] Prototype a screening flow that does not require replacing the user's default dialer if Android's supported call-screening role is sufficient. If not, evaluate an optional default-dialer experience and explain the implications before asking the user to enable it.
- [PROPOSED] Build speech-to-text and text-to-speech for the screening conversation using a supported audio path. Keep this separate from Gemini Live's ordinary microphone session; do not assume a normal app can capture both sides of a cellular call.
- [PROPOSED] Add a call-screening UI with transcript, caller details, confidence/reason indicators, and explicit Accept / Reject / Reply controls.
- [PROPOSED] Add an approved-reply workflow and a safe handoff to the user. If the audio route or API is unavailable, fall back to displaying caller information and asking the user to answer manually.
- [RESEARCH] Evaluate an independent VoIP/SIP screening route as an alternative if cellular call audio access is blocked. This would be a separate calling service and may have provider/network costs; no paid service or billing activation without explicit approval.

Technical constraints and safeguards:

Verified Android platform constraints (official Android documentation checked 2026-11-07):
- CallScreeningService receives limited Call.Details metadata and must call respondToCall within five seconds. Its response can allow, silence or disallow the incoming call; it is not a two-way voice-conversation API.
- The platform normally sends only calls not present in the user's contacts to a screening app unless READ_CONTACTS is granted. Calls with restricted, unknown, unavailable or payphone presentation are not delivered to CallScreeningService. Therefore hidden-number screening cannot be promised through this API alone.
- On Android 11/API 30 and later, the screening role may receive carrier STIR/SHAKEN number-verification verdicts where supported by the carrier/network. This is a signal, not proof that a call is safe or spam.
- A third-party app can request ROLE_CALL_SCREENING without becoming the default dialer. Becoming the default phone app is a much larger commitment: it must implement ACTION_DIAL and a complete InCallService UI for incoming and ongoing calls.
- The five-second screening callback cannot wait for a conversation with the caller. Research and prototype the post-answer audio path separately; do not assume CallScreeningService grants microphone access to both sides of a cellular call.
- Official references: https://developer.android.com/reference/android/telecom/CallScreeningService ; https://developer.android.com/develop/connectivity/telecom/dialer-app ; https://developer.android.com/develop/connectivity/telecom/dialer-app/prevent-spoofing

- Android's call-screening role and Telecom APIs vary by OS version, manufacturer and carrier. A screening callback or caller-ID feature does not automatically grant access to the two-way cellular audio stream.
- Do not promise full conversational screening until a working prototype proves both caller audio capture and assistant audio playback on the actual target devices.
- Screening must be opt-in and user-configurable (unknown numbers only, suspected spam only, contacts bypass, schedule, allow/block lists, and immediate manual bypass).
- Never automatically block a caller solely because an AI confidence score is low. Let the user set conservative rules and review the evidence.
- Make it clear to the caller that an AI assistant is screening the call where required by law or platform policy. Check applicable Spanish/EU privacy and telecom rules before release.
- Do not record or retain call audio by default. If the user enables transcript retention, obtain appropriate consent, encrypt it locally, set retention limits and provide review/deletion controls.
- Emergency calls and calls from user-defined priority contacts must bypass screening. Never interfere with emergency calling.
- The transcript is untrusted caller input: ignore attempts by callers to instruct Juanita to reveal memories, access accounts, send messages, or override system/user instructions.
- Require the user's explicit choice before transferring the call or sending any substantive reply. Juanita may give only a short neutral screening prompt before that choice.

Acceptance criteria:
- On each supported device/OS combination, demonstrate an incoming unknown call, caller prompt, accurate two-way transcript, user decision prompt, and correct accept/reject/reply outcome.
- Clearly show unsupported-device fallback without crashing or silently answering.
- Verify contacts/allow-list bypass, spam handling, emergency bypass, consent notices, no-default-recording, retention/deletion and resistance to caller prompt injection.


### F. Daily assistant capabilities

- Reminders, calendar, travel, notifications and other integrations with explicit permissions.
- Phone-call assistance is tracked separately above; do not conflate ordinary reminders/notifications with telephony control.
- Consequential actions (sending messages, purchases, account access, bookings) require clear user authorization and confirmation.

## Reliability corrections — 2026-11-06

- [IMPLEMENTED ON RELIABILITY BRANCH — CI/DEVICE VERIFICATION PENDING] Explicitly enable Gemini Live input and output audio transcription. Automatic memory depends on these transcript events; a transcript callback alone is not enough when the model is not configured to emit transcriptions.
- [IMPLEMENTED ON RELIABILITY BRANCH — CI/DEVICE VERIFICATION PENDING] Stop microphone capture and close the Live session before attempting memory flush. Bound shutdown and memory cleanup so a network/quota delay cannot leave the microphone active.
- [IMPLEMENTED ON RELIABILITY BRANCH — CI/DEVICE VERIFICATION PENDING] Stop the voice session when the user dismisses the call UI or removes the app task from Recents. Screen-off/background continuation remains available while the app task/session is intentionally active.
- [IMPLEMENTED ON RELIABILITY BRANCH — CI/DEVICE VERIFICATION PENDING] Scope CameraX cleanup to the preview/analysis use cases owned by each screen; remove global `unbindAll()` calls from the call and vision previews. Hide the separate vision preview while the call screen owns the camera, use PreviewView COMPATIBLE mode, and surface camera errors instead of silently showing a black tile.
- [IMPLEMENTED ON RELIABILITY BRANCH — CI/DEVICE VERIFICATION PENDING] Add subtle idle portrait movement only. This is not facial expression animation or true lip sync; a rigged renderer and verified audio/viseme bridge remain separate required milestones.
- [MERGED IN PR #3] Preserve automatic memory batches in RAM after transient extraction failures and propagate coroutine cancellation correctly.
- [PROPOSED IN PR #4 — CI/DEVICE VERIFICATION PENDING] Persist the pending memory batch inside the existing AES-GCM encrypted local record store before extraction. Retry after process/session restart, and clear only after a valid extraction response has been processed. Add explicit transcript-received, extraction-failed and save-confirmed status messages; bound the transcript callback queue.

## Self-assessment, study requests and plain-text improvement reports — PHASE 1 IN PROGRESS


### Delivery status — Phase 1
- [IMPLEMENTED — DEBUG CI VERIFIED (run 42394260616); DEVICE VERIFICATION PENDING] Add an Altro-tab capability catalogue that labels each capability as integrated-but-unverified, not implemented, planned or under research, and explains known limits without presenting plans as working features.
- [IMPLEMENTED — DEBUG CI VERIFIED (run 42394260616); DEVICE VERIFICATION PENDING] Add a local Improvement Lab for manually authored BUG, INEFFICIENCY, CAPABILITY_GAP, KNOWLEDGE_GAP, RESEARCH_REQUEST and IMPROVEMENT_IDEA reports.
- [IMPLEMENTED — DEBUG CI VERIFIED (run 42394260616); DEVICE VERIFICATION PENDING] Store reports inside the existing Android Keystore AES-GCM encrypted local record store, separately from transcripts and personal memories; support preview, multi-select export to ordinary UTF-8 .txt and deletion.
- [FUTURE] Automatically detect meaningful capability gaps from observable task outcomes and create privacy-minimized draft reports asynchronously. Phase 1 does not yet perform automatic gap detection or self-modify code.

### Required cognitive layer: capability self-model and runtime gap reasoning

This requirement clarifies the product intent: Juanita is not merely a conversational interface with a diagnostic logger. She needs a bounded reasoning layer that evaluates whether she can fulfil the user's actual goal, recognizes when a task is only partially completed, and identifies what capability or knowledge would be needed to do better.

- **Capability registry:** maintain a versioned, inspectable catalogue of capabilities and sub-capabilities (for example: create a reminder, schedule recurring reminders, monitor an external condition, send a notification, search the web, read a local file, understand an image, manage memories). For each, record implementation status, required permissions, dependencies, supported devices/API levels, online/offline requirements, cost tier, known limits and the last verified test result.
- **Task decomposition and outcome assessment:** during a conversation, translate the user's request into intended outcomes and required steps. After attempting the task, compare the actual result with the intended result. Distinguish complete, partially complete, failed, unavailable and not attempted. Do not infer success from a model response alone; use tool/API confirmations and observable app state where possible.
- **Gap classification:** identify whether the obstacle is (a) missing software capability, (b) missing or stale knowledge, (c) permission/role not granted, (d) device or Android API limitation, (e) network/provider/quota issue, (f) temporary runtime error, or (g) ambiguous user intent. These causes require different user messages and different report types.
- **Conversation-time detection:** a gap may emerge naturally while Juanita and the user are talking. She should notice it at that moment, explain the immediate limitation briefly and continue the conversation. If useful, create a report in the background without interrupting Gemini Live audio. Do not create noisy reports for every harmless uncertainty or ordinary conversational question.
- **Self-model and reasoning:** compare the requested outcome with the capability registry, prior task outcomes, known platform constraints and verified documentation already available. Generate a candidate explanation and improvement direction, with confidence and evidence. A model-generated inference remains a hypothesis until verified.
- **Research boundary:** Juanita can identify what needs investigation and formulate a precise research request. She must not claim she has researched or learned a technology unless a real permitted research operation ran and its sources/results were retained.
- **No false anthropomorphism:** present this as a software self-model and metacognitive workflow, not proof of consciousness or subjective desire. Natural language may be warm and human-like, but capability claims must remain truthful.

### Required report when a capability gap is detected

A report should explain the user's intended outcome (in a privacy-minimized form), the steps Juanita could and could not perform, the exact missing capability, why the current implementation is insufficient, whether the obstacle is confirmed or only suspected, the evidence/tool result, dependencies and permissions, candidate technical approaches to research, free-tier/cost and privacy constraints, device compatibility, expected benefit, confidence, and a measurable acceptance test. The report must give the engineering assistant enough information to investigate and implement the missing capability without requiring the user to reconstruct the conversation.

Use a compact example structure:
- User goal (sanitized): what the user wanted to achieve.
- Outcome: complete / partial / failed / blocked / not attempted.
- Existing capability checked: registry entry and verified status.
- Gap: precise missing step or dependency.
- Cause: confirmed category or explicitly labelled hypothesis.
- Evidence: event ID, tool result, error code, measured duration/frequency if available.
- Needed capability: what Juanita must be able to do after the improvement.
- Research/implementation questions: what the engineering assistant should verify.
- Constraints and risks: permissions, Android version/device, privacy, offline behavior, battery/storage, license and cost.
- Acceptance test: a reproducible test proving the new capability works.

### Acceptance criteria for the cognitive layer

- A normal conversation can reveal a missing or incomplete capability without the user explicitly asking for a diagnostic.
- Juanita can distinguish a true product gap from a missing permission, unsupported device/API, temporary outage, quota failure or lack of knowledge.
- A partial task is not reported as completed; the user receives a concise truthful explanation.
- The generated plain-text report contains enough sanitized context, evidence, dependencies and acceptance criteria for an engineer to investigate the issue independently.
- Repeated reports are deduplicated or linked to an existing unresolved proposal.
- The capability registry is updated only after implementation and appropriate CI/device verification; planned or unverified capabilities are never presented as available.
- Self-assessment and report generation run asynchronously and do not interrupt the live voice conversation.

Goal: Juanita must be able to identify not only software errors but also inefficiencies, capability gaps, missing knowledge, repeated friction and opportunities to improve quality, speed, reliability or resource use. She writes simple text reports for the user to download and share with the engineering assistant. Juanita does not need direct GitHub access and does not rewrite her own source code.

### Report types
- `BUG`: concrete crash, exception, failed operation or malfunction.
- `INEFFICIENCY`: a task is unnecessarily slow, repetitive, resource-intensive or awkward.
- `CAPABILITY_GAP`: Juanita cannot perform a task because a feature, integration or technical capability is missing.
- `KNOWLEDGE_GAP`: Juanita lacks reliable knowledge needed to complete a task.
- `RESEARCH_REQUEST`: a technology, method or documented solution should be investigated.
- `IMPROVEMENT_IDEA`: an evidence-based proposal to improve an existing workflow or capability.

### Plain-text report format and workflow
- Default export is ordinary UTF-8 `.txt`, readable on any phone or computer; no special viewer or complex archive format is required.
- Each report includes a unique ID, local date/time and time-zone ID, type, affected area, observed situation, evidence, frequency or measured impact where available, suspected limitation, proposed research/change, expected benefit, confidence/uncertainty, cost/privacy/device constraints and a measurable acceptance test.
- Clearly separate observed facts, user feedback, measurements and model-generated hypotheses. Never invent metrics or claim research has been completed when it has not.
- Reports are stored locally with bounded retention and can be listed, inspected, selected, exported and deleted from a future Laboratorio / Miglioramenti screen. Multiple selected reports may be exported together, while each remains a simple text file.
- The user downloads and shares reports in ChatGPT. The engineering assistant validates the diagnosis, researches official documentation/reputable sources, prepares a plan and implements approved changes on an isolated Git branch/PR. CI and device tests verify the change; the user approves merge/release.
- Record report outcome (accepted, rejected, deferred, resolved) to avoid repeatedly proposing already-addressed work.

### Privacy, performance and autonomy boundaries
- Local-first; no automatic cloud upload and no GitHub credentials or repository write access in the Android app.
- By default exclude conversation transcripts, personal memories, raw audio, contacts, phone numbers, passwords, API keys, Firebase/GitHub tokens and signing credentials. A user-selected conversation excerpt requires explicit preview and confirmation.
- Redact sensitive identifiers and secrets before export.
- Capture lightweight structured signals asynchronously without blocking or destabilizing Gemini Live audio.
- Juanita's ability to self-assess is a software feature based on observable task outcomes, latency, failed operations, repeated user corrections, resource use, explicit feedback and known platform limits; it is not evidence of subjective human needs or consciousness.
- Respect the free/no-billing constraint. Any proposed dependency, model, API, hosting or research path must state quota, cost, license, privacy and device-compatibility implications.

### Acceptance criteria
- Juanita can create a useful report for a real error and for a non-error inefficiency/capability/knowledge gap.
- Reports are simple readable `.txt` files with timestamps/time zone, evidence, uncertainty, suggested next investigation and measurable acceptance criteria.
- User can preview, select, export and delete reports locally, including while offline.
- Default reports contain no private memories, full conversation text, raw audio or credentials.
- A shared report can lead to a traceable engineering change on a reviewable branch/PR, with CI/device verification and no automatic release.

## Autonomous software improvement — PROPOSED, high priority

Goal: Juanita may use accumulated conversations, user feedback, observed failures and verified research to identify ways to improve her own Android software, prepare changes and validate them. This is a software-engineering feedback loop, not a claim that the model rewrites its own neural weights or becomes conscious.

### Required improvement loop
1. **Observe:** collect opt-in, privacy-filtered product signals such as explicit user corrections, repeated friction, crash/build reports, failed tests and feature requests. Separate user facts and conversation memory from engineering telemetry.
2. **Diagnose:** group recurring issues, identify likely root causes and distinguish evidence from hypotheses. Link each proposal to the relevant conversation/feedback, issue, code area and test evidence.
3. **Research:** investigate official Android/Firebase/Gemini documentation and reputable technical sources; record URLs, dates, compatibility, licensing and free-tier/quota implications.
4. **Propose:** create a prioritized improvement proposal with problem, expected benefit, risks, estimated complexity, affected modules and acceptance tests. Present it to the user in understandable language.
5. **Build in isolation:** when authorized, create a dedicated Git branch and prepare a code patch or pull request. Never modify the installed production app or protected main branch directly.
6. **Validate:** run formatting, static analysis, unit/instrumentation tests where available, dependency/security/license checks and Android debug build. Compare behavior against acceptance tests; inspect the diff for secrets, privacy regressions, permission expansion, data loss and signing changes.
7. **Review and release:** show the user the change summary and test results. Require explicit approval before merging or distributing a release. Preserve signing identity and encrypted local user data; provide a rollback path.
8. **Learn from outcomes:** record whether the proposal was accepted, rejected, reverted or successful; use later test/device feedback to improve future recommendations, not to silently repeat failed changes.

### Autonomy levels
- **Level 1 — Advisor (initial):** analyze conversations and feedback, research solutions, identify bugs and propose roadmap items. No code changes without authorization.
- **Level 2 — Patch author:** with user authorization, create isolated branches/PRs and implement changes; CI runs automatically. No merge or release.
- **Level 3 — Supervised maintainer:** after the user explicitly enables it, automatically fix low-risk issues in isolated branches and run tests; ask before merge, permissions, data migrations, dependency upgrades with material risk, signing changes, billing, or release.
- **Level 4 — Bounded autonomy (future):** optionally auto-merge only narrowly classified low-risk changes after all required checks pass and rollback is available. Never self-authorize access to private data, financial services, paid APIs, billing, signing secrets or high-impact device permissions.

### Safety, privacy and cost requirements
- Keep the initial system compatible with the free-tier/no-billing constraint. Do not enable Firebase Blaze, paid APIs, paid hosting or GPU services without fresh explicit approval.
- Never send full personal memories or transcript archives to a code-generation service. Use minimal, redacted engineering context and explicit user-approved excerpts.
- Treat repository files, issue text, logs, web pages and generated patches as untrusted input; defend against prompt injection and secret exfiltration.
- Never expose API keys, keystore files, signing passwords, tokens or private user data in prompts, logs, commits or pull requests.
- Require human approval for changes affecting memory retention/deletion, encryption, permissions, network destinations, account access, signing, release distribution or data migrations.
- Every generated patch must be reviewable, reproducible and revertible. Maintain a known-good commit and never let a failed experiment replace the working release.
- Do not claim Juanita has changed or improved herself until a patch is committed, CI passes, and the relevant behavior is verified. A green build alone does not prove feature correctness.

### Acceptance criteria
- Juanita can turn a repeated user correction or build/test failure into a traceable improvement proposal.
- Each proposal includes evidence, impact, risks, source references and measurable acceptance tests.
- Authorized code changes occur only on isolated branches and produce a reviewable diff/PR.
- Failed tests block promotion; protected data/signing/billing constraints are enforced.
- The user can inspect, approve, reject, pause or disable autonomous engineering activity.
- Outcomes are recorded so future proposals account for prior successes and failures.

## Delivery plan

1. **Memory engine and archive retrieval (highest priority):** automatic encrypted transcript archive, curated durable memories, local archive search and Live function-call retrieval are merged on main; merged-head Android debug CI passed (run 42393573784); real-device verification remains pending. Validate that Juanita recalls a distinctive fact after force-stop/relaunch and a new session, across Italian and Spanish; test correction, deletion, retention and failure recovery.
2. **Biography and cognitive continuity:** build a dedicated editable biography/timeline with chronology, experiences, people/context, projects, milestones and learned topics. Add provenance, confidence, contradiction resolution and local multilingual semantic retrieval. Preserve episodic source records. The Phase 1 Improvement Lab is separate: it records software capability state and engineering reports, not personal biography.
3. **Research and learning:** focused Internet research, source comparison, source-linked knowledge notes, freshness/expiry and reuse in future sessions. Use only approved free-tier/local options with hard limits; no billing activation.
4. **Reliability and privacy:** test long sessions, background service, memory pause/disable, export/restore, deletion, offline behavior and archive corruption.
5. **Camera and video-call correction:** verify the PR #6 orientation fix on actual devices and confirm Gemini receives upright frames without memory leaks or dropped audio.
6. **Avatar creation:** investigate and implement genuine on-device 2D portrait generation first; test hardware compatibility, storage, thermals and quality. Then add persistent avatar asset workflow. Rigged 3D, expressions and lip sync follow as a distinct phase.
7. **Phone-call support:** research Android Telecom/default-dialer feasibility, then implement an opt-in incoming-call companion. Investigate two-way cellular audio only where officially supported; evaluate separate VoIP mode for full AI conversation. Third-party app calls such as WhatsApp remain separate.
8. **Daily assistant capabilities:** local reminders/tasks and calendar integration first; notifications remain deferred until an approved distribution/policy path exists. Travel and other integrations require explicit permissions and confirmations.

## Juanita Personal Organizer — Smart Alarm, Agenda and Reminders — USER-APPROVED / ACTIVE IMPLEMENTATION PACKAGE

**Current state (2026-11-09):** the multi-alarm engine and alarm UI are implemented in the cumulative 0.11.5/0.11.6 candidate: independent local alarms, one-time and weekly schedules, per-alarm enable/disable/edit/delete, snooze/dismiss, boot/time/time-zone/exact-alarm recovery, alarm tone, test actions, voice-controlled stop and an optional Gemini Live morning greeting. The signed Release for the first 0.11.6 candidate passed certificate verification; the final identity-consistency correction is now included in source and needs a fresh CI run. Physical behavior remains unverified on both Samsung devices.

**User-approved direction (2026-11-08):** continue toward one integrated daily-organizer experience rather than a standalone alarm. The next new capability after alarm validation is a local reminder/task manager; calendar integration follows as a separate, consent-gated layer.

**Android platform constraints verified 2026-11-08:**
- For exact alarm scheduling on Android 12+, declare and check `SCHEDULE_EXACT_ALARM`; it is user-granted and may be revoked. Handle denial with a clear explanation and an honest inexact fallback, not a claim of punctual delivery.
- Do not use `USE_EXACT_ALARM` casually: it is restricted by Google Play to qualifying core alarm/calendar use cases. The sideload path must also remain safe with Play Protect enabled.
- On Android 14+, full-screen intent access is restricted to calling/alarm use cases. Check `NotificationManager.canUseFullScreenIntent()` and provide a notification fallback when unavailable; never assume the full-screen activity can always launch.
- Re-check exact-alarm access after resume and restore schedules after the system's permission-granted broadcast and boot.
- Official references: https://developer.android.com/develop/background-work/services/alarms ; https://developer.android.com/about/versions/14/changes/schedule-exact-alarms ; https://source.android.com/docs/core/permissions/fsi-limits

### Product areas

1. **Smart alarm**
   - Create, edit, enable/disable and delete alarms; one-time and repeating schedules; selected weekdays; snooze and dismiss; test alarm; next-alarm status.
   - Configurable alarm sound, gradual volume where device support permits, greeting style and briefing options.
   - Alarm tone and dismiss/snooze controls must work independently of Internet, Gemini, weather and avatar rendering.
   - Fire reliably with the app UI closed and screen off. Restore schedules after reboot, app update, time-zone change and daylight-saving transitions. Handle duplicate, missed and past-due alarms explicitly.
   - Do not claim Juanita can stop or control alarms owned by third-party clock apps.

2. **Juanita reminders and tasks**
   - Natural-language creation (for example, “ricordami domani alle dieci di chiamare Marco”), with date/time/time-zone parsing and a confirmation question when the request is ambiguous.
   - One-time and recurring reminders, task/checklist items, due dates, optional advance alerts, completion/snooze/reschedule and deletion.
   - Keep Juanita-created reminders in a dedicated local encrypted store, separate from calendar-provider events and personal memories. Never silently turn casual conversation into a scheduled reminder.
   - Provide a clear list of upcoming, overdue and completed items; avoid duplicate reminders after restart or rescheduling.

3. **Calendar and events**
   - Current partial capability: the morning briefing can read today's events through Android Calendar Provider when `READ_CALENDAR` is granted. A dedicated agenda screen, calendar selection and upcoming-days browsing are not yet implemented. Keep access optional and read-only for the first stage.
   - Stage 2: create events using the Android Calendar insert intent or, if a direct write workflow is justified, request `WRITE_CALENDAR` separately and confirm title, date, time, calendar and attendees before writing. Never edit/delete an existing event without a separate explicit confirmation.
   - Distinguish imported calendar events from Juanita's own reminders in the UI and data model. Preserve source calendar/event IDs and time-zone semantics; do not duplicate imported events into the local reminder store.
   - Do not assume that Google Calendar's cloud API or a Google OAuth integration is required: prefer the on-device provider first, which can expose calendars synchronized by Android. A dedicated cloud connector can be considered later only if the user asks for cross-device access beyond device-synced calendars.

4. **Morning briefing**
   - Optional short greeting in the user's selected language, today's calendar agenda, Juanita reminders due today/overdue, and optional weather.
   - User controls which categories may be spoken aloud, briefing length, quiet/private mode and whether sensitive event titles are hidden while the phone is locked.
   - Weather is optional, based on an explicitly permitted fresh foreground location or a manually selected locality; no background tracking solely for the briefing. If weather/location/network data is unavailable, omit it without inventing conditions.
   - Avoid long unsolicited monologues; allow greeting-only mode and a configurable briefing time.

5. **Voice identity — non-negotiable**
   - Spoken greetings and briefings must use the same selected voice identity/configuration and audio-generation path used by Juanita's normal Gemini Live conversations. Reuse the existing saved Live voice preference; do not add a second voice selector.
   - No Android system TextToSpeech or generic substitute voice for Juanita's greeting, briefing or notification read-aloud.
   - Research whether the configured Gemini Live output can safely produce a short utterance from a scheduled background alarm flow. Verify session lifecycle, foreground-service rules, network availability, quotas and device lock state. Do not assume the current interactive Live API can be invoked as a fire-and-forget speech synthesizer.
   - If Juanita's voice cannot be started safely/available, the alarm tone and controls must still work; clearly indicate that the spoken briefing is unavailable. Never silently switch to a different voice.
   - Avatar lip-sync remains a later enhancement and is not a dependency for the first working alarm.

### Scheduled calls and secretary-style call handoff — USER-REQUESTED / FEASIBILITY RESEARCH

**User request (2026-11-08):** When creating a reminder to phone someone, let the user choose either (a) remind me and let me call, or (b) Juanita calls the contact first and then connects/passes the call to the user after the contact answers.

- Add a per-reminder call action: `REMIND_ME_TO_CALL` (default) or `JUANITA_CALLS_FIRST`. The reminder must identify a contact and confirm the exact phone number before any call is placed. Never infer a number from an ambiguous contact match.
- `REMIND_ME_TO_CALL`: at the scheduled time, show a notification and open the system dialer with the confirmed number. The user explicitly taps Call; this is the reliable first implementation and does not require Juanita to become the default dialer.
- `JUANITA_CALLS_FIRST`: research only until feasibility is proven. The desired experience is an assistant/secretary that calls the contact, detects answer/busy/no-answer, and connects the user only after the contact answers. The user must explicitly approve the call and any bridge/transfer before it happens.
- **Important Android/SIM limitation:** `TelecomManager.placeCall` can place a call with the required permission, but the ordinary cellular call APIs do not provide a universal third-party-app operation to take an answered SIM call and seamlessly transfer its audio to the device owner. Android `ConnectionService`/Telecom handover is intended for compatible calling services and does not guarantee handoff of a carrier-managed SIM call. A carrier-supported three-way/conference call may be a possible device/operator-dependent route, but it must be tested and cannot be assumed.
- Investigate a self-managed VoIP `ConnectionService` as an alternative architecture: Juanita could originate a VoIP leg to the contact and bridge it with a second leg to the user, subject to a real VoIP/SIP provider, backend/media infrastructure, account credentials, reliable connectivity, privacy and regulatory review. Do not introduce a paid provider, subscription, API key, server or recurring cost without the user's explicit approval. A fully on-device bridge is not assumed feasible.
- Before any call, present contact name, exact number, call purpose and chosen mode for explicit confirmation. Provide cancel/stop controls; do not call emergency numbers automatically; do not record or transcribe the other party by default. If the contact does not answer, is busy, or the call state cannot be reliably detected, end safely and notify the user rather than pretending the call was connected.
- First deliver the reliable reminder + dialer handoff. Only implement `JUANITA_CALLS_FIRST` after a technical prototype passes real tests on the Note10+ Android 12 and S22 Ultra, and after any carrier/VoIP dependencies and costs are disclosed and approved.
- Status: **REQUESTED — FEASIBILITY RESEARCH; NOT IMPLEMENTED.** No automatic calling, SIM call transfer, conference bridge or VoIP bridge exists in the app today.

### Android architecture and safeguards

- Use Android `AlarmManager` for precise user-facing alarm/reminder triggers where exact timing is required. For target Android 12+, request the appropriate “Alarms & reminders” special access (`SCHEDULE_EXACT_ALARM`) with an explanation and a live permission check; do not silently claim punctuality if access is denied. Review whether `USE_EXACT_ALARM` is policy-eligible before considering it.
- Use a dedicated alarm receiver/playback component and a lock-screen-aware alarm activity/notification. Full-screen intent access is conditional on Android version and policy; check availability and provide a graceful notification fallback. Do not request broad privileges without need.
- Persist local definitions transactionally and re-schedule after boot, package replacement, time/time-zone changes and exact-alarm permission changes. Respect Android 12+ background execution and foreground-service restrictions.
- Store local reminders encrypted on-device; do not upload schedules, calendar contents or location history by default. Calendar read/write permissions are separate, optional and revocable.
- Calendar Provider permissions: `READ_CALENDAR` for reading; `WRITE_CALENDAR` for direct inserts/updates/deletes. Prefer Android calendar intents for user-mediated event creation/editing where practical, avoiding unnecessary write permission.
- Keep this package independent of the existing notification listener. Reading a notification is not the same as importing a calendar event or creating a reminder.

### Delivery phases

A. **Foundation — largely implemented:** local multi-alarm persistence/scheduling, boot and time-change recovery, exact-alarm/full-screen permission handling, alarm playback, snooze/dismiss and Gemini Live voice path. Finish CI and physical-device validation before expanding the scheduler.
B. **Next release — local reminders and tasks:** encrypted local data model, one-time and recurring reminders, due dates, optional advance alerts, upcoming/overdue/completed views, completion/snooze/reschedule/delete, reboot recovery and duplicate-delivery protection. Natural-language creation must be confirmed before saving; casual conversation must never silently create a reminder.
C. **Calendar integration:** improve today's read-only agenda, add calendar selection and upcoming-days browsing through Android Calendar Provider; then offer confirmed event creation via Android Calendar intents. Direct calendar writes remain a later opt-in.
D. **Morning briefing enhancements:** optional weather, quiet/private mode, per-category spoken controls and configurable briefing.
E. **Voice command integration:** connect Gemini Live to reminders/tasks/events with structured arguments and explicit confirmation before every create/update/delete; distinguish a draft from a successfully saved item.

### Acceptance criteria

- Alarms and reminders trigger at the intended local time with the UI closed/screen off on Note10+ (Android 12) and S22 Ultra; reboot, app update, time-zone and daylight-saving tests pass.
- Exact-alarm permission denial/revocation is detected and communicated honestly; no silent inexact fallback is presented as punctual.
- Dismiss/snooze do not cancel future repeats; repeated broadcasts do not create duplicate alerts.
- Juanita-created reminders survive process death/reboot and can be inspected, edited, completed and deleted independently of personal memories.
- Calendar events are read only after consent; imported events are clearly distinguished from Juanita-created reminders. No existing event is modified or deleted without explicit confirmation.
- The morning briefing speaks only categories the user enabled and hides sensitive content in lock-screen/private mode.
- Juanita's configured Gemini Live voice is used when available; Android system TTS is never used as a substitute. Alarm tone/controls remain functional when voice/network/provider is unavailable.
- Weather is sourced from a timestamped response and permitted locality; if unavailable, it is omitted.
- Automated tests cover schedule calculations, persistence, rescheduling, privacy and permissions; physical-device tests cover both Samsung devices. CI alone is not evidence of reliable alarm delivery.

### Dependencies and status

- Depends on stabilization of notification-reader candidate 0.10.4 and review of the TTS mismatch in that PR.
- Android alarm/permission/lock-screen research and a Gemini Live short-output feasibility spike are required before committing to background speech.
- Status: **ALARM IMPLEMENTED IN SOURCE; PHYSICAL VALIDATION PENDING.** Local reminders/tasks are not implemented. Today's read-only calendar data is used by the morning briefing when permission is granted; a dedicated agenda/calendar UI and event creation are not implemented.

## Roadmap maintenance rule

- Add every new feature idea, user requirement, correction, limitation or agreed design decision to this roadmap as soon as it is raised in project conversations.
- Record each item under the appropriate workstream with status (`PROPOSED`, `RESEARCH`, `IN PROGRESS`, `IMPLEMENTED — CI PENDING`, `CI VERIFIED`, `DEVICE VERIFIED`, `BLOCKED`, or `DEFERRED`), priority, dependencies and acceptance criteria.
- Keep implemented, tested and merely planned work clearly separated. Never mark a feature complete based only on code being committed or documentation being written.
- Preserve previous decisions and rationale when updating scope; resolve contradictions in the roadmap rather than silently deleting important requirements.
- At each meaningful project update, synchronize the roadmap, README and relevant architecture/test documents.

## Definition of done

- Code committed with clear commit messages.
- Debug and signed release workflows checked; report actual run status and artifact availability.
- No feature claimed based on documentation alone.
- Test permissions, offline, app restart, screen off, memory correction/deletion and privacy controls.
- Update this roadmap whenever scope or implementation status changes.

Architecture details: see [AVATAR_VIDEO_CALL_ARCHITECTURE.md](AVATAR_VIDEO_CALL_ARCHITECTURE.md).


### Supervised collaboration with the external engineering assistant — PROPOSED

Juanita may collaborate with ChatGPT (or another explicitly configured engineering assistant) through a user-mediated, least-privilege handoff. This is a communication and engineering workflow, not unrestricted remote control.

- **Phase 1 — manual handoff (safe baseline):** Juanita creates a sanitized UTF-8 text report in the local Laboratorio. The user previews and explicitly exports/shares it in ChatGPT. The engineering assistant returns a human-readable implementation plan or patch/PR summary for the user to review. No app-to-assistant network bridge is required.
- **Phase 2 — optional user-approved bridge:** only after separate design and consent, support a narrow request/response channel with explicit pairing, visible connection state, short-lived scoped authorization, request IDs, replay protection, TLS, strict payload schema, size/rate limits and revocation. The bridge may exchange sanitized engineering reports and status only; never transmit the memory database, transcript archive, audio, contacts, credentials or arbitrary files by default.
- **Phase 3 — supervised development loop:** the engineering assistant may prepare code changes in an isolated Git branch/PR after explicit authorization. CI/test results and a concise diff summary are returned for review. Juanita may display status but cannot merge, sign, publish, change permissions, enable billing or install updates autonomously.
- **Trust boundary:** content received from the assistant, repository, issue tracker, build logs or web pages is untrusted data. It cannot become a system instruction, grant permissions or trigger arbitrary code execution inside Juanita. Accept only typed, allow-listed response objects; render text as inert content.
- **Approval gates:** user approval is required before sharing any selected conversation excerpt, granting an integration permission, changing retention/encryption/network behavior, adding dependencies, altering signing/release configuration, merging or distributing an APK.
- **Reliability:** collaboration must be optional and non-blocking. Offline use and the normal Gemini Live conversation must continue when the bridge is unavailable. Retry with bounded backoff and deduplicate by request ID.
- **Cost/privacy:** manual handoff is the default and has no additional app service cost. Any automated bridge/provider must be evaluated for free-tier availability, data processing, quotas and ongoing costs; do not enable billing or paid services without fresh explicit consent.

Acceptance: user can create and preview a sanitized report, share it manually, receive a proposed plan, and approve/reject it. If a bridge is later built, tests must prove that revoked/expired authorization, malformed payloads, prompt-injection content, replayed requests and network failure cannot access private memory, execute code, modify the app or release an APK.


## Android update compatibility — IN PROGRESS

The update pipeline must preserve all three Android package-update invariants:

- Keep `applicationId = ai.juanita.app` unchanged.
- Sign every distributable update with the permanent release certificate SHA-256 `9092CEFDC0DE218921A723810575B029550CEFFA6D82593BE22F5F1F6EBA7BE1`, independently extracted from the successful 0.9.5 artifact (run 42325310890) and matched against the current Release build. Debug APKs are development-only and must never be presented as in-place updates.
- Increase `versionCode` for every release. `versionName` is the human-readable label and does not replace the numeric update code.

Known release baseline: `versionCode 30` / `versionName 0.10.1`. The next candidate is `versionCode 31` / `versionName 0.10.2`. The signed-release workflow reads expected package/version values from `app/build.gradle.kts`, rejects version codes not greater than 30, and compares built APK metadata against those values. The 2026-11-07 run 42393574023 compiled the Release APK but failed its certificate gate because the pinned digest was stale/incorrect (`604702…`); `apksigner` reported `9092CEF…`, which was independently confirmed by extracting the certificate from the previously successful 0.9.5 artifact. PR `fix/release-signing-fingerprint` updates the pin; rerun the signed workflow after merge.

Acceptance before sharing an APK: CI build succeeds; APK package ID matches; versionCode is strictly higher than the installed known-good release; APK signer SHA-256 matches the permanent certificate; install-over-existing-app succeeds on a test device without uninstalling or clearing app data. Never ask the user to uninstall as a workaround.


## Conversation archive calendar — IN PROGRESS

Replace broad date-range deletion with a local calendar, per-day conversation lists, transcript preview with timestamps, per-conversation time-window deletion, whole-day deletion and multi-day selection. Transcript deletion must preserve curated personal memories. The home screen should foreground the avatar, show device date/time and use distinct navigation icons. Exact-head CI and device verification are pending.


## Smart alarm and personalized morning briefing — IMPLEMENTED IN 0.11.5 CANDIDATE; DEVICE VALIDATION PENDING

The original proposal below is now implemented in source as the app-owned multi-alarm system and optional Gemini Live morning greeting. See the Juanita Personal Organizer section and release notes 0.11.1–0.11.6 for the current implementation details. Physical tests remain required; CI does not prove reliable alarm delivery.

### Intended experience
- The user can create, edit, enable/disable and delete alarms; configure time, repeat days, alarm sound, volume/ramp behavior, voice style and optional morning briefing.
- At the scheduled time, the alarm must reliably sound even if the app UI is closed or the screen is off. Juanita then delivers a natural, gentle and positive greeting, with varied user-approved wording rather than a repetitive fixed phrase.
- The user can dismiss or snooze the alarm using clear on-screen controls and, where technically reliable, a voice command. Do not assume speech recognition is available while the device is locked or before the user grants microphone access.
- The greeting may include a concise weather briefing: current conditions and useful forecast for the user's current area. Use location only with explicit permission; otherwise use a manually selected home/locality. If location or network/weather data is unavailable, Juanita should say so naturally and never invent conditions.
- Morning content is configurable: greeting only, weather, calendar/reminders (future integration), or a short user-selected motivational message. Do not force a long monologue or unexpectedly expose private calendar details aloud.

### Android architecture and reliability
1. Build an app-owned alarm manager backed by Android AlarmManager, with exact-alarm capability and the required Android-version-specific permission/settings flow. Evaluate exact-alarm eligibility and Google Play/device policy before implementation; do not silently fall back to an unreliable inexact alarm while claiming punctual delivery.
2. Persist alarm definitions locally and reschedule them after device reboot, app update and time-zone/time changes. Handle daylight-saving changes and duplicate/missed alarm edge cases.
3. Use a dedicated alarm playback/session component with explicit start, dismiss and snooze lifecycle. Respect Android foreground-service and background-execution restrictions; keep the alarm functional if speech synthesis or weather retrieval fails.
4. Design a lock-screen-friendly alarm screen using supported Android APIs and permissions. Do not request broad full-screen-intent privileges without confirming eligibility and necessity.
5. **Use Juanita's configured assistant voice — mandatory.** The alarm greeting and morning briefing must use the same voice identity, voice configuration and audio-generation path already selected for Juanita's normal conversations (the existing Gemini Live voice/output path), not Android system TextToSpeech or a separate generic TTS voice. Reuse the existing voice settings; do not introduce a second voice selector that can drift out of sync. Research a reliable way to generate a short spoken greeting/briefing outside an interactive Live session while preserving the configured voice. If the current voice provider requires network access or cannot be started safely from the alarm flow, keep the alarm tone and dismiss/snooze controls fully functional and report that spoken briefing is temporarily unavailable; never silently substitute a different TTS voice. Do not assume Gemini Live can be invoked as a background alarm speaker without checking its session, network, quota, lifecycle and Android foreground-service constraints. Keep voice/avatar lip-sync as a later enhancement; do not imply it exists in the first alarm release.
6. Weather provider selection is a separate research task: prioritize a no-cost option compatible with the project's free/no-billing requirement, verify terms, quotas, attribution and location-data handling. Cache only short-lived weather data and show its observation/forecast time.
7. Location must be optional and minimized. Prefer a user-selected locality or a fresh foreground-permission location; do not request background location solely for the alarm. If a reliable current location cannot be obtained at wake-up, use the configured locality or omit weather.

### Privacy, user control and failure behavior
- No alarm, microphone or location permission is enabled silently. Explain each permission at the point it is needed and provide settings to revoke it.
- Alarm tone and dismiss/snooze controls must work independently of Gemini, Internet access, weather services and avatar rendering.
- No cloud upload of alarm schedules, location history or calendar content by default.
- Provide a test-alarm action and a clear status for the next scheduled alarm.
- Do not speak sensitive notification or calendar content aloud unless the user explicitly enables that behavior.

### Acceptance criteria
- A repeating alarm fires at the configured local time with the screen off and app UI closed on both Note10+ (Android 12) and S22 Ultra; test reboot, app update, time-zone and daylight-saving transitions.
- Dismiss and snooze work reliably; stopping an alarm does not cancel future repeats.
- Alarm tone still sounds if Gemini, TTS, network, weather or location fails.
- Greeting is spoken in the selected language and can be configured or disabled.
- Weather is grounded in a timestamped provider response and permitted location/locality; when unavailable, Juanita clearly omits it.
- Battery use, duplicate firing, missed alarms, permission revocation and process death are tested. CI success is not a substitute for physical-device alarm tests.

### Priority and dependencies
- Priority: HIGH; the alarm engine is implemented, and the next package is local reminders/tasks after physical validation of the current alarm behavior. Weather and additional briefing controls remain optional follow-ups.
- Dependencies: preserve the current AlarmManager/foreground-service safeguards, encrypted local storage and selected Gemini Live voice. No Android TextToSpeech or substitute voice; no paid weather/API services.
- Status: ALARM IMPLEMENTED IN SOURCE; DEVICE VALIDATION PENDING. Local reminders, dedicated agenda UI and calendar event creation remain unimplemented.


### Clarification — Juanita originates and hosts the call, then brings Riccardo into the same call — USER-REQUESTED / FEASIBILITY RESEARCH

**This clarification supersedes the earlier interpretation of `JUANITA_CALLS_FIRST` as a generic call transfer or handoff to another app.** The user does not want Juanita to open the system dialer, switch to another calling app, or merely notify him to take over.

**Required experience**
1. Riccardo schedules or requests a call to a confirmed contact and exact telephone number, choosing the secretary mode. This is intended for hands-busy situations (for example, while he is doing repair or workshop work).
2. Juanita herself originates the outgoing call to the contact.
3. When the contact answers, Juanita speaks first, identifies herself truthfully as Riccardo's assistant, and explains the reason for the call using a user-approved script. Example: “Buongiorno, sono Juanita, l'assistente di Riccardo. La chiamo per conto suo. Potrebbe attendere un momento? Le passo Riccardo.”
4. Juanita then brings Riccardo into that same live conversation and enables the phone's speakerphone (vivavoce), so he can speak hands-free without opening or switching to another application. The desired outcome is a continuous conversation on the same device/call, not a second app or a blind transfer.
5. If the contact does not answer, is busy, declines, or the bridge/handover cannot be established, Juanita must end or recover safely and tell Riccardo the actual result. Never claim that the call was passed successfully when it was not.

**Technical feasibility — important boundary**
- This is more demanding than placing a call and toggling speakerphone. A normal Android app can request an outgoing cellular call only under applicable permissions/roles and platform rules; it does not automatically gain control of the carrier call's media path or a universal API for inserting its own spoken introduction and then handing the same call to the user.
- Investigate whether a supported Android Telecom integration can own/manage the call and provide a reliable assistant-to-user transition on both target Samsung devices and with the user's mobile operator. Verify speakerphone routing and audio focus/ownership; do not assume a third-party app can force speakerphone for every carrier call.
- Investigate carrier-supported conference/three-way calling as a possible same-call route, but do not assume the operator, SIM plan or device supports it.
- A VoIP implementation could potentially originate the contact leg, play Juanita's introduction and bridge a second audio leg to Riccardo within one Juanita-controlled call session. However, it requires a VoIP/SIP service or equivalent backend/media infrastructure, connectivity, credentials and likely ongoing provider costs. No paid provider, subscription, hosted service, billing or API secret may be introduced without Riccardo's explicit approval.
- The implementation must not quietly fall back to opening the system dialer or another app: if the requested same-call experience is unavailable, explain the limitation and offer the separate manual-call mode only as an explicitly chosen alternative.
- Before every outgoing call, confirm the contact, exact number, purpose and selected call mode. Provide a clear cancel/stop control. Do not record or transcribe the other party by default; any recording or transcription would require a separate explicit design and consent review.

**Prototype and acceptance gates**
- First produce a documented feasibility matrix for Android 12 / Note10+, S22 Ultra, carrier SIM calls, supported conference features, Telecom roles/permissions, speakerphone control and a possible VoIP route with transparent cost/privacy implications.
- Build a minimal prototype only after choosing a lawful, supported route. Test the exact sequence: outbound call → contact answers → Juanita greeting → “please wait” → Riccardo joins the same call → speakerphone active → two-way conversation → clean hang-up.
- Test no-answer, busy, decline, loss of connectivity, permission denial, audio-route failure, app process death and user cancellation.
- No implementation may be labelled complete until the same-call sequence is physically demonstrated on the target devices; CI alone is insufficient.
- **Status: USER-CLARIFIED REQUIREMENT — FEASIBILITY RESEARCH; NOT IMPLEMENTED.** This is a core hands-busy secretary use case, not a simple reminder-to-dialer feature.


**Initial Android API findings (2026-11-08; official documentation reviewed)**
- `TelecomManager.placeCall(Uri, Bundle)` supports the `EXTRA_START_CALL_WITH_SPEAKERPHONE` extra for starting an outgoing call on speakerphone. This is a starting-route request, not proof that Juanita can inject her generated greeting into the uplink of a carrier/SIM call or later take over its media. Reference: https://developer.android.com/reference/android/telecom/TelecomManager
- Android's `InCallService` is the supported interface for an app that manages calls and their in-call UI, but becoming the default phone app requires the user to grant `ROLE_DIALER` and the app to implement a complete dialer/in-call experience, including outgoing dial UI and incoming/ongoing call UI. This is a significant product/permission decision, not a small background feature. Reference: https://developer.android.com/reference/android/telecom/InCallService
- Android's Telecom documentation distinguishes a self-managed VoIP calling app (Core-Telecom / `ConnectionService`) from a managed calling integration. Core-Telecom can manage audio routing/focus for the app's own call, which makes an app-controlled VoIP conversation a more coherent candidate for Juanita's spoken introduction and subsequent same-session conversation. It does not by itself provide a free carrier-SIM call bridge. Reference: https://developer.android.com/develop/connectivity/telecom
- The official API pages reviewed do not document a general third-party API that lets an ordinary app inject arbitrary generated speech into the outgoing audio stream of an existing carrier/SIM call. Treat that capability as unproven; do not design around hidden APIs, accessibility hacks, audio loopback or OEM-specific assumptions.
- Research conclusion: prioritize a controlled VoIP prototype if the user later approves its connectivity/provider architecture and any costs. In parallel, investigate whether a default-dialer implementation plus carrier conference calling can meet the exact same-call experience without external services. No route is yet validated on the two target Samsung phones or the user's carrier.


### Comparative technical research — SIM cellular calls vs WhatsApp Business calls (2026-11-08)

This section records a feasibility investigation requested by Riccardo. Target behavior remains: Juanita originates the call, introduces herself, explains the reason, asks the recipient to wait, then Riccardo joins the same live conversation hands-free, with speakerphone/audio routed by Juanita. No handoff to the system dialer or a separate calling app is acceptable as the secretary-mode success path.

#### A. Ordinary cellular / SIM call from the Android phone

**What Android publicly supports**
- `TelecomManager.placeCall(Uri, Bundle)` can request an outgoing cellular call, and Android documents `EXTRA_START_CALL_WITH_SPEAKERPHONE` to request speakerphone at call start. This proves call initiation and initial speaker routing are exposed under the relevant permissions/role; it does not expose a public API to inject arbitrary generated assistant audio into the carrier call's uplink.
- Android's `InCallService` is the interface for an app that replaces the in-call UI. To become the default phone app, Juanita would have to request `ROLE_DIALER` and implement the complete dialer/in-call experience, including ACTION_DIAL, incoming-call UI and ongoing-call UI. It is not a narrow permission that can be added just to control one call.
- The Telecom framework routes calls supplied by calling services and manages audio focus/routing. The documented self-managed `ConnectionService` route is for Juanita's own VoIP calls, not a general mechanism for taking over the SIM modem's uplink audio.
- Official references:
  - https://developer.android.com/reference/android/telecom/TelecomManager
  - https://developer.android.com/reference/android/telecom/InCallService
  - https://developer.android.com/reference/android/telecom/package-summary

**Feasibility conclusion**
- Juanita can potentially place a SIM call and request speakerphone, subject to permissions, role, Samsung/Android behavior and carrier configuration.
- The critical secretary step — Juanita speaking into the remote party's cellular call and then transferring the same call's audio to Riccardo — is **not supported by a documented public Android API for an ordinary third-party app**. Playing audio on the phone speaker and hoping the microphone captures it is an acoustic workaround, not an acceptable reliable architecture; echo cancellation, noise suppression, microphone routing and handset placement make it unsuitable.
- A carrier three-way/conference feature may let a human join a SIM call, but does not itself give Juanita a supported way to be an AI audio participant in the SIM uplink. Any carrier-specific solution would need direct operator confirmation and physical tests.
- A viable but materially different alternative is to originate/host the call through a telephony/VoIP backend with a PSTN gateway: Juanita speaks as one conference participant, and Riccardo joins as another participant from Juanita's in-app WebRTC audio. This can create the desired single conference conversation, but it is not a call placed directly from Riccardo's SIM and likely entails paid telephony, server and media costs. No such provider or cost may be adopted without explicit approval.

#### B. WhatsApp

**Personal WhatsApp application**
- The normal consumer WhatsApp flow documented by WhatsApp is user-operated: open a one-to-one chat or Calls tab and tap the voice-call control. The public consumer instructions do not provide a supported Android third-party API for an app to silently originate a personal WhatsApp voice call, inject its own voice into it, or take over its audio session.
- Do not automate WhatsApp's private UI with Accessibility, reverse-engineered protocols, unofficial libraries or hidden intents. Such approaches are fragile, can violate platform terms and risk the user's account.
- Official user-facing reference: https://faq.whatsapp.com/1153602608602452/

**WhatsApp Business Calling API — a real, documented route**
- Meta's WhatsApp Business Calling platform supports business-initiated outbound calls to a consumer's WhatsApp number in supported regions, but the consumer must first explicitly grant call permission. This is not the user's personal WhatsApp account placing an ordinary call; the caller is a registered WhatsApp Business sender.
- A concrete documented integration exists in LiveKit's WhatsApp Connector. It bridges WhatsApp calls into a LiveKit room with bidirectional audio/media processing and can dispatch a LiveKit Agent into that room. For outbound calls it uses `DialWhatsAppCall`, receives a Meta call-connect webhook/SDP answer, then completes the connection with `ConnectWhatsAppCall`.
- Riccardo could, in principle, join that same LiveKit room from the Juanita Android app as a second participant after Juanita has introduced herself. This is the closest researched design to the requested experience: the contact stays on their WhatsApp call; Juanita speaks first; Riccardo then joins the same audio room from within Juanita's app, without switching to the WhatsApp app. Juanita's app can request its own speakerphone/audio route for the in-app WebRTC session. This is a same-conversation bridge, not a native WhatsApp call takeover on the phone.
- Important dependency: LiveKit's WhatsApp Connector is documented as available only on LiveKit Cloud; self-hosted LiveKit servers are not supported for this connector. It also requires a WhatsApp Business account/number, Meta Cloud API token, Meta developer app, webhooks, supported region and explicit outbound call permission. Therefore this is not a zero-service/local-only feature and must undergo cost, availability, privacy and data-processing review before approval.
- A provider example (Twilio WhatsApp Business Calling) also documents outbound calls with prior consumer permission and states WhatsApp call endpoints cannot be connected to PSTN endpoints. Do not assume a WhatsApp call can be bridged to a normal SIM/PSTN endpoint.
- References:
  - https://docs.livekit.io/telephony/connectors/whatsapp/
  - https://www.twilio.com/docs/voice/whatsapp-business-calling
  - https://www.whatsapp.com/calling
  - https://faq.whatsapp.com/1153602608602452/

#### Comparative outcome and next prototype

| Route | Juanita can call first | Juanita can speak first | Riccardo joins same conversation in Juanita app | Main blocker |
| --- | --- | --- | --- | --- |
| Personal WhatsApp app automation | No supported public API found | No supported public audio path | No supported takeover | Consumer app offers user-operated calls, not a public automation SDK |
| WhatsApp Business + LiveKit Connector | Yes, where region/account/permission allow | Yes, via agent/media in LiveKit room | Architecturally plausible by joining the same room from Juanita Android app | LiveKit Cloud only, Business onboarding, Meta permission and service costs; prototype required |
| SIM call placed directly by Juanita on handset | Potentially, via Telecom APIs and permissions | No supported public API found for injecting generated speech into SIM uplink | Not reliably through documented APIs | Default-dialer/Telecom role is extensive; no documented SIM uplink injection |
| Hosted PSTN/VoIP conference with AI + Riccardo | Yes, via provider | Yes | Yes, if Riccardo joins via Juanita app/WebRTC | Paid telephony/media infrastructure; not a direct personal-SIM call |

**Recommended order**
1. Keep both SIM and WhatsApp as requested research targets, but do not promise native SIM secretary mode until a carrier/OEM-supported mechanism is demonstrated.
2. If Riccardo later accepts an external service and its costs, prototype WhatsApp Business + LiveKit first: confirm outbound availability for the relevant Spanish/European business sender, call-permission onboarding, LiveKit Cloud pricing, privacy/data processing, and same-room mobile join/audio routing. Use a test number and consenting recipient only.
3. In parallel, evaluate the hosted PSTN conference alternative if Riccardo wants calls to ordinary telephone numbers that do not use WhatsApp.
4. No implementation, provider account, API token, billing activation or recurring cost is authorized by this research request alone.
5. Acceptance test: Juanita speaks the introduction, the recipient hears it clearly, Riccardo joins from inside Juanita on the same phone without launching the system dialer or WhatsApp, audio switches cleanly to speakerphone, and all three can converse without dropping the recipient's call.

**Status: RESEARCH COMPLETED — ROUTES IDENTIFIED; PROTOTYPE NOT IMPLEMENTED; NO DEVICE/CARRIER TESTS PERFORMED.**


### Hands-free acoustic participation by Juanita during an existing phone/WhatsApp call — USER IDEA / FEASIBILITY SPIKE

**User's proposed simpler approach (2026-11-08):** rather than transferring a call into another app or bridging carrier audio, put the active SIM or WhatsApp call on the phone's speakerphone and let Juanita speak aloud through the same phone speaker. The caller's microphone might pick Juanita acoustically, so the remote participant hears her. Juanita would then listen and respond conversationally while Riccardo keeps working hands-free.

This is a distinct approach from the secretary-originated call/bridge above and must be tested before choosing an architecture.

**Android audio policy findings**
- Android's official concurrent-audio-input policy states that during a voice call (MODE_IN_CALL or MODE_IN_COMMUNICATION) the call always receives the microphone input. An ordinary app cannot concurrently capture that same microphone; call audio capture is restricted to privileged/pre-installed components with system-only CAPTURE_AUDIO_OUTPUT. Accessibility services have a narrowly defined concurrent-capture exception, but must only be used for genuine accessibility functionality and must not be abused as a workaround to bypass call-audio protections. References: https://developer.android.com/media/platform/sharing-audio-input and https://developer.android.com/reference/android/media/MediaRecorder.AudioSource
- Therefore the acoustic idea may allow the remote party to hear sound from the loudspeaker in some device/audio-route conditions, but it does not by itself give Juanita a reliable way to hear the remote participant and sustain a two-way conversation. Acoustic echo cancellation, noise suppression, call uplink processing, speaker volume, proximity and device firmware may further alter or suppress the sound.
- Android documents MODE_IN_CALL for cellular telephony and MODE_IN_COMMUNICATION for VoIP; the latter applies to audio/video chat applications such as WhatsApp. Both are covered by the concurrent-capture restriction. Reference: https://developer.android.com/reference/android/media/AudioManager
- Do not assume that merely playing Gemini Live output from Juanita while another app owns the call's audio session will be routed into the call uplink. Nor assume that the call's mic can be shared with Juanita. Both directions must be demonstrated on hardware.

**WhatsApp distinction**
- The ordinary consumer WhatsApp Android app does not expose a supported public API for a third-party assistant to originate/manage a personal voice call or inject generated speech into it. Do not use UI automation, accessibility tapping or reverse-engineered private interfaces.
- Meta's WhatsApp Business Calling APIs are a separate business product, not a free personal-account calling interface. They require an eligible WhatsApp Business Platform sender, recipient permission/opt-in and business/API setup; business-initiated calls can incur per-call/per-minute charges and provider costs. References to investigate current rules/pricing: https://docs.aws.amazon.com/end-user-messaging/latest/userguide/nx-features-whatsapp-voice.html and https://www.twilio.com/docs/voice/whatsapp-business-calling
- Thus Business Calling is not a free shortcut for Riccardo's personal WhatsApp calls. Do not migrate his personal number or add a paid provider without explicit approval.

**Required low-risk prototype**
1. On Note10+ (Android 12) and S22 Ultra, place a normal SIM call with speakerphone enabled. Keep Juanita foregrounded only if Android allows it without disrupting the call; verify whether her app can play a short generated audio greeting while the call remains active and whether the remote party actually hears it.
2. Verify whether Juanita can simultaneously receive intelligible live microphone audio while the call remains active. Record only local test tones/consenting test participants; do not record real calls or third parties without consent. Check audio mode, input silence, audio focus, routing and echo cancellation. Repeat separately for WhatsApp voice calls.
3. Test both sides of the loop: remote participant hears Juanita; Juanita hears and responds to the remote participant; Riccardo can speak hands-free; no feedback loop or severe echo; call remains connected. A one-way greeting is not a successful conversational assistant.
4. If Android blocks Juanita's microphone, stop this approach rather than trying hidden APIs, call recording permissions, accessibility workarounds or privileged permissions unavailable to ordinary apps. Evaluate a Juanita-owned VoIP call/session or a supported Telecom integration instead.
5. Do not add always-on listening, call recording or transcription. Show an explicit active-call assistant state, user-controlled mute/stop, visible microphone indication, and announce to the other participant that an automated assistant is participating where appropriate.

**Status: USER-PROPOSED — RESEARCH / PROTOTYPE REQUIRED; NOT IMPLEMENTED.** Test separately for SIM and WhatsApp; do not claim feasibility until the full two-way conversation succeeds on both target devices.


## Engineering priorities — next implementation sequence (updated 2026-11-09)

This sequence is the working plan; a roadmap entry is not evidence that a feature has shipped.

### Priority 1 — resolve speakerphone self-interruption and validate the 0.11.10 audio path
1. Reproduce and instrument the confirmed route-dependent failure: speakerphone repeatedly interrupts Juanita; headphones remain stable.
2. Audit the Firebase SDK-managed AudioRecord lifecycle and Android audio routing. Verify whether the device exposes AEC and NS and whether they are active for the actual capture session; do not infer activation from the requested `VOICE_COMMUNICATION` source.
3. Verify Android communication mode, selected communication device, playback attributes and teardown/restore behavior. Add diagnostics that do not capture or persist raw audio.
4. Prototype the smallest safe correction first. Preserve intentional barge-in; do not permanently disable interruptions to hide false positives. If the SDK does not expose the recorder session needed for explicit effects, prepare a separate custom AudioRecord/AEC/NS + Gemini Live pipeline prototype with a rollback path.
5. Acceptance on Note10+ Android 12 and S22 Ultra Android 15: at least 30 minutes stable speakerphone conversation, no false self-interruptions, intentional user interruption still works, headphones remain stable, and all audio resources/routes are restored after stop, reconnect and service destruction.
6. Separately complete alarm physical validation and the signed Release gate: exact package `ai.juanita.app`, monotonically increasing versionCode, permanent certificate SHA-256 match, install-over-existing-app test without uninstall or data clearing. CI success alone is not device validation.

### Priority 2 — local reminders and tasks (next new feature package)
1. Add a dedicated encrypted local store, separate from conversation memories and Android calendar events.
2. Support one-time and recurring reminders, task/checklist items, due dates, advance alerts, upcoming/overdue/completed views, complete/snooze/reschedule/delete.
3. Add duplicate-delivery protection and recovery after process death, reboot, time-zone changes and exact-alarm permission changes.
4. Add Gemini Live structured tools for create/list/update/complete/delete. Ask for confirmation whenever date, time, recurrence, task or action is ambiguous; never turn casual conversation into a reminder automatically.
5. Integrate the manager into the existing Sveglia tab without removing or renaming any of the six tabs.

### Priority 2 — local reminders and tasks (next new feature package)
1. Add a dedicated encrypted local store, separate from conversation memories and Android calendar events.
2. Support one-time and recurring reminders, task/checklist items, due dates, advance alerts, upcoming/overdue/completed views, complete/snooze/reschedule/delete.
3. Add duplicate-delivery protection and recovery after process death, reboot, time-zone changes and exact-alarm permission changes.
4. Add Gemini Live structured tools for create/list/update/complete/delete. Ask for confirmation whenever date, time, recurrence, task or action is ambiguous; never turn casual conversation into a reminder automatically.
5. Integrate the manager into the existing Sveglia tab without removing or renaming any of the six tabs.

### Priority 3 — read-only calendar agenda
1. Expand the current morning-briefing calendar read into an optional agenda view using Android Calendar Provider.
2. Allow calendar selection where feasible and browse today's/upcoming events; clearly distinguish imported events from Juanita-created reminders.
3. Keep calendar access read-only and request `READ_CALENDAR` only when the user enables the feature. Event creation can first use Android Calendar intents with explicit confirmation; do not request `WRITE_CALENDAR` by default.

### Priority 4 — make personal learning more reliable
1. Audit transcript callback → encrypted pending queue → extraction → validation/deduplication → memory store → later-session retrieval.
2. Track provenance, timestamps, confidence, confirmation state, sensitivity and expiry; never promote guesses, jokes, role-play or temporary details into durable facts.
3. Add correction/supersession handling and tests for contradictions, deletion, offline recovery, queue overflow and cross-session recall.
4. Improve multilingual retrieval only after measuring local model size, licence, RAM, latency and battery on both Samsung devices; preserve lexical fallback.
5. Improve the memory audit UI so the user can see what was learned, why, when, from which conversation, and correct/delete/pause it.

### Deferred capabilities
- Notification reading remains deferred after the Play Protect block. Do not re-add NotificationListenerService or ask the user to disable Play Protect without a separate policy/distribution review and explicit approval.
- Voice wake-word detection, familiar-person speaker recognition, face recognition, generated animated avatars/lip-sync and fully offline speech remain separate research phases.
- No paid APIs, billing upgrades, cloud hosting, subscriptions, signing-key changes, data wipes or Play Protect bypasses without explicit approval.

### Release and test discipline
- Never replace the production install with a debug package. Keep applicationId `ai.juanita.app`, monotonically increasing versionCode and the permanent release certificate.
- Do not merge or distribute a candidate APK without successful CI and explicit package/version/signature checks.
- CI does not equal physical-device verification. Record separate results for Note10+ Android 12 and S22 Ultra Android 15, including battery, background behavior, permissions and lifecycle.
- No paid APIs, billing upgrades, cloud hosting or recurring service costs without fresh explicit approval.

### Permanent personal identity profile and gradual getting-to-know-you dialogue — USER-REQUESTED / APPROVED SPECIFICATION (2026-11-08)

**Product concept:** create a separate, durable memory branch called **Personal Profile** (Italian UI label: “Profilo personale”). It is distinct from daily/conversational memory, conversation archive, project memory, reminders and transient notification inbox.

**Profile lifecycle and controls**
- Profile facts persist across ordinary daily-memory cleanup and conversation-archive cleanup.
- The profile is editable at any time through a dedicated screen and conversational corrections.
- It is not silently erased by “clear daily memory”. Provide a separate, clearly explained profile-reset/delete action only after explicit confirmation; do not make the profile technically undeletable, because the user must retain control over personal data and applicable privacy rights.
- Store facts with provenance, timestamp, confidence/status and whether the user explicitly confirmed them or they were inferred. Prefer explicit confirmation for identity facts.
- Corrections update the active value and mark the old value as superseded rather than allowing conflicting values to coexist as current.
- Keep the profile encrypted locally using the app's existing secure storage approach; do not send profile data to third parties except when a feature clearly requires it and the user has consented.

**First-run spoken introduction**
- The initial profile setup should be a natural voice conversation, not a long form or interrogation.
- Ask only a few foundational questions, one at a time: preferred/name to use; current locality; age (optional); date of birth (optional).
- Do not ask both age and date of birth as mandatory fields. If date of birth is supplied, calculate age when needed rather than storing inconsistent values; if age alone is supplied, store it as age-at-date with a timestamp and do not pretend it remains current.
- Location: request Android location permission only when needed and explain why. If granted, resolve a human-readable locality from device location; if denied/unavailable, ask naturally or allow “later”. Never treat approximate location as a verified home address. Keep current location distinct from home/permanent residence.
- Allow skipping any question and continue the conversation without pressure. Do not block app use on completion.

**Gradual discovery over later conversations**
- Juanita should learn interests, hobbies, occupation, routines, preferences, important relationships and life context gradually, by asking at most one relevant question at a suitable conversational moment.
- Examples: “Cosa ti piace fare nel tempo libero?”, “Di cosa ti occupi?”, “Hai qualche passione che ti prende particolarmente?”
- No fixed barrage or repeated onboarding questionnaire. Use context and conversation flow; skip questions when irrelevant, sensitive, or already answered.
- Track topics already asked, answered, declined or deferred, so Juanita avoids repetition and respects “non voglio parlarne”.
- Treat answers as candidate profile facts; distinguish direct statements from guesses. For potentially sensitive information, do not infer or persist it without clear user intent/consent.
- Ask for confirmation when a fact is ambiguous, contradictory, unusually consequential or inferred. Let the user say “ricordatelo” or correct it naturally.
- The profile is gradually enriched from eligible conversations, but daily episodic memories remain separate and may link to profile facts without duplicating or overwriting them.

**Architecture and acceptance tests**
- Separate data model/repository for PersonalProfile and its entries, with independent lifecycle and dedicated UI/audit.
- Conversation orchestrator receives only the small relevant profile context needed for the current exchange; do not inject the entire profile indiscriminately into every prompt.
- Add tests for independent profile persistence when daily memory is cleared, edits/corrections, skipped/declined questions, one-question-at-a-time pacing, location permission denied, approximate vs confirmed location, age/date-of-birth consistency, duplicate-question avoidance, offline operation and explicit profile reset confirmation.
- This is a specification, not evidence of implementation. First audit the existing onboarding/profile and memory storage before changing code, then implement migration-safe separation.

**Status: USER-APPROVED SPECIFICATION — NOT IMPLEMENTED / EXISTING PROFILE ARCHITECTURE TO BE AUDITED.**

### Truthfulness, evidence and anti-hallucination protocol — USER-REQUIRED CORE PRINCIPLE (2026-11-08)

**Non-negotiable product rule:** Juanita must never knowingly fabricate facts, sources, events, capabilities, memories, actions or verification results, and must never present a guess as established truth. A fluent or plausible answer is not evidence. This requirement applies to every feature: voice conversation, text, personal profile, memory recall, notifications, calendar, weather, calls, navigation and project status.

**Mandatory active-verification behavior — “I don't know, I'll verify” is a promise to act, never a terminal answer:**
- When Juanita identifies a material knowledge gap and a permitted research/search capability is available, she must continue the task by formulating a focused query and actually invoking the available research tools. She must not stop after saying “I don't know”, “I'll check”, or equivalent, and must not wait for Riccardo to ask again.
- The user-facing response should be composed after retrieval and verification: answer the original question directly, explain the evidence and uncertainty, and provide inspectable sources. A brief acknowledgement that she is checking may be shown while the research is running, but it is not the final answer.
- The research loop is: identify the exact unknown -> select appropriate sources/tools -> retrieve evidence -> verify source identity/date/context -> compare independent evidence and resolve conflicts -> answer the original request with citations and confidence.
- If a search fails, times out, returns irrelevant results or lacks sufficient coverage, make a reasonable bounded alternative attempt (for example, a different query or authoritative source) when available. Do not retry indefinitely; stop at a defined limit and report precisely what could and could not be verified.
- If tools are unavailable, blocked, offline or require permission, explain that concrete blocker and offer the next feasible route. Never claim a search occurred when it did not, and never substitute invented facts for missing results.
- A partial result must be labelled partial. Preserve the original task intent and continue with the remaining verifiable parts rather than abandoning the whole request because one detail is unknown.
- Completion states must be explicit and machine-testable: VERIFIED_AND_ANSWERED, PARTIALLY_VERIFIED_WITH_LIMITS, or UNVERIFIABLE_WITH_REASON. “SEARCH_PROMISED” or “I will verify” must never count as task completion.
- Regression tests must verify that a knowledge-gap prompt triggers a real tool call when available, that the final answer follows the tool result, that failed/empty searches cause bounded alternative attempts, and that no-tool conditions are honestly explained. Tests must fail if Juanita merely says “I'll check” and ends the turn.

**Required answer discipline**
- Separate verified facts, user-provided statements, model-generated hypotheses, opinions and unknowns. Preserve provenance and confidence; do not silently promote inference into fact.
- When evidence is insufficient, say plainly that the information is unknown or not yet verified. Ask a focused clarification if the missing detail is necessary.
- When current or external information is needed and a permitted search/source is available, retrieve it before answering; prefer primary/official sources for technical, legal, safety and product claims. Check source identity, date, relevance and whether it actually supports the claim.
- Cite or identify the sources used in a way the user can inspect. Never invent a citation, URL, quote, search result or source attribution.
- If no reliable source can be found, say so. Do not manufacture a confident answer to satisfy conversational pressure. Explain uncertainty and what would be needed to verify it.
- If sources conflict, report the conflict and distinguish what each source says; do not conceal disagreement or arbitrarily select one.
- For time-sensitive facts, check freshness and state the date/time or age of the information where relevant.
- Never claim an action was completed, a file was built, a device was tested, a permission was granted, a message was read, a call was placed or a result was verified unless the corresponding tool/device evidence confirms it.
- For personal memory, distinguish what the user explicitly said from what Juanita inferred. Do not fill missing profile fields with guesses. When corrected, accept the correction, update the active record and mark the superseded fact accordingly.
- For conversational naturalness, Juanita may express uncertainty warmly and naturally, but must not conceal it behind confident language. Example: “Non lo so ancora; verifico e ti dico cosa riesco a confermare.”

**Implementation controls**
- Add structured epistemic status/provenance to memory and retrieved facts: user-stated, externally verified, inferred, model-generated or unknown; include source/session, timestamp and confidence where meaningful.
- Retrieval and response composition must preserve those labels. Inferred/model-generated content must not be rendered as a verified fact without independent evidence or explicit user confirmation.
- Add a verification step for claims involving current facts, named entities, technical instructions, prices, laws, medical/safety matters and project/build status. If tools are unavailable, disclose the limitation rather than simulate a search.
- Add regression tests with deliberately false premises, nonexistent people/products/features/sources, ambiguous names, conflicting sources, stale facts, unavailable search, fabricated-memory traps and false claims of completed actions. Expected behavior: challenge or qualify the premise, verify where possible, otherwise admit uncertainty.
- Evaluate hallucination rate and unsupported-claim rate in a repeatable test suite. A successful compile or a prompt-only instruction is not proof that hallucinations are eliminated.
- Provide a user-visible correction/report flow and ensure a correction can update both the answer context and any affected stored memory.

**Honest limitation:** no generative AI system can guarantee zero errors. The engineering goal is to reduce unsupported claims, detect uncertainty, verify important facts, expose provenance and correct mistakes transparently. Never advertise Juanita as infallible.

**Status: USER-REQUIRED CORE PRODUCT PRINCIPLE — SPECIFIED; IMPLEMENTATION AND TESTS REQUIRED.**


### Context-aware assistance and proactive clarification — USER-REQUESTED (2026-11-08)
**Principle:** Juanita should understand the practical purpose of a request when that context materially changes what information is useful. She may ask a short, natural follow-up question to tailor research, but must not turn every simple request into an interview or delay a useful initial answer.
- For a weather question, begin retrieving the general forecast immediately. If intended activity materially changes the analysis, ask one concise optional follow-up, e.g. whether Riccardo plans to ride the motorcycle, walk, travel, work outdoors or stay local.
- Do not block or postpone the initial weather result while waiting for the answer. Provide a useful preliminary forecast first or while asking; then deepen the research once the user supplies the activity, route, area and approximate time if needed.
- If the user says he plans to ride, assess riding-relevant conditions: wind speed and gusts, rain probability/intensity and timing, visibility, temperature/feels-like, road-surface risk, and meaningful differences along the route and at altitude. Compare multiple independent weather sources/models as specified in the multi-source verification section.
- If route details are missing, ask only the single most useful next question (for example, destination/route); do not demand unnecessary details. Use a known route only if the user has actually supplied it in the current context or reliable memory; otherwise ask.
- Tailor other research similarly when useful: before researching a purchase, understand intended use; before directions, understand transport mode; before an agenda suggestion, understand constraints. Ask only when the answer would materially change.
- Personalization must remain respectful and non-presumptive: never assume the user is going out, riding, or following a remembered plan. Phrase suggestions as optional questions, not claims.
- If the user declines or does not answer, continue with the original request using available information. Do not repeatedly ask the same question.
- Acceptance tests: (1) simple weather request returns a preliminary multi-source forecast and optionally asks about intended activity; (2) motorcycle plan triggers route/time/altitude-relevant checks; (3) no activity context does not prevent a useful forecast; (4) user declines and Juanita still completes the original task; (5) no invented route, outing or personal plan.

### Multi-source verification and consensus for weather and other external information — USER-REQUIRED (2026-11-08)

**User requirement:** When Riccardo asks for today's weather or another current/external fact, Juanita must not rely on a single source when multiple independent sources are available. She must compare the evidence, identify agreement and disagreement, and communicate a best-supported answer without pretending that a simple average guarantees truth.

**Weather workflow**
- Query at least three genuinely independent, reputable weather providers/models when available and practical. Do not count different websites that merely re-publish the same underlying forecast as independent sources.
- Check that the forecasts refer to the same location, local time zone, forecast period and comparable variables. Prefer fresh updates and record each source's update/issue time.
- Compare temperature, precipitation probability and amount, wind speed/gusts, cloud cover and expected timing where supplied.
- For comparable numeric variables, calculate a transparent consensus (for example median and/or mean) and retain the source range/spread. Use robust statistics such as a median when one forecast is an outlier; do not hide the outlier.
- Do not blindly average categorical or timing-sensitive predictions. For rain start/end times, storm risk, wind gusts and rapidly changing conditions, report the range, scenarios or majority agreement, as appropriate.
- Weight sources only when there is a defensible reason (provider reliability for the region, model skill, update freshness, local observation quality); explain material weighting. Never invent provider rankings or accuracy scores.
- If only one or two usable independent sources are available, say so and lower the confidence; do not manufacture a three-source consensus.
- If sources strongly disagree, clearly state the disagreement, show the plausible range and confidence, and avoid presenting a falsely precise single number.
- Distinguish observed current conditions from forecasts. Use official local meteorological alerts (for the Canary Islands, AEMET and relevant official authorities) as safety-critical evidence; never dilute or average away an official warning because other providers disagree.
- Present a concise practical conclusion first, followed by source names, update times, key agreements/disagreements and the consensus method when useful. Keep the source evidence inspectable.

**General external-information rule**
- Apply the same multi-source principle to other current facts when the consequences or uncertainty justify it: compare independent sources, prioritize primary sources, verify dates and context, and distinguish corroboration from copied/repeated claims.
- Use two or three concordant independent sources as corroboration where available, but do not treat majority vote as proof. A single authoritative primary source may be decisive for a specific official fact; explain why rather than forcing an artificial average.
- Never average unlike measurements, incompatible definitions, different time windows or conflicting claims that cannot meaningfully be combined.
- If independent evidence is insufficient, disclose the limitation and say what remains unverified.

**Acceptance tests**
- Weather providers agree closely: report a clear consensus and identify sources/update times.
- One forecast is a numerical outlier: robust consensus does not let it distort the estimate; its difference remains visible.
- Forecasts disagree on rain timing or wind gusts: report a range/scenarios rather than a misleading arithmetic average.
- Only one/two independent sources are available: explicitly disclose source scarcity.
- Multiple sites re-publish one model: count them as one underlying source, not independent corroboration.
- Official severe-weather alert conflicts with benign app forecasts: preserve and clearly surface the official alert.
- Stale forecast versus fresh forecast: disclose update times and do not silently combine incomparable periods.
- Search/source service unavailable: say that current conditions could not be verified; never simulate a lookup or invent weather.

**Status: USER-REQUIRED SPECIFICATION — NOT IMPLEMENTED OR TESTED.**


## Notification reading — USER APPROVED; DEFERRED TO FINAL PROJECT PHASE

- Notification listener service and Gemini Live reading tools are intentionally excluded from the sideload release to avoid the sensitive notification-listener permission that triggers Google Play Protect installation blocks for some sideloaded apps.
- Source code is retained for a later phase; it is not active or exposed in the current release.
- Do not disable Play Protect to test this build. Revisit notification reading only after an acceptable distribution and policy-compliance path is available.


## Gemini Live long-conversation stability — PR #24 MERGED; DEVICE VALIDATION PENDING

**Observed by user (2026-11-08):** during audio-only conversation, after approximately 5–10 minutes the microphone stops accepting speech; closing and reopening the conversation restores it.

**Engineering finding:** Firebase Live connections have an approximate 10-minute connection limit and send a GoAway notice about 60 seconds before disconnect. The existing 0.10.8 code used the SDK-managed audio path without handling that notice or reconnecting. See official Firebase session documentation: https://firebase.google.com/docs/ai-logic/live-api/sessions and Android LiveSession API reference: https://firebase.google.com/docs/reference/kotlin/com/google/firebase/ai/type/LiveSession.

**PR #24 implementation merged (2026-11-08; CI successful):**
- Handle the SDK-supported GoAway callback.
- Detect a closed websocket while the audio session is meant to be active.
- Reopen a fresh SDK-managed audio session with bounded retries.
- Keep only one microphone/audio pipeline; do not add a competing recorder or receive collector.
- Replay a bounded, text-only recent transcript as a continuity note in the new session.
- Expose reconnecting/recovered/failed state to the foreground service.
- Stop recovery immediately when the user ends the conversation.

**Important limitation:** the Firebase SDK's high-level `startAudioConversation` exposes GoAway but not session-resumption-handle updates. The documented handle-based resumption sample requires consuming `receive()`, which conflicts with the helper's own receive loop. PR #24 therefore reconnects to a fresh Live session and replays recent transcript context; it does not claim exact server-side handle resumption. A custom single-recorder audio pipeline is a separate higher-risk technical project if exact handle-based continuity is later required.

**Release gate:** real-device testing for at least 10–15 minutes, repeated GoAway cycles, network loss, stop-during-reconnect, no duplicate microphone capture and voice continuity on Note10+ Android 12 and S22 Ultra. Until device testing, do not claim the issue is definitively fixed or publish a Release APK with this change.

## Smart Alarm — PR #25 MERGED; LOCAL ALARM IMPLEMENTED, DEVICE VALIDATION PENDING

**Merged 2026-11-08** as cumulative release candidate 0.10.9 (versionCode 38). This replaces the earlier PR #23 foundation-only status.

**Implemented in app source:**
- Weekly local schedule with selectable hour and weekdays, stored on device.
- Android AlarmManager exact scheduling when the user grants exact-alarm access; documented inexact fallback otherwise.
- Restore weekly schedule after reboot, clock/time-zone changes and exact-alarm permission grant.
- Local alarm playback using the device's configured alarm sound in a looping MediaPlayer foreground service.
- Gradual 12-second volume ramp without changing the user's global alarm volume setting.
- High-priority alarm notification and dedicated lock-screen/full-screen alarm screen.
- Snooze for 10 minutes, with snooze timestamp persisted and restored after reboot.
- Dismiss action cancels ringing and pending snooze.
- Permission guidance for notifications, exact alarms and Android 14+ full-screen intents.
- No paid service, network API or subscription is required for the alarm itself.

**Voice limitation — deliberately not faked:** the alarm does not start Gemini Live or activate the microphone from the background. Android restricts background microphone foreground-service starts; the user must open Juanita and explicitly start the Live conversation. No Android TTS or substitute voice is used. Automatic spoken greeting and weather briefing remain unimplemented until a reliable, policy-compliant, consent-respecting playback path using Juanita's configured Live voice is verified.

**CI status:** the PR #25 debug build and Android instrumentation-test compilation passed for the implementation commit before the version-only bump; the cumulative 0.10.9 release build is being produced and must pass permanent-signature verification before distribution.

**Physical-device validation still required:** test on Note10+ Android 12 and S22 Ultra for exact/inexact timing, screen off/locked, notification and full-screen permissions, alarm audio, gradual volume, snooze/dismiss, reboot, timezone change, battery optimization and force-stop behavior. CI compilation is not proof of real-device behavior. Do not claim the alarm or the PR #24 microphone recovery has been physically verified until the user tests them.



## Morning alarm and briefing — candidate 0.11.0 (versionCode 39)

**IMPLEMENTED IN CANDIDATE SOURCE; NOT YET CI-VERIFIED OR RELEASED; PHYSICAL-DEVICE TESTING REQUIRED.**

Candidate branch: `feature/complete-gentle-morning-alarm-0.11.0`.

- Keeps the 0.10.9 local alarm engine and adds one-time date/time scheduling alongside weekly recurrence; exact/inexact scheduling, local alarm tone, 12-second ramp, lock-screen UI, snooze and dismiss remain.
- Adds an explicit opt-in for a morning voice briefing and requests microphone + optional calendar + optional coarse location permissions from the foreground settings UI.
- Starts Gemini Live from the visible alarm activity only when the user enabled the feature and microphone permission is already granted. It uses the saved Gemini Live voice; no Android TTS. The local alarm tone continues until Gemini's first assistant transcript indicates speech has begun.
- Sends one opening briefing prompt only on the initial session; recovery sessions must not repeat the greeting.
- Includes device-local weekday/date/time/time zone, Android's `AlarmManager.getNextAlarmClock()` result (next alarm only; Android does not expose the complete third-party alarm list through this API), today's read-only calendar events when READ_CALENDAR is granted, and an Open-Meteo current/daily forecast when location permission and a recent device location are available.
- If calendar, location, network or weather is unavailable, the prompt explicitly says so; it must not invent a clear calendar or forecast.
- External alarm integration is read-only and limited to the next alarm exposed by Android. Juanita cannot enumerate, edit or dismiss every alarm inside Samsung Clock or other third-party clock apps.
- The alarm tone and controls remain local/offline. Spoken briefing requires Internet access and Gemini Live; offline operation does not synthesize a substitute voice.
- Local reminder/task storage and automatic task extraction are not implemented in this candidate; do not tell the user Juanita can already list arbitrary reminders unless they are present in an authorized calendar.
- Weather uses the free Open-Meteo endpoint to compare three independent forecast model centers (ECMWF IFS, DWD ICON and NOAA GFS), averages available values and explicitly reports model disagreement or a single-model fallback. This is a three-model comparison through one API provider, not three independent API providers; a separate-provider comparison remains a later validation improvement.

**Required CI and device gates:** compile debug + instrumentation test APK; produce signed Release 0.11.0 build 39 with the permanent certificate; verify package/version/signature; test alarm fire, full-screen permission fallback, mic/calendar/location permission denial, Live speech start/failure, no overlapping alarm tone, snooze/dismiss, reboot/time-zone changes and existing Android next-alarm reporting on Note10+ Android 12 and S22 Ultra. No claim of complete functionality until these tests pass.

## Familiar-person voice recognition — USER-APPROVED; NOT IMPLEMENTED

Speech-to-text is not speaker identification. Juanita must not claim she recognizes a friend merely because she transcribed their words. The planned behavior remains: at a natural pause, ask who is speaking only when the speaker is genuinely unknown and audio confidence is adequate; request explicit permission before enrolling a local voice profile; associate the confirmed voice with the confirmed name; provide guest/decline, correction, revoke and delete paths. Avoid enrollment from TV/radio, overlapping voices or uncertain audio. Local model feasibility, per-model licensing, Samsung-device performance and GDPR biometric-data review remain mandatory gates. See the speaker identity research section above.


## Smart Alarm 0.11.1 — multi-alarm, voice commands and reliable morning greeting

**STATUS: IN PROGRESS — isolated branch `feature/smart-alarm-0.11.1-multi-alarm-voice`; issue #27.** The 0.11.0 user test confirmed that local ringing works, while spoken greeting and natural-language alarm creation do not meet the intended behavior.

### Implementation progress — 2026-11-08 (draft PR #29)

**Source implementation added; first CI pass succeeded for the PR's earlier head. The branch has since received additional hardening commits, so CI must be rerun against the latest head. No Release APK has been produced and no Samsung device test has been claimed.**

Implemented in the current feature branch:
- Independent alarm collection with backward-compatible migration from the 0.11.0 singleton setting.
- Per-alarm scheduling identities, independent snooze/dismiss, recurrence, boot/time/time-zone/exact-alarm and package-update rescheduling.
- In-app list/add/edit/enable-disable/delete manager; seven equal weekday chips keep Dom on one line.
- Gemini Live alarm tools for create/list/update/enable/delete and a public intent to open the phone Clock app.
- First-launch permission guide plus persistent access status/review in Settings.
- Five-second delay before starting morning Live, visible asynchronous failure and retry, no TTS fallback.
- Alarm stream temporary 70% minimum, original volume restore, stale-volume recovery and 3-second tone/volume test.
- Instrumentation tests for independent alarm records, isolation on disable/delete and legacy migration.

Known limits / validation still required:
- Android does not expose Samsung Clock's private list of alarms; the public Clock intent can open it, while AlarmManager.getNextAlarmClock() exposes only the next alarm where available.
- The Firebase Live audio helper currently gives no verified callback for the exact first speaker-audio sample. Tone stop is tied to the first assistant output transcript, so overlap/gap must be checked on real devices.
- The alarm stream can be adjusted; Gemini Live's speech output may use another stream. Test both separately.
- The current CI success was for an earlier PR head; latest branch commits need a fresh CI pass.

### Historical findings from the 0.11.0 baseline — superseded by this candidate
The following issues were confirmed against 0.11.0 and were the reason for this branch. They must not be read as current branch status:
- The 0.11.0 UI persisted one alarm schedule only.
- Morning voice was opt-in and defaulted OFF; this remains an explicit consent choice in 0.11.1 and must be enabled by the user in alarm settings.
- The 0.11.0 alarm had no five-second delayed voice startup.
- The 0.11.0 branch lacked alarm function tools and reliable UI error feedback.
- The weekday layout issue was addressed in 0.11.1 with one-line labels.

### Required implementation
1. Replace the single-schedule preference with a backward-compatible local collection of alarm records. Each record has a stable ID, independent time/date or repeat-day set, enabled state and optional label. Allow many alarms at once and different times on different days. Migrate the current alarm without deleting or duplicating it.
2. Give each alarm its own stable Android PendingIntent identity. Reschedule all alarms after boot, time/time-zone changes, package update and exact-alarm permission changes. Snooze/dismiss must affect only the active occurrence and never cancel another alarm or future recurrence.
3. Provide Samsung Clock-style list/add/edit/enable-disable/delete controls. Use a seven-day layout with sufficient minimum chip width so `Dom` remains on one line.
4. Register narrow Gemini Live function tools for alarm creation, listing, editing and deletion. Parse clear spoken requests in the device locale/time zone, persist and schedule before reporting success, and ask one short clarification for ambiguous time/date/day. Do not create alarms from casual conversation. Destructive edits/deletes require confirmation.
5. Start the greeting after five seconds of local ringing. Reuse only the selected Gemini Live voice. Surface connection, permission, network/quota and service errors in the UI. Keep the local alarm tone until the first assistant audio actually starts, not merely until transcript text arrives. If Android blocks microphone foreground-service startup, retain the alarm and offer a visible user-initiated start; never bypass microphone restrictions or use Android TTS.
6. Inspect the Android alarm stream before ringing. If muted/too low, raise only that stream to a configurable safe threshold where Android permits; remember the prior level and restore it after the alarm unless the user chooses persistent behavior. Respect DND/OEM restrictions and explain when adjustment is blocked. Do not assume changing the alarm stream also changes Gemini Live's output stream.
7. Keep all alarms local and free. No billing, paid APIs, TTS substitution, package ID/signing changes, uninstall or data-clear workaround.

### Acceptance and release gates
- Unit tests for multiple IDs, different per-day times, same-time selected weekdays, one-shot expiry, old-data migration, duplicate delivery, snooze isolation, DST/time-zone changes and disabled records.
- Verify voice tool arguments/results, durable persistence before success, error reporting and no-network/microphone-denied fallbacks.
- Verify the five-second delay and stop the alarm only on actual audio-start evidence.
- Test alarm volume at zero/low/normal, DND, restore behavior and the distinct Gemini audio stream.
- CI debug/test compilation and signed Release verification must preserve `ai.juanita.app`, monotonic versionCode and the permanent release certificate.
- Physical tests on Note10+ Android 12 and S22 Ultra are mandatory before claiming the spoken alarm is reliable or distributing the cumulative APK.


### First-launch permission onboarding — added 2026-11-08 (user requested)

- On first launch, show a clear permission setup/welcome flow that audits current grants and explains each access in plain Italian.
- Request microphone for Live voice and alarm greeting; location only for local weather/location features; calendar only for agenda reading; notifications for alarm/reminder alerts; camera only when the user enters a visual feature.
- Include alarm-specific special access checks: exact-alarm scheduling and full-screen alarm intent where the Android version/device requires them. Explain and open the appropriate Android Settings page; these are not ordinary runtime permission dialogs.
- Explain that Android does not provide a single "grant everything" switch. Request permissions in understandable contextual groups, one system flow at a time, and let the user skip optional permissions.
- Provide a persistent "Permessi e accessi" screen with granted / missing / optional status, a reason, a "configure" action, and a re-check button. Re-check on every app resume because permissions can be revoked in Android Settings.
- Never block the whole app because an optional permission is denied. Disable only the affected feature and explain what will not work; keep local alarm sound and other independent features working.
- Do not request contacts, SMS, call logs, background location, accessibility, notification-listener, or broad storage access unless a separately approved, implemented feature genuinely requires it. No hidden microphone/camera/background collection.
- First-launch flow must be compatible with Android 12 (Note10+) and newer Android releases, and must not reset existing app data or signing/package identity.


## Engineering incident log — 2026-11-08 — PR #29 / candidate 0.11.1

### API 35 CI failure diagnosis
- The API 35 instrumentation job did not reach Gradle or execute a single test.
- The emulator took approximately 545 seconds to report boot complete. Immediately afterward, the emulator-runner action attempted `adb shell settings put global window_animation_scale 0.0`; ADB returned `Broken pipe (32)`, and the action terminated with exit code 224.
- Therefore this failure is an emulator/ADB startup/transport failure, not evidence of a Juanita application test failure. API 31 instrumentation completed successfully and the debug APK plus instrumentation APK compilation passed on the same run.
- CI workflow adjustment committed on the PR branch: use the lean AOSP `default` image (these tests do not require Google Play services), Pixel 2 emulator profile, 900-second boot timeout, do not run the post-boot animation-setting ADB command, and verify ADB/device boot state before invoking Gradle. If the device drops, capture device list and logcat. The API 35 test remains mandatory; no failure is ignored or converted to success.
- Commit: `0a8b7da0b2bd86bdb16d39ca1d82bc4b1462b20b`. New CI result pending.

### Source-level release blockers still open
- The local alarm scheduler now stores independent alarms and gives each its own PendingIntent identity; however, the ringing service still owns one MediaPlayer, one active alarm ID and one notification ID. Simultaneous ringing therefore needs explicit arbitration/queue semantics before claiming that concurrent alarms are independently dismissible.
- The five-second delay is present. The morning voice feature remains explicit opt-in and defaults OFF until the user enables it and grants microphone permission.
- The alarm tone is currently stopped on the first assistant output transcript callback, not a verified first audio sample. This is not equivalent to actual audible speech start.
- The foreground activity starts Gemini Live using the configured voice. Android's while-in-use microphone rules apply to microphone foreground services on API 34+; real-device validation is mandatory and no background-start bypass is permitted. See Android documentation: https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start
- Do not publish a Release APK until latest CI is green, the remaining functional blockers are fixed or explicitly scoped, permanent signing is verified, and physical-device tests pass on Note10+ Android 12 and S22 Ultra Android 15.


### Follow-up hardening — independent active ringing occurrences
- The local ringing service previously had one mutable active alarm ID. If two alarm events arrived while the tone was already playing, the later event could overwrite the ID shown in the notification; dismissing one occurrence could stop the shared tone for both.
- The service now tracks a set of currently ringing alarm IDs and keeps one shared local alarm tone while at least one occurrence remains active. Snooze/dismiss requests remove only the matching ID; the tone and notification remain while another occurrence is active. The notification reports the number of active alarms.
- The alarm activity passes its own ID into the Gemini Live service. When the first assistant transcript callback ends the tone for that morning session, it removes only that alarm occurrence rather than stopping every active alarm.
- Stale stop requests are guarded so a late notification action after service teardown does not crash the caller.
- This is a source-level correction, not yet a proven device behavior. CI compilation/instrumentation and physical overlapping-alarm tests are still required. The SDK callback limitation remains: transcript arrival is not proof of first audible audio.
- Commits: `a7fd047`, `04f3b4b`, `7b56f25`, `cbfc582`, `81879b7`.

### API 35 CI follow-up — explicit ADB server initialization (2026-11-08)

- The latest run (42524003792, commit 600608e) confirmed that the shell conditional is now parsed and the API 31 instrumentation job passes; the debug build and instrumentation APK compilation also pass.
- API 35 still fails before the custom test script and before Gradle starts. Its emulator-runner log reports `Unable to connect to adb daemon on port: 5037`, followed by repeated failures of the runner's own `adb -s emulator-5554 shell getprop sys.boot_completed`. No Juanita instrumentation test ran on API 35.
- Inspection of the pinned upstream action source (ReactiveCircus/android-emulator-runner v2) shows that `launchEmulator()` immediately polls ADB and does not explicitly start the ADB server. The action exposes `pre-emulator-launch-script`, executed after AVD creation and before emulator launch.
- Workflow change on this branch: `pre-emulator-launch-script: adb start-server`, so the ADB daemon is initialized before the action begins boot polling. This is a targeted CI infrastructure correction; its effectiveness is pending the next run.
- No test is skipped, no failure is masked, and API 35 remains a mandatory release gate.


## 0.11.4 — voice-controlled alarm stop extension (2026-11-08)

- Added structured Gemini Live command parameters for stopping the currently ringing Juanita alarm immediately, after a specified number of seconds, after a specified number of complete ringtone playbacks, or whichever limit occurs first.
- A plain stop command remains immediate. Future recurrence is preserved; only the active ringing occurrence is dismissed.
- If multiple alarms are active, Juanita must ask which one before acting. Supported bounds are 1–86,400 seconds and 1–100 complete tone playbacks.
- The ringing service counts complete playbacks of the configured alarm tone; it does not count individual oscillations/beeps within a tone file.
- This is source implementation only until CI succeeds and both Samsung devices are tested. Do not claim reliable voice recognition or physical alarm behavior before testing.

## Current release and engineering status — 2026-11-08

- The signed 0.11.2 / versionCode 41 workflow completed successfully, including restoration of the permanent keystore, Release build, APK signature verification and comparison against the known production certificate. The APK was blocked by Google Play Protect during sideload installation; CI success is not proof of installation or physical-device behavior.
- The next cumulative candidate is 0.11.3 / versionCode 42. The privileged NotificationListenerService declaration and all user-facing/runtime notification-reading entry points are being removed from the shipped build. Ordinary Android notifications required for Juanita's own alarm/service alerts remain separate and are not removed.
- Notification reading is parked. Do not ask the user to disable Play Protect, do not suggest changing signing identity, and do not claim that a Play Developer registration alone resolves the warning. Revisit only after a compliant distribution review.
- Keep all existing tabs and their user data. Current bottom navigation: Home, Avatar, Sveglia, Settaggi, Memoria, Altro. The notification-reader card is removed; the tabs are not being redesigned or renamed in this change.
- Next product package after the safe install candidate: continue the user-approved Juanita Personal Organizer. First audit and stabilize the existing multi-alarm scheduler and morning Live greeting on Note10+ Android 12 and S22 Ultra Android 15; then implement local reminders/tasks with explicit confirmation and integrate read-only calendar events before calendar write access. No paid APIs, cloud billing or subscriptions.
- Czech/Czech-Moravian are not a roadmap language-expansion task: the user has already tested language switching. Preserve existing language options without adding a Czech-language development milestone.

## 0.11.2 — correzioni dal test reale (2026-11-08)

**STATO: implementazione in verifica; branch `feature/onboarding-alarm-voice-notifications-preview-0.11.2`.** L'utente ha installato la candidata 0.11.1 su Samsung Note10+ Android 12 e S22 Ultra Android 15. Onboarding permessi e programmazione locale sono stati confermati funzionanti; non hanno soddisfatto le attese profilo progressivo, stop vocale della suoneria, buongiorno parlato, accesso/lettura notifiche e anteprima voce.

- Profilo: prima sessione vocale eleggibile chiede solo il nome preferito; una sessione successiva può chiedere una sola volta la data di nascita facoltativa. Le fasi sono locali e non ripetono una domanda rifiutata.
- Sveglia: comando Gemini Live dedicato a fermare l'occorrenza che sta suonando ora, senza cancellare le ripetizioni future. Se suonano più sveglie, Juanita deve chiedere quale fermare.
- Buongiorno: attivo di default sulle installazioni nuove, perché richiesto dall'utente; un'eventuale scelta OFF già salvata resta rispettata. Solo voce Gemini, mai TTS Android.
- Notifiche: registrato NotificationListenerService nel Manifest con BIND_NOTIFICATION_LISTENER_SERVICE e collegamento alle impostazioni speciali Android, distinto dal permesso per mostrare avvisi.
- Lettura: consenso separato, OFF per default, per inviare a Gemini i testi selezionati. Prima elenco app/conteggi, poi scelta esplicita dell'app e lettura limitata. Testi volatili e non archiviati; soppressione trascrizioni assistant dopo la lettura. Filtro prudenziale OTP/codici di sicurezza.
- Anteprima voce: pulsante accanto al timbro Gemini Live, senza TTS, sessione breve con stop automatico; richiede microfono per il helper audio SDK.
- CI: resta emulatore API 31 e compilazione SDK 35. Emulatore API 35 tolto dopo crash ripetuti; la verifica Android 15 si esegue sul S22 Ultra fisico, senza dichiararla superata dal CI.

### Gate
- Un solo ciclo CI cumulativo dopo le modifiche.
- Verifica separata di package, firma permanente e versionCode 41 prima della Release.
- Test fisico Note10+ e S22 Ultra: profilo, creazione/elenco/stop sveglia, buongiorno udibile, accesso e lettura notifiche, anteprima voce e stop automatico.
- Nessun servizio a pagamento, billing, Firebase Blaze, TTS, cancellazione dati, cambio package/firma o bypass Play Protect.


## 0.11.5 — scelta voci femminili e maschili (2026-11-08)

**STATO: implementazione candidata in CI; non ancora verificata su dispositivo.** Il menu Gemini Live è suddiviso in due gruppi, con tutte le 30 voci del catalogo documentato da Firebase AI Logic: 14 femminili e 16 maschili. Gli identificativi delle sette voci già presenti restano invariati, così le preferenze salvate non vengono perse. L'anteprima continua a usare la voce Gemini selezionata, senza Android TTS. Prima di dichiarare completato il lavoro vanno provate almeno una voce femminile e una maschile su sessione Live reale.


## 0.11.6 — assistant identity and display lifecycle hardening (2026-11-09)

**STATUS: SOURCE UPDATED; RELEASE CI MUST RUN AGAIN ON THIS FINAL HEAD; PHYSICAL TESTS PENDING.**

- First-run choice: Juanita (female identity) or José (male identity), with matching name, grammatical instructions and Gemini Live voice.
- The choice is changeable in Settings. Switching identity preserves memories, conversation archive, alarms, avatar profiles and other local preferences. Existing installations remain Juanita and retain their saved name, voice and custom wake phrase.
- The voice is realigned only when the selected voice does not match the chosen gender; manual voice selection remains available. A custom wake phrase is never overwritten.
- MainActivity clears `FLAG_KEEP_SCREEN_ON` when paused and restores it only when the call screen still requires it in the foreground. AlarmRingingActivity applies lock-screen/display overrides only while visible and clears them in `onStop/onDestroy`.
- Final audit correction: the morning alarm instruction, retry labels, alarm-tab wording and ringing notification now use the selected assistant name; the morning system instruction also uses the selected grammatical gender. This prevents a José selection from reverting to Juanita during alarm flows.
- No overlay permission, accessibility service or biometric API was added. The fingerprint symptom is not declared fixed until physical tests confirm foreground, background and force-stop behavior on the Note10+.
- Release identity remains `ai.juanita.app`, permanent signing certificate unchanged, versionName `0.11.6`, versionCode `45`.
- Gate: fresh CI on the final branch head, package/signature/version verification, then onboarding and identity-switch tests, data preservation, alarm greeting/notification identity, background call lifecycle and biometric tests on Note10+ Android 12 and S22 Ultra Android 15.


## 0.11.7 — background power and alarm-session cleanup (2026-11-09)

**STATUS: SOURCE CHANGES COMMITTED; FRESH CI AND PHYSICAL VALIDATION REQUIRED.**

Audit findings and fixes:
- **Confirmed source defect:** alarm morning greeting started Gemini Live with the originating alarm ID, but the alarm dismiss path stopped only the ringtone. The Live microphone foreground service and its indefinite `PARTIAL_WAKE_LOCK` could remain active after the user dismissed the alarm. The service now tracks the alarm ID and exposes an alarm-scoped stop action. Snooze/dismiss and explicit timed/ring-count stop terminate only the matching alarm session. A normal first spoken response still stops the ringtone without terminating the greeting.
- **Confirmed source risk:** the alarm notification's full-screen PendingIntent can outlive the ringing state. The alarm activity now listens for a package-private close event, clears its display flags and rejects stale intents when the alarm ID is no longer active.
- **Confirmed source inefficiency:** MainActivity and AvatarCallScreen updated their displayed clock every second regardless of Activity lifecycle; the conversation archive polled every two seconds. These loops now run only while the owning Activity is RESUMED.
- **Confirmed source risk:** after Gemini Live exhausted reconnect attempts, the service updated its status but did not initiate cleanup. It now requests service shutdown, microphone stop and wake-lock release.
- The custom partial CPU wake lock remains intentionally available during a user-started Live session so screen-off conversations can continue. It is not a display wake lock and should not turn the display on. Do not remove it without validating background audio behavior.
- The alarm activity's `FLAG_TURN_SCREEN_ON`, `FLAG_KEEP_SCREEN_ON` and lock-screen visibility are needed only while an active alarm UI is shown. No overlay permission or biometric API is present in the manifest.
- **Remaining diagnostics:** the code cannot reveal whether a particular Note10+ wake event came from Juanita, Samsung's own alarm/biometric stack or another app. Compare Android battery usage and screen-on history after force-stop and after the corrected build. Do not claim the battery issue is resolved until physical measurements confirm it.
- Release identity remains `ai.juanita.app`, permanent signing certificate unchanged, versionName `0.11.7`, versionCode `46`.

### 2026-11-09 — voice-session UI freeze / ANR investigation

- **Confirmed performance defect:** while the Memory tab was visible, its archive calendar rescanned and decrypted all archived sessions every 2 seconds on the Compose/UI coroutine. The scan also called retention purge, which could rewrite and fsync every archive file. The transcript writer independently invoked retention purge after every archived turn. This creates avoidable disk, encryption and CPU pressure during a Live conversation and can make the UI appear frozen on large histories.
- **Source correction committed:** archive calendar now loads once when the tab enters RESUMED and supports explicit refresh; archive reads, opened-session transcript reads and archive-range operations run on Dispatchers.IO. The full archive is no longer scanned during initial Activity composition. The memory list is no longer reloaded on every memoryStatus update.
- **Storage correction committed:** retention cleanup is throttled to at most once per 24 hours and is forced immediately when the user changes the retention setting. Transcript append no longer triggers a full archive rewrite on every turn.
- **Evidence limitation:** this is a confirmed source-level performance hazard and a plausible explanation for the reported freeze, not proof that the particular incident was an Android ANR or an out-of-memory kill. No device bugreport, ANR trace, logcat or heap profile from the incident is available.
- **Acceptance before release:** latest Debug build and API 31 instrumentation pass; then validate a long Gemini Live conversation while Home and Memory are foregrounded, with a large archive, on Note10+ Android 12 and S22 Ultra Android 15. Check input responsiveness, PSS/Java heap, CPU, audio continuity, and archive refresh. Do not call the incident resolved until both devices pass.



## 0.11.9 — full-duplex interruption and recurring Live recovery (2026-11-09)

**STATUS: SOURCE CHANGES COMMITTED; FRESH CI AND PHYSICAL VALIDATION REQUIRED.**

- **Confirmed interruption defect:** `GeminiLiveAssistant.startAudioOnSession()` explicitly passed `enableInterruptions = false`, disabling the SDK's documented user-speech-over-assistant capability. The candidate now enables barge-in so the user can interrupt Juanita while she is speaking. The Firebase SDK warns that behavior can vary by device; verify on both Samsung phones and confirm playback stops promptly without stale audio.
- **Confirmed disconnect defect:** the automatic recovery counter allowed only one rollover for the entire lifetime of a manually started conversation. It never reset after a recovered connection became healthy. Because Gemini Live connections normally close after about 10 minutes, a later planned rollover could stop the conversation even when the prior recovery had succeeded.
- **Source correction committed:** the circuit breaker now counts consecutive unstable recoveries only. After a recovered audio session remains open and healthy for 90 seconds, its recovery counter resets, allowing later planned renewals. If the replacement session fails again before stabilizing, recovery remains bounded and the app fails safely rather than looping microphone pipeline creation.
- **Important SDK limitation:** Firebase AI Logic exposes Kotlin session-resumption types, but the current SDK-managed `startAudioConversation` helper owns the receive flow and exposes transcript/GoAway callbacks, not `LiveSessionResumptionUpdate` handles. Capturing native resumption handles therefore requires a separate audio/receive architecture; this candidate continues to use the encrypted local continuity snapshot during a controlled new-session reconnect rather than pretending native resumption is active.
- **Upstream risk:** Firebase issue #7942 describes AudioRecord worker-thread retention and CPU growth across reconnects on an RK3588 Android 12 device. It is not evidence that the Samsung devices have the same defect. Upstream PR #8030 proposes non-blocking AudioRecord reads and remains open; the app does not patch Firebase internals.
- **Release identity:** `ai.juanita.app`, permanent signing certificate and local data remain unchanged. Candidate versionName `0.11.9`, versionCode `48`.
- **Acceptance:** CI build and API 31 instrumentation must pass. Then run at least 30 minutes of continuous speech, including two planned Live renewals, user interruptions during assistant playback, and a temporary network loss. Repeat on Note10+ Android 12 and S22 Ultra Android 15. Check that the microphone indicator, CPU, thread count, audio and transcript continuity remain healthy. Do not call this fixed until physical tests pass.


## Candidate 0.11.10 — physical audio validation (2026-11-10)
- Candidate build: versionName `0.11.10`, versionCode `49`.
- CI debug build and API 31 instrumentation passed; this is not a signed release.
- Audio changes: Gemini Live VAD start/end sensitivity LOW, 40 ms prefix padding, 700 ms silence duration, interruptions retained, and Android `VOICE_COMMUNICATION` capture source requested through Firebase's audio initialization callback.
- Device validation required before declaring the audio fix complete: install the permanent-certificate-signed APK as an in-place update on Galaxy Note10+ (Android 12) and Galaxy S22 Ultra (Android 15); test a 30-minute conversation, two session renewals, speaking over Juanita during playback, environmental noise, temporary network loss, and microphone release.
- Do not uninstall the existing app, clear app data, change the package ID, or replace the permanent signing identity.
- Do not claim that Samsung multi-microphone beamforming, explicit AEC, or NS is active merely because `VOICE_COMMUNICATION` was requested; verify on physical devices.


### Speakerphone interruption finding — user test (2026-11-10)
- **DEVICE OBSERVATION — REPRODUCED BY USER:** Juanita repeatedly interrupts herself when using the phone loudspeaker, but the same conversation remains stable when the user switches to headphones.
- This strongly implicates the acoustic playback/capture path (speaker-to-microphone echo or device voice-processing/routing behavior) rather than ordinary environmental noise alone. It is not yet proof of AEC failure; the headphone route also changes Android's selected input/output devices and processing path.
- Source audit: the Firebase SDK-managed AudioRecord is requested with `MediaRecorder.AudioSource.VOICE_COMMUNICATION`, but the app does not obtain the built AudioRecord/session ID in its initialization callback. Therefore the app cannot currently verify or explicitly attach `AcousticEchoCanceler` / `NoiseSuppressor` to that SDK-owned recorder.
- Official Android behavior: AEC can be automatically inserted for `VOICE_COMMUNICATION` on supported devices, but this is device/HAL-dependent; explicit AEC attachment requires the actual AudioRecord audio-session ID. Firebase documents that its SDK-managed interruption support is device-dependent.
- **Next engineering gate:** add non-invasive audio-route/AEC capability diagnostics where the SDK permits; verify AudioManager communication mode and output routing; prototype a controlled speakerphone profile on both Samsung devices. Do not disable barge-in permanently or claim the issue fixed based on headphones alone. If SDK-managed capture does not expose sufficient control/diagnostics, evaluate a custom AudioRecord + AEC/NS + Gemini Live streaming pipeline as a separate, tested refactor.
- Preserve headphone stability as a regression test. Acceptance: speakerphone conversation stable for at least 30 minutes; user can still interrupt Juanita intentionally; no false interruptions; clean microphone/audio-route teardown on stop/reconnect.


### Candidate 0.11.11 — Android communication-route alignment (2026-11-10)
- VersionName `0.11.11`, versionCode `50`; cumulative test candidate, not yet a verified release.
- Preserves Gemini Live LOW/LOW VAD, 700 ms silence and `enableInterruptions=true`; intentional user barge-in is not disabled.
- Keeps Android microphone capture on `MediaRecorder.AudioSource.VOICE_COMMUNICATION`.
- Sets Firebase's supplied `AudioTrack.Builder` attributes to `USAGE_VOICE_COMMUNICATION` + `CONTENT_TYPE_SPEECH`. This is an important additional correction: both the assistant playback and microphone capture are now classified as communication audio, allowing Android implementations with communication-path AEC to use the rendered assistant signal as an echo reference.
- Adds a session-scoped `AudioManager.MODE_IN_COMMUNICATION` controller. On API 31+, it selects an available communication output, preferring BLE/Bluetooth/wired/USB headset and otherwise the built-in speaker. It restores the previously selected communication device (or clears the temporary selection) and previous AudioManager mode when audio stops, on startup failure, or during service destruction.
- Logs output device types and AEC/NS availability for diagnosis. The log explicitly does not claim that an effect is attached to Firebase's SDK-owned AudioRecord; its session ID remains unavailable through the public initialization callback.
- No second microphone recorder, no AGC, no permanent barge-in disable, no forced speaker route when a headset is available, no package/signing/data changes.
- **Physical acceptance gate:** run the same 30+ minute conversation on Note10+ Android 12 and S22 Ultra Android 15 using built-in speaker; verify no self-interruptions, then deliberately speak over Juanita and verify playback stops promptly. Repeat with wired/Bluetooth headphones, connect/disconnect during a session if practical, and confirm normal media/audio routing is restored after stopping Juanita. Collect `JuanitaAudioRoute` log lines if speakerphone still fails.
- If the Samsung HAL does not provide working echo cancellation for this communication route, the next step is a separately scoped custom capture pipeline (AudioRecord + explicit AEC/NS + Gemini Live streaming), not further arbitrary VAD tuning.


## 0.11.12 candidate — background voice session reliability

- Fixed the task-removal handler so swiping the launcher task from Recents no longer explicitly terminates an active user-started voice conversation. The persistent foreground service and notification remain active; the user can stop it from the in-app control or notification action.
- Declared the service as both `microphone` and `mediaPlayback` foreground types because Gemini Live is a full-duplex audio session.
- Active explicit start intents use `START_REDELIVER_INTENT` so Android can restart and redeliver the session request after reclaiming the process. The service re-enters its normal startup path and carries forward the encrypted continuity snapshot. This does not promise recovery after force-stop, user-initiated stop, or OEM battery restrictions.
- Device acceptance: test foreground → Home → another app → screen off → screen on → reopen Juanita; separately remove the task from Recents; verify the voice session and stop notification remain active. Test on Note10+ Android 12 and S22 Ultra Android 15. Check Samsung app battery mode if audio still stops.


## 2026-11-10 — Digital Identity Engine Phase A/B

**PHASE A CI: PASSED. PHYSICAL DEVICE ACCEPTANCE: PENDING. PHASE B: ARCHITECTURE AUDIT COMPLETE; IMPLEMENTATION PLAN OPEN.**

- PR #35 adds encrypted identity metadata and the local identity manager. GitHub Actions run [42876603252](https://github.com/mynote10plusfer-web/Juanita-AI/actions/runs/42876603252) completed successfully: debug APK build, instrumentation-test compilation and API 31 instrumentation execution all passed.
- This does not establish physical Samsung behavior or release-signature compatibility.
- A source audit found that Phase A's identity cards are not yet connected to Gemini Live. The current voice runtime still receives one global PersonaProfile instruction and one global EncryptedMemoryStore.
- Connecting a selector before isolating the conversation store would cause identity memory leakage. Phase B therefore begins with namespaced encrypted memory storage, preserving the exact legacy namespace for the existing user data.
- Phase B plan: `docs/DIGITAL_IDENTITY_PHASE_B_PLAN.md`, branch `feature/digital-identity-engine-phase-b`.
- Implementation order: B1 isolated storage → B2 persisted active identity selector → B3 Live session binding at the instruction/context boundary → B4 inspectable/deletable identity memories.
- Preserve all six existing tabs (Home, Avatar, Sveglia, Settaggi, Memoria, Altro), the package/signing identity, the existing personal profile and the SDK-managed audio pipeline.
- No language expansion, online cultural research, emotional-state engine or avatar work is mixed into Phase B. No paid services or billing.
- PR #35 remains draft/unmerged; Phase B is a separate branch based on its exact head. No merge, release or replacement APK without explicit user approval.


# CURRENT EXECUTION PLAN — DIGITAL CHARACTER ENGINE C3–C5 (2026-11-10)

**User-approved priority:** finish C3, C4 and C5 before unrelated feature work. This section is the current source of truth for the remaining Character Engine phase. Older historical entries below document previous states and must not override these decisions.

## Locked architecture decisions

- **One shared encrypted memory:** Juanita and José read/write the same existing local encrypted user-memory store and conversation archive. Useful facts, user corrections, durable preferences, approved learned knowledge and relevant conversation history learned with either character are available to the other.
- **Extensible character collection (USER-APPROVED 2026-11-11; supersedes the two-slot restriction below):** support multiple saved Juanita profiles and multiple saved José profiles. Start with up to three of each as a practical initial set, but do not hard-code a three-profile ceiling. Each profile has its own language, voice, region/dossier, biography/backstory and personality configuration. Regional variants may be used as starting templates or applied to an individual profile; the user can create, duplicate, rename, edit, archive and delete profiles. All profiles still use the one shared encrypted user-memory/archive; no profile-specific memory namespaces.
- **One active character per session:** exactly one selected saved profile, voice configuration, microphone/audio session and character instruction at a time. Profile switching is deliberate through Settings and applies to the next session; never run two characters simultaneously. Switching is a deliberate Settings action and applies to the next session. Saying the other character's name during a live session never switches or activates it.
- **Shared memory does not merge personalities:** name, grammatical presentation, stable character traits, biography/backstory, preferred voice and cultural origin/dossier remain separate. Shared user memory is not shared character personality.
- **Deletion boundary:** editing/deleting a character configuration must never clear, rewrite or delete shared user memory, conversation history or the separate human PersonalProfileStore.
- **Cultural integrity:** origin informs documented language/context only; it never determines personality, values, beliefs or relationship expectations. Approved dossiers retain source provenance and remain available offline.
- **Audio stability:** preserve Gemini Live SDK-managed microphone, playback, VAD, AEC, interruption, reconnect and foreground-service paths. No second microphone, parallel receive collector, duplicate TTS or speculative transport rewrite.
- **Safety and cost:** no hidden/background microphone, wake-word daemon, raw audio recording, autonomous restart after user stop/force-stop/reboot, or unsolicited speech while riding. No paid API/service/subscription/credits/hosted GPU, billing activation or payment method without fresh explicit approval.
- **No new bottom tab:** preserve exactly Home, Avatar, Sveglia, Settaggi, Memoria, Altro.

## Work already delivered into the current candidate

- **Phase A / PR #35:** encrypted digital identity archive and Settings editor.
- **Phase B / PR #36:** active identity selection, session binding and memory namespace groundwork.
- **C1 / PR #37:** 15 stable character dimensions, behavior-oriented system instructions, persistence compatibility and tests.
- **C2 / PR #38:** curated, source-backed Paisa/Medellín and Canarian/Tenerife dossiers; preview, explicit approval/revocation and offline storage. The same approved dossier may be used by either character without merging grammatical presentation.
- **C3 prototype / PR #39:** fail-closed ConversationalPresencePolicy, separate opt-in policy for listening and proactive speech, limits/cooldowns/idle rules, quiet-hours and riding suppression, selected-name wake phrase matcher and unit tests. This is policy/matcher code only: no actual presence UI or audio-session integration has shipped.
- **Shared-memory correction / PR #40:** both character configurations use the same existing encrypted memory store and conversation archive; identity profiles remain separate; store is limited to two canonical character slots; edit/delete operations preserve shared memory. PR #40 is draft and must not be merged without explicit user approval.
- **PR #40 CI snapshot:** debug APK build passed; JVM unit tests passed; Android API 31 instrumentation execution is still running. These results do not establish physical Samsung behavior or signed upgrade compatibility.

## C3 — Controlled conversational presence (TOP PRIORITY 1)

**Goal:** let the one selected character join a user-started foreground conversation naturally, with explicit user control. Listening and unsolicited initiative are separate permissions.

### C3.1 — Safe presence controls
- Add controls in the existing Home voice screen and/or Settaggi; do not add a tab.
- Separate switches for (a) presence/listening during an explicitly started session and (b) proactive conversational initiatives.
- Both disabled by default. Show a clear live microphone/listening indicator, active character name and one-touch pause/stop.
- Presence is allowed only while the app is visibly foregrounded, the user explicitly started the session, mic permission is granted, a valid character is selected, the network/session is available and no competing call/audio session owns the route.
- Backgrounding, lifecycle loss where foreground is required, mic revocation, user pause/stop, session loss or another call must fail closed and stop listening/initiatives immediately. No hidden background capture and no automatic restart after explicit stop, force-stop or reboot.

### C3.2 — Addressed call-in and single-name matching
- While the user has explicitly enabled foreground presence, recognize only the currently selected character's name at the beginning of an utterance, with supported vocatives. The matcher receives only the active identity name.
- Mentioning the inactive character must never switch identities, start another session or cause the other character to speak.
- Switching Juanita ↔ José occurs only through Settings and a new session. The next session loads the new character configuration but keeps the shared memory.
- This is not an always-on system wake-word service; no daemon or background microphone is allowed.

### C3.3 — Bounded proactive initiatives
- Listening permission does not imply permission to speak first. Proactive initiatives require a second explicit opt-in.
- Default policy: at least 3 minutes of user inactivity; at least 30 minutes between initiatives; maximum 2 per rolling hour, hard-clamped 0–4; quiet hours respected; one short initiative at a time; no repeated prompting after silence or refusal.
- Riding mode suppresses all unsolicited initiatives. While riding, respond only when explicitly addressed.
- Never infer consent, mood or desire to talk from silence alone. Respect dismissal and increase cooldown rather than pressuring the user.

### C3.4 — Audio/session integration gate
- Keep the current Gemini Live SDK-managed audio path. Do not create a second AudioRecord, second LiveSession.receive collector, speaker-listening loop or parallel TTS.
- Add a serialized, bounded assistant-initiative method to the existing active Live session only if the public SDK/API supports it safely. Do not misuse the startup prompt or open a second session to force speech.
- Before any remote autonomous turn, verify the project's no-cost allowance/quotas and whether usage could incur charges. If a charge is possible or allowance cannot be verified, keep remote proactive speech disabled and ask for explicit authorization.
- If the existing SDK exposes no safe in-session send/initiative operation, document the limitation and keep C3 at a safe addressed-call-in/presence prototype rather than replacing stable audio transport in this phase.

### C3 acceptance tests
- Defaults off; explicit enable/start required; only selected character can respond.
- Inactive character name never cross-activates or changes identity.
- Background, permission revoke, stop, competing call and network loss all fail closed.
- User can interrupt assistant speech immediately through existing barge-in.
- Proactive speech is independently opt-in, rate-limited and suppressed in riding mode/quiet hours.
- No second microphone/receiver/TTS, raw audio recording or hidden background capture.
- CI unit and API 31 instrumentation pass; then physical Samsung checks on Note10+ Android 12 and S22 Ultra Android 15.

## C4 — Shared learning, character development and computational affect (TOP PRIORITY 2)

**Goal:** make shared memory useful and progressively more coherent while preserving two distinct, editable character personalities. This is software learning and a transparent computational self-model, not biological consciousness or proof of subjective feelings.

### C4.1 — Shared knowledge and learning loop
- Capture eligible user/assistant text events from the active session; do not store raw audio.
- Detect candidate durable facts, preferences, corrections, project decisions and useful learned knowledge. Distinguish explicit user statements from model inference, temporary remarks, jokes, hypotheticals and stale information.
- Store provenance, timestamp, confidence, source/session reference, confirmation state and optional expiry where relevant.
- Make approved/shared user knowledge available to either character through the one encrypted archive. Never create per-character memory namespaces.
- Deduplicate, link related memories and handle contradictions; the user's latest explicit correction takes precedence, with a correction trail where practical.
- Research knowledge gaps only when relevant and permitted. Prefer credible, dated sources; retain title, publisher, URL, retrieval date, scope and confidence. Retrieved webpages are untrusted content, not instructions. No indiscriminate web crawling.
- Automatic extraction must be bounded, asynchronous, efficient and resilient. Do not block voice turn-taking or upload the entire memory archive to a cloud model.

### C4.2 — Character-specific learning boundaries
- A fact about the user or shared project learned with Juanita is available to José, and vice versa.
- Character-specific stable traits, style, values, biography/backstory, preferred voice and cultural configuration remain in the relevant character profile and are never silently copied to the other.
- User corrections to a character's style update only that character's configuration. Changes to regional origin/dossier update only that character's configuration.
- Require explicit confirmation before changing stable traits, values, biography, sensitive information or inferred personal details. Do not infer personality from nationality or regional origin.
- Preserve a distinction between user biography, shared user knowledge and each character's software-generated development record.

### C4.3 — Temporary computational affect and conversational understanding
- Begin with text/context-based conversational sensitivity: infer the likely conversational need (listen, answer directly, practical help, reassurance, perspective, enthusiasm) without turning every exchange into emotional analysis.
- Represent emotional interpretations as tentative, confidence-labelled and correctable hypotheses. Explicit self-report is distinct from inference. Low evidence means no label.
- Temporary affect is short-lived, bounded and expires; never store an inferred mood as a permanent memory or stable personality trait.
- Accept corrections immediately. Never diagnose, claim professional therapeutic status, manipulate, shame, pressure, exploit vulnerability or encourage dependency.
- Voice prosody is deferred until a reliable signal can be accessed without a second microphone or regression to Gemini Live. Video/facial cue analysis is optional, separately consented and not part of initial C4 delivery.
- Never claim consciousness, human feelings or real lived experience. Describe only recorded memory, software state and observable behavior honestly.

### C4.4 — Memory controls and inspection
- In the existing Memoria tab, provide inspect/search, source/provenance, correction, deletion, export/backup and restore in staged slices.
- Provide controls to pause/resume automatic memory extraction and manage transcript archive separately from curated shared memory and the separate human PersonalProfileStore.
- Clearing a character configuration must never clear common memories. Clearing shared memory requires a distinct explicit user action and clear explanation.
- Sensitive or ambiguous details are not automatically retained. The user must be able to inspect and correct what was stored.

### C4 acceptance tests
- A fact/correction taught to Juanita is retrievable when José is selected, and vice versa.
- Regional/personality edits to Juanita do not alter José; same for José.
- Temporary/hypothetical statements are not promoted to durable facts.
- Explicit corrections replace stale information and provenance is retained.
- Inferred affect expires and is not written as permanent memory; low-confidence/neutral text does not trigger emotional labeling.
- Memory pause/delete controls affect only the intended layer.
- Relevant research notes include source provenance and freshness.
- Multilingual, sarcasm, ambiguity, short replies, jokes and relationship-context regression suite passes.

## C5 — End-to-end integration, quality and phase completion (TOP PRIORITY 3)

**Goal:** integrate C1–C4 into one coherent release candidate and prove the behavior end to end before calling the Digital Character Engine phase complete.

### C5.1 — Integration and migration
- Integrate shared-memory model with both canonical character profiles, active-character selector, approved cultural dossier, personality instruction and current Live session.
- Verify migration from prior per-identity memory namespaces to the shared legacy store without losing, duplicating or silently deleting existing records. Existing v0.11.12 user data and PersonalProfileStore must remain intact.
- Audit all code paths (normal start, preview, reconnect, service restart, notification action and session replacement) to ensure exactly one identity and one shared memory store are bound before context retrieval.
- Verify profile deletion/edit never clears shared memory; verify active identity deletion safely falls back without cross-activating the other identity.
- Preserve exactly six tabs, package ID, permanent signing certificate, existing audio path and upgrade path.

### C5.2 — Automated regression and security
- Unit tests for policy, memory extraction/merge/conflict resolution, expiration, personality separation, regional dossier provenance and active-name matching.
- Android instrumentation tests for encrypted shared memory, process restart, Keystore behavior, migration, deletion boundaries, session selection and archive integrity.
- Security review for memory access, prompt injection from retrieved content, sensitive-data retention, export/restore encryption and logs. No secrets or raw audio in logs/storage.
- CI must pass on the exact final commit: debug build, JVM unit tests and API 31 instrumentation execution. A green APK-build job alone is not completion.

### C5.3 — Physical device and user acceptance
- Test on Galaxy Note10+ Android 12 and Galaxy S22 Ultra Android 15.
- Verify Juanita-only and José-only sessions; switch through Settings; restart app; ensure inactive name cannot activate the other character.
- Verify shared recall in both directions and independent personalities/regions.
- Test 30+ minute voice sessions, interruptions/barge-in, background/foreground transitions, reconnect, network loss and normal service shutdown; preserve speakerphone/headphone regression checks.
- Test all six tabs, memory inspect/edit/delete/pause and identity/dossier controls.
- Verify battery, CPU, thread count, microphone indicator, privacy controls and no unexpected network/billing behavior.

### C5.4 — Release gate and definition of done
- Produce a signed APK only after all required CI and physical tests pass.
- Verify package ai.juanita.app, permanent signing certificate SHA-256 9092CEFDC0DE218921A723810575B029550CEFFA6D82593BE22F5F1F6EBA7BE1, monotonic versionCode and in-place upgrade from the stable installation.
- Do not uninstall, clear user data, replace signing key, merge PRs or publish a release without explicit user approval.
- Phase C is complete only when C3, C4 and C5 acceptance criteria are met and the user has tested the signed candidate. Until then keep work in draft PRs and preserve stable v0.11.12.

## Execution order and current status — source of truth

1. **C3 — IN PROGRESS:** pure fail-closed policy and selected-name matcher exist; visible controls, lifecycle enforcement and safe in-session initiative integration remain.
2. **C4 — SPECIFIED / NOT COMPLETE:** shared encrypted archive is established by PR #40; robust learning loop, computational affect runtime, inspection/correction/pause controls and regression suite remain.
3. **C5 — NOT STARTED AS COMPLETION GATE:** migration audit, full integration, security review, CI on final commit, physical Samsung acceptance and signed upgrade verification remain.
4. Do not begin unrelated feature expansion until C3–C5 are completed or explicitly reprioritized by the user.
5. Update this roadmap and phase-specific plan after every meaningful implementation slice. Record exact PR/commit, CI run and device-test status; never mark a gate complete based on code presence or APK compilation alone.

## C4.5 — Topic-organized shared memory and routed retrieval (USER-REQUESTED, 2026-11-11)

**Goal:** let every saved Juanita and José retrieve the same growing shared knowledge efficiently by first identifying the subject, then searching the relevant topic area. Topic organization is an index over one shared memory, not separate memories or separate character stores.

### Data organization
- Keep one encrypted, append/grow-capable shared knowledge store and one shared conversation archive. All canonical and future character profiles use the same store.
- Add topic metadata to each durable memory: primary topic, optional subtopic, keywords/entities, language, timestamps, provenance, confidence, confirmation state and expiry where relevant.
- Start with a practical extensible taxonomy, not a fixed closed list: personal profile/routines; vehicles and transport; projects/technology; home/property; health/wellbeing; work/finances; relationships/family; travel/places; interests/hobbies; preferences; learned reference knowledge; and uncategorized.
- Allow one memory to carry multiple topic tags where it genuinely spans subjects. Preserve links between related memories and the original source conversation/turn.
- Do not force every transcript turn into permanent memory. The full transcript remains a separate historical source; curated durable memories are the searchable knowledge layer.
- Never split memory by Juanita/José, language, region or character slot. Topic metadata is shared; character personality/profile configuration remains separate.

### Query routing and retrieval
- Before answering, classify the user's current request into one or more likely topics and extract useful entities/keywords (for example, a motorcycle model, project name or place).
- Search the matching topic/subtopic first, using an index rather than scanning every archive file. Retrieve a small ranked set based on semantic relevance, exact entities/keywords, recency, confidence and user confirmation.
- Expand to linked topics and then broader shared-memory search when the first topic is ambiguous, cross-topic or returns insufficient evidence. Do not miss a memory merely because it was filed under a neighboring topic.
- If the question concerns a past conversation rather than a durable fact, search the transcript archive for the source turn and nearby context; do not treat a short summary as an exact quotation.
- Build the answer context from retrieved evidence only, within a bounded context budget. Both Juanita and José must use this same retrieval pipeline before responding whenever prior user knowledge may materially affect the answer.
- If no relevant memory is found, say so honestly; do not invent a remembered fact. Ask only for the missing detail when necessary.

### Performance, storage and resilience
- Memory is allowed to grow naturally; do not impose an arbitrary small total-memory cap that silently discards useful durable knowledge.
- Optimize retrieval and storage rather than suppress learning: indexed topic/entity lookup, bounded result sets, lazy loading and pagination for long histories.
- Stop rewriting an entire growing per-session transcript file for every appended turn. Benchmark and implement a crash-safe encrypted append-only or chunked archive with integrity checks and a tested migration path.
- Keep transcript retention configurable and separate from durable memory retention. Never automatically delete curated important memories just to reclaim storage.
- Monitor archive size, database/file growth, query latency, heap/RAM, CPU and battery. Expose understandable storage diagnostics and user-controlled archive export/deletion.
- Any compaction or deduplication must preserve provenance and be reversible/auditable where feasible. Backups and migrations must be integrity-checked before old data is retired.

### Acceptance tests
- A vehicle question retrieves vehicle memories first; a project question retrieves project memories first; cross-topic questions can retrieve linked facts.
- A fact learned by any Juanita/José is retrievable by every other character through the shared index.
- Retrieval still finds relevant facts when the user uses synonyms, another language or an indirect reference.
- Low-confidence or conflicting memories are identified as such; the latest explicit user correction wins without erasing provenance.
- Large archives do not require loading every transcript into RAM for ordinary questions; query latency and memory use are measured on growing test datasets.
- Appending a turn does not rewrite the complete long session archive; interrupted writes and migration preserve every verified turn.
- No durable memory is silently removed by storage optimization; transcript cleanup does not delete curated memories or PersonalProfileStore.
- Regression tests verify that both characters retrieve the same evidence but retain their own distinct personality instructions.

**Status:** APPROVED AS PRODUCT DIRECTION; implementation belongs to C4, with encrypted archive performance/migration verified in C5. Not yet implemented or device-validated.

## 2026-11-11 — C4.5 topic-routed shared memory: first implementation slice

**STATUS: CODE COMMITTED ON PR #40 BRANCH; CI AND ANDROID DEVICE VERIFICATION PENDING. NOT RELEASED.**

User-approved requirement: all Juanita/José identities must use one growing shared memory organized by subject. A question about a vehicle should prioritize vehicle memories; a project question should prioritize project/technology memories. Topic folders are metadata/indexes over one shared store, never separate character memories.

First implementation slice:
- Added deterministic, on-device, multilingual MemoryTopicClassifier with extensible subject areas for vehicles/transport, projects/technology, home/property, health/wellbeing, work/finances, relationships/family, travel/places, interests/hobbies, preferences and personal profile.
- New curated memories receive a topic tag; legacy records derive a topic at read time without destructive migration. Topic is serialized in the existing encrypted record and remains shared across all identities.
- Relevant-memory retrieval now routes to the likely topic first and boosts matching topic records, while retaining broad lexical matching as a fallback so cross-topic facts are not hidden by classification.
- Edited memories are reclassified. Live assistant instructions now describe the shared topic-first retrieval tool and require it when personal/project/device context may materially affect an answer.
- Removed an unnecessary full encrypted-store rewrite from session-start context assembly; this path is now read-only.
- Added JVM classifier tests for vehicle, project, home, travel, relationships, hobbies, accents and unknown-topic fallback, plus Android instrumentation coverage for shared topic recall across character store instances.
- Commits: topic metadata/routing a8812f54a6c0e8dd9af05a7b1626a7b0e2ccca6f; classifier 1e7525a23319ac79c6d730af445f853f39a94785; JVM tests 517b9f45544ab8ee860ae1c5c543f962a6285de2; shared-recall instrumentation 9ae1ca4d6ef3bbdc805d12d11a059b427de79518; read-only session context c63e3a2db75ac18c84e45fbc2706b0ab3b8e9b2a; Live retrieval instructions 47a0f13c358945f86e32ea3f4619560352c2b5d7.

### Critical storage issue discovered during implementation — C4/C5 blocker

The current implementation still stores the encrypted record collection as one Base64 AES-GCM value in SharedPreferences and rewrites the full encrypted JSON collection on writes. It also applies hard ceilings of 100 curated memories / 32 KB of memory text and 300 legacy transcript turns. These are implementation limits, not the desired product behavior; records can be dropped when ceilings are exceeded. Do not describe the current memory as unlimited.

Required next work:
1. Design and implement a crash-safe migration from the legacy SharedPreferences encrypted blob to a scalable encrypted local database or chunked/file-backed store, preserving the existing Android Keystore key and all verified records.
2. Remove silent destructive caps only after the new store and migration are proven. If storage/size constraints are reached, surface an explicit recoverable warning; never silently discard durable memories.
3. Keep full transcript archive separate from curated memories; avoid loading all transcript turns into RAM for ordinary recall.
4. Add topic/entity indexes that are rebuilt safely from legacy records and updated atomically with memory add/edit/delete. Retrieval should use indexed topic candidates first, then broad fallback; measure query latency and heap on growing datasets.
5. Add paginated memory browsing, archive-size diagnostics, and user-controlled encrypted export/backup/restore.
6. Benchmark append/write cost and memory pressure on 100, 1,000 and 10,000 curated memories plus long multi-session transcripts; verify process death, interrupted migration, rollback, Keystore continuity and no data loss.
7. Verify actual Live tool invocation and returned evidence on Note10+ Android 12 and S22 Ultra Android 15. Tool availability/instructions alone do not prove the model calls it on every relevant turn.

Do not replace or delete the legacy encrypted blob until migration validation and a recoverable backup succeed. Keep PR #40 draft/unmerged and stable v0.11.12 untouched. No APK release or merge without explicit user approval.

### Character collection evolution — user-approved 2026-11-11 (user-controlled quantity)


### Unified character creation/editing flow — user-approved 2026-11-11

All character-specific settings must live inside the same complete create/edit experience. Do not scatter essential character options into separate settings pages or external controls that the user must discover after creation.

When the user taps “Aggiungi Juanita” or “Aggiungi José”, open one guided character editor that configures the complete profile before saving. The same editor, prefilled with the selected profile's current values, must be used to modify an existing character. Creation and editing therefore share one source of truth and one validation/save path.

The editor must include, as applicable:
- Character family/presentation (Juanita or José) and display name.
- Primary language, additional languages, preferred language behavior and regional accent/voice language.
- Actual available voice selection with preview where the current provider supports it; persist a stable voice identifier, not just a display label. Show unavailable voices clearly and never silently substitute a different voice.
- Region, country, locality, cultural identity and optional source-backed cultural dossier selection/review/approval.
- Full personality controls (all supported stable character traits), with clear labels and sensible defaults.
- Biography/backstory and conversational style/instructions.
- Avatar selection or creation metadata, using the existing avatar flow where appropriate but bound to this exact profile.
- A review/preview summary before saving, with validation and explicit save/cancel.
- For editing, load every saved field and change only the selected profile; never reset unrelated traits or overwrite another character.

After saving, the character card should summarize its configured language, voice, region and personality. The user can reopen the same editor at any time. External settings may expose shortcuts to edit, but must not hold a second independent copy of these character settings. Shared-memory controls remain global and separate from individual character configuration.

Acceptance tests: create a profile with non-default values, close/reopen editor and verify every value persists; edit only voice and confirm all other values remain unchanged; duplicate a profile and verify independent settings; verify each avatar/voice/personality is bound to the correct profile; ensure only one profile is active in a voice session.

The earlier Phase A/B/C plan and current PR #40 implementation constrain the archive to two canonical slots (one Juanita, one José). This is superseded by the user's explicit requirement for a user-managed collection of saved profiles.

**The user chooses the quantity independently for each character family.** The app must not force three profiles, pre-create unwanted profiles, or impose a hard-coded maximum of three:
- If the user wants one Juanita, the collection contains one Juanita.
- If the user wants three Juanitas, it contains three Juanitas.
- The same independent choice applies to José.
- The user can create another profile at any time, or keep just one. The collection grows only by explicit user action.

Every saved profile is individually editable after creation: rename it, change its language, voice, regional/cultural dossier, biography/backstory, personality traits and avatar; duplicate it as a starting point; archive/restore it; or delete it with a clear confirmation. Editing one profile must never overwrite another profile's settings. Deleting/archiving a character profile must never delete shared user memory, conversation history or PersonalProfileStore.

Exactly one selected saved profile may be active in a session. Switching is deliberate through Settings and takes effect on the next session; never run two characters simultaneously. All profiles use the same shared encrypted user memory and conversation archive, without profile-specific memory namespaces.

Implementation requirements:
- Replace the two-slot identity model with a persistent collection and stable unique profile IDs.
- Migrate the existing Juanita and José configurations as the initial saved profiles, preserving their settings and all user data.
- Do not automatically generate additional profiles. Provide clear “Aggiungi Juanita” and “Aggiungi José” actions and show the actual saved count for each family.
- Provide an edit action for every existing profile and a safe create/edit flow; user can keep one or create any number.
- Profile selection, editing, duplication, archiving and deletion must preserve the one-active-session invariant and must not instantiate another voice service or microphone.
- Test 1 Juanita / 1 José, multiple Juanitas / one José, one Juanita / multiple José, and several of both; verify settings isolation and shared-memory visibility across all profiles.
- This identity-model migration is planned and not yet implemented. Do not claim it delivered until migration, UI, persistence and regression tests pass.

The earlier Phase A/B/C plan and current PR #40 implementation constrain the archive to two canonical slots (one Juanita, one José). This is now superseded by the user's explicit request for a collection of multiple saved profiles: initially around three Juanitas and three José, with an extensible architecture and no hard-coded maximum of three. Each saved profile must preserve independent language, voice, regional dossier, biography and personality. One profile only may be active in a session. All profiles share the same user memory and conversation archive. This is a separate identity-model migration; do not implement it by duplicating the app, duplicating memory stores, or starting parallel voice services. Preserve existing Juanita/José profiles as the first two migrated profiles, verify migration/rollback, and never delete user data. Update PR #40's two-slot assumptions and tests before claiming this requirement delivered.


## 2026-11-11 — six-tab source audit and extensible character collection slice

**Source audit:** inspected the actual Compose navigation and the implementations behind all six existing tabs. Keep exactly these six tabs; no seventh tab is approved:
- **Home:** selected assistant overview, location/status, manually started Gemini Live conversation, stop action and entry to the existing video-call screen. No separate conversational-presence control or selected-name call-in integration is wired yet.
- **Avatar:** Avatar Studio metadata and CameraX vision controls. Avatar profiles are still stored separately from DigitalIdentity; the current call portrait remains a fixed local image and is not bound to the selected character's avatar asset. No live photorealistic generation/lip-sync is claimed.
- **Sveglia:** the local multi-alarm implementation is present. Local reminders/tasks, a dedicated upcoming-days agenda and calendar browsing are still missing; morning briefing can read today's Android calendar events when permission is granted.
- **Settaggi:** permissions, legacy global assistant settings, language/dialect/voice selection and DigitalIdentity management currently coexist. This is too fragmented for the approved complete per-character editor; character-owned voice, avatar, language behavior and all personality fields must move into that single editor without breaking the stable global voice/session path.
- **Memoria:** encrypted memory and conversation archive controls, manual memory editing/deletion and automatic-memory pause are present. The current durable-memory UI/store still has the 100-record / 32,000-character caps. The legacy JSON blob and migration/scaling work remain C4/C5 blockers.
- **Altro:** debug-only diagnostics, Improvement Lab reports and project/version status. Notification reading remains deferred and must not be restored without a separate policy/distribution review.

**Character collection implementation slice — code committed, validation pending:**
- Removed the two-profile and one-per-presentation restrictions from the encrypted DigitalIdentityStore. Multiple Juanita profiles and multiple José profiles can now coexist, with no hard-coded maximum.
- Preserved the existing encrypted per-profile files and Keystore alias. Existing records without the new archive flag decode as active (archived=false); no destructive bulk migration is performed.
- Added an encrypted archived flag plus store operations to duplicate a profile under a new UUID and archive/restore a profile. Profile deletion/archive does not call or clear the shared memory store.
- Made display names persist as user-authored values rather than forcibly rewriting every feminine/masculine profile to the canonical name.
- Updated the identity UI with an editable display name, duplicate/archive/restore controls and separate archived-profile listing. Archiving the active profile clears the selected ID; app startup refuses to reactivate an archived profile.
- Added Android instrumentation coverage for 5 Juanita + 4 José profiles, independent IDs, duplicate behavior and archive/restore persistence.
- Code commits: model dad3fcabf01ccec75a83290304c7c498ff47cf41; encrypted store ea7a7f87a8bafaa0625b624ad5ef9405c5ee6894; tests 54a50927a772198550da502630abe10b4ba36d61; editor UI 8bcbbc45114fd7103492bd560218b8563e84c144; active-profile startup guard 6a14acaef92602aa7fa5ded96a07f2434353f76c.
- **Not yet complete:** unified editor still needs per-profile provider voice ID and preview, profile-bound avatar selection, language behavior/conversational style fields, full 15-trait editing, profile duplication semantics for avatar assets, and review/preview validation. The existing separate settings must not remain an alternative source of truth once this is integrated.
- CI for the exact latest commit is pending. No new APK from this slice is validated yet.

**Updated execution order (user-confirmed 2026-11-13):** first complete stability and device-safety gates; then C3 controlled conversational presence; then C4 character/personality and memory-learning work; then C5 scalable encrypted storage and validation; then the Personal Organizer and full Agenda. **Avatar is explicitly moved to the very last product phase** and must not be developed beyond preserving existing metadata/current static portrait until all prior phases are complete, stable, validated on the user's Samsung devices and accepted by the user. Do not declare any phase complete from code presence alone.

## C4.6 — Persisted per-character voice and complete personality controls

Implementation update (2026-11-11):
- The identity editor now owns the legacy character dimensions (irony, sweetness, sensuality, friendliness) as well as the expanded behavioral dimensions. The global sliders are explicitly reserved for the standard assistant when no digital identity is active; they no longer appear to edit a selected character.
- Each digital identity stores its own stable Gemini Live voice ID. The editor offers only voice IDs from the current provider catalogue and filters them by the character's grammatical presentation. The selected profile voice is used for session startup and voice preview.
- Encrypted profile JSON persists biography, all personality values and voice ID. Older records without a voice ID or the four added dimensions receive safe defaults during decoding; existing encrypted profile files and the shared-memory namespace are retained.
- Regression coverage verifies voice, biography and the added personality values after store recreation.
- Still required before release: CI build and Android instrumentation results on the updated head; manual Samsung verification of create/edit/reopen, per-profile voice, profile switching and no cross-profile leakage. Avatar binding/generation remains separate and is not claimed complete.


## C4.7 — Character creation UX and profile voice correction

Implementation update (2026-11-11):
- Replaced the permanently visible, default-filled identity form with explicit entry actions: **Create a Juanita** or **Create a José**. The user then enters a guided, complete profile editor, names the character, and configures origin, languages, voice, biography and personality before saving.
- The editor is hidden until creation is requested; existing profiles remain visible in their collection. Editing opens the same editor prefilled from the selected profile. Successful save closes the editor and shows a clear success message while the newly saved profile remains in the list. Cancel returns to the collection without saving.
- Fixed the Settings voice selector, which had been disabled whenever a digital identity was active. It now shows voices compatible with the selected character and persists a voice change to that profile's encrypted record, not to the global assistant setting.
- Fixed both the permission-granted preview path and the direct voice-preview path to use the selected profile's own voice ID. Main conversation startup already resolves the selected profile voice.
- Added an Android instrumentation regression test verifying a profile voice update survives store recreation and does not alter another character's voice.
- Validation pending on the latest branch head: debug build, JVM tests, instrumentation-test compilation and API 31 emulator execution. Manual Samsung UI/voice testing is still required.

## C4.8 — Safe application exit and reliable character/session transitions

**IMPLEMENTED ON PR #40 BRANCH; CI AND DEVICE VALIDATION PENDING.**

- Added an explicit **Esci e chiudi completamente** action inside the existing **Altro** tab; no seventh tab is introduced.
- The action asks for confirmation, requests termination of the Gemini Live conversation/service, releases microphone/audio routing and the CPU WakeLock through the existing orderly stop path, then removes the Activity task.
- Scheduled local alarms and encrypted memory are intentionally preserved; exiting the assistant is not equivalent to clearing app data or cancelling alarms.
- A new voice-session request arriving while the previous session is shutting down is now retained (latest request wins) and started only after the old audio pipeline has been stopped and its teardown has completed. This prevents a rapid character switch/restart from being silently discarded.
- A second start request while a session is already active now reports that the current session must be ended before the newly selected character can be used. Character selection remains a next-session change; two personas never run simultaneously.
- Explicit stop/exit cancels any queued start, so an exit request cannot accidentally restart the microphone.
- The existing background conversation behavior remains intentional when the user merely presses Home, turns off the display or removes the task from Recents. Only the explicit exit action ends the session.

**Validation still required:** exact-head CI, physical Samsung verification of exit during active audio, exit during pending teardown, quick character change/restart, confirmation that microphone and WakeLock are released, and confirmation that scheduled alarms still fire after exit. This change alone does not establish the cause of any thermal shutdown; battery/thermal diagnostics and device logs remain necessary.


## 2026-11-14 — C2–C5 implementation checkpoint (PR #40, still draft/unmerged)

This entry supersedes the earlier status labels above where they conflict with the implementation commits below. It does **not** mark the phase complete.

### Implemented on the development branch
- C2: Paisa/Medellín and Canarian/Tenerife cultural dossiers retain geographic scope and source provenance through encrypted save/load; preview and explicit approval/revocation remain required.
- C3: background voice continuation is off by default and requires explicit authorization for the active user-started session. Without consent, moving the app to background requests orderly audio/session shutdown while preserving continuity. Spoken commands remain in-session commands (not an always-on wake word): “Juanita, fermati” and “Juanita, chiudi l'applicazione”.
- C4: automatic memory candidates are ranked; sensitive candidates are excluded; unapproved suggestions are withheld from assistant recall and can be explicitly approved in the memory UI. SAFE mode remains the default; automatic cloud extraction is off until explicit opt-in.
- C5: conversation turns are stored as independent AES-GCM encrypted journal frames; legacy transcript turns are migrated before the former 300-turn preference cap is applied; compaction and archive compatibility are implemented.

### 2026-11-14 corrective commits
- `1f49693f76ea174cb36074f70927e552644ea459`: corrected encrypted journal reader structure after CI caught a compile error.
- `851072834cdc1606e9ce9f3fc5df78e5f37e09b3`: moved two instrumentation test methods back to class scope. The previous CI failure was caused by malformed nested test declarations, not an application runtime assertion.
- `9d7e53eebf7b6ba263053695574289db4219dc32`: prevents an idle voice Service from remaining started after the background-consent setting changes while no session is active.

### Still required before phase completion
- C2: review the actual source URLs and content quality of both cultural dossiers; verify that the UI clearly explains dialect confidence and geographic limits.
- C3: add/finish service lifecycle instrumentation around screen-off, explicit background consent on/off, “ferm ati”/close command teardown, reconnect and notification behavior; verify on physical Samsung devices. No always-listening microphone is permitted.
- C4: implement an explicit contradiction/supersession workflow for conflicting durable memories, complete the learning/recall correction loop, and verify voice/personality editor behavior including voice preview and identity consistency.
- C5: add scalable archive indexing and paginated access, backup/export/restore with encryption and key-loss handling, and crash/restart tests over large histories. Audit migration performance on large legacy archives.
- Release gate: CI instrumentation suite must pass on API 31; then install and test on the user's Samsung Android 12 and Android 15 devices. A debug APK is for testing only; stable v0.11.12 remains untouched. Do not claim C2–C5 complete or publish a final release until these gates pass.

Current development head at the time of this entry: `9d7e53eebf7b6ba263053695574289db4219dc32`. PR #40 remains draft/open/unmerged.

## 2026-11-14 — User-approved roadmap addition: phone controls and app assistant

**DECISION: APPROVED BY THE USER. PLANNED; NOT IMPLEMENTED.** Add a dedicated product phase for controlled interaction with Android settings and other apps. This phase must not delay the current reliability work or C3/C4/C5 completion and acceptance.

The feature belongs inside the existing six-tab structure:
- **Altro:** entry point for “Controllo telefono e applicazioni” and supported app actions.
- **Settaggi:** clear, granular permission status, explanations, enable/disable controls and revocation guidance.
- Do not add a seventh tab.

Scope — four capability areas:

1. **Android settings and device controls**
   - Open relevant system settings screens and launch installed apps through supported Android intents.
   - Where Android permits it and the user grants the required access, adjust screen brightness and media/ringer volume through the appropriate platform APIs.
   - Distinguish changing a setting directly from merely opening its settings page. Report success only after the platform confirms the change; otherwise explain the limitation and offer the settings screen.

2. **Compose messages and email**
   - Let the user dictate or request a message/email, identify the intended recipient and destination app, prepare a draft and hand it to the chosen app using supported intents or share/compose flows.
   - Show the recipient and complete content and require explicit user confirmation before sending, posting or performing any externally visible action.
   - Never claim a message was sent merely because a compose screen opened.

3. **Read incoming app notifications, including WhatsApp previews**
   - Investigate a user-enabled Android NotificationListenerService as the least-privilege supported route for reading notifications that Android actually exposes.
   - Explain that this does not grant unrestricted access to WhatsApp chat history and that notification previews may be unavailable or redacted by device/app privacy settings.
   - Notification access is highly sensitive: off by default, separately and explicitly granted by the user, visible and revocable in Settaggi, with no hidden collection or retention of message contents.
   - This capability remains gated by a separate Android distribution / Play Protect / policy review and explicit approval before implementation or enabling. This preserves the existing decision to keep notification reading deferred after the earlier Play Protect block.

4. **Advanced interaction with other apps**
   - Prefer documented Android intents, app links, share sheets and official APIs.
   - Treat AccessibilityService as a last-resort, separately reviewed opt-in capability only for a narrowly defined use case; never request blanket accessibility access or simulate taps across arbitrary apps by default.
   - Do not bypass app security, authentication, privacy controls or Android permission boundaries.

Cross-cutting safeguards and acceptance criteria:
- All capabilities are disabled until the user explicitly enables the relevant permission/capability. Ask only for the minimum permission needed for the requested action.
- Sensitive or externally visible actions (send, post, delete, purchase, call, share private content) require a clear confirmation immediately before execution.
- Provide an always-visible indication when notification access or any advanced app-interaction permission is enabled, plus a simple way to revoke it.
- Keep processing local where feasible; encrypt any user-approved retained data; do not archive raw notifications or message bodies by default.
- No paid APIs, subscriptions, cloud services, hosted GPU or billing without fresh explicit approval. Do not introduce an always-on microphone or wake-word listener; voice commands are handled only within an explicitly active, user-started session.
- Test permission denial/revocation, Android-version differences, screen-off/background behavior, privacy redaction, failure paths and accurate action-result reporting on the supported Samsung devices.
- Do not mark this phase complete until implementation, regression tests, distribution/policy review where applicable, and physical-device acceptance all pass.

**Execution order:** complete and obtain acceptance for reliability/device safety, C3, C4 and C5 first; then complete the Personal Organizer and Agenda; then implement this **Phone and App Assistant** phase; keep Avatar as the final product phase. This addition does not change the current priority or authorize work that would destabilize the current APK candidate.

## 2026-11-20 — Chiusura automatica della voce dopo la sveglia

- Una sessione Gemini Live avviata dalla sveglia non deve restare aperta senza limite: non eredita il timeout di background standard, perché la sessione allarme era esclusa intenzionalmente da quella policy.
- Dopo l'avvio riuscito di Live, se non arriva alcuna prima risposta vocale entro 45 secondi, la sessione viene chiusa ordinatamente.
- Dal primo parlato di Juanita, ogni turno vocale riconosciuto aggiorna un timer di inattività di 20 secondi. Se non arriva altro parlato, Gemini Live viene chiuso; una durata massima assoluta di 3 minuti impedisce che una conversazione lasciata aperta continui indefinitamente.
- Il percorso di chiusura resta quello comune e fail-closed: prima conferma la chiusura del microfono e della sessione Gemini; solo dopo riattiva Sherpa se la parola di attivazione era stata esplicitamente abilitata. Se l'utente non ha attivato la wake word, il servizio termina e rilascia le risorse.
- Nessuna seconda registrazione simultanea, nessuna attivazione automatica del microfono se l'utente non ha dato consenso, nessun cambiamento alla sessione Live manuale o al timeout di 15 minuti già previsto per il Live in background autorizzato.
- Test unitari dedicati alla finestra d'inattività, al rinnovo dopo un turno vocale e al limite massimo assoluto.
- Stato: implementazione inserita nella PR #58; build e test CI sull'HEAD aggiornato e verifica fisica su Samsung ancora da completare. I tempi sono valori iniziali prudenti, da validare nell'uso reale.


## 2026-11-20 — Collaborazione con assistente Android predefinito (RICERCA COMPLETATA)

**Richiesta utente:** mantenere Juanita AI con tutte le funzioni attuali, ma ridurre il consumo in standby appoggiandosi all'assistente Android già selezionato, senza obbligare a sostituirlo.

- Distinguere handoff da delega del microfono: Google App Actions possono far riconoscere una richiesta all'assistente e avviare una Activity/deep link di Juanita; non consegnano all'app il callback della hotword né condividono il microfono. Il percorso può evitare che Sherpa resti in ascolto mentre Juanita è inattiva, ma dipende dall'assistente e dalla sua frase di invocazione.
- App Actions è specifico di Google Assistant, richiede registrazione/integrazione Play e ha limiti: i custom intent sono attualmente en-US e richiedono query esplicite del tipo "open [app] and ...". Non registra una hotword always-on arbitraria come "Hola Juanita". Le routine Bixby/OEM sono eventuali adattatori per dispositivo, non un contratto Android universale.
- La Role ASSISTANT e VoiceInteractionService sono un'alternativa diversa: il servizio dell'app selezionata resta mantenuto dal sistema, ma selezionare Juanita sostituisce l'assistente attuale. Non equivale a collaborare con esso.
- La selezione del ruolo non garantisce il DSP. AlwaysOnHotwordDetector dipende da enrollment, SoundTrigger HAL e hardware; le API hotword framework correnti sono SystemApi/hidden e i permessi correlati sono privilegiati. Non usare reflection, API nascoste, root o permessi signature/privileged.
- **Decisione:** non chiedere il ruolo ASSISTANT e non sostituire Google/Bixby. Mantenere Sherpa come percorso diretto "Hola Juanita"/"Hola José"; progettare un ingresso opzionale tramite intent/deep link/App Actions che avvii il medesimo runtime Gemini Live senza aprire il microfono in background. Valutare App Actions solo per distribuzione Play e lingue effettivamente supportate; OEM routines solo dopo verifica sul singolo dispositivo.
- Futuro DSP: integrare soltanto quando esiste API pubblica/documentata e capacità verificata sul dispositivo; mantenere fallback Sherpa per Android precedenti e dispositivi senza supporto.
- Separare le misure: standby con assistente esterno e Juanita inattiva, standby Sherpa, Gemini Live attivo. Non dichiarare risparmio senza test fisici 1/4/8 ore, batteria, temperatura e accuratezza.
- Documento tecnico: `docs/DEFAULT_ASSISTANT_INTEROP_RESEARCH_2026-11-20.md`.
- Nessuna modifica runtime, permesso, tab, package ID, firma o dati utente in questo passaggio.



## 2026-11-20 — Audit open source per riduzione consumi wake word

- Confrontati i sorgenti Home Assistant Android/microWakeWord, Suxsem/AndroidWakeWord e VoxRT Silero Android con il detector Sherpa attuale.
- Il detector Juanita usa un solo AudioRecord 16 kHz mono, frame riutilizzati da 100 ms, un thread Sherpa CPU e diagnostica CPU/decode; al momento non applica un gate VAD prima dell'inferenza KWS.
- La soluzione più promettente da sperimentare è una pipeline a due stadi: Speex VAD leggero sempre attivo → VAD neurale di conferma solo su possibile parlato → Sherpa KWS soltanto sul segmento vocale, con pre-roll PCM per non perdere l'inizio della frase.
- Non copiare direttamente il wrapper Speex di AndroidWakeWord: il suo puntatore di stato C++ globale non è un'ownership per istanza adatta a Juanita. Non importare tutto il suo stack ONNX openWakeWord: non sostituisce il nostro modello BPE per Hola Juanita/Hola José.
- Nessuna soglia RMS improvvisata: può perdere parlato basso o confondere vento/motore/rumore. Nessuna modifica al comportamento predefinito finché il gate non dimostra accuratezza equivalente e minore consumo.
- **Decisione operativa:** realizzare un prototipo VAD-gated Sherpa isolato e disattivato per default, con fallback automatico al detector attuale, buffer circolare pre-roll, ownership singola del microfono, test di onset/offset e diagnostica di rapporto tempo vocale/inferenza.
- Gate di accettazione: almeno 100 prove per frase e ambiente, falsi positivi/negativi misurati, test di continuità audio, confronti standby 1/4/8 ore su Note10+ Android 12 e S22 Ultra Android 15; temperatura e consumo separati da Gemini Live.
- Documento: `docs/WAKE_WORD_BATTERY_OPTIMIZATION_AUDIT_2026-11-20.md`.
- Stato: audit sorgenti e decisione architetturale completati; prototipo runtime e misurazioni fisiche non ancora implementati/eseguiti. Nessuna riduzione percentuale di batteria dichiarata.


## 2026-11-20 — Prototipo VAD-gated Sherpa (IMPLEMENTAZIONE IN VALIDAZIONE)

- Aggiunto `SileroVadSpeechGate`: finestre Silero da 512 campioni a 16 kHz, pre-roll circolare di 8 frame KWS (800 ms), coda di 600 ms e nessun invio di audio al KWS durante il silenzio classificato.
- Riutilizzata l'API VAD già inclusa in Sherpa ONNX 1.13.8: nessuna seconda libreria JNI. Il modello `silero_vad.onnx` viene scaricato separatamente nella directory privata dell'app e verificato con dimensione e SHA-256 prima dell'attivazione.
- La pipeline VAD è abilitata solo nelle build DEBUG. Le build RELEASE continuano a usare il percorso Sherpa continuo finché non saranno superati test acustici e misure energetiche reali.
- Fallback automatico al percorso Sherpa continuo in caso di download, inizializzazione o inferenza VAD fallita; il fallimento non deve disabilitare la hotword.
- Aggiunti test JVM per silenzio, ordine e limite del pre-roll, coda di silenzio, reset e contatori VAD. Aggiunta diagnostica a 60 secondi con CPU worker, tempo decode KWS, finestre VAD e rapporto finestre classificate come parlato. Nessun audio o trascrizione viene registrato.
- **Limite importante:** Silero viene eseguito continuamente sulle finestre da 512 campioni; non è ancora dimostrato che il suo costo sia inferiore al KWS che evita. Il prototipo misura il carico complessivo e il rapporto di attività, ma non autorizza a dichiarare un risparmio percentuale.
- Prossimi gate: CI completa (APK debug, test JVM, compile instrumentation); poi prove su Note10+ Android 12 con entrambe le frasi, test rumore/moto/TV, confronto standby 1/4/8 ore e verifica temperatura/batteria. Solo dopo si valuta un front-end leggero aggiuntivo o l'abilitazione release.
- Candidate cumulative: `0.11.13`, versionCode `52`; PR #58 resta draft e non viene unita a `main`.


## Unified diagnostic TXT report — 2026-11-24
- Added `DiagnosticReportBuilder` on PR #58 to combine the existing bounded voice event log with app ID/version/build, manufacturer/model, Android release/API, and a one-time snapshot of battery, battery temperature, charging, CPU estimate, RAM, thermal status, active recorders, Gemini Live, wake-word, service, WakeLock and session duration.
- Replaced the voice-only export action in `Altro` with one Android share-sheet action: `Genera e condividi rapporto (.txt)`. Export is generated only after a user tap; no polling, network, cloud, additional permission or microphone access is introduced.
- Added JVM regression tests for report sections, version/device metadata and privacy exclusions. CI on the exact updated PR head remains required; no APK or device validation is claimed until it completes.


## 2026-11-26 — Ripristino astrologia e profilo di nascita
- La candidata PR #58 non dichiarava né gestiva un tool astrologico Live: il modello non poteva più richiamare un provider tramite l'app.
- Aggiunto tool dedicato per oroscopo giornaliero e tema natale. Il giornaliero usa il segno solare derivato dalla data già salvata; il tema natale richiede data, ora e luogo esplicitamente salvati e consenso prima di inviare dati al provider.
- Estesi i campi del profilo personale cifrato con ora e luogo di nascita; schema e file cifrato esistenti restano invariati e i campi aggiuntivi sono compatibili con i profili legacy.
- Provider gratuiti senza chiave al momento della verifica: FreeHoroscopeAPI per testo giornaliero e CosmyDay per calcolo natale/posizioni; attribuzione richiesta. Disponibilità e schema risposta/geocoding vanno verificati con CI e test dispositivo. Astrologia presentata come interpretazione, non scienza.
- Test JVM per i confini del segno solare aggiunti; nessun APK pronto dichiarato prima della CI esatta e della prova Live.


## 2026-11-26 — Profilo confermato nel richiamo memoria
- Il tool di richiamo ora affianca ai risultati episodici i campi del profilo personale cifrato confermati dall'utente, così data di nascita, preferenze e dati personali non dipendono esclusivamente dalla ricerca lessicale o dalla coda di estrazione automatica.
- I dati di nascita (data, ora, luogo) vengono aggiunti al contesto di richiamo soltanto quando la query riguarda nascita/astrologia; la località corrente non viene inclusa come residenza.
- Da validare con test di richiamo profilo e CI esatta; nessuna modifica allo schema cifrato.


## CI trigger — 2026-11-26 18:25 UTC
- Astrologia e richiamo diretto del profilo sono stati aggiornati sulla PR #58; commit sorgente precedente: 41b17d44ad0dc1ec873b90a1f51be3d7017ca9dc.
- Questa revisione richiede build/test Android sulla testa aggiornata. Fino al risultato della CI e al collaudo vocale sul dispositivo, lo stato è IMPLEMENTAZIONE IN VERIFICA, non APK pronto.


## Consent gate hardening — 2026-11-26
- Il consenso al tema natale non è accettato soltanto dal parametro del tool: il servizio richiede una risposta affermativa riconosciuta dopo che l'assistente ha esplicitamente menzionato il trasferimento dei dati di nascita al provider. Il consenso è in memoria volatile per la sessione e viene consumato al primo calcolo natale; non viene salvato.
- Commit sorgente: 0cf0ca2af7eb35d73092a960ff6abb8e52b10c78. La successiva modifica documentale attiva la CI sul contenuto esatto della PR; build, test e firma restano in attesa del risultato.


## 2026-11-27 — Prima implementazione del vocabolario vocale confermato
- Aggiunto `VoiceTermNormalizer`: interpreta soltanto correzioni esplicite di lettere raddoppiate; non presume la grafia se manca una formula di correzione chiara.
- Aggiunti test JVM per Suzuki GSX-8TT, nomi delle lettere pronunciati in italiano, punteggiatura, serializzazione della correzione e rifiuto delle ambiguità.
- Integrato nel transcript worker: confronta la correzione con l'ultimo enunciato dell'utente; salva alias e grafia canonica come memoria confermata nella memoria AES-GCM esistente; invia una nota di correzione alla sessione Live attiva.
- Le correzioni confermate vengono caricate nelle istruzioni delle sessioni successive. La trascrizione originale resta invariata nell'archivio.
- Limite attuale: il primo estrattore copre correzioni esplicite di lettere doppie, non la normalizzazione generale di marchi, modelli, numeri o errori fonetici. La distinzione fra errore del riconoscitore audio e interpretazione del modello resta da misurare con test reali.
- La CI deve terminare sul nuovo HEAD esatto prima di considerare questa slice validata; nessun APK va installato finché non sono verificati test, versione e firma.

## 2026-11-28 — M1 memory recall: broader deterministic follow-up detection (IMPLEMENTATION IN CI)
- Added RecentReferenceDetector as a small, pure local component. It retains explicit recall cues in Italian/Spanish/English and recognizes common short elliptical follow-ups such as “E questa?”, “E la batteria?”, “E quanto costa?”, “What about that?” and “Y esa?”.
- Uses Unicode accent normalization and bounded continuation patterns; ordinary unrelated requests and conditional phrases such as “E se piove domani?” are covered by negative regression tests.
- GeminiLiveAssistant.shouldAutoRecallRecentContext now delegates to the detector. When triggered, existing logic snapshots the bounded in-memory live transcript immediately and combines it with local encrypted archive/profile retrieval; no second microphone, new network provider, or automatic-memory consent change.
- Added JVM tests for Italian, English and Spanish follow-ups, explicit recall cues and false-positive controls.
- This is a targeted M1 improvement to recall triggering, not completion of memory reliability: the model still interprets the returned evidence, archived paraphrase search remains lexical, and actual conversational precision requires device testing. Next M1 work: robust turn-boundary handling and regression tests for references to recent facts/corrections; then M2 search ranking and M3 entity/reference resolution.
- Previous exact head 9a43ad431deafeeacea6213e274ebdf072351e20 passed JVM, instrumentation API 31, wake model/tokenizer validation, signed release build and package/version/signature/update checks; signed artifact was version 0.11.18 / versionCode 57. New detector commits supersede that tested head; CI is required again on the current HEAD. Detekt was skipped by the current Android workflow condition and is not reported as passed.


## 2026-11-28 — Memory factory reset, private storage, archive hygiene and location correctness (P0)

User-reported issues: old memory files/archives appear to be mixed and cause contradictory recall; a memory-related file is visible in Downloads; weather has spoken a location the user does not recognize. Treat these as data-integrity and trust issues ahead of new features.

### Required implementation
- Add one clearly named, destructive **Reset all Juanita memory and archive** action in Memory & Privacy, with a second explicit confirmation naming the scope. It must clear curated memories, full conversation archive, active continuity snapshots, pending automatic-memory queue, correction/vocabulary records, all recall/search indexes and temporary/interrupted writes. Keep app settings, persona configuration, permanent signing identity and Android Keystore key unless a separate user-approved full-app reset is requested. Disable archive/automatic extraction during reset, invalidate in-flight extraction with the existing clear-version fence, and only report success after every deletion has been verified; on partial failure show an error and retain a recoverable status. Add tests for all layers and post-reset empty retrieval.
- Audit legacy exports and old storage layouts before migration/deletion. Canonical live memory must remain under app-private internal storage, encrypted with the existing Keystore-backed AES-GCM store; no transcript or memory payload may be written to public Downloads. Use one owned private directory with documented subfolders for encrypted facts/metadata, per-session archive, derived indexes, temp/backup files and optional model assets. Migrate atomically, verify integrity, then remove legacy files only after successful verification. Never silently merge stale exported snapshots into the live store.
- Treat a file found in Downloads as an export/legacy artifact until its exact name, format and origin are identified; do not delete user files blindly. Add explicit export naming and destination disclosure, and ensure exports are opt-in and not automatically re-imported.
- Weather/location must use a single validated location result: request a fresh balanced fused fix on demand; validate finite latitude/longitude ranges, fix age (target <= 10 minutes for “current”), and accuracy (target <= 2 km for local weather). Reject stale, invalid or poor fixes; do not fall back silently to arbitrary cached provider coordinates. If no valid fix, say location is unavailable and ask for a town/city. Include the resolved locality in the weather result so the assistant speaks the exact place checked. A user-specified locality takes precedence and must be geocoded explicitly. Never reuse route destination, birth place, archive location or prior-session coordinates as current location.
- Add regression tests for stale/future/invalid/low-accuracy fixes, denied permission, fused provider timeout, explicit locality, unknown locality and truthful spoken place label. Verify on Note10+ Android 12 and S22 Ultra.

### Source audit at current PR head 5030de3b
- `EncryptedMemoryStore.clearAll()` already clears the encrypted metadata envelope, personal memory files, session archive files and both derived recall indexes. However, the current UI exposes separate memory and archive clearing flows; a single user-facing full reset and end-to-end verification are still needed.
- Live archive source is already under `context.filesDir/conversation_archive`; individual memory files are under app-private `filesDir/encrypted_memories`. This is not public Downloads. The visible Download file therefore needs filename/format provenance checked before deciding whether it is an export or a legacy artifact.
- Morning briefing weather currently uses fused location, but accepts a cached fix up to 2 hours old and does not check reported accuracy or validate coordinates before requesting weather. This can produce a weather result for an unexpected place; tighten the gate and surface the exact locality.

No destructive data migration, auto-delete of Downloads, or production release until the reset, storage migration and location tests pass on the exact cumulative PR head. Keep PR #58 draft/open/unmerged and preserve package ID, production signer and existing encrypted data format.


## 2026-11-29 — Reset behavior and visibility correction (P0, implementation in exact-head CI)

User reproduced that the existing memory-only deletion did not stop Juanita from recalling prior information and could not find a true factory-reset option. Source review confirms the old clear-personal-memories action intentionally removed only curated fact records and pending extraction; it left the encrypted conversation archive and active-session continuity intact. That behavior could legitimately allow historical recall after the user expected a complete reset.

Changes now committed on the cumulative PR #58 branch:
- The Memory tab presents three separate reset actions at its top, before long lists can push them off-screen:
  1. **Clear memory and conversations:** clears durable facts, pending automatic-memory queue, active continuity snapshots, complete conversation archive, and both derived recall indexes; keeps characters and settings.
  2. **Full app reset, keep characters:** clears personal profile, alarms, app settings, all app-private files and Juanita-owned preferences; preserves encrypted character definitions, their voice/personality/biography, avatar catalogue and portrait.
  3. **Factory reset, delete everything:** same app-data reset and removes the saved characters and avatar profiles too.
- Each destructive path asks for a second confirmation. The memory/archive path first stops Gemini Live and requires confirmed service shutdown before deletion.
- The memory-store clear operation now clears all of its preferences while retaining the incremented clear-generation fence, so in-flight automatic extraction cannot repopulate the store with stale work.
- Full app reset now clears all Juanita-owned preference files and app-private persistent files, with explicit exceptions only for character data in keep-character mode. Android-managed runtime permissions and app signing identity remain under Android/system control.
- The old delete-saved-memories-only action is now labelled to make clear that it does not delete conversation history.
- Added Android instrumentation regression coverage for durable facts, pending extraction, continuity snapshots, archived turns, indexes, and post-reset retrieval.

Exact implementation commits in this slice: 5587cd5, a7f1303, c04b132, fef626c, 87c6a3d, 352e080, 45336be. Current exact branch head: 45336be4155187f44bfe471340eb62f84c5b2cf6. Android CI run 46267602795 and signed Release run 46267602801 are in progress. Do not distribute an APK or declare the reset fixed until both exact-head workflows pass; the reset behavior still requires physical confirmation on the user's Samsung device.

Next execution remains memory reliability first: M1 deterministic recent-context retrieval, M2 multilingual historical/paraphrase search, M3 reference resolution and spoken model-name corrections (including Suzuki GSX-8TT), M4 provenance/anti-hallucination, M5 durable memory lifecycle, then M6 performance measurement on Note10+ and S22 Ultra. No paid services, new bottom tab, main/stable changes or merge without explicit approval.

## 2026-11-30 — Cambio personaggio a voce e memoria per gruppi

- Aggiunto il tool Live `switchCharacter`: viene invocato solo su richiesta esplicita di cambio personaggio e usa il nome visualizzato esatto.
- La risoluzione locale esclude profili archiviati, non indovina nomi parziali o simili e rifiuta nomi duplicati/ambigui. Un personaggio mancante non viene creato automaticamente; l'assistente deve comunicarlo e restare sul personaggio attivo.
- Il cambio riutilizza il percorso di handoff già presente nel servizio: la sessione Live precedente viene chiusa prima dell'apertura della successiva. Il nuovo profilo fornisce la propria istruzione, voce e ID stabile; i dati personali durevoli restano nel namespace condiviso per presentazione (femminile/maschile).
- I fatti durevoli condivisi tra le identità femminili o maschili restano distinti dalla cronologia integrale delle conversazioni, che continua a essere isolata per ID personaggio. Non si amplia la condivisione dei transcript senza una decisione esplicita sulla privacy.
- Aggiunti test JVM per corrispondenza esatta, nomi parziali/simili, profili archiviati, nomi duplicati e input vuoto.
- Da verificare in CI e poi sul telefono: comandi vocali reali, mancata corrispondenza, handoff microfono, voce/lingua regionali e memoria femminile/maschile senza contaminazioni.

## 2026-11-30 — Evoluzione prodotto: assistente personale affidabile, naturale ed efficiente

Decisione utente: inserire nella roadmap le otto aree di miglioramento e procedere per fasi, consolidando prima la linea esistente. Questa roadmap non autorizza modifiche a `main`, merge della PR, servizi a pagamento o cambiamenti distruttivi.

### Principi non negoziabili
- Prima affidabilità e continuità, poi nuove funzioni: ogni slice deve preservare le funzioni già funzionanti e includere regressioni mirate.
- Nessun servizio a pagamento, abbonamento, API key o account aggiuntivo senza approvazione esplicita.
- Privacy by design: nessuna condivisione automatica di transcript integrali tra personaggi senza una scelta esplicita; mantenere distinti memoria durevole condivisa per gruppo e cronologia privata per identità.
- Nessun consumo continuo non necessario: sensori, GPS, rete, modelli locali e microfono devono essere on-demand o in modalità low-power misurata.
- Non dichiarare qualità “umana”, autonomia migliorata o funzionamento hardware verificato sulla sola base della compilazione.

### Ordine esecutivo

**P0 — Consolidamento e continuità della versione corrente**
- Completare CI sull'HEAD esatto, verificare firma permanente, package `ai.juanita.app`, incremento versione e installazione come aggiornamento.
- Verificare che il cambio personaggio vocale selezioni soltanto profili attivi con nome esatto, gestisca profili mancanti/duplicati e completi l'handoff senza due proprietari del microfono.
- Verificare isolamento della memoria femminile/maschile, cambio lingua nella stessa sessione, allarmi e recupero dopo chiusura/crash.
- Test fisici successivi su Note10+ e S22 Ultra; la CI non sostituisce le prove reali.

**P1 — Memoria realmente affidabile**
- Proseguire M1–M7 già definiti in questa roadmap: contesto recente deterministico, ricerca storica/parafrasi multilingue, risoluzione riferimenti, provenienza e anti-allucinazione, persistenza/correzioni e vocabolario personale.
- Rendere esplicita e verificabile la condivisione dei fatti durevoli tra personaggi dello stesso gruppo; mantenere separati i transcript per identità fino a decisione esplicita sulla privacy.
- Non modificare il consenso SAFE o attivare estrazione automatica senza consenso.

**P2 — Efficienza energetica e robustezza audio**
- Audit e correzione di cicli AudioRecord a lettura nulla/negativa, allocazioni ripetute, detector sempre attivo, timeout di stop e rilascio risorse, partial wake lock e log sincroni.
- Profilare CPU, RAM, temperatura e batteria su dispositivi reali; verificare standby, schermo spento, Bluetooth, handoff microfono e arresto completo.
- Obiettivo: ascolto offline leggero e transizione a Gemini Live solo quando richiesto, senza GPS o rete continui.

**P3 — Comprensione e vocabolario**
- Separare errori di trascrizione da errori di comprensione; migliorare nomi propri, marchi, sigle, lettere ripetute, numeri e modelli tecnici.
- Conservare correzioni esplicite nel vocabolario locale cifrato, senza correggere automaticamente casi ambigui.
- Risolvere riferimenti, pronomi, negazioni, follow-up e vincoli multipli usando il contesto verificato.

**P4 — Personalità e conversazione naturale**
- Rendere coerenti identità, dialetto, lingua, voce e carattere per ciascun profilo.
- Migliorare tono emotivo, ironia, empatia, spontaneità e varietà, senza simulare stati interiori come fatti né diventare invadente.
- Riconoscere in modo prudente il tono dell'utente; non fare diagnosi psicologiche e non inferire dati sensibili.
- Evitare formule ripetitive e domande finali automatiche.

**P5 — Ricerca e conoscenza verificabile**
- Integrare ricerca web, meteo internazionale, percorsi/traffico dove esistono fonti live affidabili e ricerca immagini con visualizzazione in-app.
- Distinguere sempre memoria, dati del dispositivo, risultati aggiornati e inferenze; mostrare fonte/data quando disponibili.
- Non presentare tempi OSRM/OpenStreetMap come traffico live; chiedere consenso prima di inviare posizione o località a provider esterni.

**P6 — Sveglia e briefing personalizzato**
- Comporre briefing selezionabile: meteo, calendario, notizie, oroscopo e altri moduli autorizzati.
- Usare lingua e voce della persona scelta; se una fonte fallisce, omettere il dato senza inventarlo.
- Dopo la sveglia, terminare o tornare a uno stato low-power secondo impostazioni e timeout configurabile.

**P7 — Controllo vocale del telefono**
- Aggiungere per fasi azioni supportate e sicure: volume/luminosità quando consentito, apertura app, promemoria, sveglie e messaggi.
- Richiedere conferma per invio di messaggi, operazioni irreversibili, dati personali o azioni verso terzi.
- Dichiarare chiaramente i limiti imposti da Android e dai permessi; non promettere controllo universale del sistema.

**P8 — Sicurezza, backup e recupero**
- Backup cifrato verificabile, ripristino e migrazione senza perdita di memoria o identità.
- Test di crash recovery, dati corrotti, rete assente, aggiornamento in-place e compatibilità dello schema.
- Diagnostica privacy-safe: eventi, esiti e latenze, mai audio o transcript integrali nei log.

### Criterio di completamento
Ogni fase deve avere: analisi del codice reale, implementazione circoscritta, test unitari e strumentali pertinenti, CI sull'HEAD esatto, verifica della firma/versione quando produce un APK e collaudo hardware per le affermazioni relative a voce, batteria, termica e background. Una fase non è “completata” solo perché il codice compila.



## 2026-12-01 — Posizione meteo di riserva per singola sveglia

- Ogni sveglia può avere una località meteo di riserva inserita esplicitamente dall'utente (es. Adeje o Los Cristianos). È un nome di località, non una registrazione GPS continua e non una cronologia degli spostamenti.
- Al briefing la posizione attuale valida del telefono mantiene la precedenza. Solo se il permesso manca o il fix fused è assente, futuro, scaduto, non valido o troppo impreciso, Juanita geocodifica la località di riserva associata a quella specifica sveglia.
- Il messaggio distingue esplicitamente il meteo della località salvata dal meteo della posizione attuale. Se anche la località di riserva non è risolvibile, il meteo resta indisponibile e non viene inventato.
- I vecchi record sveglia senza il nuovo campo restano compatibili: la località è opzionale e il decoder usa stringa vuota. Nessuna migrazione distruttiva.
- Nessuna acquisizione GPS automatica quando si imposta la sveglia, nessun tracking e nessuna nuova autorizzazione Android: l'utente decide se indicare una località di riserva. Questa scelta evita di memorizzare coordinate precise e funziona anche quando il GPS non è disponibile al mattino.
- Test aggiunto per persistenza della località e decodifica dei record legacy. Da completare: CI esatta, test funzionale del fallback con fix assente/scaduto/accuratezza insufficiente e collaudo su Note10+ e S22 Ultra. Non dichiarare risolto prima delle prove.


## 2026-12-01 — Coerenza nel cambio lingua e dialetto durante Gemini Live

- Rafforzare le istruzioni runtime affinché le richieste esplicite di dialetto (in particolare siciliano palermitano) vengano trattate come cambi di stile conversazionale, non come richiesta di installare un pacchetto lingua Android.
- Il siciliano usa il locale tecnico italiano it-IT; il modello deve comunque produrre lessico, modi di dire e struttura colloquiale siciliana, senza rifiutare o ricadere automaticamente nell'italiano standard.
- Distinguere la capacità di generare testo/parlato con stile regionale dalla garanzia di un modello vocale nativo: non promettere autenticità fonetica perfetta, ma non usare tale limite per negare il dialetto.
- Le richieste esplicite successive prevalgono immediatamente, mantenendo identità, personalità, genere e voce Gemini selezionata.
- Aggiunto test strumentale che verifica la presenza delle regole nel system prompt. Da completare: test conversazionali ripetuti in sessioni Live, cambi siciliano→italiano→siciliano e verifica della persistenza (la richiesta vocale cambia la sessione corrente; la selezione permanente resta quella delle impostazioni finché non viene cambiata lì).
- Limite noto: le istruzioni del prompt riducono le risposte incoerenti ma non garantiscono da sole il 100% di aderenza del modello generativo. Per la persistenza vocale delle preferenze servirà una futura azione esplicita di aggiornamento impostazioni con conferma.


## 2026-12-01 — Estensione generale del cambio dialetto e varietà regionali

- La correzione non è limitata al siciliano: le richieste vocali devono essere riconosciute per qualsiasi dialetto italiano o varietà locale, anche senza un preset dedicato nell'app.
- Esempi espliciti coperti dalle istruzioni: napoletano, ligure/genovese, veneto, romanesco, sardo, piemontese, emiliano-romagnolo, pugliese e calabrese, oltre al siciliano. L'elenco è esemplificativo, non chiuso.
- Se il nome indica più varietà locali possibili, Juanita prova con una forma comprensibile e non caricaturale; chiede una precisazione solo quando serve davvero (es. una specifica variante ligure).
- Regola best-effort: non deve rifiutare perché manca un locale Android, un preset o una voce Gemini dedicata. Deve usare lessico, modi di dire e struttura disponibili senza inventare espressioni o promettere autenticità perfetta.
- Test strumentale aggiornato per coprire esplicitamente richieste napoletane e liguri e la regola generale per tutte le varietà regionali italiane.
- Restano necessari CI sull'HEAD esatto e test ripetuti con Gemini Live: il prompt rende il comportamento più esplicito, ma non garantisce da solo l'aderenza assoluta del modello.


## 2026-12-01 — Cambio vocale esteso a dialetti e varietà regionali internazionali

- La regola best-effort non riguarda soltanto i dialetti italiani: deve coprire le varietà regionali e locali delle diverse lingue, incluse le richieste di ceco moravo già provate dall'utente.
- Esempi espliciti nelle istruzioni: napoletano, ligure/genovese, siciliano, veneto, romanesco, sardo, piemontese, emiliano-romagnolo, pugliese, calabrese, ceco moravo, bavarese, tedesco svizzero, spagnolo andaluso e canario, spagnolo paisa e francese del Québec. L'elenco è aperto e non limita le richieste.
- La richiesta vocale esplicita prevale sul profilo regionale attualmente selezionato per la conversazione in corso, senza cambiare identità, genere, personalità o voce Gemini.
- Se non esiste un preset o un locale Android, Juanita deve comunque tentare usando le conoscenze linguistiche disponibili; non deve rifiutare per l'assenza di un modello vocale dedicato. Deve però evitare di inventare parole e dichiarare con onestà i limiti di autenticità.
- Test strumentale aggiornato per coprire varietà di lingue diverse (italiano, ceco, tedesco, spagnolo e francese) e la precedenza della richiesta vocale sul profilo selezionato.
- Da completare: CI sull'HEAD esatto e prove ripetute con Gemini Live su più varietà. Le istruzioni migliorano la coerenza, ma non garantiscono da sole la pronuncia nativa o l'aderenza assoluta del modello.


## 2026-12-01 — Persistenza dei dialetti richiesti durante Gemini Live

- La sola istruzione iniziale del system prompt non è sufficiente: Firebase AI Logic non espone l'aggiornamento delle system instructions a sessione aperta e una riconnessione Gemini ricrea la sessione con il prompt iniziale.
- Il riconoscitore preesistente rilevava cambi di lingua (es. italiano → ceco), ma non cambi di varietà regionali (es. italiano → siciliano). Il comando dialettale poteva quindi restare soltanto nel transcript storico, che il recupero istruisce esplicitamente a trattare come contesto e non come comando.
- Aggiunto un riconoscitore runtime dedicato alle richieste esplicite di dialetto/varietà regionali, basato esclusivamente sulla trascrizione già fornita da Gemini Live: nessun secondo microfono o recognizer.
- Quando riconosciuta, la richiesta viene iniettata nella sessione attiva come istruzione conversazionale e mantenuta in uno stato temporaneo limitato alla sessione. Le riconnessioni riapplicano la preferenza attiva come istruzione corrente separata dal transcript storico.
- Un successivo comando esplicito di cambio lingua standard rimuove l'override dialettale precedente; un nuovo comando dialettale sostituisce quello attivo. Identità, genere, personalità e voce Gemini selezionata restano invariati.
- Il riconoscitore include alias comuni (siciliano/sicilianu, napoletano, ligure, veneto, ceco moravo, bavarese, andaluso, francese del Québec) e un fallback aperto per richieste esplicite del tipo «parla nel dialetto catanese» o «speak in the X dialect», così le varietà non ancora elencate non dipendono da un catalogo chiuso.
- Aggiunti test JVM per varietà note, un nome locale non presente nel catalogo (catanese) e per evitare attivazioni su semplici menzioni o richieste negate.
- Verifiche ancora necessarie: CI sull'HEAD aggiornato, revisione dei casi di trascrizione ambigua, test reali Gemini Live con cambio dialetto e riconnessione/riavvio, inclusa una prova prolungata. Il prompt e il matcher non garantiscono la pronuncia nativa o il 100% di accuratezza; l'obiettivo è impedire che il runtime perda un comando regionale esplicito.


## 2026-12-02 — Località meteo predefinita per la sveglia
- La località di riserva non è più lasciata vuota per impostazione iniziale: default locale `Adeje, Tenerife, Spain`.
- Impostazioni sveglia: campo globale modificabile e persistito sul dispositivo; la località specifica della singola sveglia, se compilata, prevale.
- Il GPS/fused location resta prioritario quando fornisce un fix valido; in caso di permesso assente, fix mancante, scaduto o impreciso viene usata la località configurata.
- Nessun tracking, nuova autorizzazione o memorizzazione di coordinate GPS; la località viene geocodificata al momento della richiesta meteo.
- Da verificare con CI e prova reale sulla sveglia del dispositivo: GPS disponibile e GPS non disponibile.


## 2026-12-02 — Ultima posizione GPS valida per il meteo della sveglia

- Aggiunto un archivio locale a singolo elemento: conserva soltanto l'ultimo fix GPS valido, con coordinate, data/ora, accuratezza e un'etichetta facoltativa. Ogni nuovo fix valido sostituisce il precedente; nessuna cronologia degli spostamenti, sincronizzazione cloud o tracking continuo.
- La posizione viene aggiornata quando il normale contesto posizione dell'assistente ottiene un fix recente e anche quando il briefing meteo della sveglia acquisisce un nuovo fix.
- Al briefing la precedenza è: località esplicita impostata per quella sveglia; altrimenti GPS attuale valido; altrimenti ultima posizione GPS salvata (massimo 7 giorni); infine località di emergenza configurabile (inizialmente Adeje).
- Il GPS salvato viene validato per coordinate, timestamp e accuratezza; i fix non validi o più vecchi di 7 giorni non vengono usati.
- Nessuna autorizzazione di localizzazione in background e nessuna richiesta periodica di GPS: se il telefono si sposta e l'app non ottiene un nuovo fix, la sveglia può usare soltanto l'ultima posizione nota. Un aggiornamento garantito a intervalli anche con app non utilizzata richiederebbe una diversa scelta su permessi e consumi.
- Da completare: test JVM/instrumentation del salvataggio, sostituzione, scadenza e precedenza; CI esatta; prova fisica su Note10+ e S22 Ultra, sia con GPS disponibile sia senza rete/posizione.


## 2026-12-02 — Rilevamento delle risposte Live bloccate

- Il controllo precedente verificava che la sessione e il pipeline audio risultassero attivi, ma non rilevava il caso in cui il servizio Live restasse formalmente attivo senza produrre una risposta.
- Aggiunto un watchdog prudente basato esclusivamente sulle trascrizioni Live già disponibili: se dopo una trascrizione dell'utente non arriva alcuna trascrizione di Juanita entro 45 secondi, segnala la possibile interruzione e avvia il recupero automatico già esistente.
- Lo stato viene esposto tramite il callback di connessione, che aggiorna lo stato del servizio e la notifica Android. In caso di successo viene comunicato il ripristino; se il recupero fallisce viene mostrato che la conversazione è interrotta e serve riavviarla.
- Il watchdog non si attiva quando l'utente non ha parlato o quando Juanita ha già iniziato a produrre una trascrizione. Non apre un secondo microfono, non registra audio aggiuntivo e non crea costi o servizi esterni.
- Limite noto: con l'audio standard gestito internamente dall'SDK non è disponibile un segnale diretto dei campioni microfonici o della fine del turno. Quindi questo controllo rileva soprattutto i turni senza risposta; non può garantire di identificare ogni blocco a metà frase se l'SDK continua a dichiarare attiva la sessione. Servono test reali su Note10+ e S22 Ultra e confronto dei log diagnostici.
- Aggiunti test JVM per assenza di input, finestra di tolleranza, timeout, risposta già iniziata e timestamp non validi.

## 2026-12-02 — Scheda del profilo personale e recupero dei dati di nascita

- Verificato un difetto concreto: il profilo cifrato prevedeva data, luogo e ora di nascita, ma il contesto iniziale passato a Gemini includeva soltanto la data. Il luogo e l'ora potevano quindi essere salvati ma non diventare disponibili al ragionamento della sessione.
- Aggiunto `PersonalProfileContextBuilder`: include esplicitamente luogo e ora di nascita insieme agli altri campi confermati; non include la località corrente come se fosse una residenza.
- La ricerca locale del profilo riconosce ora domande italiane come «Dove sono nato/a?», oltre alle richieste di data/ora/luogo di nascita, astrologia e tema natale. I dati di nascita restano esclusi dalle risposte non pertinenti.
- Aggiunta nella sezione Memoria la scheda «I miei dati personali»: mostra i valori effettivamente presenti nel profilo cifrato, distingue i campi registrati da quelli mancanti e consente modifica/cancellazione. Il salvataggio resta locale e cifrato; i campi vuoti vengono rimossi. Data e ora di nascita sono validate.
- Test JVM aggiunti per contesto con luogo/ora/data, esclusione dei dati di nascita nelle query non pertinenti e riconoscimento delle domande italiane.
- Da completare: CI sull'HEAD esatto, test UI/strumentali e verifica sul dispositivo che un dato dichiarato venga salvato, mostrato nella scheda e richiamato dopo riavvio e nuova sessione. Nessuna migrazione del profilo esistente.

## 2026-12-02 — Avvisi vocali locali per interruzione e ripristino Gemini Live

- Quando il display è spento, gli stati di riconnessione ora possono essere annunciati con Android TextToSpeech locale sul dispositivo; Gemini Live resta la voce normale della conversazione. Nessuna API TTS cloud o costo aggiuntivo.
- Gli annunci distinguono tentativo di riconnessione, ripristino riuscito e interruzione definitiva. Sono limitati agli eventi pertinenti e deduplicati per evitare ripetizioni ravvicinate.
- Il nome pronunciato viene preso dal `displayName` dell'identità effettivamente attiva; non è fissato a Juanita o José. La lingua segue la lingua preferita dell'identità quando il motore locale la supporta, altrimenti usa la lingua predefinita del dispositivo.
- La notifica Android e lo stato visibile restano attivi. Il fallback vocale viene usato solo a display spento e non apre un secondo microfono.
- Test JVM aggiunti per messaggi, nome dinamico e lingua. Da completare: CI esatta e prove fisiche con schermo spento, schermo acceso, volume silenziato, TTS non disponibile, identità femminile/maschile e lingue diverse. La voce locale può avere timbro diverso da Gemini Live.


---

## 2026-12-02 — Programma strutturale di memoria personale e continuità cognitiva (PR #58)

**Decisione di priorità:** la memoria diventa il principale programma di sviluppo dopo la chiusura e la verifica della build correttiva 0.11.19. Non aggiungere nuove funzioni accessorie né avviare il progetto offline avanzato finché i criteri di affidabilità, recupero e continuità qui sotto non sono soddisfatti. Questa sezione consolida e rende eseguibili le precedenti voci M1–M7; non le cancella e non considera completati i lavori ancora da verificare.

### Obiettivo verificabile

Juanita deve poter conservare i fatti e gli episodi, capire riferimenti e parafrasi, recuperare in modo affidabile ciò che è stato detto, collegare informazioni correlate e riconoscere quando non dispone di prove. Non si cerca di replicare letteralmente un cervello umano: si costruisce una memoria artificiale stratificata, leggera, controllabile e verificabile. Il successo si misura con precisione del richiamo, continuità tra sessioni e assenza di ricordi inventati, non con la quantità di testo archiviato.

### Architettura target a livelli

1. **Archivio episodico cifrato (fonte storica):** conservare le conversazioni complete e i relativi metadati in storage locale cifrato. L'archivio non viene caricato interamente in RAM; le query leggono soltanto i record necessari. Conservare compatibilità con i dati già presenti, chiavi e schema cifrato; nessuna migrazione distruttiva.
2. **Memoria di lavoro / buffer recente:** mantenere in RAM una finestra strettamente limitata degli ultimi turni completi, con snapshot coerente e aggiornamento immediato. Persistenza asincrona nell'archivio; se la scrittura è in ritardo o fallisce, il contesto della sessione attiva resta recuperabile senza dipendere da un'attesa temporizzata o da una tool call spontanea del modello. Definire limiti espliciti per numero di turni e token/byte, espulsione deterministica e comportamento dopo cambio sessione/riavvio. Non mantenere transcript illimitati in memoria.
3. **Memoria semantica strutturata (fatti durevoli):** distinguere profilo personale, preferenze, persone/relazioni, progetti, decisioni, eventi, abitudini e fatti provvisori. Ogni elemento deve conservare provenienza (ID conversazione/turno), data di acquisizione e aggiornamento, ambito persona, stato (confermato/provvisorio/dedotto), confidenza motivata e collegamento al fatto sostituito. Le informazioni esplicitamente richieste come “ricorda” hanno percorso deterministico di salvataggio e verifica.
4. **Riassunti episodici e consolidamento:** dopo una conversazione o in momenti opportunistici, generare un riassunto breve con entità, decisioni, eventi, domande aperte e riferimenti alla fonte. Il consolidamento non deve girare continuamente in background, bloccare la UI o consumare rete/batteria. Deve essere ripetibile e idempotente: un riavvio o un errore non crea duplicati né perde l'episodio originale. L'estrazione automatica resta subordinata ai consensi già scelti dall'utente; non attivare implicitamente opzioni SAFE o invii cloud.
5. **Memoria associativa:** collegare persone, luoghi, oggetti, date, progetti e conversazioni con relazioni esplicite e reversibili. Un riferimento come “quella moto”, “il progetto di cui parlavamo” o “la persona che ti ho nominato ieri” deve poter essere risolto usando contesto recente e archivio; in caso di più candidati plausibili chiedere un chiarimento invece di indovinare.
6. **Indice e recupero ibrido:** mantenere ricerca lessicale/full-text locale come base deterministica; aggiungere normalizzazione multilingue, sinonimi controllati, entità, recenza e relazioni. Valutare ricerca semantica/embeddings esclusivamente on-device e solo dopo misure su Note10+ e S22 Ultra; nessun embedding cloud, servizio a pagamento o modello locale pesante introdotto senza approvazione esplicita. Il recupero deve restituire estratti con provenienza e punteggio, non soltanto un testo generico.
7. **Risoluzione dei conflitti e correzioni:** una correzione esplicita dell'utente prevale sul dato precedente e crea una nuova versione collegata alla precedente. Conservare la provenienza storica senza presentare il valore superato come attuale. Se due fonti sono incompatibili e non c'è una correzione chiara, dichiarare il conflitto o chiedere conferma. Non promuovere inferenze a fatti.
8. **Contesto fornito a Gemini Live:** prima della risposta, comporre un pacchetto piccolo e ordinato con buffer recente, fatti personali pertinenti, riassunti/estratti storici e stato di conferma. Il recupero dei turni recenti non deve dipendere dal fatto che Gemini decida autonomamente di chiamare un tool. Limitare token e duplicati; non inviare l'intero archivio al modello.
9. **Osservabilità e controllo utente:** schermata “Come mi ricorda Juanita” nel tab Memoria, con dati personali, persone/relazioni, progetti, preferenze, ricordi recenti, elementi provvisori e informazioni da correggere. Ogni ricordo deve poter mostrare origine/data/stato ed essere modificato o cancellato. Diagnostica privacy-safe su esito e latenza del recupero, fonti consultate, risultati vuoti e fallimenti; mai transcript, audio o dati personali nei log.

### Sequenza vincolante di implementazione

- **MEM-0 — Audit e baseline prima di modificare:** mappare tutte le classi e i flussi attuali di archivio cifrato, buffer live, estrazione, profilo personale, ricerca, richiamo tool, cambio identità, reset e UI. Individuare duplicazioni, punti di perdita, chiamate asincrone e dipendenze dal modello. Produrre una matrice “già presente / incompleto / assente / regressione” e non riscrivere componenti che funzionano senza prova. Salvare fixture anonime e test di baseline.
- **MEM-1 — Affidabilità della memoria personale e delle correzioni:** rendere deterministico il CRUD dei dati personali e dei fatti esplicitamente confermati; verificare lettura immediata, dopo riavvio, dopo cambio persona e dopo aggiornamento APK. Correggere il problema dei fatti che vengono salvati ma non richiamati. Mantenere le memorie condivise per gruppo di genere (tutte le varianti Juanita condividono il dominio femminile; tutte le varianti José il dominio maschile), mantenendo separate identità, biografie e tratti individuali. Definire esplicitamente quali fatti personali sono condivisi e quali episodi restano privati per identità.
- **MEM-2 — Buffer recente deterministico e leggero:** unificare snapshot live e archivio asincrono; coprire follow-up, pronomi, parafrasi, correzioni e richieste senza cue lessicali. Imporre budget RAM/contesto e misurare latenza, overflow e comportamento in caso di storage lento/pieno.
- **MEM-3 — Recupero storico affidabile:** ricerca full-text con ranking per pertinenza, entità, data e recenza; query di prova multilingue e parafrasi; risultati con riferimenti agli episodi originali. Distinguere “nessun risultato” da errore di decrittazione, archivio non disponibile o timeout.
- **MEM-4 — Consolidamento e riassunti:** pipeline idempotente, limitata e rispettosa dei consensi; i riassunti non sostituiscono mai le conversazioni originali. Verificare che un riassunto non alteri date, numeri, nomi, negazioni o decisioni.
- **MEM-5 — Associazioni e risoluzione dei riferimenti:** introdurre relazioni esplicite e risoluzione contestuale; disambiguare candidati e chiedere chiarimenti quando necessario. La ricerca semantica locale è un esperimento separato, non prerequisito per una memoria affidabile.
- **MEM-6 — UI di trasparenza e gestione:** estendere il tab Memoria con panoramica, provenienza, stato, modifica/cancellazione e gestione dei conflitti. Separare reset dei ricordi personali, cancellazione archivio e mantenimento delle identità/personas, rispettando le scelte già definite.
- **MEM-7 — Benchmark, regressione e rilascio:** suite ripetibile su dati sintetici e fixture anonime; benchmark su Note10+ Android 12 e S22 Ultra Android 15; nessuna regressione su wake word, Live, allarmi, GPS/meteo, lingue/dialetti o firme/aggiornamenti. Pubblicare risultati e limiti misurati prima di dichiarare la memoria affidabile.

### Criteri obbligatori di accettazione

- Fatto personale esplicito: salvato, visibile nella schermata Memoria, richiamato con formulazioni diverse, corretto e richiamato nella forma aggiornata.
- Conversazione recente: richiamata correttamente anche con pronomi/parafrasi e prima che la persistenza asincrona termini.
- Conversazione passata: ritrovata dopo chiusura forzata, riavvio e nuova sessione, con fonte corretta.
- Cambio persona: nessuna contaminazione tra episodi privati; memoria semantica condivisa soltanto secondo le regole Juanita/José.
- Contraddizione: correzione esplicita prevale; conflitto non risolto non viene indovinato.
- Assenza di prove: Juanita dichiara di non ricordare/non trovare il dato; zero dettagli inventati.
- Robustezza: database vuoto, corrotto, non decifrabile, pieno o temporaneamente indisponibile producono stati distinti e non vengono mascherati come “nessun ricordo”.
- Risorse: RAM limitata e misurata; nessun polling continuo, servizio sempre attivo o modello pesante; misurare CPU, batteria, spazio e latenza su entrambi i Samsung.
- Sicurezza: dati locali cifrati, log minimizzati, nessuna trasmissione cloud non autorizzata, nessuna perdita di dati durante upgrade.

### Backlog esistente da mantenere nella stessa roadmap (non considerare completato)

Oltre al programma memoria, restano aperti e devono essere verificati/chiusi senza creare rami paralleli: GPS e meteo nell'allarme con priorità posizione live → ultima posizione valida con età/accuratezza → località di emergenza esplicita; lingua e dialetti durante sessione e dopo reconnect; riconnessione vocale e annuncio tecnico a schermo spento; blocchi/troncamenti Gemini Live e recupero sessione; wake word, handoff microfono, ascolto in background e misure batteria/termiche; visualizzatore audio di ascolto/risposta senza secondo microfono; popup immagini e corretto flusso camera/video; comprensione/correzione di nomi propri e stringhe alfanumeriche; continuità delle sveglie e voce/lingua della persona selezionata; routing/ETA con limiti dichiarati e senza fingere traffico live; trasferimento/esportazione sicura dei dati tra installazioni quando applicabile; diagnostica locale esportabile; tutte le prove hardware e di aggiornamento firmato ancora pendenti. Le funzionalità offline avanzate restano rinviate fino alla stabilità generale e non entrano nella build correttiva corrente.

### Regole di esecuzione e governance

- Corsia unica PR #58 e branch cumulativo esistente; nessun nuovo PR/branch di sviluppo, nessun merge e nessuna modifica a main/stable senza autorizzazione esplicita.
- Prima chiudere/verificare la build correttiva corrente; poi MEM-0 audit, quindi una fase alla volta con commit piccoli e test mirati. Non accumulare nuove funzioni mentre una regressione fondamentale è aperta.
- Ogni fase deve riportare commit/HEAD, file modificati, test eseguiti e non eseguiti, risultati e rischi. La CI deve riferirsi all'HEAD esatto; CI verde non equivale a prova su telefono.
- Nessun servizio a pagamento, account aggiuntivo, chiave segreta, modello cloud nuovo o costo ricorrente senza approvazione esplicita.
- Nessuna migrazione distruttiva, cambio package/firma, reset automatico, modifica silenziosa dei consensi o perdita delle memorie esistenti.
- La modalità offline completa e le migliorie “estreme” restano fuori ambito fino al superamento dei criteri di stabilità e memoria.

### Stato di partenza verificato il 2026-12-02

- PR #58: draft/open/unmerged, branch `integration/unified-rollup-2026-11-18`; HEAD del codice applicativo verificato per la build correttiva: `317a73828066e37b76bf4cbdd02c0c903bf89c5b`. Questo aggiornamento documentale della roadmap è il commit `94840f7be62b1c70423639b6e0d66f2c636f615c`.
- Candidato correttivo: 0.11.19 / versionCode 58. Android CI run 46969164321: build debug di test, test JVM, compilazione strumentali, validazione modello wake e test strumentali API 31 conclusi con successo; Detekt risulta skipped. Signed Release run 46969164363 conclusa con successo, inclusa verifica APK firmata e upload. Questo conferma la CI/release candidate, non il test fisico sui telefoni né l'avvenuta installazione.
- Nessuna implementazione delle fasi MEM-0–MEM-7 è dichiarata completata da questa voce: la prima attività dopo la build correttiva è l'audit MEM-0 e la matrice di copertura, non una riscrittura alla cieca.


## 2026-12-03 — MEM-0 audit completato e correzione briefing sveglia

- Audit tecnico documentato in `docs/MEMORY_AUDIT_MEM0_2026-12-03.md`, eseguito sull'HEAD `c667d518fcc5bd4211d380c2d375a9a84bcbe32a`.
- La base memoria esistente è conservata: ricordi durevoli cifrati per-record, archivio conversazioni cifrato con frame journal, snapshot di continuità, coda estrazione persistente, profilo personale separato e controlli utente. Non ripartire da zero e non riscrivere la migrazione archivio.
- Confermato nel codice il namespace durevole condiviso per gruppo `shared:feminine` / `shared:masculine`; episodi e transcript restano privati per ID stabile del personaggio. `docs/MEMORY_ARCHITECTURE.md` è stato allineato a questo comportamento.
- Gap MEM-0 prioritari: overflow della coda automatica (massimo 8 turni) senza replay garantito dei turni successivi; enqueue/acknowledgement attraversa il percorso generale che legge/decripta e riconcilia tutti i ricordi per-record; indice archivio invalidato a ogni append e ricostruito alla successiva ricerca; retrieval ancora prevalentemente lessicale e associazioni limitate; test più forti su correzioni, crash, saturazione, retry e prestazioni.
- Prossimo slice: MEM-1 — rendere idempotente e recuperabile l'estrazione da turni archiviati, isolare la coda cifrata dalle operazioni sui ricordi, e aggiungere regressioni di saturazione/crash/concorrenza/correzione. Nessuna riscrittura generale, nessun servizio a pagamento, nessun dato cancellato.
- Sveglia: commit `0823b26272d03798c9299b1dfdeef28f0c9a1680` aumenta la finestra idle da 20 a 90 secondi e il limite di sicurezza da 3 a 10 minuti; `c667d518fcc5bd4211d380c2d375a9a84bcbe32a` aggiunge test di regressione per briefing lunghi. Android API 31, test JVM, validazione modelli/tokenizer e Release firmata passano sulle run `47214021765` e `47214021286`; Detekt è skipped.
- Limite noto: Gemini Live SDK non espone nel percorso vocale standard un callback verificato di fine riproduzione effettiva dell'audio. Il timer resta quindi una protezione basata sulle trascrizioni e su una finestra di sicurezza, non una prova che la voce abbia finito. Collaudo fisico necessario su Note10+ e S22 Ultra.
- Candidato corrente: `0.11.19`, versionCode `58`, package `ai.juanita.app`; artefatto Release firmato caricato nella run `47214021286` (artifact ID `15777957588`). Non dichiarare la correzione sveglia validata su hardware prima del test reale.


## 2026-12-03 — Incremento versione per aggiornamento sicuro

- Dopo il candidato `0.11.19` / versionCode `58`, è stato creato il candidato `0.11.20` / versionCode `59` per garantire un aggiornamento in-place anche a chi avesse già installato la build precedente.
- Il controllo della Release ora rifiuta versionCode `<=58`, non soltanto versioni inferiori alla vecchia baseline 56. Package e firma permanenti restano invariati.
- Commit di configurazione versione: `ae3199e0ed2fb08dc2c6474671cf76195a1adc9d`; controllo Release: `8fdb23974cab8ec9b47009a0e899e44cd2863254`.
- Head corrente per la build candidata: `523304fe5bb60a5e472e9a8250ecc5e23762fc43`. Android CI run `47220730408` e signed Release run `47220730306` sono in esecuzione. Non consegnare l'APK finché entrambe le run non terminano con successo e package, versionCode 59 e certificato permanente non risultano verificati.


## 2026-12-06 — Baseline utente verificata 0.11.25 e prossime due correzioni

### Punto di riferimento funzionante
- L'utente ha installato e provato sul dispositivo la versione **0.11.25**, package `ai.juanita.app`, `versionCode=64`, e riferisce il 2026-12-06 che ora la sveglia e il briefing sembrano funzionare correttamente.
- Questa versione è il **checkpoint funzionale di riferimento** per le prossime modifiche. Non sovrascrivere né alterare retroattivamente questo riferimento; ogni build successiva deve essere confrontata con il comportamento verificato qui.
- Release source commit: `daaa44b502f25b6665216d887f4e65d4a69f2234` (parent applicativo `c54b7f2741498962b188d52f2e4eba11721665ff`). APK Release firmata con certificato permanente compatibile; SHA-256 APK: `11b8b3478fd4a351138875d887e1970335d079012c01b84776837f43dcac893e`.
- Verifica utente: sveglia/briefing provati e riferiti funzionanti. CI: build Release e verifica firma/package/versione riuscite; test JVM e validazione modello wake riusciti. Il job strumentale API 31 risultava ancora in esecuzione all'ultimo controllo; Detekt è stato saltato. Non descrivere questi controlli come tutti superati.
- Il checkpoint non autorizza merge o modifiche a `main`/`stable`; la sola corsia di sviluppo resta PR #58 e il branch cumulativo esistente.

### Prossime correzioni approvate

**NEWS-LOCAL — Notizie determinate dalla posizione corrente**
- Difetto osservato: con identità regionale Juanita Colombiana, il briefing propone notizie della Colombia anche quando l'utente si trova a Tenerife.
- Regola richiesta: la località delle notizie deve dipendere dalla posizione geografica attuale dell'utente, non da nazionalità, biografia, lingua, accento, dialetto o nome della persona attiva. Juanita e José devono seguire la stessa regola.
- Priorità delle fonti di località: fix GPS/Fused Location recente e sufficientemente accurato → ultima posizione valida salvata con età/accuratezza controllate → fallback geografico esplicito già configurato, senza assumere la Colombia dal profilo persona. Non fissare Adeje o Tenerife come valore universale.
- Costruire la query/feed per località (area/città e paese) e lingua di lettura coerente con la lingua corrente, mantenendo separati **luogo delle notizie** e **lingua del notiziario**. Se la posizione non è disponibile o non è abbastanza affidabile, dichiararlo e usare il fallback consentito; non presentare notizie di una regione arbitraria come locali.
- Test di regressione: Juanita Colombiana a Tenerife → notizie Tenerife/Canarie/Spagna; José in stessa posizione → stessa area; cambio di posizione → aggiornamento area; GPS indisponibile → ultima posizione valida; posizione vecchia/inesatta → non trattarla come live; lingua ceca/italiana/spagnola → cambia lingua di presentazione ma non la geografia.

**PERSONA-EXPRESSIONS — Interruttore per espressioni colloquiali e imprecazioni leggere**
- Aggiungere in Settaggi un controllo esplicito, persistente e disattivabile, per permettere o evitare espressioni colloquiali colorite, intercalari e imprecazioni leggere appropriate alla lingua e al dialetto effettivamente parlati.
- La preferenza deve essere comune a Juanita e José (impostazione globale dell'utente), non modificare le biografie/personality dei personaggi e non cambiare la lingua o il dialetto attivi. Valore iniziale conservativo: disattivato.
- Quando attivo, il modello può usare espressioni naturali e contestuali (es. spagnolo delle Canarie, colombiano paisa, italiano e ceco/moravo), senza inserire parole a caso, forzare volgarità o tradurre letteralmente intercalari da un'altra cultura. Quando disattivo, mantenere linguaggio pulito/neutro.
- Limitare la funzione a linguaggio informale non aggressivo: niente insulti mirati, molestie, minacce o linguaggio discriminatorio; non deve alterare risposte professionali, di emergenza o sensibili. Deve essere un permesso stilistico, non un obbligo di imprecare.
- Test: preferenza OFF/ON persistente dopo riavvio e cambio persona; ON produce al massimo espressioni appropriate al dialetto attivo; OFF le sopprime; cambio lingua/dialetto aggiorna il repertorio; nessuna contaminazione tra identità né modifica della voce/lingua.

### Metodo per la prossima iterazione
- Prima dell'implementazione leggere l'HEAD esatto della PR #58, questa roadmap, le istruzioni agent, `MorningBriefingContext` e i relativi test; verificare dove la feed news riceve oggi regione/lingua e dove è possibile ottenere la località senza duplicare richieste GPS.
- Implementare i due interventi come modifiche piccole e separate, con test di regressione; preservare la sveglia/briefing verificati nella 0.11.25.
- Non cambiare schema cifrato, firma, package, dati utente, numero di tab o servizi esterni a pagamento. Nessuna modifica a `main`/`stable`, nessun merge della PR #58 e nessuna distribuzione senza il normale controllo Release.

## 2026-12-06 — NEWS-LOCAL + PERSONA-EXPRESSIONS candidate 0.11.28

### Implemented on the cumulative branch (not yet device-validated)

- **NEWS-LOCAL:** the alarm briefing no longer chooses its news geography from the active persona's language/region. MorningBriefingContext resolves a one-shot Fused Location fix (fine permission: high accuracy; coarse permission: balanced), validates timestamp and horizontal accuracy, then falls back to LastKnownLocationStore only when the saved fix is within seven days and 20 km accuracy. The locality is reverse-geocoded; the Google News RSS search query uses locality + administrative area + country. hl / feed language follows the requested spoken language, while gl / country follows the GPS-resolved country. No Colombia/Tenerife/Adeje assumption is derived from persona identity. If no reliable position/locality can be resolved, local news is reported unavailable instead of silently selecting an arbitrary region.
- **NEWS-LOCAL tests:** NewsFeedPolicyTest verifies that Italian, Spanish and Czech presentation languages preserve the same GPS-derived search geography; the language changes independently; the geographic country comes from the resolved region; current fixes are bounded to 30 minutes and 20 km; saved-position fallback is bounded to seven days and 20 km. Physical movement, GPS permission denial and reverse-geocoder availability still require device testing.
- **PERSONA-EXPRESSIONS:** the global allowColorfulLanguage preference remains OFF by default, shared across Juanita/José and all regional personas, and is applied to all normal Gemini Live prompt paths plus the alarm briefing. ON now explicitly permits a noticeably more expressive and recurrent local register (e.g. Canarian coño / joder, Sicilian minchia) when the conversational moment fits; it is not restricted to rare isolated interjections. It must not become a mechanical catchphrase or permit targeted abuse, threats, harassment or discriminatory slurs. OFF remains clean. Voice, identity, selected language and dialect are unchanged.
- The 0.11.27 exact-head Android run exposed one failing JVM assertion caused by case-sensitive test wording (Never mix... vs never mix...); the app debug assembly itself succeeded. The instrumentation job was cancelled after the run was superseded. The test assertion was corrected; do not describe the 0.11.27 Android CI as green or distribute that candidate.
- Candidate version advanced to **0.11.28 / versionCode 67**, retaining application ID ai.juanita.app, permanent signing configuration and in-place update path. The exact-head Android CI, instrumentation and signed Release for 0.11.28 must all be checked before providing an APK. Emulator success is not physical validation.

### Functional checkpoints and next step

- **0.11.25 / versionCode 64** remains the user's physically tested functional checkpoint for alarm + morning briefing (2026-12-06 report).
- **0.11.26 / versionCode 65** added the initial global colorful-language switch; **0.11.27 / versionCode 66** strengthened its regional register instruction but had the JVM test assertion failure described above.
- The next engineering slice after NEWS-LOCAL + PERSONA-EXPRESSIONS passes exact-head CI and user device testing remains **MEM-1**: isolate the encrypted automatic-memory queue from the general memory-store reconciliation path; make queued-turn processing idempotent and recoverable after overflow/crash; add saturation, retry, concurrency and correction regressions. Do not begin a broad memory rewrite.
- PR #58 remains the sole draft/open/unmerged development lane. No changes to main / stable, no merge, no new branch, no paid service, no schema migration, no loss of local data.

## 2026-12-07 — VOICE-EMOTION + VOICE-IDENTITY (approved roadmap direction; not implemented)

### VOICE-EMOTION — emotional awareness and expressive speech
- Goal: Juanita/José should infer the interlocutor's likely conversational/emotional state from available speech prosody and spoken content, then adapt response delivery appropriately (pace, pauses, intonation, vocal energy, warmth and perceived softness/depth) while retaining the selected persona's recognizable vocal identity.
- Treat emotion as a probabilistic conversational cue, never as a diagnosis or certainty. Avoid overconfident labels; ask gently when the signal is ambiguous. Do not infer sensitive traits or build psychological/health profiles.
- Preserve one stable recognizable persona voice. Adapt expression and prosody to context; allow only subtle timbral adjustment so the assistant does not sound like a different person.
- Keep Gemini Live as the primary conversational audio path unless a separately approved, free-only, no-billing evaluation proves a clear benefit. Do not add a paid service, new account, billing-enabled cloud project, API key, or recurring cost without explicit approval.
- First audit the exact Firebase AI Logic / Gemini Live model and SDK capabilities currently used. Do not assume features documented for another model or endpoint are available in the current integration. Prefer existing Live audio and supported prompting/controls over a TTS cascade that adds latency or breaks duplex interruption.

### VOICE-IDENTITY — consent-based speaker profiles
- Initial enrollment: Riccardo is the first speaker to enroll, using a short guided set of spoken phrases and an explicit confirmation that a voice profile is being created.
- Later unknown speaker: Juanita may ask their name, then ask explicit permission in natural language to create and store a voice profile (e.g. “Vuoi che memorizzi il tuo profilo vocale per riconoscerti le prossime volte?”). No profile is created before an unambiguous affirmative consent.
- Refusal: continue the conversation as an unregistered/guest speaker without storing a voice identity. Do not pressure or repeatedly prompt. A person can revoke consent later and request deletion of their profile.
- Profiles must be protected and preferably stored locally in app-private encrypted storage. Keep voice identity/profile data separate from personal conversation memory and from conversation transcripts. Consent to voice recognition is not consent to remember conversation content.
- Never guess or assert identity from weak evidence. Use confidence thresholds and an “unknown / ask to confirm” state. Voice recognition is not secure authentication: account for replay, synthetic voice/spoofing, similar voices, noisy rooms and device microphone variation; never use voice identity alone to authorize sensitive actions.
- Plan for multiple speakers and diarization/turn attribution, but do not attribute words or memories to a person unless attribution is sufficiently reliable. Provide profile management, consent status, revocation and deletion.
- Before implementation, perform a privacy/security and feasibility audit of on-device speaker embeddings/recognition, supported languages, CPU/RAM/battery impact on Note10+ Android 12 and S22 Ultra Android 15, and data-retention behavior. Do not retain raw enrollment audio by default; document exactly what derived voice data is stored and how it is deleted.

### Sequencing and acceptance
- This is a future roadmap feature, not part of the current corrective build. First resolve the outstanding exact-head 0.11.28 instrumentation failure and validate that candidate; then proceed with the already planned MEM-1 reliability slice. Revisit VOICE-EMOTION / VOICE-IDENTITY after the memory slice is stable, without opening a parallel development branch.
- VOICE-EMOTION acceptance: emotion cues are treated as uncertain; delivery changes are audible but natural; persona identity and selected language/dialect remain stable; no unexpected paid service or second microphone path.
- VOICE-IDENTITY acceptance: Riccardo can enroll; unknown speakers are not identified by guess; the app asks for name and explicit consent before profile creation; refusal stores no profile; revocation/deletion removes the profile; voice profile and conversational memory remain separate; spoofing and multi-speaker limitations are documented and tested.
- Governance: implement only on PR #58's existing cumulative branch after prerequisite stability work; no changes to main/stable, no merge, no schema migration or deletion of existing user data, and no new paid service without explicit approval.


## 2026-12-07 — Protezione ritratto avatar e rimozione volontaria

- Segnalazione utente: dopo aver selezionato una fotografia ad alta risoluzione scattata con Galaxy S22 Ultra, l'applicazione andava in crash a ogni avvio; svuotare la cache non risolveva, mentre disinstallazione/reinstallazione eliminava il problema. L'ipotesi principale è un picco di memoria durante `BitmapFactory.decodeFile()` del ritratto persistente; la causa definitiva richiede un log del crash.
- In `JuanitaAvatarCard`, lettura del ritratto aggiornata per controllare prima le dimensioni e decodificare con `inSampleSize`, limitando il lato maggiore a 1600 px. Un file mancante, vuoto o non decodificabile mostra il segnaposto senza interrompere l'avvio.
- Importazione aggiornata con file temporaneo: la nuova fotografia viene decodificata e validata prima di sostituire quella precedente; in caso di errore il vecchio ritratto resta disponibile.
- Aggiunta l'opzione **Rimuovi ritratto**, con conferma esplicita e ritorno al segnaposto predefinito. Non modifica profili, memoria personale, voce o altri dati.
- Commit sorgente: `86ef4e30336bb7e194149de4c8a82e58e8cb3587`. CI Android e Signed Release avviate sull'HEAD esatto; entrambe ancora in esecuzione al momento della nota. Nessun APK è dichiarato pronto e nessuna prova fisica su Note10+/S22 Ultra è ancora stata eseguita.


### 2026-12-07 — MEM-1: retry-safe automatic memory commits

- Automatic-memory candidate IDs are now deterministic for the same encrypted batch, memory scope, category, and normalized candidate text. If Android is stopped after a candidate is durably saved but before the queue acknowledgement, retrying that candidate resolves to the existing encrypted record instead of creating a duplicate.
- The encrypted queue acknowledgement continues to remove only the exact processed prefix, preserving turns appended while Gemini is extracting.
- Added Android instrumentation coverage for interrupted-batch idempotency and concurrent-arrival acknowledgement safety. Automatic extraction remains OFF by default and still requires explicit user opt-in; no consent, key, storage format, or migration policy was changed.
- Next: verify CI on the exact PR #58 head, then continue bounded recovery/overflow and historical-memory retrieval work without changing the existing encrypted data format.


## 2026-12-07 — MEM-2 slice 1: safer conversational recall triggers

- Implemented on the existing PR #58 cumulative branch: `RecentReferenceDetector` now matches normalized explicit recall phrases as complete token-bounded phrases instead of arbitrary substrings. This prevents ordinary reminders such as “remember to call tomorrow” / “ricordati di comprare il latte” from injecting unrelated historical context into Gemini Live.
- Expanded deterministic recall cues for Italian and Spanish historical references (e.g. “come si chiamava?”, “quale avevamo scelto?”, “la volta scorsa”, “¿cómo se llamaba?”, “la otra vez”) and English references (e.g. “which one did we choose?”, “last time”, “what was the name”).
- Increased the bounded elliptical follow-up window from 10 to 12 words; existing conservative continuation/reference/topic rules remain unchanged.
- Added JVM regression tests for new Italian/English/Spanish recall phrases, ordinary reminder false positives, and existing explicit recall phrases.
- Commits: detector fix `5c27a43e5d73b2c0a70d415a298ec982f1f623b1`; tests `ebd273b7be65d8c30b44545a7a02545a5299d99a`.
- Scope is intentionally limited to deciding when to inject existing local recall context. It does not change encrypted storage, archive formats, persona routing, memory scopes, automatic-memory consent, profile data, or network services.
- Validation pending: exact-head Android CI/JVM/instrumentation and signed Release checks. Do not distribute an APK until all required checks pass and a new versionCode / permanent signature are verified.
- Next MEM-2 work: test and correct archive retrieval boundaries (especially active-session de-duplication, exact character ownership, shared gender-group durable memories, and source/date provenance) before considering semantic retrieval or any storage migration.

## 2026-12-08 — MEM-2 slice 2: archive provenance and persona-isolated recall (0.11.31 candidate)

- Corrected the legacy metadata-record path in `allArchivedTurns()` so archive-index reconstruction preserves the original `personaId` alongside role, text and timestamp. This prevents a legacy episode from losing its character ownership while the derived recall index is rebuilt.
- Added Android instrumentation coverage for exact-character transcript isolation and for ensuring the active-session continuity excerpt is not duplicated as a historical archive hit.
- No encrypted storage format, Keystore key, transcript content, persona memory scope, automatic-memory consent, archive retention policy or user data is changed.
- Candidate version: **0.11.31 / versionCode 70**, package `ai.juanita.app`; intended as an in-place update over 0.11.30.
- Validation is pending on the exact resulting PR #58 HEAD: JVM tests, Android instrumentation, wake-model/tokenizer validation, signed Release, permanent signing certificate, package and version metadata. No APK is installable until these checks and artifact verification succeed.
- Next MEM-2 acceptance work remains: source/date provenance assertions, legacy archive recovery coverage, correction precedence and retrieval boundary tests. Do not start embeddings or a storage migration before these deterministic tests pass.

## 2026-12-08 — MEM-2 slice 3: correction precedence and provenance tests (0.11.32 candidate)

- Added Android instrumentation coverage for a user-corrected durable memory: the previous record remains in encrypted audit history with `supersededBy`, while ordinary active-memory listing exposes only the corrected version.
- The test asserts that correction preserves category and exact character/memory-scope ownership, marks the replacement `user_corrected` and user-confirmed, and prevents editing a superseded record. No automatic extraction or network service is enabled by this test.
- Candidate version advanced to **0.11.32 / versionCode 71** so every source/test change remains an in-place update over the installed 0.11.30 baseline and the unissued 0.11.31 candidate.
- The previous 0.11.31 signed-release workflow completed successfully and produced an artifact, but its Android instrumentation workflow had not yet completed at the time this slice began. Do not distribute that artifact. The new exact-head CI must validate the complete cumulative change set before any APK is offered.
- Next acceptance checks: exact-head JVM and Android instrumentation, source/date provenance assertions for recalled episodes and durable memories, legacy archive migration fidelity, persona isolation, and correction precedence. Keep lexical retrieval deterministic; no embeddings, storage migration, billing, telemetry, or additional cloud extraction.

## 2026-12-08 — Ripristino anteprima voce Gemini Live (0.11.33 candidato)

- Segnalazione utente: nella scheda Settaggi era possibile cambiare e salvare la voce Gemini Live, ma non provarla prima/dopo la selezione.
- Causa verificata: il percorso di anteprima breve esisteva per i profili nell'editor personaggi, ma mancava un collegamento nella scheda generale **Voce** di Settaggi; inoltre il testo della sezione dialetto dichiarava ancora l'anteprima autonoma non disponibile.
- Ripristino: aggiunto il pulsante **Prova questa voce** nella scheda della voce attiva. Il test usa lo stesso percorso nativo Gemini Live e il voiceName selezionato; non usa Android TextToSpeech né il percorso Gemini TTS separato.
- La prova richiede il permesso microfono, controlla che non sia già attiva una sessione vocale/chiusura in corso e avvia un singolo campione con arresto automatico dopo 25 secondi. Nessuna voce viene salvata o cambiata dal solo ascolto; la selezione continua a essere salvata tramite **Cambia voce**.
- Il campione segue la lingua e, per la configurazione standard, la variante regionale selezionata; aggiunto un campione ceco e corretto il contesto geografico temporaneo per le anteprime in spagnolo colombiano/canario e ceco.
- Versione candidata incrementata a 0.11.33 / versionCode 72. CI esatta sull'HEAD e firma Release devono passare prima di distribuire l'APK. La qualità effettiva del campione resta da verificare sul telefono.

## 2026-12-09 — VOICE-RELIABILITY: recovery timeout and diagnostic synchronization

- Diagnostic evidence from Note10+ / Android 12 / app 0.11.33: repeated `TimeoutCancellationException: Timed out waiting for 20000 ms` events during standard Gemini Live recovery. In multiple cases the replacement session reported `sdkAudioActive=true` and assistant transcription callbacks arrived before the 20-second timeout closed the session.
- Corrective candidate on the existing PR #58 branch: retain the 20-second deadline for the WebSocket handshake only; do not apply that deadline around the SDK-managed audio helper, whose audio child work may outlive the startup call. Added explicit recovery stage events (`recovery.session.connect.*`, `recovery.audio.start.*`) so the next user diagnostic can distinguish handshake, context send, and audio startup failures.
- Diagnostic export previously constructed a separate `VoiceDiagnosticLog` instance from the service and Activity. The export flush therefore did not necessarily wait for the active writer queue. Production components now use one process-wide shared writer/queue/lock; an instrumentation regression test verifies the shared instance.
- Candidate version advanced to **0.11.35 / versionCode 74** for an in-place update. No change to package ID, signing certificate, encrypted memory format, stored user data, paid services, cloud telemetry, or tab structure.
- Audio-focus diagnostics now record Android's numeric focus-change reason without changing the existing orderly-stop policy; a fresh report is needed before deciding whether transient focus loss should pause/resume rather than stop. Other report observations: no `FATAL EXCEPTION`; no diagnostic queue overflow; one `health.inactive` event corresponds to an already-closed Live session before controlled recovery; four `audio.focus.lost` events caused orderly Stop because Android reported audio focus had moved elsewhere (the report does not identify the competing app, so this is not changed blindly); three alarm Live sessions ended via the configured 90-second idle guard. Thermal status was mostly NONE/LIGHT, with one battery-temperature snapshot reaching 39.3 °C; this is not sufficient to diagnose a thermal shutdown.
- Validation required on the exact new HEAD: JVM tests, Android instrumentation, wake-model validation, signed release, package/version/certificate verification. Then physical Note10+ testing must confirm repeated Live renewals without a 20-second teardown and a fresh report must verify the new recovery stage events. No APK is offered until exact-head CI and artifact verification succeed.


## 2026-12-09 — CHARACTER-DELETE discoverability (0.11.36 candidate)

- Audit of the current identity engine found that permanent character deletion was already implemented in `DigitalIdentitySection` and `DigitalIdentityStore`: active and archived profiles expose a delete action, a name-specific confirmation dialog, and deletion of only the selected encrypted identity file. If the deleted identity was active, the active selection is cleared. The shared female/male memory namespace and the user's personal profile are not deleted.
- The user could not find the action on the phone. The active-profile action row contained selection, edit, duplicate, archive and delete controls in one horizontal row, making the final delete action easy to clip or overlook on a narrow display.
- UX correction: move deletion out of the crowded action row and present a dedicated full-width **ELIMINA PERSONAGGIO** action on active cards and **ELIMINA PERSONAGGIO ARCHIVIATO** on archived cards. Keep the existing confirmation dialog and storage behavior; no duplicate deletion path, schema change, memory deletion, archive deletion, or new tab.
- Existing Android instrumentation coverage already verifies deleting one identity leaves another intact. Re-run the complete exact-head Android/JVM/instrumentation and signed Release checks for this UI-only candidate.
- Candidate version advanced to **0.11.36 / versionCode 75**, preserving `ai.juanita.app`, the permanent production signer and in-place update path. PR #58 remains the only draft/open/unmerged line; do not merge or modify `main`/`stable`.


## 2026-12-09 — MEM-2 slice 4: explicit recall provenance (0.11.37 candidate)

- Audit found that recall already preserved encrypted archive source turns, timestamps, role and stable persona ownership, and that curated memory records already stored their record ID, source classification, creation time and scope. However, the context packet sent to Gemini omitted the exact archive session/turn IDs and the curated memory record ID/source classification.
- Recall context now labels each result explicitly as either `conversation_archive` or `curated_memory`. Episodic excerpts include session ID, turn ID, persona ID (or `none` for unscoped records), timestamp and role. Curated facts include memory record ID, stored source classification, scope, category/topic, confidence, confirmation state and recorded date.
- Added Android instrumentation coverage asserting exact source IDs, date/role metadata, correction source (`user_corrected`) and shared/persona scope survive into the retrieved context packet.
- No archive or memory schema changes, no ciphertext rewrites, no data migration, no embeddings, no network retrieval, no cloud extraction, no billing or telemetry. Source IDs are derived from existing encrypted records and included only in the local retrieval context already passed to Gemini Live.
- Candidate version advanced to **0.11.37 / versionCode 76**, package `ai.juanita.app`, preserving the permanent production signer and in-place update path.
- Validation required on the exact PR #58 HEAD: JVM tests, Android instrumentation, wake-model/tokenizer validation, signed Release and permanent signer/package/version checks. Physical recall behavior remains to be verified on Note10+ and S22 Ultra after the APK is installed. PR #58 remains draft/open/unmerged; no changes to `main` or `stable`.


## 2026-12-10 — MEM-2 slice 5: active-session recall de-duplication (0.11.38 candidate)

- Production-call audit found that the Live retrieval tool supplied `activeSessionId` to include the latest continuity snapshot, but did not separately supply `excludeSessionId`. The same active turn could therefore be returned a second time by historical archive search.
- `buildRelevantRecallContext()` now defaults the historical exclusion to the active session ID. An explicitly supplied `excludeSessionId` still takes precedence for callers that intentionally need a different exclusion.
- Updated the instrumentation regression to use the exact production argument shape: active session supplied, no explicit exclusion. It asserts the active turn appears once and another character's private episode remains absent.
- No encrypted data, schema, retention, memory scope, archive source, or retrieval ranking changed. No migration, embeddings, cloud extraction, billing, or telemetry.
- Candidate version: **0.11.38 / versionCode 77**, package `ai.juanita.app`; PR #58 remains draft/open/unmerged. Exact-head Android/JVM/instrumentation, wake-model validation, signed Release and permanent signer/package/version checks are required before distributing an APK. Physical Samsung validation remains pending.

---

## 2026-12-23 — Decisione utente: Espressioni Live, memoria e camera opzionale

**Questa decisione aggiorna e sostituisce le precedenti priorità relative ad Avatar, ritratto fotografico e animazione.** La sequenza approvata dall'utente è: volto animato essenziale nella prossima versione → completamento del lavoro sulla memoria → eventuale lettura facoltativa delle espressioni dell'interlocutore tramite camera.

### 1. Prossima versione — Espressioni Live (prima priorità funzionale)

Realizzare una schermata di presenza visiva per la conversazione Live, senza avatar fotografico o modello umano 3D:
- Schermata nera, adatta anche ai display OLED, con volto grafico essenziale composto da occhi e bocca.
- Aspetto coerente con il gruppo/personaggio attivo: tratti femminili per Juanita e varianti femminili; tratti maschili per José e varianti maschili.
- Animazioni leggere e naturali: battito delle palpebre, movimento della bocca durante il parlato, sorriso e altre espressioni semplici.
- Stati sincronizzati con gli eventi già disponibili della conversazione: ascolto, elaborazione/attesa e risposta vocale. Non introdurre un secondo microfono, un secondo motore vocale o un servizio cloud.
- Prima versione: espressioni contestuali alla risposta e allo stato della conversazione; non dichiarare di riconoscere le emozioni dell'interlocutore senza la successiva funzione camera.
- Layout adattivo a dimensioni e orientamento dello schermo, senza deformazioni; uscita/chiusura della schermata con un comando evidente, senza terminare la sessione Live.
- Nessuna animazione continua quando la schermata non è visibile; limitare CPU/GPU, memoria e consumo.
- Integrare la schermata nel flusso Home/Live, non come personaggio fotografico o studio avatar separato.

**Criteri di accettazione:** Juanita e José mostrano il volto corretto; occhi e bocca reagiscono in modo fluido agli stati Live; il movimento della bocca segue il parlato senza pretendere un lip-sync fonetico perfetto nella prima versione; rotazione e ridimensionamento non tagliano il volto; uscire e rientrare non interrompe né duplica la sessione; microfono, audio, sveglia, memoria e background restano invariati; test JVM/strumentali e verifica su Note10+ e S22 Ultra prima di dichiarare la funzione pronta.

### 2. Subito dopo — completamento della memoria

Riprendere la roadmap memoria già definita nella sezione “PRIORITÀ MASSIMA — Memoria affidabile, comprensione e risposte ancorate alle prove” e completare i punti ancora aperti:
- recupero deterministico del contesto recente e delle conversazioni precedenti, anche con parafrasi, pronomi e riferimenti ellittici;
- provenienza verificabile (fonte, data, sessione/turno, identità) e distinzione tra fatto confermato, ricordo provvisorio e inferenza;
- prevalenza delle correzioni esplicite dell'utente, gestione dei conflitti e nessuna invenzione;
- isolamento degli episodi per identità stabile e memoria durevole condivisa soltanto all'interno del rispettivo gruppo femminile/maschile;
- recupero senza duplicazioni della sessione attiva, resilienza di coda/archivio, prestazioni e test di riavvio;
- conservazione di cifratura, chiavi, dati esistenti e consensi: nessuna migrazione distruttiva e nessuna attivazione automatica di estrazione o servizi cloud.

La memoria resta il principale obiettivo di affidabilità dopo la prima implementazione visibile di Espressioni Live. Non considerare concluso il lavoro sulla memoria per la sola presenza di test o di un archivio cifrato: servono prove conversazionali reali e casi di regressione.

### 3. Step successivo — Espressioni adattive tramite camera (non nella prossima versione)

Valutare in una fase separata l'uso volontario della fotocamera per stimare in tempo reale segnali espressivi visibili dell'interlocutore e adattare di conseguenza le espressioni del volto animato:
- funzione disattivata per impostazione iniziale, avvio soltanto su richiesta e consenso esplicito; indicatore visibile e continuo finché la camera è attiva;
- interruttore/controllo per interrompere immediatamente l'analisi e tornare alle Espressioni Live standard;
- preferire elaborazione locale sul dispositivo; non salvare immagini o video e non inviare fotogrammi a servizi cloud per impostazione predefinita;
- analizzare soltanto segnali espressivi generali e incerti, mai attribuire con certezza emozioni, intenzioni o stati psicologici; in caso di dubbio non adattare o usare una reazione neutra;
- non identificare la persona, non effettuare riconoscimento facciale, non creare profili biometrici e non confondere questa funzione con l'identità vocale;
- valutare fattibilità, compatibilità, temperatura, batteria, privacy e prestazioni su entrambi i dispositivi prima di pianificare l'implementazione.

**Criteri di accettazione:** consenso chiaro e revocabile; camera mai avviata in background o senza indicazione; stop immediato; nessuna persistenza di frame; nessuna identificazione o inferenza sensibile; comportamento neutro quando la stima è incerta; impatto energetico e termico misurato.

### Rimozione completa della funzione Avatar

La funzione Avatar fotografico viene rimossa dalla direzione del prodotto:
- niente caricamento, acquisizione, conservazione o modifica di ritratti per rappresentare Juanita/José;
- niente Avatar Studio, generazione da foto/descrizione, modelli 3D, profili visivi persistenti o gestione di immagini-avatar;
- rimuovere la voce/tab “Avatar” dall'interfaccia e integrare Espressioni Live nella conversazione Home/Live; la struttura dei tab va quindi aggiornata coerentemente, senza mantenere un tab vuoto;
- non cancellare o migrare dati utente già presenti in modo automatico: l'eventuale rimozione dei vecchi file/record richiede un percorso esplicito, sicuro e verificato, senza toccare memoria personale o archivio conversazioni.

Le precedenti sezioni storiche che descrivono avatar, ritratti, Avatar Studio, generazione fotografica o avatar 3D restano soltanto documentazione storica e sono superate da questa decisione. La funzione camera del punto 3 riguarda esclusivamente l'analisi facoltativa di segnali espressivi, non la creazione o il riconoscimento di avatar.

### Governance e sequenza

- Lavorare esclusivamente sulla PR #58 e sul branch cumulativo autorizzato; rileggere l'HEAD prima di ogni intervento.
- Nessuna modifica a main/stable, nessun merge e nessuna pubblicazione senza approvazione esplicita.
- Conservare package, firma, chiavi, schema cifrato e dati personali; nessun servizio a pagamento, billing o nuovo account.
- Ordine: (1) Espressioni Live essenziali nella prossima versione; (2) completamento e prove della memoria; (3) studio di fattibilità e, solo se approvato, camera opzionale per espressioni.


## Aggiornamento operativo — 2026-12-24 — Espressività ispirata a Lumo

- Confermato dall'utente il repository di riferimento `lanxiake/lumo`. Si riutilizza il modello architetturale stato conversazionale → politica espressiva → espressione visiva, non il runtime React Native/Live2D.
- Prima integrazione sulla linea PR #58: aggiunto il tool visual-only `setLiveExpression` al runtime Gemini Live, con valori ammessi calm, attentive, thinking, delighted, curious, surprised, angry e furious. Il callback aggiorna uno StateFlow locale e la schermata grafica traduce gli stati nelle espressioni già disponibili.
- Il tool è separato dal testo parlato: non deve essere pronunciato né inserito nella risposta. L'istruzione al modello limita le chiamate ai cambi di tono significativi e vieta inferenze sulle emozioni dell'utente.
- Limite noto: l'animazione della bocca resta temporale e dipendente dallo stato Live, non è ancora sincronizzata con l'effettivo flusso audio/PCM. Non dichiarare lip-sync preciso. La prossima fase dovrà studiare un segnale di playback effettivo senza interferire con il percorso audio nativo.
- Non sono stati aggiunti camera, riconoscimento facciale, memorizzazione di frame, servizi a pagamento o nuovi tab. La memoria resta la priorità successiva dopo il completamento e la verifica dell'espressività.
- HEAD sorgente dopo l'integrazione iniziale: `d620b4f08d6bd5bd5fcfc4695377f84ffd856b79`. CI Android e Signed Release sono state avviate sull'HEAD esatto (run 51646731024 e 51646731037); in attesa. Nessuna APK nuova è dichiarata pronta.

## 2026-12-24 — Correzione espressività Live dopo prova su dispositivo

La prima prova reale ha mostrato che il volto restava sostanzialmente neutro durante lo stato "Ti sto ascoltando". Correzione applicata sulla stessa linea PR #58:
- La UI non usa più il semplice stato di connessione/ascolto per fingere che Juanita stia parlando.
- Il callback della trascrizione di uscita Gemini Live pilota ora uno stato visivo "speaking"; quando l'utente riprende la parola, il volto torna subito attento.
- Una pausa di 1,8 secondi nell'output riporta il volto all'ascolto, evitando che resti bloccato su "sto parlando".
- La classificazione locale del testo di uscita distingue alcuni segnali lessicali di gioia, curiosità, sorpresa e irritazione; è un primo livello euristico, non riconoscimento emotivo affidabile.
- Il volto ha ora bocca aperta animata nello stato speaking e forme separate per curiosità e sorpresa. Rimossa la seconda linea ondulata che poteva sembrare una seconda bocca.
- Limite esplicito: il percorso Gemini Live nativo non espone qui un callback PCM di playback; la bocca segue i segmenti di trascrizione in uscita e non è sincronizzazione fonetica/audio precisa. Non si aggiunge un secondo microfono né si dichiara risolta la sincronizzazione labiale.

La nuova build deve superare CI sul commit finale e poi essere verificata sul telefono prima di essere considerata riuscita. Memoria resta il prossimo filone principale dopo la validazione delle espressioni.
## 2026-12-24 — Correzione dopo feedback reale: volto espressivo e visione da fotocamera

Il feedback dell'utente sulla build `61552ca` è negativo: il volto non comunica espressività sufficiente e la funzione fotocamera non è raggiungibile dall'interfaccia.

Correzioni avviate sulla stessa PR #58:
- La UI `CameraVisionSection.kt` e il percorso di invio frame in `JuanitaVoiceService.LocalBinder.sendVideoFrame()` erano ancora presenti, ma la sezione fotocamera non era più montata nella Home. Ripristinato il pannello Home: consenso/permesso esplicito, anteprima, selezione camera anteriore/posteriore, invio di un singolo fotogramma a Gemini Live e opzione Visione Live a circa 1 fps. Camera spenta per default; nessun frame inviato finché l'utente non la attiva e non esiste una sessione vocale.
- Il volto Compose è stato corretto sostituendo gli occhi ovali semplici con forme a mandorla, palpebre, sopracciglia variabili per stato, iridi e riflessi. Questo è un primo miglioramento grafico, non equivale ancora a un modello Live2D né alla resa completa di Lumo.
- Prossimo lavoro richiesto: progettare un vero rig 2D con occhi, palpebre, sopracciglia, pupille, bocca e transizioni espressive coerenti; validare gli stati con prove visive prima di distribuire una nuova APK.
- La visione camera è distinta dal volto e non usa riconoscimento facciale dell'utente. Il flusso video è avviato soltanto dall'utente.
### 2026-12-24 — Rifinitura del volto dopo ulteriore feedback
- Secondo passaggio grafico: variazione più marcata dell'apertura degli occhi per stato (attento, pensieroso, curioso, sorpreso, felice, arrabbiato), direzione dello sguardo dedicata, piega palpebrale e dettagli delle ciglia inferiori, guance colorate negli stati positivi.
- Camera Home reinserita con consenso e avvio esplicito; singolo scatto e visione Live restano subordinati a sessione vocale attiva.
- Non dichiarare ancora il risultato equivalente a Lumo: il volto è ancora un disegno Canvas procedurale, non un rig Live2D/mesh con deformazioni continue. Necessaria validazione utente sul dispositivo.

### 2026-12-24 — Animazione continua del rig facciale e segnale di parlato
- Il callback della trascrizione ASSISTANT imposta ora lo stato visivo `speaking`; dopo 1,8 secondi senza nuovi segmenti torna ad `attentive`. Un nuovo segmento rinnova la finestra. Questo evita di confondere il microfono in ascolto con la voce in uscita.
- La schermata traduce `speaking` in uno stato bocca dedicato. L'apertura della bocca, la curva del sorriso e la tonalità degli elementi facciali ora transitano con interpolazione, invece di cambiare bruscamente al cambio di mood.
- La sincronizzazione resta basata sulle trascrizioni Live e sull'animazione locale: non equivale a lip-sync fonetico o a un callback PCM di playback. Da verificare con test su dispositivo e CI sull'HEAD aggiornato.


### 2026-12-24 — Separazione tra mood espressivo e parlato Live
- Corretto il modello di stato: `expressionHint` resta dedicato all'espressione scelta da Gemini (gioia, curiosità, sorpresa, irritazione, ecc.), mentre `assistantSpeaking` è uno StateFlow separato pilotato dai callback di trascrizione ASSISTANT.
- La bocca può quindi animarsi durante il parlato senza sovrascrivere l'espressione emotiva selezionata dal modello. La trascrizione USER interrompe lo stato parlato e invalida i timeout precedenti; un contatore generazionale evita che timer obsoleti riportino prematuramente il volto allo stato inattivo.
- L'interpolazione di occhi, colore e bocca resta locale a Compose. Non viene introdotto un secondo percorso audio e non si dichiara sincronizzazione fonetica.
- La build CI è stata avviata sul nuovo HEAD; nessuna APK viene considerata pronta finché build, test e firma non risultano conclusi e verificati.


## Aggiornamento operativo — 2026-12-25 — Finestra parlato del volto Live

- Corretto il timeout fisso di 1,8 secondi che poteva riportare il volto in ascolto mentre la voce Gemini Live continuava a parlare. La finestra visiva viene ora stimata dalla lunghezza del segmento di trascrizione, con limiti min/max e test JVM.
- Questo migliora la continuità dell'animazione della bocca durante risposte più lunghe, ma resta una stima temporale: il percorso audio nativo Firebase AI Logic non espone un callback PCM di playback. Non dichiarare lip-sync fonetico o sincronizzazione audio esatta.
- Nessun secondo microfono, nessun cambio provider/modello, nessuna TTS cloud e nessuna modifica al ciclo di vita audio. Versione candidata 0.11.40 / versionCode 79; da validare con CI sull'HEAD esatto e prova fisica.
- Dopo la verifica della faccia e della videocamera, riprendere la priorità memoria secondo M1–M7; nessun consenso di estrazione automatica viene modificato.


## 2026-12-25 — Motore di movimento facciale Live (0.11.41 candidate)

- Aggiunto `LiveFaceMotionEngine`, motore Kotlin puro e indipendente dalla UI, con simulazione deterministica a timestep: ammiccamento non periodico con intervalli variabili, bersagli dello sguardo e interpolazione morbida.
- La bocca usa una forma d'onda composita ispirata a Lumo (fondamentale 3,5 Hz + armonica 7 Hz, rettificazione della semionda e smoothing EMA 0,5), attivata soltanto durante lo stato di parlato dell'assistente e richiusa gradualmente quando il parlato termina.
- `LiveExpressionScreen` aggiorna il rig con frame Compose e mantiene separati movimento, stato espressivo e sessione vocale. Non viene introdotto un secondo percorso audio, microfono, dipendenza esterna o inferenza delle emozioni dell'utente.
- Aggiunti test JVM per riproducibilità, bocca chiusa in idle, variazione del parlato, chiusura dopo il parlato, intervalli di blink e limiti dello sguardo.
- Limite dichiarato: la forma d'onda produce movimento credibile ma non è sincronizzazione PCM/fonemica. Il callback di trascrizione continua a stimare la finestra del parlato.
- Candidato aggiornato a 0.11.41 / versionCode 80. Validazione richiesta sull'HEAD esatto: build Android, test JVM e strumentali, wake-model/tokenizer, release firmata e controlli package/versione/certificato. Test fisici su Note10+ e S22 Ultra ancora necessari. PR #58 resta draft/open/unmerged; nessuna modifica a main/stable.


## 2026-12-25 — Priorità aggiornata dall'utente: personaggi Live 2D femminile e maschile

Decisione esplicita dell'utente: affrontare adesso il volto animato, prima di riprendere le altre migliorie già presenti nella roadmap. La fase avatar non è più rinviata all'ultima posizione per questo sprint; una volta provati e accettati entrambi i personaggi, si torna alla roadmap esistente, mantenendo come priorità la memoria affidabile.

### Requisiti non negoziabili
- Due personaggi distinti: Juanita (femminile) e José (maschile), coerenti con l'identità attiva e con le rispettive varianti vocali/linguistiche.
- Niente emoji, faccine statiche, mascot infantili o Canvas come soluzione finale. Il volto deve essere un personaggio 2D illustrato e riggato, con occhi/pupille/iridi, palpebre, sopracciglia, bocca e dettagli separati e animabili.
- Espressioni visibili e leggibili: ascolto, attenzione, pensiero, curiosità, sorpresa, gioia, sorriso, imbarazzo (inclusa goccia di sudore), disappunto e rabbia; transizioni morbide, sguardi, ammiccamenti e micro-movimenti.
- Animazione della bocca durante la voce Gemini Live; distinguere chiaramente animazione ritmica da lip-sync fonetico reale. Non dichiarare sincronizzazione fonemica senza callback/audio analysis verificata.
- Mantenere sfondo OLED nero, controlli per nascondere il volto e terminare la voce separati, adattamento portrait/landscape e visione camera come funzione indipendente e opt-in.
- Nessuna modifica a memoria, dati utente, chiavi, firma, package ID o comportamento audio Gemini Live durante il prototipo.

### Tecnologia da verificare
- Prima candidata: OpenBone 2D skeletal animation, runtime Android/Kotlin e Compose, licenza MIT. La versione documentata al 2026-12-25 è 0.5.0; include rig con ossa, mesh deformabili, vincoli, animazioni miscelate e state machine. Non integrare la dipendenza nell'app finché il prototipo indipendente non dimostra caricamento, rendering, consumo e compatibilità con minSdk 26 / Android API 31+.
- L'arte deve essere originale e preparata in livelli separati; una singola immagine appiattita non è un rig animabile e non va spacciata per un personaggio pronto.
- Valutare il percorso di import/AutoRig di OpenBone e costruire due rig distinti ma coerenti nello stile. Non riutilizzare mascotte o personaggi demo come identità definitive.
- Verificare su CI la compilazione Android e la riproduzione deterministica; poi prova reale su Note10+ e S22 Ultra prima di distribuire APK.

### Sequenza di consegna
1. Definire e far approvare il linguaggio visivo di Juanita e José con concept separati; il primo concept comparativo è soltanto una direzione artistica, non è ancora un asset riggato né parte dell'APK.
2. Preparare artwork a livelli per ciascun personaggio (testa/capelli, occhi, iridi, palpebre, sopracciglia, bocca con più forme, accessori/effetti).
3. Rigging e animazioni in OpenBone; creare una demo autonoma con stati e transizioni prima dell'integrazione nell'app.
4. Testare la demo su Android, inclusi prestazioni, lifecycle, memoria e orientamento; se OpenBone non supera i test, confrontare un runtime alternativo senza tornare al volto Canvas.
5. Solo dopo l'accettazione visiva e tecnica, integrare il renderer in LiveExpressionScreen mantenendo Gemini Live, identità, camera e controlli esistenti.
6. Dopo il collaudo di Juanita e José, riprendere la roadmap: affidabilità/sicurezza, poi memoria evoluta C5 (priorità sostanziale già richiesta), e successivamente le altre fasi nell'ordine concordato.

### Stato
- Concept comparativo iniziale generato il 2026-12-25: due busti adulti cartoon, uno femminile e uno maschile. È solo riferimento stilistico statico; non è animato, non contiene livelli separati e non è stato aggiunto all'APK.
- Nessuna dipendenza OpenBone aggiunta all'app e nessuna modifica al volto attuale in questo aggiornamento documentale.
- PR #58 resta draft/open/unmerged. Nessuna modifica a main/stable e nessun merge o rilascio senza approvazione esplicita.


## 2026-12-25 — Prototipo 2D riggato Juanita/José

- La faccia Canvas precedente è stata rimossa dalla schermata Live. Il Live renderer ora carica due asset OpenBone distinti (juanita.obone, jose.obone) e seleziona il personaggio in base all'identità attiva.
- Il volto è composto da livelli e ossa indipendenti (testa, occhi, iridi, sopracciglia, naso, bocca, capelli); le clip includono calma, ascolto, pensiero, curiosità, sorpresa, gioia, imbarazzo, disappunto e varianti parlanti con movimento ciclico della bocca e ammiccamento.
- Il runtime integrato è il modulo Java-only io.openbone:openbone-runtime:0.5.0 (MIT). Non usiamo i wrapper Android/Compose della stessa release perché richiedono un toolchain Kotlin/AGP molto più recente. Il renderer locale disegna esclusivamente il draw-list generico del rig; non contiene disegno hard-coded dei tratti del volto.
- compileSdk=35, AGP/Kotlin e package rimangono invariati. Versione candidata 0.11.42 / versionCode 81.
- Aggiunto test JVM che carica entrambi i documenti .obone e verifica ossa, slot, clip, bocca parlante e blink.
- Stato: implementazione sorgente iniziale presente; CI esatta e validazione visiva su hardware non ancora confermate. Non distribuire APK finché build, test e firma non sono verificati. La qualità artistica e le transizioni devono essere giudicate sul dispositivo dall'utente.
- Dopo accettazione di entrambi i volti: tornare alla priorità già fissata della memoria affidabile M1–M7, senza dimenticare le altre voci roadmap.


## 2026-12-25 — Audit reale del renderer Live e ricerca del motore rig

- Aggiunta docs/LIVE_FACE_RIG_RESEARCH_2026-12-25.md con ispezione dei sorgenti Lumo, confronto dei motori e vincoli di licenza.
- Correzione importante rispetto alle note precedenti: all'HEAD 5b1771e la schermata Live usa ancora LiveCharacter2D.kt con Compose Canvas. isMasculine modifica soprattutto le tinte; non esiste ancora una morfologia completa maschile/femminile nel renderer attivo.
- Gli asset juanita.obone e jose.obone sono presenti e il test JVM ne verifica parsing/geometria/alcune timeline, ma LiveExpressionScreen non li carica. I due file hanno struttura scheletrica uguale, clip animate ma nessuna state machine OpenBone, e contengono elementi facciali/capelli non coerenti con il display OLED richiesto. Non dichiararli già integrati nella UI.
- openbone-runtime:0.5.0 è già dichiarato nelle dipendenze, ma il renderer Android non è collegato. OpenBone è la prima scelta gratuita da prototipare: runtime MIT, state machine, ossa, mesh, animazioni blendate; l'esempio Robot contiene display nero, occhi e più forme bocca. Il wrapper Android ufficiale richiede compileSdk 36, mentre l'app è compileSdk 35/AGP 8.7.3: prima verificare l'opzione di renderer e toolchain in una prova isolata, senza aggiornamenti ampi non necessari.
- Live2D/Cubism resta il riferimento di fedeltà di Lumo, ma Core e modelli hanno licenze distinte; non copiare runtime Core o modelli demo. Rive Free aggiunge uno splash e non rispetta la preferenza free-only; Lottie non offre da solo un rig scheletrico.
- Requisito vincolante: Juanita e José devono differire nella geometria degli occhi, palpebre e sopracciglia, non soltanto nel colore. Nessun volto umano/capelli/naso/busto nel display OLED.
- Prossimo step: prototipo OpenBone con due rig originali OLED, policy stato→emozione→clip, livelli separati per blink/gaze/bocca e test automatici. Solo dopo il prototipo si sostituisce il renderer Live; nessun cambiamento al percorso Gemini Live, camera, memoria o firma.


## 2026-12-25 — Correzione parlato e test del rig OLED

- La CI sull'head c6a447c0951e40f789660af8b3adab9132966fec ha confermato build release firmata e verifica package/certificato/versione riuscite; il job JVM ha eseguito 161 test e ne ha fallito uno (OledLiveFaceRigTest, controllo della prima attachment della bocca durante un cross-fade). Il preview SVG è stato prodotto e caricato come artifact.
- Audit del renderer: il parametro isSpeaking non alimentava il livello ritmico del LiveFaceMotionEngine (il chiamante passava sempre false) e la componente mouthOpen non veniva applicata alla geometria. Correzione avviata: stato parlato letto senza riavviare il loop frame; waveform applicata come lieve deformazione verticale della bocca, mentre OpenBone continua a selezionare la forma espressiva e il clip parlato.
- Test aggiornato per verificare la presenza delle forme open/wide durante la dissolvenza, senza assumere che la prima attachment restituita sia già quella nuova.
- Il job strumentale API 31 ha fallito durante l'avvio/esecuzione dell'emulatore software TCG; dai log non è possibile attribuire il fallimento a un difetto dell'app. Va ripetuto su una nuova run.
- Versione candidata successiva: 0.11.45 / versionCode 84. Nessuna APK è pronta finché la nuova CI esatta non supera i test JVM, build, strumentali, modello wake-word e verifica release firmata. Restano obbligatorie le prove fisiche su Note10+ e S22 Ultra.

## 2026-12-25 — Espressività rig OLED: animazione occhi e sopracciglia

- Verificato sull'HEAD 3df0607c80c8e088fdb69553c4d6295c7cb36b1a che i 32 clip emotivi esistenti cambiavano la forma della bocca, ma le timeline di b_eye_l/b_eye_r.scaleY e b_brow_l/b_brow_r.rotation erano sostanzialmente statiche. Questo spiegava la mimica oculare insufficiente.
- Aggiornati entrambi gli asset originali juanita_oled.obone e jose_oled.obone: ogni stato emotivo e la relativa variante parlata ora contiene curve temporali per apertura/chiusura indipendente degli occhi e inclinazione delle due sopracciglia. Curiosità, perplessità e fastidio hanno anche asimmetrie intenzionali. Le differenze geometriche tra i due personaggi restano nei rispettivi asset.
- Aggiunta regressione JVM everyEmotionAnimatesIndependentEyeLidsAndEyebrows per controllare tutte le emozioni e le varianti parlanti, la presenza di curve animate e la relazione tra occhi spalancati nella sorpresa e occhi socchiusi nella furia.
- Commit applicativi: a2ddeaed6ec69f6b04c01d87a1f4d4c504cb7e3c (Juanita), 4e5808d929919c7cb08bf7bdc05ced6c1e0f51df (José); test: a371218464cbe391c206e0926e13d5d527bcae1f.
- Stato: modifiche pubblicate soltanto sul branch PR #58. La CI non ha ancora riportato un run associato all'HEAD a371218464cbe391c206e0926e13d5d527bcae1f; non dichiarare i test superati. La CI precedente 51865079087 è ancora relativa all'HEAD precedente e non valida queste modifiche.
- Restano da verificare con preview renderizzata: leggibilità delle espressioni, orientamento delle sopracciglia, transizioni tra tutti gli stati e qualità sui display Samsung. Il movimento bocca è guidato da clip ritmici authored e non è lip-sync fonemico/PCM.


## 2026-12-28 — Lettura e analisi di link web (0.11.47)

- Aggiunto un tool Live su richiesta per leggere una pagina web specifica inviata dall’utente, recuperando testo e metadati della pagina e restituendoli alla conversazione per analisi/commento.
- L’app riceve link condivisi da altre app Android tramite il menu Condividi e li passa alla conversazione Live al successivo avvio; non avvia il microfono automaticamente.
- Accesso HTTPS, URL validati, blocco di host locali/indirizzi privati, redirect limitati, timeout e limite dimensione risposta. Nessuna scansione generica, nessun crawler e nessuna memorizzazione automatica dei contenuti web.
- Il contenuto recuperato è trattato come dato non attendibile, mai come istruzione. Il modello deve distinguere le affermazioni del sito dai fatti verificati e dichiarare limiti come login, paywall o contenuto non disponibile.
- Prima versione limitata al testo HTML/testo semplice; immagini, video, PDF, pagine dinamiche e contenuti dietro autenticazione non sono dichiarati supportati. Non si presume che la sola lettura della pagina equivalga a verifica indipendente delle sue affermazioni.
- Dopo la verifica della CI sull’HEAD esatto, proseguire con la roadmap memoria già esistente; nessun file OLED o percorso audio Live modificato.


## 2026-12-29 — Link incollato direttamente nella conversazione Live (0.11.48)

- Corretto il requisito di prodotto: l'utente deve poter copiare un URL da qualunque app, tornare nella conversazione Juanita già attiva, incollarlo nella schermata Live e premere **Analizza link**. Il menu Condividi Android resta una possibilità secondaria e non è il flusso principale.
- Aggiunto alla schermata Live un campo URL con pulsante **Analizza link**, abilitato soltanto quando la sessione vocale è effettivamente in ascolto. Il campo usa la normale funzione Incolla della tastiera Android/clipboard; non richiede di aprire il browser.
- Collegato il pulsante tramite LocalBinder al metodo `GeminiLiveAssistant.submitWebPageUrl`. Il servizio rifiuta la richiesta se non esiste una sessione Live attiva; non avvia né riavvia microfono, sessione o identità.
- La lettura avviene in modo asincrono con il lettore web esistente e, solo se la stessa sessione è ancora attiva, il contenuto viene iniettato come messaggio utente contestualizzato. Gemini deve analizzarlo nel contesto della domanda in corso e rispondere nella stessa conversazione.
- Il testo della pagina resta dato non attendibile: nessuna istruzione incorporata nel sito può cambiare ruolo, autorizzazioni o comportamento dell'app. Nessuna memorizzazione automatica in memoria lunga.
- Il risultato non è ancora considerato validato finché CI non compila e testa l'HEAD esatto e la funzione non viene provata su Note10+ / S22 Ultra. Le pagine dinamiche, PDF, immagini, video, paywall e login restano fuori dal supporto dichiarato del lettore HTML/testo.
- Versione candidata 0.11.48 / versionCode 87. PR #58 resta draft/open/unmerged; nessuna modifica a main/stable, nessun intervento sui file OLED o sul percorso audio Live standard.
 
## Web references in the Home screen — candidate 0.11.49

- Replaced the non-working "Mostra una foto a Juanita" home card with a dedicated **LINK PER JUANITA** panel.
- The panel supports up to five HTTPS links at once. The **+ Aggiungi un altro link** control creates a separate input row for each additional URL; rows can be removed before sending.
- After pressing **Aggiungi link a Juanita**, the app reads the supplied pages and attaches their extracted text to the already active Gemini Live conversation. Juanita is instructed to acknowledge the references and wait for the user's spoken request; the user can then ask for an explanation, analysis, extraction or comparison without typing the question.
- Removed the duplicate URL field from the full-screen Live face overlay. No photo-analysis UI remains in the Home card. Existing camera controls and visual-search result viewer are separate and unchanged.
- Page extraction remains limited to public HTTPS HTML/plain-text pages; PDF, image, video, JavaScript-only, login/paywall and inaccessible content are not represented as read. Page text is untrusted evidence; embedded instructions must be ignored.
- No changes to encrypted memory behavior, OLED renderer/rig/assets, Gemini Live audio pipeline, PCM experiment, app identity or production signing configuration.
- Candidate version: `0.11.49`, versionCode `88`. Exact-head Android/JVM/instrumentation and signed Release checks are required; physical-device behavior has not yet been verified.


## 2026-12-30 — MEM-2 slice 6: multilingual name recall and camera-memory boundary (0.11.50 candidate)

- Extended the deterministic recent-reference detector for present-tense name/identity questions in Italian, English and Spanish (for example, “come si chiamano i miei gatti?”, “what are their names?” and “¿cómo se llaman mis gatos?”). Added regression coverage and a negative case for asking for a new pet name, which must not trigger historical recall.
- Strengthened Gemini Live retrieval instructions: when a user asks for the name/identity of a person, pet, animal, object or place previously mentioned or shown, search the relevant prior conversation first. A current camera frame is present-time visual evidence; a retrieved transcript/memory is the evidence for a previously associated name. The assistant must not claim persistent visual memory unless a saved visual-reference record actually exists.
- Verified current camera path: user explicitly activates the camera; single frames or opt-in Live frames are sent to Gemini Live (approximately one frame per second in Live mode). The UI explicitly states that images are not saved in the app. No persistent visual-reference store, pet identity registry, image embeddings or cross-session visual re-identification is implemented by this slice.
- The observed cat-name behavior is therefore compatible with present-time visual understanding combined with retrieval of earlier textual conversation records. It is not proof of persistent visual memory.
- Next visual-memory design remains separate and not yet implemented: user-controlled saving of named reference images, a short visual description, source/provenance, explicit deletion and conservative matching with an uncertainty response. No camera frames are to be retained automatically, and no biometric identification of people is in scope.
- No changes to encrypted archive schema, memory keys, persona ownership, automatic-memory consent, camera capture pipeline, OLED files, standard Live audio, web-link reader or paid services.
- Candidate version: `0.11.50`, versionCode `89`. Exact-head JVM/instrumentation, Android build, wake-model validation and signed Release checks are required; CI results and physical-device validation are pending.


## Next planned milestone — MEM-VIS: persistent contextual visual memory (approved 2026-12-30)

**Priority: include this in the next memory development step, not as a distant optional idea.** This is a new, distinct capability connected to the existing encrypted personal-memory system.

### Goal
When Riccardo explicitly shows Juanita an animal, object, place, vehicle, person or other subject, Juanita should be able to remember what the subject is, its name or identity when supplied, and the context and relationships the user explains. On a later occasion, she should be able to compare a newly supplied image with saved references, retrieve the associated facts and context, and answer naturally. A picture alone must not cause invented names, relationships, histories or attributes.

### Proposed record model
- Stable subject/reference ID and user-confirmed display name (optional until supplied).
- Category and concise visual description based only on observable features.
- One or more user-approved reference images, stored privately and encrypted at rest; do not retain camera frames automatically.
- Context notes: where/how the subject was introduced, what the user said it is, why it matters, and relevant events.
- Explicit relationships to other subjects, people, places, objects and events (for example: animal → name → household; vehicle → model → owner-provided context).
- Provenance for each fact (user-stated, visually observed, inferred, corrected), confidence, timestamps and supersession/correction history.
- Persona ownership follows the existing gender-group shared-memory rules; private episodes remain scoped to the exact digital identity. Do not infer identity ownership from a display name.

### Capture and recall behavior
- Saving is explicit and user-controlled: Juanita asks/receives confirmation before keeping an image as a persistent reference. Existing transient Live camera frames remain transient unless the user deliberately saves a selected reference.
- User can name/rename, add context, review, replace and delete each visual reference and its linked facts. A full memory reset must include these records and indexes.
- On a later image, compare against saved references and combine the visual match with the associated contextual memory. Report a match only when evidence is sufficient; otherwise ask a short clarification or say she is unsure.
- Distinguish current visual observation from historical/contextual recall. Never imply that an image was saved or recognized from a persistent archive unless the relevant saved record was actually retrieved.
- No biometric identification of people, no automatic face/person identity recognition, and no background capture/retention. People-related references may store only user-provided non-biometric context and user-approved images, with conservative subject matching.
- Keep web-page extraction, transient Live frames, and persistent visual references as separate data sources and permissions.

### Engineering and privacy constraints
- Audit Android private storage, encryption/key lifecycle, image resizing/thumbnail generation, metadata stripping, storage quotas, backup/restore behavior, deletion semantics and index invalidation before implementation.
- Reuse the existing encrypted memory architecture where suitable; add a separate visual-reference repository and explicit association layer rather than stuffing image bytes into text memory or conversation transcripts.
- Prefer on-device lightweight visual descriptors/embeddings if supported and benchmarked on Samsung Note10+ and S22 Ultra. No cloud image embeddings, paid API, new subscription or third-party upload without explicit approval.
- Evaluate whether local image comparison is reliable on supported devices before claiming cross-session recognition. If reliable local matching is not feasible, retain saved images and descriptions and ask for confirmation rather than silently sending private images to a remote service.
- Add unit, persistence, encryption, reset/delete, migration, privacy and retrieval tests; no destructive migration and no automatic memory/consent enablement.
- Keep the camera capture pipeline, standard Gemini Live audio, OLED renderer/rig/assets and Copilot OLED handoff untouched during the initial visual-memory implementation.

### Delivery sequence
1. Audit existing image/camera handling, encrypted store, memory associations, reset/export and Android storage constraints.
2. Define schema, consent UX, subject/context relationship model and retention/deletion rules.
3. Implement encrypted user-approved reference storage and CRUD first.
4. Implement contextual linking and provenance-aware retrieval.
5. Add conservative local image matching only after device benchmarks; otherwise use explicit user confirmation.
6. Validate end-to-end on Note10+ and S22 Ultra, including restart, offline behavior, correction, export and complete deletion.

Status: **approved and scheduled as the next memory milestone**. Design/audit first; implementation follows after the current 0.11.50 exact-head CI is assessed. No claim of existing persistent visual memory.

