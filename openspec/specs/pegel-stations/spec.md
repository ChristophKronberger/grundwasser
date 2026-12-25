# pegel-stations Specification

## Purpose

Pegel zeigt die importierten Grundwasserstände der ausgewählten öffentlichen Messstellen und schützt die persönliche Auswahl.

## Requirements

### Requirement: Stationsauswahl schützen (Q-04, F-01)
Pegel MUST nur dem angemeldeten Betreiber lesenden Zugriff auf seine bestehende Auswahl geben.

#### Scenario: MS-01 Zugriff
- **WHEN** ein Aufruf ohne berechtigtes Zugriffstoken erfolgt
- **THEN** wird er vor jedem Speicherzugriff abgewiesen. Nur GET /stations ist verfügbar, ohne freie Wahl von Stationskennungen und ohne Cache.

### Requirement: Letzten Stundenwert anzeigen (F-02, F-08, Q-02, Q-08)
Pegel MUST für jede konfigurierte Station die neuesten 48 gespeicherten Stunden prüfen und Quelle, Einheit und Zeitbezug erklären.

#### Scenario: MS-02 Messwert
- **WHEN** ein Stundenwert mit 0 m um 12 Uhr MEZ im Juli vorliegt
- **THEN** zeigt die Karte die Kennung, 0 m, 13 Uhr Wiener Ortszeit, Abrufzeit und die vorläufige Datenqualität. Anbieter, Datensatz, Lizenz und Verarbeitung sind verlinkt oder erklärt.

#### Scenario: MS-03 Datenlücke
- **WHEN** die neueste Stunde fehlt oder alle gelesenen Werte fehlen
- **THEN** ist eine neuere Lücke sichtbar oder die Station erhält einen Hinweis ohne Ersatzwert.

#### Scenario: MS-04 Fehler und Sitzung
- **WHEN** die API lädt, leer antwortet, ausfällt oder die Sitzung endet
- **THEN** sind Laden, leere Auswahl und Fehler mit Wiederholung unterscheidbar. Nach Logout verschwinden Stationsdaten auch bei verspäteten Antworten. Die Analyse verwendet denselben Sitzungsschutz.
