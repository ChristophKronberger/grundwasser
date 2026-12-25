# Proposal

## Why

Als Betreiber möchte ich frühere Monatsmittel meiner Vergleichsstationen privat in Pegel übernehmen, damit ich auch die Jahre vor Beginn des stündlichen Archivs mit eigenen Messungen vergleichen kann. Der vorhandene lokale eHYD-Import erreicht die produktive Zeitreihentabelle bisher nicht.

## What Changes

- Ein privater S3-Upload startet eine eigene Lambda für manuell beschaffte eHYD-Monatsmittel. Sie prüft die Stationsauswahl, sichert Originale und erstellt je Upload einen Bericht.
- Wiederholungen und Korrekturen bleiben nachvollziehbar. Eine geschützte Lese-API liefert Monatswerte und Lücken.
- Infrastruktur, native Pakete, Deployment und Betriebsanleitung gehören dazu. Tages- und Stundenarchive werden separat fachlich geprüft. Diagramm, Prognose, Upload-Oberfläche und automatischer eHYD-Abruf bleiben außen vor.

## Capabilities

### New Capabilities

- `station-history` – private Übernahme und Abfrage historischer Stationsreihen in AWS.

### Modified Capabilities

Keine. GW-12 und GW-11 gelten weiterhin für den lokalen Import und die Trennung der Auflösungen. GET /stations bleibt unverändert.

## Impact

F-01, F-03, F-04 und F-08 sowie Q-01 bis Q-08. Betroffen sind backend/core, backend/lambda, S3, SSM, DynamoDB, die private API, Infrastrukturcode, GitHub Actions und Betriebsdokumentation. Keine Migration der laufenden Stundenwerte.
