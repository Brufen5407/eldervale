# Eldervale — avvio iniziale

Schermata **Initializing engine** di Eldervale, prima della creazione del gioco, per Minecraft 1.21.1 / NeoForge 21.1.232 / Java 21.

## Avvio in sviluppo (MCreator)

Il build script `eldervale-early.gradle` genera il JAR di bootstrap e lo collega automaticamente alla run Gradle **client**. Avvia il client da MCreator oppure:

```powershell
.\gradlew.bat runClient
```

All'inizio del log si devono vedere:
- `[Eldervale Early Display] Agent ready.`
- `[Eldervale Early Display] FML painter hooked.`
- `[Eldervale Early Display] Custom startup frame rendered.`

Se MCreator rigenera `build.gradle` e rimuove il collegamento, ripristinare in fondo al file la riga `apply from: "eldervale-early.gradle"` prima di avviare.

Per disattivare temporaneamente **solo** questa prima fase:

```powershell
.\gradlew.bat -PeldervaleEarlyDisplay=false runClient
```

## Distribuzione

`assemble` oppure `eldervaleEarlyAgent` crea `build/eldervale-launch/eldervale-early-display.jar`. Non è un mod JAR e non va nella cartella `mods`. Il launcher di Eldervale dovrà includere l'argomento JVM (percorso assoluto, con virgolette se necessario):

```text
-javaagent:"C:/percorso/eldervale-early-display.jar"
```

Per disattivarlo tramite launcher rimuovere l'argomento o aggiungere `-Deldervale.earlyDisplay.disabled=true`.
Senza l'agent il mod JAR funziona come prima, ma la primissima finestra rimane quella di NeoForge.
Il server non carica questo modulo.

## Disegno e sicurezza

- Riutilizza **brand_v2.png**, sfondo blu profondo, cornice dorata, cerchi e rombi geometrici, testo e barra ciano.
- La grafica è disegnata in Java, non è uno screenshot con percentuali fisse. Solo i progressi misurabili di FML mostrano una percentuale; negli altri casi il segmento si muove in una barra indeterminata.
- Il bootstrap non cambia il file JAR di NeoForge, le versioni, i dati dei mondi, l'ordine di caricamento, i thread, la finestra GLFW o la logica di handoff. Intercetta esclusivamente il metodo di disegno di `DisplayWindow`; se le firme non corrispondono o il renderer fallisce, viene ripristinato il disegno originale. Le dissolvenze native restano native.
- Il JAR è indipendente da Minecraft e usa l'ASM incluso in Java 21, senza librerie da scaricare appositamente.
- Il caricamento risorse, il caricamento mondo e le altre GUI conservano il codice del commit precedente.

## Verifica

```powershell
.\gradlew.bat testEldervaleEarlyDisplay
```

La fixture usa firme FML reali e uno simulatore delle chiamate GL in un modulo Java nominato; verifica la trasformazione, ripristino dello stato GL, dissolvenza, fallback ed opt-out. Non sostituisce un test end-to-end con NeoForge e GPU.
In MCreator verificare un avvio a freddo, il passaggio a **Loading resources**, l'ingresso nel mondo e il ridimensionamento della finestra. Non forzare l'agent su versioni future senza ripetere i test.

API di riferimento: [FML DisplayWindow per 1.21.1](https://github.com/neoforged/FancyModLoader/blob/1.21.1/earlydisplay/src/main/java/net/neoforged/fml/earlydisplay/DisplayWindow.java).
