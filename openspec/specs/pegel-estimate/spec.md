# pegel-estimate Specification

## Purpose

Die nutzbare Wassersäule zwischen den Lichtlotmessungen anhand der Vergleichsstation einschätzen.

## Requirements

### Requirement: Schätzung der nutzbaren Wassersäule (F-06, F-08)
Pegel MUSS (MUST) Messung und Stationsschätzung getrennt darstellen.
#### Scenario: WS-01 Kalibrierung
- **WHEN** mindestens fünf exakte positive Messungen der aktuellen Bauphase im letzten Stationsjahr vollständige Tageswerte oder veröffentlichte Tageswerte derselben einzigen Station besitzen
- **THEN** ergibt der Stationsstand in cm plus Median der täglichen Differenzen eine auf mindestens null begrenzte Schätzung. Alle Paare bleiben erhalten.
#### Scenario: WS-02 Übersicht
- **WHEN** eine Schätzung vorliegt
- **THEN** zeigt die Übersicht Datum, Station und geschätzte Zentimeter über der Saugstelle neben der weiterhin unveränderten manuellen Messung.
#### Scenario: WS-03 Vergleich
- **WHEN** die Analyse eine Schätzung enthält
- **THEN** zeigt sie Linie und einzelne Messpunkte auf gemeinsamer cm-Skala, Datenlücken, Paarzahl und Abweichungen.
#### Scenario: WS-04 Ausfall
- **WHEN** Daten fehlen, die Auswahl mehrdeutig ist oder Abrufe scheitern
- **THEN** bleibt die Messung unabhängig nutzbar und es erscheint keine erfundene Schätzung.

#### Scenario: WS-05 Gleichwertige Karten
- **WHEN** eine Schätzung vorhanden ist
- **THEN** folgen auf die grüne Messkarte der Brunnenquerschnitt und die blaue Schätzkarte. Beide enthalten Datum, Alter, nutzbare und gesamte Wassersäule, Überdeckung der Pumpenoberkante sowie die Änderung zum vorherigen verfügbaren Wert derselben Art. Fehlende Maße bleiben unbekannt.
