# Proposal

## Why

Mit Pegel möchte der Nutzer am Handy schnell die letzte Wassersäule ablesen und am Desktop den Verlauf untersuchen. Eine navigierbare Demo erlaubt die Prüfung beider Ansichten vor Anschluss privater Daten.

## What Changes

- Deutsche, responsive Oberfläche mit fünf Bereichen und automatischem Hell- und Dunkelmodus.
- Brunnenübersicht mit Querschnitt, Kennzahlen und Verlauf sowie schreibgeschützte Beispielansichten.
- Statischer Build für die bestehende Auslieferung. Alle Werte sind sichtbar als synthetisch markiert.
- Anmeldung, echte Daten, Erfassung, Prognosen, Vergleichsanalysen und PWA folgen separat.

## Capabilities

### New Capabilities

- `pegel-frontend` zeigt synthetische Brunnen- und Stationsdaten auf Handy und Desktop (F-08 als Vorschau, Q-04, Q-07).

### Modified Capabilities

## Impact

Neues Teilprojekt unter `frontend/`, lokale Tests und Dokumentation. Keine neuen AWS-Ressourcen, Änderungen am Import oder Abhängigkeiten von der laufenden Messwerterfassung.
