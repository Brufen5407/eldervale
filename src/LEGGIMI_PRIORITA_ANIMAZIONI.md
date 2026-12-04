# Eldervale — Priorità, prima persona e pugni normali del Monk

Patch cumulativa per Minecraft 1.21.1, NeoForge 21.1.232, PAL 1.1.6+mc.1.21.1.
Richiede il pacchetto delle animazioni base e Eldervale_All_Skill_Animations.zip già installati. Include interamente Eldervale_Animation_Priority_Fix.zip; non è necessario installare quel fix separatamente.

## Installazione
Chiudere Minecraft/MCreator, fare un backup, estrarre lo ZIP e unire la cartella src con C:\Users\elett\MCreatorWorkspaces\eldervale\src. Sostituire i file duplicati, poi ricompilare. In multiplayer aggiornare server e tutti i client insieme (include l'ordine del segnale visivo del Monk del precedente fix).
Non modifica Gradle, mod TOML, mixin registrati, altre risorse, danni, cooldown, skill, movimento, inventario o Berserkeskill2Procedure.java. La modifica alla carica resta intatta.

## Prima persona
- Utilizza FirstPersonMode.THIRD_PERSON_MODEL, FirstPersonConfiguration, setFirstPersonFollowsCamera e setFirstPersonTransitionLength già presenti nei sorgenti ufficiali PAL 1.1.6/MC 1.21.1 (branch 1.21.1, commit 78540e7de09cd5134d28a96aec2d4c22fc6ace6c; gradle.properties conferma mod_version 1.1.6).
- Inquadratura originale, animazione delle due braccia, maniche, armatura delle braccia e oggetti realmente tenuti. Nessuna modifica diretta a posizione, pitch, yaw, FOV o telecamera.
- FirstPersonArmPose trasforma una copia delle pose delle braccia in base alla distanza della visuale: solleva e sposta le spalle in avanti, comprime i movimenti troppo estremi, limita il gomito, neutralizza il bone body. Mantiene l'animazione third-person e la sua cache separate. Non serve duplicare le 63 clip preesistenti.
- Le animazioni di idle, walk, walk_back, run, salto, atterraggio, attacco e tutte le 18 skill usano lo stesso controller in prima e terza persona. Nessuna seconda timeline o coda. Il vecchio mixin VanillaHandMixin resta solo per il rendering vanilla di fallback; il pass PAL usa il modello delle braccia.
- Durante l'uso di oggetti (arco, scudo, cibo, cannocchiale ecc.), mappe in mano, mining/altre azioni vanilla, alcune pose incompatibili, o animazioni legacy, la prima persona torna al renderer vanilla. Gli oggetti in mano usano i modelli reali, non vengono sostituiti.
- Per evitare che il corpo del Werewolf copra la telecamera, il suo renderer salta il pass speciale della prima persona: durante la forma bestiale la prima persona mantiene le braccia della skin del giocatore ma animate anche nelle skill Werewolf; il modello bestiale resta invariato in F5 e per gli altri giocatori. Nessuna nuova texture di artigli introdotta.
- Il renderer first-person di PAL è basato sul modello nel mondo; la visibilità a ridosso di un muro, con grande armatura o FOV bassissimo, può richiedere regolazioni in gioco. Gli effetti esistenti (per esempio gli scudi del Paladin) non sono cambiati. Interruttore FIRST_PERSON_ENABLED in EldervaleMotionController.java (true di default): porlo a false per ritornare al renderer mani vanilla mantenendo il sistema di priorità e i pugni in F5.

## Monk: attacco normale
- Due nuove clip originali specchiate: motion/monk_basic_punch e motion/monk_basic_punch_left, 0.36 s ciascuna, velocità adattata all'ATTACK_SPEED già esistente.
- A mano principale vuota, solo se la classe sincronizzata è monk, il normale swing di attacco mostra un jab con rotazione delle spalle, gomito, impatto e richiamo. Alterna la mano visiva sui colpi consecutivi se entrambe sono libere; se l'offhand è occupata, usa sempre quella principale. La preferenza mano destra/sinistra è rispettata.
- Non cambia l'input, non invia attacchi con l'offhand, non modifica il sistema di danno o di cooldown. Thousand Fists rimane indipendente; le proprie swing vanilla non diventano pugni normali.
- Nel client locale lo swing su un blocco resta vanilla. Per i giocatori remoti il pacchetto vanilla dello swing non specifica il motivo: una rara animazione di pugno/spada durante il mining remoto è possibile, come nel sistema precedente.

## Priorità (incluso il fix precedente)
- Nuova skill, attacco o normale salto interrompono l'azione precedente. La nuova clip parte da zero, anche se è lo stesso tipo. Idle/walk/run sono loop contestuali e non interrompono la skill solo perché il player cammina; ritornano al termine della posa dell'azione.
- Impatti, impulsi, pugni, fine trasformazione o altre fasi della vecchia skill non prendono di nuovo il controllo se la loro sequenza è stata interrotta. Danno/effetti della skill precedente continuano.
- I balzi generati da Slam, Charge, Magic Arrows e Pounce hanno una finestra di protezione di 5 tick per non annullarsi da soli. Non viene introdotto alcun nuovo segnale per distinguere esattamente il salto volontario all'interno di quella finestra. La sequenza è identificata per famiglia; i normali cooldown impediscono due esecuzioni concorrenti della stessa skill, mentre reset forzati sovrapposti della stessa skill non sono garantiti.

## Verifiche svolte
- Parsing Java 21: 6 file, zero errori di sintassi.
- Test Java isolati con stub: 1996 asserzioni di priorità (tutte 324 coppie di skill), 12764 asserzioni aggiuntive per i pugni, alternanza, visuale, fallback, copia e limiti numerici della retargetizzazione. I tipi/configurazione di prima persona di PAL sono stati confrontati con i sorgenti della versione 1.1.6.
- 65 clip totali (incluse quelle già installate): nomi nel controller coerenti con gli asset. Le due nuove clip hanno keyframe ordinati, valori finiti, durata esatta e specchiatura verificata.
- Controllo geometrico approssimativo dei movimenti a FOV 70 e formato 16:9: proiezione delle braccia in campo per tutti i campioni delle clip; non sostituisce la vera resa del gioco.
- NON compilato con i jar Minecraft/NeoForge/PAL reali, né avviato in Minecraft. La valutazione effettiva del framing e compatibilità rendering resta da fare in gioco.

## Test consigliati
1. F5 e prima persona: idle, camminata, corsa, salto, attacco con spada; guarda in alto/in basso, cambia FOV.
2. Monk a mani vuote: i jab si alternano; prova mano dominante sinistra, seconda mano occupata, blocchi/mining, Thousand Fists e Divine Prayer.
3. Testa tutte le classi con le due skill, soprattutto Slam -> Charge; usa un'arma o uno scudo e verifica che gli oggetti seguano le mani.
4. Werewolf: nessun modello intero davanti alla camera durante trasformazione e Pounce; in F5 compare sempre il modello della bestia. Paladin: verifica gli scudi già esistenti in prima persona.
5. Vicino a muri, mappe, mangiare, arco, nuoto, cavalcatura, armatura e cambio visuale F5; prova anche con un altro player.

Il repository Eldervale non è stato modificato. Questa patch parte dagli ultimi ZIP consegnati, non dai sorgenti locali non condivisi.
