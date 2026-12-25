# Proposal
## Why
Die Messstellenseite soll die tatsächlich importierten Wasserstände der konfigurierten OÖ-Stationen zeigen.
## What Changes
Geschützter Lesezugriff und mobile Stationskarten mit Zeitpunkt, Einheit, Quelle und Datenlücken. Die Analyse bleibt Demo.
## Capabilities
### New Capabilities
- `pegel-stations` für die geschützte Auswahl und letzte Stundenwerte.
### Modified Capabilities
- `pegel-frontend` trennt Stationsdaten und Demo.
## Impact
Eigene Lambda, vorhandene HTTP-API, DynamoDB, SSM, Frontend, CI und Infrastruktur. Keine neuen Datenspeicher.
