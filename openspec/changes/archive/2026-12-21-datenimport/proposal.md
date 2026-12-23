# Proposal

## Why

Ich möchte den Grundwasserstand einer privat ausgewählten Messstelle in Oberösterreich über Jahrzehnte verfolgen. Das kurze Zeitfenster der laufenden Exporte erfordert regelmäßige Abrufe, damit die historische Reihe langfristig weiterwächst.

## What Changes

- Zunächst eine Messstelle privat konfigurieren und die Auswahl später erweitern können (F-01, Q-04).
- Die gesamte verfügbare eHYD-Historie übernehmen und aktuelle OÖ-Daten regelmäßig ergänzen (F-02, F-03).
- Rohdaten dauerhaft komprimiert in privatem S3 archivieren und die Zeitreihen daraus wiederherstellen (F-04, Q-02, Q-05).
- Für die letzten zwei Jahre Stundenmittel und für ältere Zeiträume Tagesmittel bereitstellen, soweit die Quelle diese Auflösung erlaubt. Lücken und Korrekturen bleiben erkennbar (Q-01, Q-03).

## Capabilities

### New Capabilities

- `groundwater-import` umfasst Stationsauswahl, Abruf, Archivierung, Normalisierung und Verdichtung öffentlicher Grundwasserstände.

### Modified Capabilities

## Impact

Betroffen sind die Quellschnittstellen, die lokale Verarbeitung, GitHub Actions Secrets und der geplante AWS-Betrieb. Kosten, lokale Testbarkeit und Nutzungsbedingungen sind vor dem produktiven Einsatz zu prüfen (Q-06 bis Q-08). Die Oberfläche, eigene Messungen und das Brunnenprofil folgen separat.
