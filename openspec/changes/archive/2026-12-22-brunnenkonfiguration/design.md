# Design

## Context

Das Backend verarbeitet öffentliche Zeitreihen in Java. Die CDK-Ressourcen in Amplify trennen bereits Roharchiv und abgeleitete Daten. Für das private Profil fehlt ein eigener Zugriffspfad.

## Goals / Non-Goals

Die Datumszuordnung und alle Berechnungen laufen offline. AWS dient der dauerhaften Ablage. Das Werkzeug speichert keine einzelnen Abstiche und bewertet keine Betriebssicherheit.

## Decisions

### Profil als vollständige Zeitachse

Eine lokale Datei außerhalb des Repositorys enthält Schema-Version, stabile interne ID und eine Liste vollständiger Zustände. Gegenüber einzelnen Änderungsbefehlen lässt sich damit die Historie offline prüfen. Jeder Zustand enthält gültigAb als lokales Kalenderdatum in Europe/Vienna, Grund, Bauart, optional Material, Messpunkt-ID und Beschreibung, Tiefe und optionale Pumpenmaße, konstanten Innendurchmesser, Seehöhe mit Bezug, Höhe über Gelände und Standort als WGS84-Koordinatenpaar. Fehlende optionale Werte oder null bedeuten unbekannt.

Tiefen zählen ab Messpunkt nach unten. Maße sind Dezimalwerte in Metern mit Qualität gemessen oder geschätzt, bei Schätzungen alternativ geordnete Grenzen. Die Prüfung verlangt mindestens eine mögliche Reihenfolge von Pumpenoberkante, Ansaugkante und Sohle. Bei nur teilweise verträglichen Bereichen bleibt ein Unsicherheitshinweis. Gleiche Starttage sind unzulässig. Der Folgezustand beendet den Vorgänger exklusiv. Der Stichtag gehört vollständig zum neuen Zustand, da keine Uhrzeit vorausgesetzt wird.

### Lokales Werkzeug

Getrennte Java-Komponenten für JSON, Prüfung, Rechnung und Ablage erlauben Tests ohne AWS. Prüfung und Berechnung lesen lokal, nur der explizite Import schreibt. Abstich und Datum kommen über private Eingabe. Das Ergebnis nennt Zustand und Messbezug. Für jede Referenztiefe t und Abstich a gilt 100 × (t − a) cm, jeweils für beide Intervallgrenzen. Schneidet die Sohlenspanne den Abstich, gilt die Wassersäule ab null mit Warnhinweis. Bei Widerspruch keine Volumenrechnung. Für Höhe h und Durchmesser d in Metern gilt π × d² × h × 250 Liter. Erst die Anzeige rundet. Schätzungen übertragen sich auf alle abhängigen Ergebnisse.

### Speicherung und Revisionen

Ein separater verschlüsselter, versionierter S3-Bucket mit gesperrtem öffentlichem Zugriff und Aufbewahrung bei Stack-Abbau vermeidet Freigaben an die bestehende Importfunktion. Ganze kleine JSON-Dokumente benötigen keine Abfrageindizes oder zusätzliche Lambda. Gegenüber DynamoDB entfällt die Verwaltung mehrerer Datensätze je Revision. Kosten entstehen vor allem durch Versionen, Zugriffe und Übertragung.

Ein fester neutraler Objektschlüssel für den eigenen Brunnen verhindert identifizierende Pfade. Nur die private Rolle liest und schreibt einschließlich Lesen alter Versionen, ohne Löschrecht. Lokale AWS-Anmeldung bleibt außerhalb von Git und CI. Das Werkzeug vergleicht normalisierte Inhalte einschließlich sortierter Zustände ohne technische Zeitstempel. Gleichheit beendet den Import. Sonst schreibt es den Gesamtstand mit neuer Revisionskennung und UTC-Erfassungszeit bedingt auf den gelesenen ETag, erstmalig nur bei Abwesenheit. Konflikte erfordern erneute Prüfung. Frühere Versionen bleiben abrufbar. Ein geänderter Brunnenbezeichner als interne ID oder versehentlich entfernte Starttage führen zum Abbruch.

## Risks / Trade-offs

- Mehrere Änderungen am selben Tag lassen sich nicht unterscheiden. Die Anleitung dokumentiert die Tagesgrenze.
- Alte Versionen enthalten auch nach einer Korrektur private Angaben. Standort bleibt freiwillig, Protokolle enthalten nur Fehlercodes und Feldnamen.
- Eine veraltete lokale Kopie kann Änderungen überschreiben. Vor dem Import zeigt das Werkzeug privat die betroffenen Zeiträume zur Prüfung.

## Migration Plan

Getrennte Ressourcen per CDK bereitstellen, Zugriffe mit synthetischen Daten prüfen und erst danach privat importieren. Bestehende Zeitreihen bleiben unberührt. Für einen Rückbau Schreibrechte entziehen und den Bucket erhalten. Fachliche Korrekturen aus früheren Versionen als neue Revision einspielen.

## Open Questions

Keine umsetzungsblockierenden Fragen. Eine spätere Messwerterfassung kann bei Bedarf eine feinere zeitliche Auflösung ergänzen.
