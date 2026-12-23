# Proposal

## Why

Bei gleichem Abstich können sich Wassersäule und Pumpenüberdeckung nach einem Umbau ändern. Für spätere Auswertungen braucht der Eigentümer ein privates Brunnenprofil mit den zum Messdatum gültigen Maßen.

## What Changes

- Eine private JSON-Datei lokal prüfen und wiederholbar nach AWS importieren.
- Bauliche Änderungen und rückwirkende Korrekturen getrennt nachvollziehen.
- Für einen übergebenen Abstich Wassersäule, Überdeckungen und optional Volumen samt Unsicherheit berechnen.
- Messreihenimport, Chronik, Weboberfläche, Warnungen und Vergleich mit öffentlichen Daten bleiben Folgearbeiten.

## Capabilities

### New Capabilities

- `well-configuration` verwaltet technische Brunnenprofile und berechnet zeitbezogene Kennzahlen (F-07 teilweise, Grundlage für F-05 und F-06, Q-04 bis Q-07).

### Modified Capabilities

## Impact

Lokales Werkzeug im Java-Backend, eigener privater AWS-Speicher, Infrastrukturtests und Betriebsanleitung. Der öffentliche Grundwasserimport bleibt unverändert.
