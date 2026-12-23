# pegel-measurements Specification

## Purpose

Pegel erfasst private Lichtlotmessungen mobil und ordnet sie dem damals gültigen Brunnenzustand zu. Alle Zahlenbeispiele sind synthetisch.

## Requirements

### Requirement: Tagesmessung pflegen (F-05, Q-01, Q-02)
Pegel MUST pro Brunnen und Wiener Kalendertag eine aktuelle Lichtlotmessung mit nachvollziehbaren Korrekturen führen.

#### Scenario: MP-01 Schnelleingabe
- **WHEN** der Betreiber „+ Messung“ auf Übersicht oder Messungen öffnet
- **THEN** sind lokales Datum und Uhrzeit in Europe/Vienna auf die aktuelle Minute vorbelegt. Nur der Abstich in Metern ist noch erforderlich. 6,25 und 6.25 werden gleich ausgewertet. Methode ist Lichtlot.

#### Scenario: MP-02 Nachtrag
- **WHEN** eine frühere Messung ohne gültige Bauphase gespeichert wird
- **THEN** bleiben Datum, Uhrzeit und Abstich abrufbar. Die Liste ist absteigend nach Messzeit sortiert und die neueste Messung bleibt maßgeblich. Fehlende Ableitungen sind als unbekannt erklärt.

#### Scenario: MP-03 Eingabefehler
- **WHEN** Abstich fehlt, negativ oder keine Dezimalzahl ist oder die Wiener Ortszeit nicht existiert oder doppeldeutig ist
- **THEN** gibt es einen deutschen Feldhinweis ohne Schreibzugriff und ohne Verlust anderer Eingaben.

#### Scenario: MP-04 Bestehender Tag
- **WHEN** für einen belegten Tag eine neue Messung angelegt wird
- **THEN** wird nichts überschrieben. Erst über „Korrigieren“ können Uhrzeit und Abstich bei festem Datum geändert werden. Eine echte Änderung erhält den Vorgänger, identische Eingaben erzeugen keine Revision.

#### Scenario: MP-05 Gleichzeitige Änderung
- **WHEN** zwischen Laden und Speichern ein zweiter Client oder CSV-Import den Stand geändert hat
- **THEN** wird der veraltete Schreibzugriff abgewiesen. Der Entwurf bleibt bis zur bewussten Entscheidung zum Neuladen erhalten.

### Requirement: Nutzbare Wassersäule (F-07, F-08)
Pegel MUST die nutzbare Wassersäule bei der Abfrage aus der am lokalen Messtag gültigen Saugstellenoberkante und dem Abstich ableiten.

#### Scenario: MP-06 Förderbezug
- **WHEN** die Saugstelle bei 6,80 m liegt und die Abstiche an drei Tagen 6,20 m, 6,80 m und 6,95 m bei 8 m Tiefe betragen
- **THEN** werden 60 cm, 0 cm und 0 cm nutzbar angezeigt. Die gesamte Wassersäule bleibt getrennt. Es wird keine Aussage über tatsächlichen Pumpenbetrieb getroffen.

#### Scenario: MP-07 Historie
- **WHEN** bei konstant 6,20 m Abstich eine geschätzte Saugstellenlage von 6,10 bis 6,40 m ab einem Stichtag durch gemessene 6,80 m ersetzt wird
- **THEN** gilt vorher geschätzt 0 bis 20 cm und ab Stichtag 60 cm. Eine spätere Profilkorrektur wirkt bei erneuter Abfrage ohne neue Messrevision. Die Qualität der Sohlentiefe allein ändert die Qualität der Saugstellenlage nicht.

#### Scenario: MP-08 Fehlende oder widersprüchliche Angaben
- **WHEN** die Saugstelle fehlt oder der Abstich der gesamten Tiefenspanne widerspricht
- **THEN** bleibt der Abstich lesbar. Fehlende Saugstelle lässt eine berechenbare gesamte Wassersäule bestehen. Widersprüche werden erklärt. Ein unbekannter Nutzwert erscheint weder als Null noch als Diagrammpunkt.

### Requirement: Private Messreihe (Q-04)
Das System MUST Messungen nur dem Betreiber zugänglich machen und Eingaben unabhängig von Ableitungen erhalten.

#### Scenario: MP-09 Zugriff
- **WHEN** ein Lese- oder Schreibaufruf ohne gültiges Zugriffstoken des richtigen Pools, Clients und Betreiberkontos erfolgt
- **THEN** wird der Zugriff vor dem Speicherzugriff abgewiesen. Profiländerungen sind über die Messschnittstelle ausgeschlossen.

#### Scenario: MP-10 Sitzungsende
- **WHEN** der Betreiber sich abmeldet oder die Sitzung endet
- **THEN** verschwinden Messwerte und Entwürfe auch bei Zurücknavigation und verspäteten Antworten. Private Inhalte fehlen in URLs, Logs, statischen Dateien und persistenten Browserdaten.

#### Scenario: MP-11 Leerstand und Ausfall
- **WHEN** der Bestand leer ist oder ein Zugriff scheitert
- **THEN** bietet nur der bestätigte Leerstand die erste Erfassung an. Bei Fehler gibt es eine Wiederholungsmöglichkeit ohne Demo-Ersatz, falsche Erfolgsmeldung oder Verlust des Entwurfs bei bestehender Sitzung.
