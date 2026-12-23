# Design

## Context

Das Java-Backend enthält bereits den S3-Client. Die Zeitregeln der öffentlichen OÖ-Reihe (feste MEZ) passen nicht zu handschriftlichen Ortszeiten. In diesem Worktree fehlt die parallel entwickelte Profilimplementierung.

## Goals / Non-Goals

CSV-Prüfung, Zusammenführung und Ablage funktionieren ohne Profil. Ein späteres Formular kann die Tagesvalidierung wiederverwenden. Keine zweite Eingabemaske, kein eigener Wetterabruf und keine Kopie der Profilberechnung.

## Decisions

### Eingabe

Lokale CLI mit Prüfung, explizitem Import und privater Abfrage. Eine private Laufzeitkonfiguration liefert eine stabile Brunnenkennung unabhängig vom Vorhandensein des Profils. CSV und Zugangsdaten bleiben außerhalb des Projekts. Striktes dreispaltiges UTF-8-Format mit Semikolon, Dezimalkomma oder ganzen Metern, ohne Tausendertrennzeichen. Nur Kopfzeile gilt als leerer Importfehler. Doppelte Tage innerhalb derselben Datei sind mehrdeutig. Daher scheitert die Prüfung vor jedem AWS-Zugriff.

Datum und Uhrzeit streng parsen. Die Zonenregeln müssen genau einen gültigen Offset liefern. Bei einer mehrdeutigen Herbststunde bleibt der Eintrag bis zur Klärung außerhalb des Imports. Kein erfundener Zeitpunkt. Null Meter sind zulässig.

### Tagesreihe

Schlüssel aus privater Kennung und lokalem Datum. Je Tag eine geordnete Liste von Revisionen, die letzte ist aktuell. Jede enthält die ursprünglichen drei Feldtexte, Dezimalwert in m, lokalen Zeitpunkt, Zone, Offset, UTC-Zeitpunkt, Methode Lichtlot, Herkunft und Erfassungszeit in UTC. Gleichheit nach lokaler Uhrzeit und numerischem Abstich verhindert Revisionen durch Formatierung. Fehlende Tage bleiben bestehen. Eine Datumsänderung erzeugt einen anderen Tag. Löschen und Verschieben sind außerhalb des Umfangs.

### AWS

Für einen privaten Brunnen mit maximal einem Wert pro Tag genügt ein zusammenhängendes JSON-Dokument einschließlich Revisionen. Ein eigener verschlüsselter S3-Bucket mit öffentlicher Zugriffssperre, Aufbewahrung bei Stack-Abbau und neutralem festem Objektschlüssel trennt die Reihe vom öffentlichen Archiv. Nur die private Rolle darf lesen und bedingt schreiben. Keine Löschrechte. Kennungswechsel beim Import ablehnen.

Gegenüber Einzelobjekten oder einer DynamoDB-Tabelle ermöglicht ein Dokument die atomare Übernahme beliebig vieler CSV-Zeilen mit einem Schreibvorgang. Neuanlage nur bei Abwesenheit, Änderungen nur mit gelesenem ETag. Bei Konflikt erneut lesen und Änderungen prüfen, kein automatisches Überschreiben. Keine Änderung bedeutet kein Schreiben. Kosten entstehen für Bestand, Abrufe, Änderungen, Transfer und Logs. Bei wachsender Reihe steigen Übertragungsvolumen und Speicherbedarf pro Verarbeitung. Vor Deployment anhand einer synthetischen mehrjährigen Reihe kalkulieren.

### Profilanbindung

Die Abfrage übergibt Kennung, Messtag und Abstich an einen schmalen Adapter. Er wählt den historischen Zustand aus der aktuellen Profilrevision, übernimmt dessen Messpunkt und nutzt die vorhandene Berechnung samt Grenzen und Qualität. Profilrevision und Messbezug im privaten Ergebnis ausweisen. Bei fehlendem Zustand keine Ersatzwerte. Zugriffsfehler getrennt melden. Bei widersprüchlicher Tiefe bleibt der Abstich erhalten und die Auswertung zeigt den Profilhinweis. Keine abgeleiteten Werte in Messrevisionen speichern.

## Risks / Trade-offs

- Veraltete CSV-Dateien können frühere Werte erneut einführen. Vor Import privat die Zahl neuer und korrigierter Tage anzeigen und den Vergleich mit der aktuellen Fassung dokumentieren.
- Die konkrete Profilschnittstelle ist noch offen. Tests verwenden zuerst einen lokalen Ersatz. Der echte Integrationstest bleibt Voraussetzung für den Abschluss.

## Migration Plan

Private Infrastruktur getrennt bereitstellen und mit isolierten synthetischen Daten prüfen. Keine Migration öffentlicher Reihen. Zum Rückbau Schreibrechte entziehen und Bestand erhalten. Korrekturen als neue Revision importieren.

## Open Questions

Keine fachlichen Blocker. Die endgültigen Namen der Profilmethoden werden beim Anschluss mit der parallelen Implementierung abgeglichen.
