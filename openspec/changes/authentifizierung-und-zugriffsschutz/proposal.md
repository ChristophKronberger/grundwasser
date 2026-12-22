# Proposal

## Why

Pegel soll am Handy nach persönlicher Anmeldung wie bisher nutzbar bleiben. Das bereitet F-05 und F-07 unter Beachtung von Q-04 und Q-07 vor.

## What Changes

- Alle fünf Seiten bleiben erhalten. Beim ersten Besuch erscheint die Anmeldung.
- Ein administrativ angelegtes Konto, Passwortwechsel, Wiederherstellung und Abmeldung.
- Die Oberfläche zeigt weiterhin ausschließlich synthetische Daten. Private APIs, Freigaben und Messwerterfassung folgen separat.

## Capabilities

### New Capabilities

- `pegel-auth` verwaltet Anmeldung und Sitzung mit Cognito.

### Modified Capabilities

- `pegel-frontend` zeigt die bisherigen Seiten nach Anmeldung und erlaubt Authentifizierungsanfragen.

## Impact

SvelteKit-Layout, Browserprüfungen, AWS-Infrastruktur und Frontend-Pipeline ändern sich. Import und Brunnenspeicher bleiben unverändert.
