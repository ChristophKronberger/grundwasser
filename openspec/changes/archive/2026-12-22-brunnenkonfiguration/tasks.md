# Tasks

Jede Zeile nennt direkte Vorgänger in Klammern (– bedeutet unabhängig), den Arbeitsumfang und die Prüfung. BK-IDs verweisen auf [die Szenarien](specs/well-configuration/spec.md). Fachregeln stehen im [Entwurf](design.md). Alle Beispiele und Tests verwenden synthetische Daten.

Java-Klassen unter `backend/src/main/java/at/grundwasser/`, zugehörige JUnit-Tests unter `backend/src/test/java/at/grundwasser/`. Klassennamen sind Vorschläge. Einzeltest aus `backend/` mit `mvn -Dtest=KlassennameTest test`. Gruppen 1–5 benötigen weder AWS-Zugang noch Netzwerk zur Laufzeit.

## 1. Datenmodell und JSON-Beispiele

- [x] 1.1 (–) In `docs/brunnenkonfiguration.md` ein minimales JSON-Profil mit Schema-Version und einem Zustand dokumentieren. Mit einem JSON-Parser prüfen, dass das Beispiel ohne optionale Felder lesbar ist (BK-01).
- [x] 1.2 (1.1) Vollständiges Beispiel mit zwei Zeiträumen, optionaler Geometrie, Standort, Höhenbezug und Pumpenmaßen ergänzen. Feldnamen mit dem Minimalprofil abgleichen und JSON parsen (BK-01, BK-03).
- [x] 1.3 (1.2) In `WellMeasure` Dezimalwert, Schätzung mit Einzelwert oder Grenzen und unbekannte Angabe darstellen. Test unterscheidet unbekannt von null Metern (BK-07, BK-08).
- [x] 1.4 (1.3) In `WellProfile` Kennung und Liste vollständiger Zustände modellieren. Test erzeugt zwei Zustände mit eigenen Messpunktdaten und Änderungsgründen (BK-03).
- [x] 1.5 (1.4) In `WellJson` beide Beispiele lokal einlesen. Test vergleicht Dezimalwerte und Daten und behandelt fehlende sowie explizit leere optionale Angaben gleich (BK-01).

## 2. Validierung der Konfiguration

Die folgenden Regeln in `WellValidator` mit jeweils eigenem Testfall ergänzen.

- [x] 2.1 (1.5) Pflichtfelder und mindestens einen Zustand verlangen. Pro fehlendem Pflichtfeld einen negativen Test aus dem Minimalprofil ableiten (BK-02).
- [x] 2.2 (2.1) Positive Tiefe und positiven angegebenen Durchmesser verlangen. Jeweils null Meter und negative Werte ablehnen (BK-02).
- [x] 2.3 (2.1) Schätzgrenzen prüfen. Test akzeptiert geordnete Grenzen und verwirft vertauschte oder einseitig fehlende Grenzen (BK-02).
- [x] 2.4 (2.2, 2.3) Reihenfolge Pumpenoberkante, Ansaugkante, Sohle prüfen. Tests unterscheiden unmögliche Lage, Teilüberschneidung mit Hinweis und fehlende Pumpe (BK-02, BK-08).
- [x] 2.5 (2.1) Doppelte Starttage ablehnen. Test verwirft das gesamte Profil auch bei nicht benachbarten Duplikaten (BK-06).
- [x] 2.6 (2.4, 2.5) Parser- und Prüfungsfehler auf Feldnamen und Fehlercodes begrenzen. Test sucht einen synthetischen Marker aus defektem JSON und ungültigen Werten in Fehlerausgaben und Logs und erwartet keinen Treffer (BK-02, BK-11).

## 3. Historisierung und Datumsauswahl

Die Auswahl in `WellTimeline` erhält ein geprüftes Profil und ein lokales Messdatum.

- [x] 3.1 (2.5) Zustände nach Beginn sortieren. Test liefert für zwei Eingabereihenfolgen dieselbe Zeitachse (BK-03).
- [x] 3.2 (3.1) Letzten Beginn bis einschließlich Messdatum auswählen. Vortag, Stichtag und Datum nach letztem Wechsel testen (BK-03).
- [x] 3.3 (3.2) Vor dem ersten Beginn ein begründetes Ergebnis ohne Zustand liefern. Test schließt Rückgriff auf den neuesten Zustand aus (BK-04).
- [x] 3.4 (3.3) Angefragte Messpunkt-ID mit dem gewählten Zustand abgleichen. Test blockiert abweichende ID auch dann, wenn sie zu einem anderen Zeitraum passt (BK-04).

## 4. Berechnung der Kennzahlen

In `WellCalculator` mit Tiefen in Metern rechnen. Tests prüfen Ausgaben in Zentimetern bzw. Litern.

- [x] 4.1 (1.3) Wassersäule aus Tiefe minus Abstich berechnen. Bei 8 m Tiefe für 6 und 8 m Abstich jeweils 200 und 0 cm prüfen (BK-03, BK-08).
- [x] 4.2 (4.1) Überdeckung der Pumpenoberkante mit Vorzeichen berechnen. Test prüft beide Vorzeichen und unbekannte Pumpenlage (BK-07, BK-08).
- [x] 4.3 (4.2) Dieselbe Differenz für die obere Ansaugkante separat ausgeben. Test prüft bei fehlender Ansaugkante unveränderte übrige Kennzahlen (BK-08).
- [x] 4.4 (4.3, 2.3) Schätzqualität und Intervallgrenzen je Differenz übertragen. Test prüft geschätzten Einzelwert und Ansaugüberdeckung von −10 bis +20 cm (BK-03, BK-07).
- [x] 4.5 (4.4) Widersprüchliche Abstiche behandeln. Test prüft negative und zu große Eingabe sowie teilweise überschnittene Sohlenspanne mit Untergrenze null und Hinweis (BK-09).
- [x] 4.6 (4.5) Geometrisches Zylindervolumen mit Unsicherheit ergänzen. Test prüft 785 Liter gerundet bei je 1 m Höhe und Durchmesser, Schätzgrenzen und fehlendes Ergebnis bei unbekanntem Querschnitt oder Widerspruch (BK-10).

## 5. Lokale Kommandozeile

- [x] 5.1 (2.6) In `WellCli` die lokale Profilprüfung anbieten. Aufruf ohne AWS-Konfiguration liefert Erfolg beim Minimalprofil und Fehlerstatus bei defekter Datei (BK-01, BK-02).
- [x] 5.2 (5.1, 3.4) Datum, Messpunkt und Abstich privat einlesen und Zustand wählen. CLI-Test prüft Abbruch mit Begründung bei fehlendem Bezug (BK-04).
- [x] 5.3 (5.2, 4.6) Rechnung anbinden und Zustand, Messbezug, Einheiten und Unsicherheit privat ausgeben. CLI-Test reproduziert 100 cm geschätzt vor und 200 cm ab Umbau ohne Speicherung des Abstichs (BK-03).
- [x] 5.4 (5.3) In `docs/brunnenkonfiguration.md` privaten Dateipfad, Aufrufe, Tagesgrenze in Europe/Vienna und Rundung erklären. Beispiele für Prüfung und Rechnung offline nachstellen (BK-01, BK-10).

## 6. AWS-Infrastruktur und Berechtigungen

CDK unter `amplify/` ergänzen. Neue Tests über `npm run test:infra` ausführbar machen.

- [x] 6.1 (–) Separaten Profilbucket in `amplify/backend.ts` einbinden. Template-Test prüft Verschlüsselung, Versionierung, Sperre öffentlicher Zugriffe und Aufbewahrung bei Stack-Abbau (BK-05, BK-11).
- [x] 6.2 (6.1) Private Rolle auf Lesen, Versionsabruf und Schreiben des neutralen Profilschlüssels begrenzen. Policy-Test prüft erforderliche Rechte und fehlende Löschrechte (BK-11).
- [x] 6.3 (6.2) Zugriffstrennung im synthetisierten Stack testen. Öffentliche Importfunktion und CI-Deploymentrollen dürfen keine Profilwerte lesen oder schreiben (BK-11).
- [x] 6.4 (6.1) Speicherentscheidung in `docs/architecture.md` begründen. Kosten anhand dokumentierter Annahmen für Versionen, Anfragen, Übertragung und Logs nachrechnen (Q-06).

## 7. S3-Import und Revisionen

Speicherverhalten zunächst mit einem lokalen Testdouble für `WellStore` prüfen. S3-Zugriffe im Adapter isolieren.

- [x] 7.1 (1.5) Speichervertrag für aktuellen Stand, Versionskennung, ETag und bedingtes Schreiben definieren. Testdouble unterscheidet leeren Speicher von vorhandenem Profil (BK-05).
- [x] 7.2 (7.1, 3.1) In `WellImporter` fachliche Inhalte normalisiert vergleichen. Test erwartet bei umsortierten Zuständen und abweichender technischer Zeit keinen weiteren Schreibaufruf (BK-05).
- [x] 7.3 (7.2, 2.6) Vor dem Schreiben Eingabe prüfen und Bestandsverlust verhindern. Tests zählen null Schreibaufrufe bei ungültiger Datei, geänderter Kennung oder entferntem Starttag (BK-02, BK-06).
- [x] 7.4 (7.3) Bei Änderungen Revision mit UTC-Erfassungszeit bilden. Test korrigiert nur die erste Phase und prüft beide Fassungen, Grund und unveränderte Folgephase (BK-05).
- [x] 7.5 (7.1) In `S3WellStore` aktuellen und früheren Stand lesen. Adaptertest prüft neutralen Schlüssel, ETag und Abruf einer bestimmten Version (BK-05).
- [x] 7.6 (7.5, 7.4) Bedingtes Schreiben umsetzen. Adaptertests prüfen Erstanlage nur bei Abwesenheit, Änderung mit gelesenem ETag und Konflikt ohne blindes Überschreiben (BK-06).
- [x] 7.7 (7.6, 5.1) Expliziten CLI-Import mit privater Vorschau der betroffenen Zeiträume verbinden. CLI-Test prüft Reihenfolge von Vorschau und Schreiben sowie ausbleibende AWS-Aufrufe bei ungültiger Datei (BK-02, BK-05, BK-11).

## 8. Betriebsanleitung und Integration

- [x] 8.1 (6.2, 7.7) Private AWS-Anmeldung und Import in `docs/brunnenkonfiguration.md` beschreiben. Mit synthetischem Profil im isolierten Testbestand Erstimport und Wiederholung nachstellen und genau eine Version nachweisen (BK-05).
- [x] 8.2 (8.1) Versionsabruf und Wiederherstellung dokumentieren. Eine frühere Angabe als neue Korrektur einspielen und Zugriff auf die Zwischenversion prüfen (BK-05).
- [x] 8.3 (8.1) Zwei Änderungen gegen denselben Ausgangsstand ausführen. Nachweisen, dass nur eine schreibt und der andere Versuch einen Konflikt meldet (BK-06).
- [x] 8.4 (8.1, 6.3) Verweigerten anonymen und fremden Zugriff nachweisen. Logs und öffentliche Build-Artefakte auf synthetische Profilmarker prüfen und Ergebnis ohne private Daten dokumentieren (BK-11).
- [x] 8.5 (5.4, 6.4, 8.2, 8.3, 8.4) In `backend/` mit `mvn test`, im Projektstamm mit `npm run typecheck`, `npm run test:infra` und `openspec validate --all --strict` prüfen. Nachweise BK-01 bis BK-11 zuordnen und Status erst bei vollständigem Erfolg auf **Umgesetzt** setzen.

## Prüfnachweise

- **BK-01 (Minimales Profil und lokale Prüfung):** `WellDataModelTest` (4 Tests, parst Minimal- und Vollbeispiel aus `docs/brunnenkonfiguration.md` und prüft fehlende vs. explizit leere optionale Felder), `WellValidatorTest` und `WellCliTest` (`validate` offline ohne AWS-Konfiguration).
- **BK-02 (Ungültige Angaben und neutrale Fehler):** `WellValidatorTest` (Pflichtfelder, 0/negativer Durchmesser/Tiefe, vertauschte/einseitige Schätzgrenzen, Pumpen-/Ansaug-/Sohlreihenfolge, Marker-Abwesenheit in Fehlermeldungen) und `WellCliTest` (`import` ohne AWS-Aufruf bei defekter Datei).
- **BK-03 (Zeitliche Zuordnung und Umbau):** `WellTimelineTest` (Eingabereihenfolge, Vortag/Stichtag/Folgezeitraum) und `WellCliTest` (reproduziert 100 cm geschätzt vor und 200 cm gemessen ab Umbau ohne Speicherung des Abstichs).
- **BK-04 (Fehlender Bezug):** `WellTimelineTest` und `WellCliTest` (Datum vor erstem Beginn `BEFORE_FIRST_STATE`, abweichende Messpunkt-ID `MEASURING_POINT_MISMATCH`).
- **BK-05 (Wiederholung, Korrektur und Versionierung):** `WellImporterTest` (semantischer Vergleich verhindert zweiten Schreibaufruf, UTC-Erfassungszeit und unveränderte Folgephase), `S3WellStoreTest` (neutraler Schlüssel `well/profile.json`, ETag, `readVersion`) sowie Live-Nachweis im isolierten versionierten S3-Testbucket über `WellCli` (`import` Erstimport + Wiederholung = genau 1 Version, Korrektur der ersten Phase = 2 Versionen, Abruf der Zwischenversion per `get-version` mit Originaltiefe `7.0`).
- **BK-06 (Konflikte und Bestandschutz):** `WellValidatorTest` (doppelte Starttage auch nicht benachbart), `WellImporterTest` (Abbruch bei geänderter Kennung oder entferntem Starttag), `S3WellStoreTest` und Live-Test gegen isoliertes S3 (`IfMatch` auf demselben Ausgangs-ETag: eine Änderung schreibt, zweite scheitert mit `PreconditionFailed`).
- **BK-07, BK-08 (Überdeckung, Vorzeichen, unbekannte Pumpe):** `WellCalculatorTest` (Wassersäule 200/0 cm, Pumpenoberkante −30/+50 cm, Ansaugüberdeckung geschätzt −10 bis +20 cm, unbekannte Pumpe).
- **BK-09, BK-10 (Widersprüche und Volumen):** `WellCalculatorTest` (negativer Abstich, Abstich über Maximaltiefe, teilweise überschnittene Sohlenspanne ab 0 cm mit Hinweis, 785 Liter gerundet, Schätzgrenzen, fehlendes Volumen ohne Durchmesser) und offline nachgestellter `WellCli calc`-Lauf auf Dokumentationsbeispiel.
- **BK-11 (Zugriffsschutz und Vertraulichkeit):** CDK-Prüfung (`npm run test:infra`: `WellProfileBucket` verschlüsselt, versioniert, `BLOCK_ALL`, `Retain`; `WellAccessRole` ohne Löschrecht; `GroundwaterImport` ohne Profilrechte) sowie Live-Prüfung in `eu-north-1` (anonymer `head-bucket` und HTTPS-GET liefern `403`, `iam simulate-principal-policy` verweigert `ImporterServiceRole` und `GrundwasserGitHubBackend` jeden Zugriff auf `WellProfileBucket` und `WellAccessRole` jedes Löschen; `0` Fundstellen des synthetischen Markers in `backend/target/function.zip` und Lambda-CloudWatch-Logs).
