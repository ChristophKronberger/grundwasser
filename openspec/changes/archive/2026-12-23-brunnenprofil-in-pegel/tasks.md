# Tasks

## 1. Profil und Speicherung

- [x] 1.1 Lokale Well-Klassen und Tests mit origin/main abgleichen und benötigte Dateien isolieren.
- [x] 1.2 Synthetische Testprofile für zwei Phasen mit optionalen Feldern bereitstellen.
- [x] 1.3 Leseformat für editierbare Felder ohne Standort und Höhenangaben definieren.
- [x] 1.4 Aktuelle Phase mit WellTimeline und injizierbarer Uhr bestimmen (BP-04).
- [x] 1.5 Erstanlage mit stabilen Kennungen und unbekannten optionalen Maßen implementieren (BP-01).
- [x] 1.6 Neue Phase unter Beibehaltung der bisherigen Phasen einfügen (BP-04).
- [x] 1.7 Korrektur anhand des unveränderlichen Startdatums auf erlaubte Felder begrenzen (BP-05).
- [x] 1.8 WellImporter um eine Variante mit explizitem Lesestand ergänzen und CLI-Tests ausführen.
- [x] 1.9 Tests für frühere Schätzung, Stichtag, Korrektur, unveränderte Revision und erhaltene Zusatzfelder schreiben (BP-04/05).
- [x] 1.10 Tests für doppeltes Datum, veraltete Leser und konkurrierende Erstanlage ergänzen (BP-06).

## 2. Private API

- [x] 2.1 Eigenen Lambda-Einstieg für Profilanfragen vom öffentlichen Import trennen.
- [x] 2.2 Betreiberkennung und Tokenart vor dem Speicherzugriff prüfen (BP-07).
- [x] 2.3 GET /well mit ETag, no-store und eindeutiger Unterscheidung zwischen fehlendem Profil und Lesefehler implementieren.
- [x] 2.4 PUT /well mit Pflichtvorbedingung und Prüfung des Lesestands implementieren.
- [x] 2.5 Feldfehler und Konflikte in wertfreie Fehlercodes übersetzen (BP-03/06/09).
- [x] 2.6 Handler mit fremdem Konto, fehlender Konfiguration und ungültiger Tokenart testen (BP-07).
- [x] 2.7 Fehlerantworten und Logs mit synthetischen Markierungen auf Datenabfluss prüfen (BP-08).

## 3. Infrastruktur

- [x] 3.1 Vorhandenen Bucket, Versionierung und Rollen prüfen und Speicherressource eindeutig zuordnen.
- [x] 3.2 Lambda mit minimalen Rechten für das Profilobjekt und begrenzter Logaufbewahrung definieren.
- [x] 3.3 HTTP-API mit JWT-Prüfung für beide Routen und eingeschränktem CORS einschließlich ETag definieren.
- [x] 3.4 Infrastrukturtests für geschützte Routen und Trennung vom Importer ergänzen.
- [x] 3.5 Eigenen CI-Schritt für den Profilcode einrichten und unbeabsichtigte Importer-Deployments ausschließen.
- [x] 3.6 Öffentliche API-Adresse im Frontend-Workflow verdrahten und Betreiberkennung außerhalb des Builds halten.

## 4. Pegel

- [x] 4.1 Zugang „Mein Brunnen“ in Einstellungen und Kennzeichnung des privaten Bereichs ergänzen (FE-01).
- [x] 4.2 API-Client mit Amplify-Zugriffstoken, ETag und Fehlerzuordnung schreiben.
- [x] 4.3 Laden, leeres Profil und Ausfall als getrennte Zustände darstellen (BP-01/09).
- [x] 4.4 Formular für Bauart, Material, Messpunktbeschreibung, Datum und Grund erstellen.
- [x] 4.5 Gemeinsames Maßfeld für Dezimalkomma, Genauigkeit, Bereich und unbekannten Wert testen (BP-02).
- [x] 4.6 Tiefe und optionale Pumpen-, Saugstellen- und Durchmesserfelder einbinden.
- [x] 4.7 Erstanlage speichern und Feldfehler ohne Verlust des Entwurfs anzeigen (BP-03).
- [x] 4.8 Historie und aktuell gültige Phase darstellen (BP-04).
- [x] 4.9 Hinzufügen einer Bauphase mit neuem Datum ermöglichen.
- [x] 4.10 Korrektur einer einzelnen Phase mit festem Beginn ermöglichen.
- [x] 4.11 Konfliktansicht mit explizitem Neuladen und Wiederholung bei Ausfällen ergänzen (BP-06/09).
- [x] 4.12 Bei Sitzungsende Formular und Profil verwerfen und späte Antworten ignorieren (BP-08).

## 5. Abnahme

- [x] 5.1 Mobile und Desktop-Browsertests für Erstanlage, Nachtrag und Korrektur schreiben (BP-01 bis BP-05).
- [x] 5.2 Konflikte, Netzfehler, Logout und Zurücknavigation im Browser testen (BP-06/08/09).
- [x] 5.3 Demo-Trennung, erlaubte Netzwerkziele und statische Artefakte prüfen (FE-01/02).
- [x] 5.4 Architektur, Kosten, Konfiguration und Rücknahme dokumentieren.
- [x] 5.5 API in isolierter Testumgebung mit synthetischem Profil sowie fehlenden, abgelaufenen und fremden Tokens prüfen (BP-07).
- [x] 5.6 Backend- und Frontend-Tests, Build und Datenschutzprüfung des Diffs ausführen.
- [x] 5.7 Infrastruktur bereitstellen, API und danach Pegel über CI ausrollen und anonymen Zugriff ohne Profiländerung prüfen.
- [x] 5.8 Nachweise dokumentieren, OpenSpec strikt validieren und erst bei vollständiger Abnahme auf Umgesetzt setzen.
