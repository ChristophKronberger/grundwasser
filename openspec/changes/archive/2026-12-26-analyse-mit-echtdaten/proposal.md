# Proposal

## Why

Als Betreiber möchte ich in der Analyse sehen, wie sich die nutzbare Wassersäule meines Brunnens und die öffentlichen Grundwasserstände im selben Zeitraum entwickeln. Das fest hinterlegte Datum 10.03.2032 und alle übrigen Beispieldaten sollen aus der ausgelieferten App verschwinden.

## What Changes

- Manuelle Einzelmessungen in cm über der Saugstelle und öffentliche Stationsverläufe auf gemeinsamer Zeitachse mit getrennten Skalen darstellen.
- Laufende OÖ-Daten aus dem Archiv und importierte eHYD-Monatsmittel getrennt lesen. Die Ansicht funktioniert bereits vor dem ersten CSV-Import.
- Echte Zeitbereiche, Lücken, Teilfehler und leere Reihen anzeigen. Demo-Code und veraltete Hinweise entfernen.

## Capabilities

### New Capabilities

- `pegel-analysis` – geschützte Zeitreihenabfrage und interaktiver Vergleich mit nachvollziehbarer Herkunft.

### Modified Capabilities

- `pegel-frontend` – Kennzeichnung und Verlauf auf Echtdaten umstellen.
- `pegel-stations` – Demo-Vorgabe in MS-04 nach Übernahme von messstellen-in-pegel entfernen.

## Impact

F-06, F-08, Q-01 bis Q-04 und Q-06 bis Q-08. SvelteKit, Stations-Lambda, API Gateway, lesende DynamoDB-Rechte, Tests und Dokumentation. Keine neuen Speicher, Schreibzugriffe, automatische Prognosen oder Höhenumrechnungen.
