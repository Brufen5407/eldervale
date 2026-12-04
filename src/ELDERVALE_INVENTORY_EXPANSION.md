# Eldervale — Inventario RPG, espansione reale
Aggiornamento del 4 dicembre 2026 per Minecraft 1.21.1 / NeoForge 21.1.232.

## Installazione
Prerequisito: avere già installato l'ultimo pacchetto UI/animazioni Eldervale con
FantasyUi, RpgPreferences e gli access transformer che rendono modificabili Slot.x/y.
Non installare questo aggiornamento su una copia vanilla del progetto.
1. Chiudere il gioco. Salvare una copia del workspace e dei mondi.
2. Estrarre lo ZIP; copiare la directory src nel workspace
   C:\Users\elett\MCreatorWorkspaces\eldervale e unire le cartelle.
   Confermare la sostituzione dei file duplicati.
3. Controllare che nell'user code block "mod configuration" di
   src/main/resources/META-INF/neoforge.mods.toml siano presenti anche
   [[mixins]] / config="eldervale.backpack.mixins.json", mantenendo i mixin precedenti.
4. Avviare la build e poi testare su un mondo di prova. In multiplayer, aggiornare
   sia client sia server con lo stesso codice.
Non sono previste nuove dipendenze; l'eventuale correzione Gradle delle animazioni
già installata rimane necessaria e non viene modificata.

## Decisioni approvate
- Zaino iniziale di 36 caselle reali, oltre alle 9 della hotbar.
- Progressione 36, 45, 54, 72, 90, 108; armatura e mano secondaria separate.
- Acquisto dei futuri upgrade presso NPC, con requisito di livello RPG e Aetherion.
  I costi e i requisiti numerici verranno definiti con economia e NPC.
- Nessun crafting nell'inventario RPG.
- Ricerca e filtri mantengono lo stile personalizzato e filtrano davvero.
- Accessori sono ancora riservati, non slot giocabili.

## Cosa contiene questa patch
- Menu container autentico aperto e sincronizzato dal server (E e menu RPG).
- 27 slot backpack vanilla condivisi, 81 slot extra potenziali persistenti;
  i soli extra sbloccati sono utilizzabili. Nessuna copia del contenuto vanilla.
- Inserimento in overflow quando la raccolta/Inventory.add lascia un resto.
- Dati salvati come attachment del giocatore. La regola keepInventory e il
  drop degli oggetti extra sono gestiti con il flusso vanilla di morte.
- Paginazione sensibile allo spazio disponibile, frecce e rotellina sullo zaino.
- Ricerca per nome e ID registro, categorie All / Blocks / Durable / Other
  cliccando il pulsante filtro. La ricerca riguarda lo zaino, non hotbar/equip.
- Il risultato della ricerca usa gli slot reali, senza riordinare gli oggetti.
- Scheda dettagli, armatura, offhand, modello, hotbar e Home preservati.

## Test amministrativi (permesso OP 2)
| Comando | Capacità backpack | Hotbar |
|---|---:|---:|
| /ebackpack tier 0 | 36 | 9 |
| /ebackpack tier 1 | 45 | 9 |
| /ebackpack tier 2 | 54 | 9 |
| /ebackpack tier 3 | 72 | 9 |
| /ebackpack tier 4 | 90 | 9 |
| /ebackpack tier 5 | 108 | 9 |

/ebackpack show indica il tier e la capienza correnti.
Per passare a un tier minore, svuotare prima tutti gli slot che verrebbero bloccati.
I comandi sono di sviluppo, non un meccanismo definitivo di acquisto.

## Checklist in gioco
- [ ] Aprire E, il tasto inventario riassegnato e l'Inventory del menu RPG.
- [ ] Contare 36 caselle dello zaino (non includere hotbar ed equip).
- [ ] Provare tutti e sei i tier, con GUI scale diverse, schermo intero/finestra.
- [ ] Click sx/dx, shift-click, drag, doppio click, tasti 1-9, F, Q, Ctrl+Q.
- [ ] Equipaggiare/togliere armatura e offhand, incluse maledizioni.
- [ ] Ricercare oggetti che si trovano anche nelle ultime pagine, cambiare filtro.
- [ ] Aggiungere oggetti fino a esaurire i 36+9 slot; verificare raccolta extra,
      stack parziali, inventario del tutto pieno e nessun oggetto duplicato.
- [ ] Verificare chiusura del menu con oggetto sul cursore; click su pannelli.
- [ ] Verificare server/client, cambio dimensione, uscita e rientro, riavvio.
- [ ] Provare morte con keepInventory true/false e Curse of Vanishing.
- [ ] Verificare il rifiuto del downgrade con oggetti nelle caselle da bloccare;
      dopo averle svuotate, verificare downgrade.
- [ ] Controllare creative/spectator: inventario vanilla.
- [ ] Controllare altre schermate, HUD, animazioni, impostazioni.

## Limiti da conoscere
Le caselle aggiuntive sono reali ma rappresentano una riserva RPG separata
dall'Inventory vanilla; non sono mostrate automaticamente da bauli, villager,
forni e altri container vanilla, né conteggiate automaticamente da /clear e
sistemi/mod che interrogano esclusivamente l'Inventory vanilla. Per ora vi si
accede dal menu RPG e tramite la raccolta in overflow. L'integrazione con questi
sistemi va progettata in seguito, senza alterare gli indici vanilla.
Non esistono ancora il sistema di pagamento Aetherion o il venditore di upgrade.
Non inventare prezzi e livelli. Il comando OP consente di testare la progressione.
Il comportamento effettivo in Minecraft resta da verificare.
Una volta salvati oggetti negli slot extra, non rimuovere questa patch dal mondo
senza riportare prima tutti gli oggetti in spazi vanilla/bauli. ENABLED=false
disattiva solo l'intercettazione di E; non disinstalla i dati o il mixin.

## Verifiche svolte
- Parsing sintattico dei 11 file Java con il compilatore JDK 21 (0 errori).
- Test isolati con stub di ItemStack/ItemStackHandler/NBT: sei capienze,
  inserimento completo e parziale, merge, assenza di perdita per alias,
  blocco slot chiusi, rifiuto downgrade, salvataggio/ricaricamento simulati,
  recupero di dati incoerenti e geometria/pagine.
- Validazione TOML, JSON, contenuto ZIP.
- Non è stata eseguita una build con le classi di Minecraft/NeoForge reali;
  nessun avvio del gioco, nessun test multiplayer effettivo.
