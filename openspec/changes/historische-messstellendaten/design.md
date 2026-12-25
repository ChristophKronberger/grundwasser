# Design

Status **Umgesetzt** für HM-01 bis HM-09.

## Context

Der lokale Import liest manuell bezogene eHYD-Originale über Sources.parse. SeriesView führt MONTH getrennt von HOUR und DAY. ScheduledImport schreibt den OÖ-Stand nach DynamoDB. StationsHandler liefert aktuell je Station höchstens einen jüngsten Stundenwert. Quellenprüfung und Nutzungsgrenzen stehen in docs/data-sources.md.

## Goals / Non-Goals

Ein Upload soll die gesamte angebotene Monatsreihe unabhängig vom Alter übernehmen. Alle Daten und Ableitungen bleiben privat. Das Lesefenster begrenzt nur die Antwortgröße. Es gibt keine automatische eHYD-Abfrage, Interpolation, Höhenumrechnung, Jahresextreme oder Änderung der Stationskarten.

## Decisions

1. **Eingang.** Eigener versionierter, verschlüsselter und gegen öffentlichen Zugriff gesperrter S3-Bucket mit Retain vereinfacht IAM und Ereignisfilter. Upload unter incoming/<zufalls-id>.csv mit Objektmetadatum retrieved-at als ISO-8601-Zeitpunkt samt Offset. Maßgeblich ist der tatsächliche Downloadzeitpunkt. Keine Ableitung aus dem Uploadzeitpunkt. Ein dokumentiertes Upload-Beispiel setzt die Metadaten.
2. **Verarbeitung.** ObjectCreated für incoming/ und .csv startet den separaten Quarkus-Handler historical-import. Schlüssel einmal dekodieren, Version gezielt lesen und alle Records behandeln. AWS-Clients zur Laufzeit erstellen. Stationsauswahl über den vorhandenen SSM-Parameter. Im Core erst die gesamte Datei prüfen, inklusive Monatsgrenzen, eindeutiger Monate, Einheit und Typ. Sources und Stations wiederverwenden. Abschlussmarke nur bei letzter Lücke als exklusive Grenze interpretieren. Sonst endet der letzte Wert mit dem Folgemonat. Fehlende Monate nicht auffüllen.
3. **Archiv und Bericht.** Vor DynamoDB Originalbytes unter archive/ehyd/<sha256> und je Eingangsversion ein privates Herkunftsmanifest mit Abrufzeit, Quelltyp, Eingangsreferenz und Prüfsumme ablegen. Objektversionen über eine neutrale ID aus Bucket, Schlüssel und Version referenzieren. Berichte unter reports/<id>.json mit Status, Zählern und HM-03-Feldern. Gleiches Ereignis nach Erfolg überspringen, erneuter Upload erhält eigenen Bericht. Bei Validierungsfehler REJECTED berichten. Technische Fehler ohne Rohdaten weiterwerfen, begrenzt wiederholen und nach Erschöpfung an eine private Fehlerwarteschlange senden. Wiederanlauf anhand der Eingangsversion dokumentieren.
4. **Schreibregeln.** Bestehende Tabelle mit series=<Kennung>#MONTH und time als lokaler Monatsbeginn gemäß bestehendem Schlüsselformat verwenden. Quelle, Einheit, Quellenstatus, Abrufzeit, Archivbezug und SOURCE mit numerischem Wert oder GAP ohne Wert speichern. Pro Monat bedingt schreiben. Neuere Abrufzeit in UTC gewinnt, bei gleichem Zeitpunkt und gleicher Prüfsumme gilt der Eintrag als wiederholt. Bei abweichendem Inhalt mit identischer Abrufzeit den Konflikt melden und vorhandenen Stand bewahren. Keine implizite Löschung ausgelassener Monate. Eine neuere explizite interne Lücke ersetzt einen älteren Wert. Keine Schreibrechte auf andere Partitionen.
5. **Lesen.** StationsHandler um eine eigene GET-Route mit gleichem JWT-Authorizer, Betreiberprüfung und no-store erweitern. Nur from und to im Format YYYY-MM akzeptieren. Fenster von maximal 120 Monaten erlauben den Vergleich ab 2020 in einer Anfrage. Pro ausgewählter Station eine paginierte Query auf #MONTH mit Zeitgrenzen. Ergebnis je Station mit Monatsliste und Abdeckung. SOURCE, GAP und fehlender Datensatz bleiben unterscheidbar. Bei fehlender Beobachtung keine fiktiven Quellmetadaten ergänzen. IAM nur um Query auf Monatsreihen erweitern.
6. **Auslieferung.** Infrastruktur für den Import mit Referenzen auf bestehende Tabelle und Auswahlparameter bereitstellen. API über den bestehenden privaten Stack ergänzen. Eigener nativer Build und eingeschränkte OIDC-Rolle für den Historienimport. Bestehende Stationspipeline für den Leser verwenden. Erst Pakete, dann Infrastruktur, dann automatische Codeupdates freischalten. Bei Rücknahme Trigger deaktivieren und vorheriges Paket wiederherstellen. Daten behalten.

## Risks / Trade-offs

- Ein Abbruch kann einzelne neue Monate bereits sichtbar machen. Der Bericht bestätigt erst die vollständige Verarbeitung. Bedingte Schreibvorgänge erlauben Wiederaufnahme ohne dateiweite Transaktion.
- Bei 600 Monaten fallen im ersten Lauf bis zu 600 Monatsschreibvorgänge plus S3- und SSM-Zugriffe an. Wiederholungen und Versionen verursachen Zusatzkosten. Laufzeit mit langer synthetischer Reihe prüfen und vor Rollout Kosten einschließlich Logs, Fehlerwarteschlange und Speicher dokumentieren.
- Die zeitliche Abdeckung seit 2020 hängt von der Station ab. Parallel beim Hydrographischen Dienst OÖ Verfügbarkeit, Höhenbezug, Zeitbasis, Qualitätsstatus und Nutzungsrechte für Tages- und Stundenwerte prüfen. Anfrage nur vorbereiten. Eine neue Quelle erfordert ein eigenes Format und eigene Akzeptanzkriterien.

## Open Questions

Keine blockierenden Fragen. Die Verfügbarkeit feinerer historischer Reihen bleibt offen und ist keine Voraussetzung für die Monatsreihe.
