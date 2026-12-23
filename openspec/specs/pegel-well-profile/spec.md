# pegel-well-profile Specification

## Purpose

Das persönliche Brunnenprofil lässt sich am Smartphone mit datierten Bauphasen erfassen, prüfen und korrigieren.

## Requirements

### Requirement: Profil pflegen (F-07, Q-07)
Pegel MUST dem angemeldeten Betreiber unter Einstellungen → Mein Brunnen die Anlage und Bearbeitung eines privaten Profils ermöglichen.

#### Scenario: BP-01 Erster Eintrag
- **WHEN** kein Profil existiert und der Betreiber Bauart, Messpunktbeschreibung, Gültigkeitsdatum, Grund und Tiefe angibt
- **THEN** kann er ohne Pumpenmaße, Durchmesser, Standort und Höhenangaben speichern und sieht nach Neuladen denselben Stand mit unbekannten optionalen Werten.

#### Scenario: BP-02 Maße
- **WHEN** am Handy Material, Tiefe, Pumpenoberkante, Oberkante der Saugstelle oder Innendurchmesser erfasst werden
- **THEN** akzeptiert das Formular für Maße Meter mit Komma oder Punkt und unterscheidet gemessen, geschätzt und geschätzten Bereich. Optionale Maße dürfen unbekannt bleiben, Material ist optionaler Text.

#### Scenario: BP-03 Fehler
- **WHEN** eine Pflichtangabe fehlt, ein Bereich umgekehrt ist oder die Saugstelle sicher unter der Sohle liegt
- **THEN** wird nichts geschrieben und ein deutscher Hinweis am betreffenden Feld ermöglicht die Korrektur ohne erneute Eingabe der übrigen Daten.

### Requirement: Bauphasen erhalten (F-07, Q-05)
Pegel MUST fachliche Gültigkeit und technische Revision trennen und die Regeln von well-configuration anwenden.

#### Scenario: BP-04 Frühere Phase nachtragen
- **WHEN** zu einer ab 2032-03-01 gemessenen Tiefe von 8 m eine ab 2030-01-01 geschätzte Tiefe von 7 m ergänzt wird
- **THEN** enthält die Historie beide Phasen nach Datum geordnet. Am 2032-02-29 gilt die Schätzung und ab 2032-03-01 der Messwert. Die Ansicht markiert den heute gültigen Zustand oder dessen Fehlen.

#### Scenario: BP-05 Korrektur
- **WHEN** eine frühere Phase mit Änderungsgrund korrigiert wird
- **THEN** bleiben Beginn, Kennungen, nicht editierbare Felder und alle anderen Phasen erhalten. Serverzeit und Grund bleiben als Revision nachvollziehbar. Unverändertes Speichern erzeugt keine Revision.

#### Scenario: BP-06 Konflikte
- **WHEN** ein Startdatum doppelt angelegt wird oder seit dem Laden ein anderer Schreibzugriff erfolgt ist
- **THEN** bleibt der gespeicherte Stand unverändert. Pegel erklärt den Konflikt und lädt erst nach bewusster Auswahl neu.

### Requirement: Privater Zugriff (Q-04)
Die API MUST Lesen und Schreiben auf das berechtigte Betreiberkonto begrenzen.

#### Scenario: BP-07 Autorisierung
- **WHEN** Token fehlen, abgelaufen sind, aus einem anderen Pool oder Client stammen oder zu einem anderen Konto gehören
- **THEN** werden Lesen und Schreiben vor jedem Profilzugriff abgewiesen. Der Browser erhält keine Speicherrechte.

#### Scenario: BP-08 Vertraulichkeit
- **WHEN** ein Profil geladen, gespeichert oder abgewiesen wird und anschließend die Sitzung endet
- **THEN** enthalten Logs, URLs, statische Dateien und persistente Browserdaten keine Profilwerte. Nach Sitzungsende sind Daten und Entwürfe auch über Zurück nicht mehr sichtbar.

#### Scenario: BP-09 Ausfall
- **WHEN** Laden oder Speichern scheitert
- **THEN** wird kein leeres Profil als Ersatz angeboten und kein Erfolg vorgetäuscht. Ein erneuter Versuch ist möglich.
