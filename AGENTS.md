# Projektkontext und Arbeitsweise

## Ziel des Projekts

Grundwasser Monitoring ist ein regionales Monitoring- und Lernprojekt für Oberösterreich. Es verbindet öffentliche Grundwasserdaten, historische Zeitreihen, eigene manuelle Messungen, ein langfristiges Archiv und die private Dokumentation eines eigenen Brunnens.

Die Anwendung soll möglichst kostengünstig auf AWS betrieben werden. Serverless Data Fetching ist ein ausdrückliches Lernziel. Quarkus Native ist eine Option für AWS Lambda. Frontend, Persistenz und die endgültige Architektur sind noch offen.

Projektgrundlagen:

- [README.md](README.md)
- [Anforderungen](docs/requirements.md)
- [Architektur](docs/architecture.md)
- [Datenquellen](docs/data-sources.md)

## Spec-Driven Development

OpenSpec ist maßgeblich. Den aktuellen Stand unter `openspec/specs/` prüfen. Änderungen mit `$openspec-propose` vorbereiten, mit `$openspec-apply-change` umsetzen und mit `$openspec-verify-change` prüfen. Vor der Archivierung mit `$openspec-archive-change` auch `openspec validate --all --strict` ausführen. Beim Archivieren Verweise aktualisieren.

1. Vor einer funktionalen Änderung die passende Spezifikation unter `openspec/changes/<name>/specs/<capability>/spec.md` suchen und aktualisieren oder anlegen. Als Beispiel dient [001 – Grundwasserimport](openspec/changes/import-groundwater-data/specs/groundwater-import/spec.md).
2. Im Entwurf Nutzerziel, Bezug zu den Anforderungs-IDs, Umfang, prüfbare Akzeptanzkriterien mit stabilen IDs und offene Fragen festhalten. Für Beispiele synthetische Daten verwenden.
3. Sobald die für die Umsetzung relevanten Fragen geklärt sind, den Status auf **Bereit** setzen. Umsetzungsschritte und Prüfungen aus den Kriterien ableiten. Technische Entscheidungen in der Architekturdokumentation begründen.
4. Bei Verhaltensänderungen zuerst die Spezifikation anpassen. Für jedes Kriterium einen automatisierten Test oder einen reproduzierbaren manuellen Nachweis dokumentieren.
5. Erst nach erfolgreicher Prüfung aller Kriterien den Status **Umgesetzt** vergeben. Offene Punkte und fehlende Nachweise sichtbar halten.

## Entwicklung

- Bestehende Dateien und Änderungen respektieren. Vor der Bearbeitung den Git-Stand und die vorhandene Projektstruktur prüfen.
- In kleinen, nachvollziehbaren Schritten arbeiten. Technische Entscheidungen anhand der tatsächlichen Daten, Anforderungen, Kosten und des Lernziels treffen und in der Architekturdokumentation festhalten.
- Datenabruf, Parsen, Normalisierung und Speicherung möglichst unabhängig voneinander und lokal testbar entwickeln.
- Datenquellen, Schnittstellen und deren Lizenzen anhand offizieller Dokumentation und tatsächlicher Beispielexporte überprüfen. Annahmen als solche kennzeichnen.
- Für Importlogik insbesondere wiederholte Abrufe, überlappende Zeitfenster, nachträglich korrigierte Werte, fehlende Werte, Zeitumrechnung und unterschiedliche Einheiten berücksichtigen.
- Relevante Tests und Prüfungen ausführen. Dokumentation mit der implementierten Funktionalität aktuell halten.
- AWS-Ressourcen sparsam wählen, Kosten einschließlich Speicher, Datenübertragung und Protokollierung berücksichtigen und benötigte Ressourcen reproduzierbar beschreiben.

## Öffentlicher Quellcode und private Daten

Das GitHub-Repository ist öffentlich. Diese Vorgaben gelten für Quellcode, Git-Historie, Konfiguration, Dokumentation, Testdaten, Protokolle und veröffentlichte Artefakte:

- Keine privaten Brunnenkoordinaten, Adressen, Grundstückskennungen, personenbezogenen Daten, eigenen realen Messreihen oder identifizierenden Dokumente und Bilder einchecken.
- Keine Passwörter, Token, AWS-Zugangsschlüssel oder sonstigen Geheimnisse veröffentlichen. Laufzeitkonfiguration und Zugangsdaten außerhalb des Repositorys verwalten. In Vorlagen Platzhalter verwenden.
- Private Daten und die Konfiguration der eigenen Messstelle in einem zugriffsgeschützten Speicher halten. Beispielwerte synthetisch erzeugen. Bei späterer GIS- oder Fotoverarbeitung auch Metadaten berücksichtigen.
- OGD-Daten nur im Rahmen der jeweiligen Lizenz weiterverwenden und ihre Herkunft nachvollziehbar angeben.
- Vor der Veröffentlichung neue Dateien und den Diff auf private Daten und Geheimnisse prüfen.

## Fachliche Datenregeln

- Messstellen über die Kennung und Herkunft identifizieren.
- Messzeitpunkt, Abrufzeitpunkt, Originaleinheit, Messgrößenbezug und Quellenstatus erhalten.
- Zeitstempel anhand der jeweiligen Quellendokumentation interpretieren und für Zeitvergleiche eindeutig normalisieren.
- Rohdaten nachvollziehbar archivieren. Datenlücken und vorläufige oder korrigierte Werte kenntlich machen.
- Eigene Messungen mit fachlich geeigneten Vergleichsstellen abgleichen. Messbezug, Höhenreferenz, Zeit und lokale Einflüsse vor der Interpretation berücksichtigen.
