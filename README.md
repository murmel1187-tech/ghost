# Crystal Pop Ghost (Fabric, Minecraft 1.21.11)

Clientseitiger Mod: Wenn ein Spieler sein Totem durch eine **End-Crystal-Explosion** verliert,
bleibt ein durchscheinendes Hologramm von ihm zurück (Pose, Gliedmaßen, Blickrichtung eingefroren),
das ausblendet und optional aufsteigt/sich ausdehnt.

Abhängigkeiten: Fabric API, Cloth Config (Pflicht), Mod Menu (optional, für den Konfig-Button).

## JAR über GitHub bauen
1. Ordnerinhalt in ein neues GitHub-Repo pushen (Branch `main`).
2. Tab **Actions** → Workflow **Build** läuft automatisch (oder "Run workflow").
3. Fertige JAR: im Lauf unter **Artifacts → crystal-pop-ghost** (`crystal-pop-ghost-1.0.0.jar`).
4. Release mit angehängter JAR: Tag `v1.0.0` pushen (`git tag v1.0.0 && git push --tags`).

Lokal: JDK 21 + Gradle 9.2.1, dann `gradle build` → `build/libs/`.
(Optional einmalig `gradle wrapper --gradle-version 9.2.1`, um `gradlew` zu erzeugen.)

## Wie die End-Crystal-Erkennung funktioniert (nur Client)
Der Client erfährt nie die Schadensquelle, nur Status-Paket 35 ("Totem benutzt").
Deshalb werden zwei Ereignisse korreliert (`track/PopTracker.java`):

* **Pop**: Mixin auf `ClientPlayNetworkHandler.onEntityStatus` → Status 35 für einen Spieler.
  Sofort wird ein Snapshot des Render-States des Spielers erzeugt.
* **Kristall-Explosion**: Mixin auf `onEntitiesDestroy` → verschwindet ein `EndCrystalEntity`, ist er
  explodiert (Position wird gespeichert).
* **Match**: Pop und Kristall-Verschwinden innerhalb von `matchWindowTicks` (Standard 8) und
  ≤ 13 Blöcke Abstand (Kristall-Explosionsradius ist 12) → Ghost wird aktiviert.
  Die Paket-Reihenfolge ist nicht garantiert, darum werden beide Richtungen geprüft
  (Kristall zuerst → Rückblick; Pop zuerst → "pending" für ein paar Ticks).
* Kein passender Kristall → Pop wird verworfen (Schwert, Bogen, Sturz, Lava, Anker, Bett, TNT ...).

### Grenzen der Client-Erkennung
* Heuristik, kein Beweis: Platzt zeitgleich ein Kristall in der Nähe **und** der Spieler wird
  anderweitig getroffen und poppt, gibt es einen False Positive.
* Wenn die Explosion ihn nicht trifft (Kristall weit weg/Deckung), der Pop aber ohnehin von etwas
  anderem kam, wird korrekt nichts gezeigt – umgekehrt bei sehr hohem Ping kann das Zeitfenster
  zu knapp sein (Fenster in der Config erhöhen).
* Kristalle außerhalb der Entity-Tracking-Reichweite oder Pops weit entfernter Spieler werden nicht gesehen.
* Mods/Server, die Kristalle clientseitig entfernen oder Pakete umsortieren, können das Timing verschieben.
* Mehrere Kristalle gleichzeitig: ein Pop erzeugt genau einen Ghost.

## Darstellung
Der Vanilla-Spielerrenderer zeichnet den eingefrorenen State; `LivingEntityRendererMixin` tauscht dabei
nur für Ghosts den Render-Layer (`entityTranslucent`) und die Tönung (ARGB aus der Config).
Modi: *Skin einfärben* (Skin × Farbe) oder *einfarbiges Hologramm* (weiße Textur × Farbe).
Rüstung/Cape/Items werden standardmäßig ausgeblendet (Vanilla-Layer sind nicht transparent).
