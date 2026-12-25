# station-history Specification

## Purpose

Der Betreiber kann privat bereitgestellte eHYD-Monatsmittel seiner ausgewählten Stationen langfristig sichern und für Zeitvergleiche abrufen.

## Requirements

### Requirement: Eingang und Prüfung (F-01, F-03, Q-04, Q-08)

Der Import MUST jede neu eingestellte CSV-Version im privaten Eingang einzeln prüfen und auf konfigurierte eHYD-Monatsreihen begrenzen.

#### Scenario: HM-01 Ereignis
- **WHEN** zwei Versionen desselben Schlüssels unter `incoming/` mit Endung `.csv` eintreffen
- **THEN** verarbeitet der Import jede gemeldete Version mit ihren eigenen Bytes und Metadaten. Archiv und Berichte lösen keinen Import aus.

#### Scenario: HM-02 Ablehnung
- **WHEN** Station, Einheit, Reihentyp, Abrufzeit mit Zeitzone oder eine Datenzeile ungültig ist oder die Reihe leer ist
- **THEN** enthält der private Bericht einen Fehlergrund und die Eingangsreferenz. Kein Monatswert dieser Datei wird geschrieben. Der Eingang bleibt zur Prüfung erhalten.

### Requirement: Herkunft und Zeit (F-03, F-04, Q-02, Q-05)

Der Import MUST gültige Originale vor dem ersten Zeitreihenschreibzugriff privat sichern und den kalendarischen Bezug bewahren.

#### Scenario: HM-03 Original und Bericht
- **WHEN** ein vollständiger Import endet
- **THEN** sind Originalbytes über SHA-256 verifizierbar. Der Bericht weist Version, Quelle, Abruf- und Verarbeitungszeit, Archivverweis, abgedeckte Monate, Lücken und Ergebnis aus. Der Wiederaufbau aus dem Archiv reproduziert die fachlichen Werte.

#### Scenario: HM-04 Grenzen
- **WHEN** Januar 2032 den Wert 0,00, Februar eine interne Lücke, März 101,25 und der 1. April die abschließende Markierung Lücke enthält
- **THEN** bleiben Januar mit 0 und März mit 101,25 in m ü.A. samt Quellenstatus erhalten. Februar bleibt ohne Wert, die Abdeckung endet vor April. Es entstehen keine Tages- oder Stundenwerte.

### Requirement: Wiederholung und Korrektur (Q-01, Q-03)

Der Import MUST pro Station und Monat einen eindeutigen Stand liefern und die Originale früherer Stände erhalten.

#### Scenario: HM-05 Reihenfolge
- **WHEN** eine korrigierte Reihe mit späterer Abrufzeit eintrifft und danach der ältere Export erneut zugestellt wird
- **THEN** bleibt die Korrektur erhalten. Wiederholungen erzeugen keine doppelten Messpunkte. Nicht enthaltene Monate, OÖ-Reihen und der Status des Stundenimports bleiben unverändert.

#### Scenario: HM-06 Wiederanlauf
- **WHEN** ein Speicherfehler nach dem ersten geschriebenen Monat auftritt
- **THEN** fehlt ein Erfolgssignal bis zum vollständigen Abschluss. Die Wiederholung derselben Version vervollständigt die Reihe. Dauerhafte technische Fehler sind für den Betreiber auffindbar und erneut ausführbar.

### Requirement: Historie lesen (F-08, Q-04, Q-08)

Die API MUST ausschließlich dem berechtigten Betreiber die ausgewählten Monatsreihen liefern.

#### Scenario: HM-07 Monatsfenster
- **WHEN** der Betreiber GET /stations/history?from=2032-01&to=2032-03 abfragt
- **THEN** erscheinen pro konfigurierter Station die Monate einschließlich beider Grenzen aufsteigend mit Quelle, Auflösung, Einheit, Abrufzeit, Quellenstatus und Wert oder Lückenkennzeichnung. Fehlende Monate sind von gemeldeten Lücken unterscheidbar. Ohne Daten bleibt die Abdeckung leer.

#### Scenario: HM-08 Zugriff und Grenzen
- **WHEN** das Zugriffstoken fehlt oder fremd ist, Stationskennungen übergeben werden oder der Zeitraum fehlt, ungültig, rückwärts oder länger als 120 Monate ist
- **THEN** enden unberechtigte Aufrufe mit 401 oder 403 und fehlerhafte berechtigte Anfragen mit 400 vor einer Zeitreihenabfrage. Antworten sind nicht cachebar. GET /stations bleibt kompatibel.

### Requirement: Betrieb (Q-04, Q-06, Q-07)

Die Auslieferung MUST Import und Lesezugriff reproduzierbar und getrennt vom stündlichen Abruf betreiben.

#### Scenario: HM-09 Bereitstellung
- **WHEN** der Betreiber die dokumentierte Infrastruktur und nativen Pakete in einer isolierten Umgebung ausrollt und eine synthetische CSV hochlädt
- **THEN** sind Bericht und geschützte Abfrage erfolgreich. Anonymer Objektzugriff und Schreibzugriff des Importers auf Stundenwerte sind gesperrt. Protokolle enthalten keine Dateinamen, Stationskennungen, Messwerte oder Tokens. Ein erneuter Code-Rollout erhält das Archiv.
