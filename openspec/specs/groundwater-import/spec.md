# groundwater-import Specification

## Purpose

Der Import führt historische und laufende Grundwasserstände für privat ausgewählte Messstellen nachvollziehbar zusammen.

Status **Umgesetzt**. Die Höhenreferenzen bleiben bis zur Bestätigung getrennt. Die Szenarien verwenden synthetische Daten.

## Requirements

### Requirement: Private Stationsauswahl (F-01, Q-04)

Der Import MUST die Auswahl ausschließlich aus privater Konfiguration lesen und öffentliche Ausgaben frei von identifizierenden Angaben halten.

#### Scenario: GW-01 Auswahl und Fehlerausgabe
- **WHEN** ein Export TEST-A und TEST-B enthält und nur TEST-A über ein GitHub Actions Secret oder lokal privat konfiguriert ist
- **THEN** enthält die Zeitreihe nur TEST-A und öffentliche Logs und Artefakte enthalten auch bei Fehlern weder Auswahl noch Stationsnamen, stationsbezogene URLs oder Messdaten.

#### Scenario: GW-02 Fehlende Auswahl
- **WHEN** die Konfiguration leer ist
- **THEN** endet der Lauf vor dem Abruf mit einem neutralen Konfigurationsfehler.

### Requirement: Historie und laufende Abrufe (F-02, F-03, Q-02, Q-03, Q-08)

Der Import MUST die gesamte verfügbare eHYD-Historie aus manuell bereitgestellten Original-CSV-Dateien übernehmen, OÖ-Exporte automatisch und regelmäßig abrufen und Herkunft, Nutzungsbedingungen, Abdeckung und Lücken dokumentieren.

#### Scenario: GW-12 Manueller Import der Historie
- **WHEN** eine eHYD-Originaldatei für TEST-A privat bereitgestellt und später erneut importiert wird
- **THEN** verarbeitet der Import die Datei lokal ohne Netzwerkzugriff auf eHYD und jede Beobachtung zählt genau einmal.

#### Scenario: GW-13 Unklare Zuordnung
- **WHEN** sich eine Datei anhand der Quelldaten und zugehörigen Stammdaten keiner konfigurierten Messstelle eindeutig zuordnen lässt
- **THEN** bleibt die bestehende Zeitreihe erhalten und der Import meldet einen Zuordnungsfehler ohne Stationsangaben.

#### Scenario: GW-03 Unterschiedliche Zeiträume
- **WHEN** für TEST-A ein eHYD-Monatsmittel für April vorliegt, am 1. Mai die Markierung `Lücke` folgt und der OÖ-Export am 13. Mai beginnt
- **THEN** bleibt der April als ein Monatsmittel erhalten und der 1. bis 12. Mai ist ohne künstliche Tages- oder Stundenwerte als Lücke erkennbar.

#### Scenario: GW-04 Temporärer Ausfall
- **WHEN** ein geplanter Abruf fehlschlägt
- **THEN** bleiben der letzte erfolgreiche Datenstand und sein Alter sichtbar und der Abruf kann ohne Datenverlust im bisherigen Bestand wiederholt werden.

### Requirement: Wiederherstellbares Archiv (F-04, Q-05)

Das System MUST Originalexporte dauerhaft verlustfrei komprimiert in privatem S3 mit Quelle, Abrufzeit, Prüfsumme und Verarbeitungsstand archivieren.

#### Scenario: GW-05 Wiederaufbau
- **WHEN** die Zeitreihen für denselben Stichtag mit derselben Konfiguration aus dem Archiv neu aufgebaut werden
- **THEN** stimmen die entpackten Originale bytegenau und die Zeitreihen einschließlich Status, Lücken und Korrekturen fachlich mit dem Ausgangsbestand überein.

### Requirement: Normalisierung und Revisionen (Q-01, Q-02)

Der Import MUST Quellenkennung, Stationskennung, Messgröße, Höhenbezug, Originaleinheit, Messzeit, Abrufzeit und verfügbaren Quellenstatus erhalten und Zeitpunkte eindeutig normalisieren.

#### Scenario: GW-06 Sommerzeit und Fehlwerte
- **WHEN** der OÖ-Export im Juli um 12 Uhr MEZ den Fehlwert -777 liefert
- **THEN** wird für 11 Uhr UTC eine fehlende Beobachtung erfasst und der Wert aus Mittelwerten ausgeschlossen.

#### Scenario: GW-07 Überlappung und Korrektur
- **WHEN** dieselbe Beobachtung zweimal mit 100,10 m und später korrigiert mit 100,20 m eintrifft
- **THEN** zählt nur die Korrektur einmal, betroffene Mittelwerte werden neu berechnet und die frühere Fassung bleibt nachvollziehbar.

### Requirement: Gleitende Verdichtung (F-04, Q-01, Q-03)

Das System MUST bis einschließlich zwei Jahre Stundenmittel und für ältere Zeiträume ausschließlich Tagesmittel als abgeleitete Messwerte führen. Herkunft, Qualität und Vollständigkeit bleiben erhalten. Gröbere Quelldaten behalten ihre Auflösung.

#### Scenario: GW-08 Stundenmittel
- **WHEN** in einer aktuellen Stunde zwei gleichmäßig verteilte gültige Werte von 100,10 m und 100,30 m vorliegen
- **THEN** beträgt das Stundenmittel 100,20 m.

#### Scenario: GW-09 Altersgrenze
- **WHEN** ein vollständiger Messtag mit zwölf Stundenmitteln zu 100 m und zwölf zu 102 m die Zweijahresgrenze überschreitet
- **THEN** ersetzt nach erfolgreicher Prüfung ein Tagesmittel von 101 m die Stundenwerte in der abgeleiteten Reihe und die Originale bleiben archiviert.

#### Scenario: GW-10 Unvollständige Daten
- **WHEN** eine erwartete Stunde fehlt oder ein ganzer Tag ohne gültige Werte vorliegt
- **THEN** ist der betroffene Tag als unvollständig markiert und ein völlig leerer Tag bleibt ohne Mittelwert.

#### Scenario: GW-10a Eine belegte Stunde
- **WHEN** für einen älteren Tag nur eine gültige Messung von 100,20 m vorliegt
- **THEN** beträgt der Tageswert 100,20 m mit einer Messung, einer von 24 belegten Stunden und der Kennzeichnung unvollständig.

#### Scenario: GW-10b Unterschiedliche Messdichte
- **WHEN** eine Stunde 100 m und 102 m enthält und eine zweite 103 m, während alle übrigen Stunden fehlen
- **THEN** ergeben die Stundenmittel 101 m und 103 m einen unvollständigen Tageswert von 102 m aus drei Messungen in zwei Stunden.

#### Scenario: GW-09a Schaltjahr und Stichtag
- **WHEN** die Verdichtung am 29. Februar 2028 MEZ läuft
- **THEN** werden Tage bis einschließlich 27. Februar 2026 verdichtet und der 28. Februar 2026 bleibt stündlich erhalten.

#### Scenario: GW-09b Tageswechsel im Sommer
- **WHEN** am 1. Juli um 22:59 UTC und 23:00 UTC Messungen vorliegen
- **THEN** gehört die erste zum 1. Juli MEZ und die zweite zum 2. Juli MEZ.

#### Scenario: GW-11 Überlappende Quellen
- **WHEN** ein eHYD-Monatsmittel und OÖ-Einzelwerte denselben Monat betreffen
- **THEN** liefert eHYD das veröffentlichte Monatsmittel und nur OÖ liefert die Grundlage für Stunden- und Tageswerte. Tageslücken bleiben sichtbar.

### Requirement: Build und Auslieferung (Q-04, Q-07)

GitHub Actions MUST die Builds ausführen und statische Dateien ohne zweiten Amplify-Build veröffentlichen. Nur main darf die AWS-Deploymentrollen verwenden.

#### Scenario: GW-14 Getrennte Berechtigungen
- **WHEN** ein Pull Request geprüft wird
- **THEN** laufen die Prüfungen ohne AWS-Rolle und ohne private Stationskonfiguration.

#### Scenario: GW-15 Veröffentlichung
- **WHEN** die Builds auf main erfolgreich sind und die Zielumgebung konfiguriert ist
- **THEN** erfolgt die Veröffentlichung über OIDC und der Workflow meldet einen fehlgeschlagenen Rollout als Fehler.
