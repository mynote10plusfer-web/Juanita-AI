# Ricerca tecnica — volto Live riggato Juanita/José (2026-12-25)

## Perché questa verifica
Il feedback dell'utente è preciso: il volto deve essere un display OLED nero con occhi e bocca luminosi, ma soprattutto deve avere una mimica vera e due identità visive distinguibili. Le prime prove Compose Canvas non hanno soddisfatto il requisito. Questa nota separa ciò che è realmente nel codice da ciò che era stato soltanto annotato nella roadmap.

## Audit del codice Juanita AI al commit 5b1771e1f52eaa778b4bf5cffb5d7982de9da2f1
- LiveExpressionScreen.kt richiama LiveCharacter2D.
- LiveCharacter2D.kt usa ancora androidx.compose.foundation.Canvas e disegna direttamente occhi e bocca con condizioni if/when; il renderer attivo non carica i file OpenBone.
- Nel renderer Canvas, isMasculine cambia principalmente le tinte glow/bright. Non definisce una morfologia maschile/femminile completa di occhi, palpebre e sopracciglia.
- Esistono app/src/main/assets/characters/juanita.obone e jose.obone. Hanno 9 ossa, 16 slot e clip nominate per calma, ascolto, pensiero, curiosità, sorpresa, gioia, imbarazzo, fastidio e parlato. Tuttavia i due scheletri hanno la stessa struttura; le differenze attuali negli asset sono limitate a pochi parametri/dimensioni/colori. Gli asset contengono inoltre volto/capelli/naso/guance, quindi non corrispondono ancora al display nero richiesto.
- I due file non definiscono una state machine OpenBone. Le clip sono animazioni nominate.
- LiveCharacter2DAssetTest carica i documenti con DocumentLoader, controlla che esista geometria disegnabile e verifica alcune timeline. Non prova che la schermata Live usi gli asset, né che le animazioni siano effettivamente visibili su un telefono.
- app/build.gradle.kts include già io.openbone:openbone-runtime:0.5.0, ma non openbone-android o openbone-compose. App: compileSdk 35, minSdk 26, AGP 8.7.3.
- Conclusione: la nota roadmap che descriveva il renderer OpenBone già collegato alla schermata non corrisponde al codice effettivo dell'HEAD. Va considerata superata finché il wiring UI non sarà dimostrato da test.

## Come lo fa Lumo (ispezione dei sorgenti)
Repository: https://github.com/lanxiake/lumo
- app/src/pet/Live2DView.tsx ospita il renderer Live2D in una WebView.
- packages/core/preview/webview-runtime.js carica il modello Pixi/Live2D, esegue le espressioni e le motion e invia gli eventi di renderer pronto/errore.
- packages/core/src/expression/state-expression-policy.ts separa lo stato conversazionale dall'etichetta emotiva e dal gruppo di movimento.
- emotionMap del modello traduce etichette stabili (neutral/joy/sadness ecc.) negli indici delle espressioni specifiche del modello.
- I modelli hanno file separati di espressioni .exp3.json e movimenti .motion3.json; le espressioni modificano parametri del rig, le motion contengono curve animate.
- Il runtime intercetta beforeModelUpdate per riapplicare il valore della bocca, così una motion di riposo non sovrascrive il lip-sync.
- Il lip-sync documentato da Lumo è deliberatamente ritmico, non fonemico: sinusoide primaria 3,5 Hz + secondaria 7 Hz, rettificazione e smoothing EMA α=0,5. Non è lettura dei fonemi o del PCM.
- La separazione decisiva è: stato conversazionale → policy espressiva → modello riggato → renderer. Non è il modello linguistico a disegnare la faccia a ogni frase.

## Alternative esaminate e vincoli di licenza
### OpenBone — candidato per il prototipo gratuito
Repository: https://github.com/UXCentury/open-bone
- Licenza MIT per il runtime e gli esempi dichiarati dal progetto.
- Versione esaminata: 0.5.0 (rilascio 22 dicembre 2026).
- Runtime Java/Kotlin, modulo Android e integrazione Compose; supporta ossa, skin, mesh, vincoli IK/transform/path/physics, blending delle animazioni, state machine, input bool/number/string/trigger e transizioni con fade.
- L'esempio examples/robot.obone contiene un robot con display, occhi vettoriali, più forme di bocca (rest/closed/small/open/wide/round), animazione idle e talk e una state machine. È un riferimento tecnico molto vicino al prodotto desiderato.
- Il runtime Java puro non richiede dipendenze; l'Android wrapper della release dichiara compileSdk 36 e minSdk 24. La nostra app è ancora compileSdk 35/AGP 8.7.3: l'integrazione del wrapper ufficiale potrebbe richiedere un aggiornamento del toolchain. Non effettuare tale upgrade senza un prototipo isolato e CI.
- Il progetto è giovane; il README dichiara 102 casi di conformità eseguiti su JVM e Android emulator. È una buona base da prototipare, non una garanzia di prestazioni sui nostri Samsung.
- Gli asset demo sono MIT secondo examples/assets/eleven/LICENSE.md, ma non vanno adottati come identità definitiva: creare artwork originale di Juanita e José.

### Live2D / Cubism
- È il sistema effettivamente usato da Lumo ed è il riferimento di maggiore fedeltà.
- Cubism Core è distribuito sotto licenza proprietaria; i modelli campione hanno licenze Free Material separate. La stessa cartella asset di Lumo dichiara i modelli campione solo per test e richiede sostituzione/autorizzazione prima della pubblicazione.
- Le condizioni Live2D per pubblicazione dipendono dal tipo di soggetto e dalla scala dell'attività; non assumere che tutto il codice o tutti gli asset siano liberamente ridistribuibili. Non copiare Core, modelli o file proprietari dal repository Lumo.
- Fonti ufficiali: https://www.live2d.com/en/sdk/license/ ; https://docs.live2d.com/en/cubism-sdk-manual/cubism-core/

### Rive
- Runtime Android open-source e state machine; il nuovo Compose API è indicato come beta.
- Il piano Free consente l'esportazione ma i file esportati mostrano uno splash Rive; rimuoverlo richiede un piano a pagamento. Non è la prima scelta per la nostra regola free-only.
- Fonti: https://rive.app/pricing ; https://rive.mintlify.dev/docs/runtimes/android/android

### Lottie / Spine / Compose Canvas
- Lottie Android è Apache-2.0 e supporta proprietà dinamiche per KeyPath; ottimo per animazioni precomposte, ma non offre da solo un rig scheletrico con la stessa semantica di Live2D/OpenBone.
- Spine richiede una licenza Spine per distribuire il runtime in un'app destinata a utenti senza licenza.
- interactive-bot-ui offre 17 stati e facce custom in Compose Canvas, ma resta una mascotte disegnata in codice e non è il livello di rigging cercato.
- Fonti: https://github.com/airbnb/lottie-android ; https://github.com/EsotericSoftware/spine-runtimes ; https://github.com/knowamit/interactive-bot-ui

## Direzione tecnica raccomandata
Prototipare OpenBone come motore del volto, mantenendo Gemini Live e il resto dell'app invariati. Il renderer può essere un Android View/renderer dedicato che consuma il draw-list OpenBone; non deve contenere geometria facciale hard-coded né limitarsi a cambiare colore. Preferire il runtime Android ufficiale se la compatibilità toolchain è risolvibile senza regressioni; altrimenti valutare un renderer minimale basato sul draw-list del runtime Java già presente, limitato alle forme vettoriali usate dal volto e coperto da test.

### Identità grafiche
- Juanita: occhi più allungati a mandorla, angoli esterni leggermente sollevati, palpebra superiore curva, piccoli accenti luminosi tipo ciglia, sopracciglia più arcuate e mobili.
- José: occhi più orizzontali e leggermente più stretti, angoli più definiti, palpebre più marcate, sopracciglia più spesse e dritte con inclinazione espressiva; niente ciglia decorative.
- Differenze reali nella geometria e nelle animazioni, non solo nel colore. Entrambi mantengono lo stesso linguaggio OLED nero/neon, senza pelle, capelli, naso o busto nella schermata Live.

### Rig e animazioni
- Ossa/controlli indipendenti per occhio sinistro/destro, iride/pupilla, palpebra superiore/inferiore, sopracciglio sinistro/destro e bocca.
- Micro-saccadi, sguardo che segue la conversazione, blink singolo/doppio, chiusura morbida, asimmetria naturale e transizioni interpolate.
- Forme bocca distinte: neutra, sorriso, aperta, larga/parlato, rotonda, disappunto, tristezza. Non usare solo un'ellisse che pulsa.
- Stati: idle, listening/attentive, thinking, curious, surprised, delighted, affectionate, embarrassed, concerned, sad, annoyed/angry.
- Layer separati: stato/emozione, movimento oculare/blink, mouth movement. Un blink non deve cancellare l'espressione e il parlato non deve forzare sempre un sorriso.
- Segnali: riutilizzare setLiveExpression/StateFlow già presenti; introdurre una policy deterministica che gestisca priorità, durata, fallback e ritorno allo stato di ascolto. Il modello non deve emettere tag udibili.
- Bocca: riutilizzare come fallback il ritmo Lumo 3,5/7 Hz con smoothing, ma legarlo al segnale di parlato reale disponibile. Non dichiarare lip-sync fonemico; non aprire un secondo microfono e non alterare il percorso audio Live.

## Gate di accettazione
1. I due asset sono visibilmente distinguibili già in stato neutro, non solo per il colore.
2. Ogni stato principale produce un cambiamento evidente di occhi, sopracciglia e/o bocca.
3. Blink, sguardo e mouth movement funzionano contemporaneamente senza sovrascriversi.
4. Le clip si interrompono/ritornano correttamente quando cambia il turno; bocca chiusa quando l'assistente non parla.
5. Rendering full-screen OLED nero, responsive portrait/landscape e lifecycle corretto.
6. Test JVM per mapping stati, transizioni, rig asset, clip e mouth; test strumentali per caricamento e rendering; CI sull'HEAD esatto.
7. Prova fisica su Note10+ e S22 Ultra per fluidità, consumi, temperatura e assenza di interruzioni audio.

## Protezioni
Nessun cambiamento a memoria, archivio, dati personali, camera, voce Gemini Live, firma permanente, package ID o main/stable durante questo prototipo. PR #58 resta draft/open/unmerged. Nessuna APK viene dichiarata pronta prima di CI e verifica firma/versione sull'HEAD esatto.
