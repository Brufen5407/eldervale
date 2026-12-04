# Eldervale — Animazioni delle 18 skill

Pacchetto unico per Minecraft 1.21.1 / NeoForge 21.1.232, da applicare
dopo il pacchetto base Player Animation Library NeoForge 1.1.6+mc.1.21.1.
Include integralmente le animazioni Berserker già consegnate; non serve
installare prima lo ZIP Berserker separato.

## Installazione
1. Chiudere il gioco e fare una copia del workspace.
2. Estrarre lo ZIP; copiare e unire src nel workspace
   C:\Users\elett\MCreatorWorkspaces\eldervale.
3. Confermare la sostituzione dei file duplicati.
4. Compilare e testare.
5. In multiplayer, aggiornare server e tutti i client con la stessa mod.
Non sostituisce le dipendenze/Gradle/TOML/mixin/asset delle animazioni base;
questi devono già essere installati. Non sostituisce menu, inventario, HUD
o impostazioni. Non tocca le altre risorse o le procedure MCreator.

## Catalogo delle animazioni, basato sul gameplay reale del repo
| Classe | Skill 1 | Skill 2 |
|---|---|---|
| Berserker | Berserk Slam: ascesa/arma sollevata, impatto effettivo dopo 20 tick, recupero | Berserk Charge: affondo immediato |
| Paladin | Holy Shields: guardia incrociata e apertura protettiva | Holy Zone: posa bassa, gesto benedicente ad area |
| Ranger | Decoy: finta, rilascio del diversivo | Magic Arrows: balzo e rilascio sincronizzato con 3 proiettili |
| Mage | Arcane Nova: espansione con entrambe le braccia | Meteor Strike: evocazione sopra la testa e gesto di direzione |
| Assassin | Shadow Strike: taglio rapido dopo la trasposizione | Smoke Bomb: gesto discendente di rilascio ed evasione |
| Monk | Thousand Fists: guardia e 5 pugni separati, alternati, ultimo più ampio | Divine Prayer: raccoglimento, 10 impulsi da 0,5 s e chiusura |
| Werewolf | Beast Transformation: postura e ruggito con apertura della mandibola sul modello bestiale; ritorno alla forma umana | Feral Pounce: balzo proteso, impatto al vero arrivo a terra, recupero; forma umana e bestiale |
| Alchemist | Volatile Brew: lancio rapido | Reactive Compound: lancio più energico dall'alto |
| Spellblade | Arcane Slash: rilascio ad arco, torsione e recupero | Phantom Edge: affondo/direzione della lama evocata |

27 fasi/clip distinte in totale (54 contando le varianti specchiate per
la mano principale sinistra). Sono pose in terza persona basate sul rig
delle animazioni base, salvo le pose aggiuntive dedicate al rig della
forma bestiale. In prima persona restano visuale e mani originali.
L'oggetto equipaggiato non viene sostituito né viene creato uno strumento
finto: il movimento coinvolge il braccio/mano e l'oggetto realmente in uso.
L'invisibilità di Decoy, Shadow Strike e Smoke Bomb non viene alterata:
è normale che gli altri player non vedano il corpo mentre è invisibile.
La passiva delle classi e la locomozione base rimangono inalterate.

## Sincronizzazione
- Berserk Slam: START e IMPACT reali; la posa in aria non anticipa il
  colpo se il pacchetto è ritardato e scade in caso di mancato IMPACT.
- Berserk Charge, Holy Shields, Holy Zone, Decoy, Nova, Meteor, Smoke,
  Alchemist e Spellblade: START riconosciuto dal server; gli eventi su
  proiettili/bersagli a distanza non fanno ripetere una posa di lancio.
- Magic Arrows: ogni PULSE è un proiettile realmente generato.
- Meditation: START, PULSE ed END; la posa segue i 10 impulsi reali.
- Pounce: START e IMPACT determinano posa in volo e atterraggio.
- Monk barrage, Werewolf transformation e Assassin strike: 3 classi
  gameplay hanno aggiunte limitate a emissione segnali di animazione.
  Servono perché i vecchi VFX del Monk rappresentano solo colpi riusciti,
  quelli dell'Assassin potrebbero mancare per teletrasporto nullo, e
  Werewolf usa una variabile/aura anziché un evento di cast.
- Modelwerewolf_form.java riceve pose specifiche per ruggito, volo e
  atterraggio: la sua geometria/texture non vengono modificate.
- I segnali aggiuntivi usano l'envelope VfxEventPayload già registrato
  (ID riservato 1000), senza introdurre nuove dipendenze o registrazioni
  di pacchetti, né consumare casualità del gameplay.
- La grafica è indipendente dai flag/limiti di VFX; gli eventi sono
  indirizzati al caster e agli osservatori che lo tracciano.
- Morte, logout, cambio livello e condizioni incompatibili interrompono
  le pose. Il cue ha una scadenza. Se due skill si sovrappongono una sola
  posa può essere mostrata: i segnali più recenti hanno precedenza.
- Compatibilità legacy mantenuta: se PlayerCurrentAnimation è attiva,
  la normale precedenza della vecchia animazione viene rispettata.

## Cose da testare
- F5: prova ogni skill con mano destra e sinistra, con/senza arma e armatura.
- Controlla che l'animazione non inizi con mana insufficiente, cooldown
  attivo, o l'Assassin/Monk/Pounce senza destinazione valida.
- Berserker: verifica il momento dell'impatto rispetto al danno.
- Ranger: verifica i tre rilasci; Monk: cinque pugni e dieci impulsi.
- Mage: il meteorite non genera un secondo movimento del caster al bersaglio.
- Alchemist e Spellblade: singola posa per lancio anche con diversi bersagli.
- Werewolf: ruggito/mandibola, pounce sia umano sia trasformato, ritorno umano.
- Verifica che non siano bloccati movimento e attacchi, che mantengano
  mana, danni, cooldown, VFX/suoni e che il giocatore ritorni all'idle/run.
- Test multiplayer con due client, morte e respawn, dislivelli, acqua,
  cavalcatura, cambio classe, skill ravvicinate, prima persona.
- Verifica che il vecchio sistema PAL/base continui a funzionare.

## Verifiche svolte
- Parsing dei 8 file Java con il compilatore JDK 21: 0 errori di sintassi.
- Controlli su tutte le 54 clip: durata esatta, keyframe ordinati, valori
  finiti, presenza dei nomi nel controller e specchiatura.
- Test isolati Java con stub: tutti e 27 i tipi di cue, timing, 3 frecce,
  5 pugni, 10 impulsi, attivazioni indipendenti, scadenze, morte, cambio
  livello, pacchetto visivo senza riavviare clip per impatti/passive.
- Confronto delle tre classi gameplay con il repo: sono stati aggiunti
  solo import/segnali visivi ed una coppia di parentesi per il timeout
  Werewolf, nessuna modifica alle formule, danno o attivazione.
- Le clip Berserker sono byte-per-byte identiche a quelle già consegnate.
- Build reale e resa in Minecraft NON verificate. Questo pacchetto deve
  essere compilato in MCreator prima di dichiarare le 18 skill collaudate.
Nessuna modifica effettuata a GitHub.
