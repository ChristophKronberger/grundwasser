# Tasks

## Arbeitsweise für einzelne Durchläufe

Eine freie Aufgabe auswählen. Nur deren Vorgänger in Klammern müssen fertig sein. „frei“ benötigt keine Vorarbeit. „extern“ benennt einen noch zu prüfenden Vorgänger. Bei fehlender Schnittstelle andere freie Aufgaben bearbeiten, keine Ersatzspeicher bauen. Vorgeschlagene neue Dateinamen dürfen an vorhandene Module angepasst werden. Bei jedem Schritt den genannten Nachweis ausführen, erst danach abhaken. Bei Übergabe Nummer, geänderte Dateien, Testergebnis und nächste freie Nummer nennen.

- J = backend/src/main/java/at/grundwasser, Tests im entsprechenden test-Paket. In backend mit mvn -Dtest=KlassennameTest test prüfen.
- F = frontend/src/lib, R = frontend/src/routes. Unit-Tests neben dem Modul. In frontend mit Node 22 und npm test -- Dateiname prüfen. Für Komponenten npm run check und gezielten Browserfall in tests/measurements.spec.ts ausführen. Browser-Build und simulierte Anmeldung wie in frontend/README.md und tests/auth.ts. Keine echten Zugangsdaten.
- Die Beispiele MP-01 bis MP-11 stehen in specs/pegel-measurements/spec.md, FE in specs/pegel-frontend/spec.md. Format und Zeitgrenzen stehen in design.md. Tests gehören zum jeweiligen Schritt.

## 1. Berechnung ohne AWS

- [x] 1.1 (frei) J/UsableWater.java anlegen. Aus WellMeasure in cm negative Einzelwerte auf 0 begrenzen. UsableWaterTest prüft 60, 0 und −15 → 60, 0 und 0 (MP-06).
- [x] 1.2 (1.1) Beide Intervallgrenzen separat begrenzen. Test für geschätzt −10 bis 20 → geschätzt 0 bis 20 und vollständig negatives Intervall (MP-07).
- [x] 1.3 (1.1) Fehlende Saugstelle als unbekannt weitergeben. Test unterscheidet unbekannt von gemessenen 0 cm (MP-08).
- [x] 1.4 (1.2, 1.3) J/MeasurementView.java an WellTimeline und WellCalculator anschließen. Test mit identischem Abstich vor und am Umbautag aus MP-07.
- [x] 1.5 (1.4) Fehlende Phase, fehlende Saugstelle und Widerspruch getrennt abbilden. Test prüft erhaltenen Abstich und bekannte Gesamtwassersäule bei fehlender Saugstelle (MP-02/08).
- [x] 1.6 (1.4) Differenz zur unmittelbaren Vormessung bilden. Test 48 → 60 ergibt +12 cm, Einzelwert geschätzt ergibt geschätzte Differenz (FE-06).
- [x] 1.7 (1.5, 1.6) Vergleich bei anderem Bezug, anderer Saugstellenposition, Bereich oder fehlendem Wert unterdrücken. Vier Testfälle ohne Zahl (FE-07).

## 2. Browserlogik ohne Backend

- [x] 2.1 (frei) F/measurements/types.ts mit Zeile, Maß und Schreibauftrag laut Design anlegen. In einer Testfixture Einzelwert, Intervall und null typisieren. npm run check.
- [x] 2.2 (frei) F/measurements/dates.ts für Wiener Datum und Uhrzeit mit übergebener Uhr schreiben. Test um Mitternacht im Sommer und Winter unabhängig von der Gerätezone (MP-01).
- [x] 2.3 (2.2) Altersanzeige ergänzen. Tests für heute, gestern, zehn Tage und einen Tag über einen Sommerzeitwechsel (FE-06).
- [x] 2.4 (2.1) F/measurements/range.ts für 7 und 30 Kalendertage erstellen. Test prüft jeweils ersten eingeschlossenen und vorherigen ausgeschlossenen Tag (FE-08).
- [x] 2.5 (2.4) 1 Jahr und Gesamt ergänzen. Tests für 29. Februar, leere Liste und jüngsten Tag ohne Nutzwert (FE-08).
- [x] 2.6 (2.1) F/measurements/format.ts für cm-Werte erstellen. Tests für 0 cm, unbekannt, geschätzten Einzelwert und geschätzte Spanne (FE-07).
- [x] 2.7 (2.1) F/measurements/input.ts für Dezimaltext schreiben. Tests akzeptieren 6,25 und 6.25, weisen leere, negative und gemischte Angaben ab (MP-01/03).

## 3. Gemeinsamer Messbestand

- [x] 3.1 (extern manuelle-messungen) In verification.md konkrete Klassen und Methoden für Wiener Zeit, Tagesrevision und bedingtes Speichern festhalten. Bestehende CSV-Tests unverändert ausführen.
- [x] 3.2 (3.1, 1.7) J/MeasurementService.java liest aktuelle Tagesfassungen mit einem Profilstand. Test schließt alte Revision aus und sortiert zwei Tage absteigend (MP-02).
- [x] 3.3 (3.2) Test mit geänderter historischer Phase und erneuter Abfrage ergänzen. Zahlen ändern sich, Messrevision bleibt gleich (MP-07).
- [x] 3.4 (3.1) Anlegen im Service auf die CSV-Tageslogik abbilden. Test für Erstwert und früheren Nachtrag ohne Profil, beide Tage bleiben abrufbar (MP-02).
- [x] 3.5 (3.4) Eingabe in Wiener Ortszeit validieren. Tests für Dezimalkomma, negativen Abstich und beide Zeitumstellungen ohne fehlerhaften Schreibzugriff (MP-03).
- [x] 3.6 (3.4) Doppelte Anlage und Korrektur eines fehlenden Tages ablehnen. Tests bestätigen unveränderten Bestand (MP-04).
- [x] 3.7 (3.6) Korrektur auf gewähltem Tag implementieren. Test ändert Uhrzeit und Abstich nacheinander, prüft Vorgänger und identische Wiederholung (MP-04).
- [x] 3.8 (3.7) Geladene Version bis zum bedingten Schreiben durchreichen. Tests simulieren CSV-Änderung und zwei parallele Erstanlagen. Kein verlorener Wert (MP-05).

## 4. API und Rechte

- [x] 4.1 (extern brunnenprofil-in-pegel) In verification.md vorhandenen API-Stack, Autorisierungsfunktion und CI-Einstieg benennen. Bestehende Profilzugriffstests ausführen.
- [x] 4.2 (4.1) J/MeasurementHandler.java mit Betreiberprüfung vor Speicherzugriff ergänzen. Test mit falschem Konto und falscher Tokenart zählt null Speicheraufrufe (MP-09).
- [x] 4.3 (4.2, 3.2, 2.1) GET /measurements auf den Lesevertrag abbilden. Handler-Test prüft rows, ETag, no-store und fehlende Standortfelder (FE-02).
- [x] 4.4 (4.3) Test und Behandlung für bestätigten Leerstand gegenüber Speicherfehler ergänzen. Nur Leerstand liefert 200 mit leerer Liste (MP-11).
- [x] 4.5 (4.2, 3.5, 3.8) PUT /measurements anlegen. Tests für If-None-Match, If-Match, fehlende Bedingung 428 und veraltete Bedingung 412 (MP-05).
- [x] 4.6 (4.5) Handler-Fehler auf 409 und 422 mit Feldcodes abbilden. Test schließt Originalwerte in Antwortfehlern und Logs aus (MP-03/04/10).
- [x] 4.7 (4.1) Messfunktion und Rolle im API-Stack definieren. Infrastrukturtest erlaubt nur benötigte Messzugriffe und Profil-Lesen, kein Profilschreiben oder Löschen (MP-09).
- [x] 4.8 (4.3, 4.5, 4.7) Beide Routen mit Autorisierung und CORS für ETag und Vorbedingungen verbinden. Infrastrukturtest prüft GET und PUT (MP-09).
- [x] 4.9 (4.8) Bestehenden Deployment-Workflow um den Messhandler ergänzen. Paketinhalt und Pfadfilter prüfen. Öffentlicher Importer bleibt unverändert.

## 5. Sitzung und Abruf

- [x] 5.1 (2.1) frontend/tests/measurements.ts mit synthetischen GET- und PUT-Antworten nach Design erstellen. Mock ignoriert keine unbekannten Routen. Typprüfung ausführen.
- [x] 5.2 (2.1, 4.1) F/measurements/api.ts für GET mit vorhandenem Auth-Client schreiben. Test prüft Access-Token, ETag und fehlende Messwerte in der URL (MP-09/10).
- [x] 5.3 (5.2) PUT mit Modus und Versionsbedingung ergänzen. Client-Test unterscheidet Erstbestand, vorhandenen Bestand und 412 (MP-05).
- [x] 5.4 (5.2) F/measurements/store.ts mit Laden, leer, bereit und Fehler erstellen. Test unterscheidet leere Antwort und Netzfehler (MP-11).
- [x] 5.5 (5.4) Sitzungsende mit F/session.ts verbinden. Test löst verspätete Antwort nach Logout auf und prüft leeren Zustand (MP-10).
- [x] 5.6 (5.3, 5.4) Nach erfolgreichem PUT erneut lesen. Test simuliert 204 und danach GET-Fehler. Erneut laden sendet keinen zweiten PUT (MP-11).

## 6. Messungen am Handy

- [x] 6.1 (5.1, 5.4, 2.6) R/messungen/+page.svelte von demo.ts lösen. Browserfall prüft zwei Tage absteigend mit Abstich und beiden Wassersäulen (FE-10).
- [x] 6.2 (6.1) Leere Liste, Ladefehler und Wiederholen darstellen. Browserfall prüft fehlenden Demo-Ersatz (MP-11).
- [x] 6.3 (6.1, 2.2) F/components/MeasurementForm.svelte in Messungen öffnen. Browserfall prüft vorbelegte Zeit und editierbares Datum bei „+ Messung“ (MP-01).
- [x] 6.4 (6.3, 2.7, 5.6) Abstich speichern. Browserfall sendet 6,25 und zeigt danach den nachgetragenen Tag in der Liste (MP-02).
- [x] 6.5 (6.4) Feldfehler neben Eingabe anzeigen. Browserfall für 422 erhält Datum, Uhrzeit und Abstich (MP-03).
- [x] 6.6 (6.4) „Korrigieren“ je Zeile mit festem Datum ergänzen. Browserfall prüft Modus correct und aktualisierten Tageswert (MP-04).
- [x] 6.7 (6.6) 409 und 412 getrennt erklären. Browserfall prüft bewusste Auswahl vor Korrektur oder Neuladen und unveränderten Entwurf (MP-04/05).
- [x] 6.8 (6.4, 5.5) Bei Logout Formular verwerfen. Browserfall prüft Zurücknavigation und leeren Entwurf nach erneuter Anmeldung (MP-10).

## 7. Übersicht und Punktdiagramm

- [x] 7.1 (5.1, 5.4, 2.3, 2.6) R/+page.svelte und F/components/WellSummary.svelte auf letzte manuelle Messung umstellen. Browserfall FE-06 prüft 60 cm, +12 cm, Datum, Uhrzeit und Alter.
- [x] 7.2 (7.1) Leerstand und Ausfall auf der Übersicht behandeln. Browserfall zeigt bei jüngstem unbekanntem Nutzwert keinen älteren Ersatzwert (MP-08/11).
- [x] 7.3 (7.1, 6.4) „+ Messung“ auf der Übersicht öffnet dasselbe Formular. Browserfall prüft aktualisierte Kennzahl nach Rückkehr und unveränderte Kennzahl bei Nachtrag (MP-01/02).
- [x] 7.4 (7.1) F/components/Well.svelte auf die damaligen Maße umstellen. Komponententest prüft unbekannte Pumpenlage und getrennte Gesamtwassersäule (FE-07).
- [x] 7.5 (7.1, 2.5) Filter 7 Tage, 30 Tage, 1 Jahr und Gesamt einbauen. Browserfall prüft 30 Tage als Startwert und stabile Hauptkennzahl (FE-08).
- [x] 7.6 (7.5) F/components/MeasurementPoints.svelte mit zeitproportionalen Einzelpunkten einhängen. Browserfall prüft keine Verbindungslinie, sichtbare Null und ausgelassene unbekannte Werte (MP-06/08).
- [x] 7.7 (7.6) Geschätzte Spannen und Einzelwerte kennzeichnen. Browserfall zeigt 0 bis 20 cm ohne erfundenen Mittelwert (MP-07).
- [x] 7.8 (7.7) Punktdetails per Touch und Tastatur zugänglich machen. Browserfall vergleicht ausgewählten Wert samt Einheit und Zeitpunkt mit Liste (FE-09).
- [x] 7.9 (7.1, 6.1, 4.1) R/+layout.svelte und Link zur Analyse überprüfen. Browserfall prüft Demo-Hinweis nur in Beispielansichten und getrennte Datenquellen auf fünf Routen (FE-01/02).
- [x] 7.10 (7.3, 7.4, 7.8, 7.9) frontend/tests/pegel.spec.ts an echte Ansicht mit synthetischen API-Antworten anpassen. Mobile und Desktop-Navigation sowie beide Farbschemata prüfen (FE-03 bis FE-05).

## 8. Integration und Abnahme

- [x] 8.1 (4.6, 4.9, 5.6) In isoliertem Testbestand CSV importieren, über API korrigieren und per CLI nachlesen. Alte Revision und Konflikt nach parallelem Import belegen (MP-04/05).
- [x] 8.2 (4.9) GET und PUT isoliert ohne Token, mit abgelaufenem Token, falschem Pool, Client und Konto prüfen. Ablehnungen ohne Tokeninhalte dokumentieren (MP-09).
- [x] 8.3 (7.10, 6.8) Build, Browser-Speicher, Netzwerkziele und Logs mit synthetischen Markierungen prüfen. Keine privaten Daten außerhalb autorisierter Antworten und Eingaben (MP-10, FE-02).
- [x] 8.4 (4.9, 7.10) docs/architecture.md um Speicherwiederverwendung, API-Rechte und Kosten ergänzen. In frontend/README.md Teststart und Reihenfolge der Auslieferung dokumentieren.
- [x] 8.5 (6.2, 6.5, 6.7, 7.2, 8.1, 8.2, 8.3, 8.4) Backend-, Infrastruktur-, Unit- und Browser-Suiten sowie Typprüfung und statischen Build ausführen. Ergebnisse in verification.md eintragen (FE-11).
- [x] 8.6 (8.5) API vor dem Frontend über CI ausrollen. Ohne echte Testschreibvorgänge prüfen, dass anonyme Zugriffe gesperrt bleiben und alle fünf Routen laden.
- [x] 8.7 (8.6) Nachweise für MP-01 bis MP-11 und FE-01 bis FE-11 abgleichen. openspec validate --all --strict ausführen. Status erst bei erfolgreicher Abnahme auf Umgesetzt setzen.
