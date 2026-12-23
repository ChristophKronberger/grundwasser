# Proposal

## Why

Der Eigentümer möchte handschriftliche Lichtlotmessungen digitalisieren und später ergänzen. Auch bei fehlenden oder nachträglich korrigierten Brunnenmaßen muss der gemessene Abstich nachvollziehbar bleiben.

## What Changes

- Private CSV-Dateien lokal prüfen und als Tagesmessungen in AWS zusammenführen.
- Änderungen an Uhrzeit oder Abstich nachvollziehbar versionieren.
- Wassersäule bei der Abfrage mit der am Messtag gültigen Konfiguration ermitteln.
- Smartphone-Formular, Wetter, Pumpenbetrieb, Diagramme und statistische Vergleiche bleiben außerhalb des Changes.

## Capabilities

### New Capabilities

- `manual-measurements` erfasst private Tagesmessungen und trennt Originalwerte von abgeleiteten Kennzahlen (F-05, Grundlage für F-06, Q-01, Q-02, Q-04, Q-06, Q-07).

### Modified Capabilities

## Impact

Lokales Java-Werkzeug, private AWS-Ablage per CDK, Bedienungsanleitung und Tests. Nur die Auswertung benötigt eine Anbindung an die parallel entwickelte Brunnenkonfiguration. Der öffentliche Datenimport bleibt unverändert.
