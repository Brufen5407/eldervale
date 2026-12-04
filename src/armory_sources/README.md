# Eldervale | Starter Armory
**Minecraft Java 1.21.1 / NeoForge — asset visivi originali.**

Nove set Common approvati per la quest introduttiva, dieci modelli 3D effettivi. La geometria è stata ricostruita a cubi e elementi ruotati a partire dalle preview approvate; le texture pixel art sono originali, non sono texture dei pack usati come ispirazione. I render nella cartella `renders/` mostrano questi modelli effettivi, non immagini concettuali. La resa in Minecraft può differire per illuminazione e inquadratura.

## Contenuto
- `blockbench/`: 10 progetti .bbmodel Java Block/Item, elementi nominati, UV editabili e texture PNG incorporata (portabile).
- `minecraft_1.21.1/assets/eldervale/models/item/`: 10 modelli .json con prospettive per mani destra/sinistra, prima/terza persona, inventario, terreno, cornice e testa.
- `minecraft_1.21.1/assets/eldervale/textures/item/`: 10 atlanti PNG pixel art, da non ricampionare con filtri morbidi.
- `inventory_icons/`: 14 icone RGBA 64x64 opzionali, di cui 10 singole e 4 kit/coppie (spada+scudo, pugnali, guanti Monk, guanti Werewolf).
- `renders/`: 4 render trasparenti per asset + una scheda con 4 viste per ogni asset.
- `armory_actual_model_preview.png`: mosaico delle nove armi ottenuto dalla geometria effettiva.
- `approved_concepts/`: le 9 preview originali approvate, incluse a riferimento.
- `manifest.json`: mappa dei percorsi e delle classi di riferimento.
- `validation.txt`: risultati dei controlli strutturali offline.

## Come usare
1. Aprire un .bbmodel in Blockbench per modificare geometria o UV. La texture è già contenuta nel file.
2. Per il progetto Minecraft, copiare selettivamente `assets/eldervale/models/item/` e `assets/eldervale/textures/item/` dentro `src/main/resources/assets/eldervale/`, rispettando i rispettivi sottopercorsi. Non sovrascrivere asset esistenti senza confronto.
3. I nomi degli asset sono **ID proposti**, non ID Java già registrati. I file dei modelli devono coincidere con il registry name effettivo dell'item, oppure essere referenziati esplicitamente. Il namespace del progetto è `eldervale`.
4. In caso di modifica, riesportare il modello con il formato Java Block/Item e salvare l'atlante PNG corrispondente; mantenere i riferimenti `eldervale:item/<id>`.
5. Verificare in Minecraft le dimensioni in prima e terza persona, in inventario, e nelle posizioni specifiche delle armi. I display transform sono valori iniziali, non calibrati in un client di gioco.
6. Non usare le icone PNG come atlanti: sono immagini già renderizzate, pensate per HUD e inventario RPG custom.

## Collezione
| Classe di riferimento | Nome | File / ID proposto | Nota |
|---|---|---|---|
| Paladin | Iron Sword & Shield | iron_sword, iron_shield | Spada e scudo distinti, da abbinare nell'equipaggiamento. Sole araldico originale. |
| Berserker | Iron Cleaver | iron_cleaver | Grande ascia in ferro con impugnatura rossa. |
| Ranger | Ashwood Bow | ashwood_bow | Arco in legno, presa verde, corda neutra. |
| Mage | Apprentice Staff | apprentice_staff | Minerale blu grezzo, irregolare e non luminoso. |
| Assassin | Twin Fangs | twin_fangs | Pugnale con manico in legno; geometria identica per entrambe le mani. |
| Monk | Fighter's Wraps | fighters_wraps | Fasciature estese, nessuna componente metallica. |
| Werewolf | Feral Claws | feral_claws | Guanto in cuoio con tre artigli di ferro. |
| Alchemist | Brewcaster | brewcaster | Dispositivo alchemico fantasy, elisir verde rappresentato da pixel opachi. |
| Spellblade | Runic Saber | runic_saber | Ferro ossidato, legno grezzo e rune appena accennate. |

## Confini tecnici
- Solo risorse visive. Nessuna modifica al codice Java, a statistiche, skill, drop, ricette, inventario, quest, durabilità o registro degli item.
- Le armi restano utilizzabili da tutte le classi e non hanno danno autonomo. Le statistiche fisse proposte prima delle preview non sono state codificate né considerate approvate qui; niente bonus aggiuntivi.
- I modelli vanilla Java Block/Item sono statici. La posa con arco teso, l'animazione di blocco dello scudo, il dual wield, l'aspetto realmente indossato dei guanti (anche per skin slim/classiche) e l'eventuale animazione del Brewcaster richiederanno associazione a logica e/o renderer specifici. Le forme sono predisposte per tale lavoro, non promettono funzionamento runtime.
- Il vetro del Brewcaster è reso con pixel opachi e riflessi dipinti, senza pipeline di trasparenza speciale.
- Le immagini approvate sono concept, non proiezioni esatte. I modelli effettivi necessariamente semplificano le curve in elementi cubici compatibili.
- Validazione effettuata con parser JSON, confronto texture incorporate, limiti geometrici, rotazioni, UV e render offline; non è stata effettuata apertura reale in Blockbench, compilazione Gradle o prova in Minecraft/MCreator.

## Riferimenti tecnici
- NeoForge 1.21.1: https://docs.neoforged.net/docs/1.21.1/resources/client/models/
- Prospettive item: https://docs.neoforged.net/docs/1.21.1/resources/client/models/bakedmodel/
