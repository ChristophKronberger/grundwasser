# Tasks

## 1. Infrastruktur

- [x] 1.1 Cognito-Pool mit administrativer Anlage und E-Mail-Wiederherstellung definieren.
- [x] 1.2 SRP-App-Client ohne Secret und ID-Ausgaben ergänzen.
- [x] 1.3 Template validieren und AdminCreateUserOnly automatisiert prüfen (AUTH-01).
- [x] 1.4 Buildvariablen im Frontend-Workflow verdrahten und fehlende Werte im Test ablehnen (AUTH-07).

## 2. Sitzung

- [x] 2.1 Amplify Auth installieren und browserseitig konfigurieren.
- [x] 2.2 Sitzungsprüfung mit Lade-, Fehler- und Anmeldestatus kapseln.
- [x] 2.3 Layout einschließlich Navigation erst nach erfolgreicher Prüfung anzeigen (FE-01).
- [x] 2.4 Erneuerung bei Ablauf und Rückkehr implementieren (AUTH-05).
- [x] 2.5 Abmelden in Einstellungen einbauen und lokalen Zustand leeren (AUTH-06).

## 3. Anmeldung

- [x] 3.1 Deutsches mobiles Loginformular mit zugänglichen Fehlermeldungen erstellen (AUTH-04).
- [x] 3.2 Erstmalige Passwortvergabe ergänzen (AUTH-02).
- [x] 3.3 Anforderung des Rücksetzcodes ergänzen (AUTH-03).
- [x] 3.4 Code und neues Passwort bestätigen und zur Anmeldung zurückkehren (AUTH-03).

## 4. Prüfung und Auslieferung

- [x] 4.1 Browserprüfungen mit simulierten Cognito-Antworten für AUTH-01 bis AUTH-04 ergänzen.
- [x] 4.2 Neuladen, Ablauf, Abmeldung, Zurück und Konfigurationsfehler testen (AUTH-05 bis AUTH-07).
- [x] 4.3 Alle fünf Direktlinks vor und nach Login prüfen und bestehende Mobil- und Desktop-Tests ausführen (FE-01 bis FE-11).
- [x] 4.4 Statische Dateien und Netzwerkanfragen auf private Inhalte und fremde Ziele prüfen (FE-02).
- [x] 4.5 Architektur, lokale Tests, Kontoeinrichtung und Rollout dokumentieren.
- [x] 4.6 Stack bereitstellen und öffentliche IDs im GitHub-Environment setzen.
- [ ] 4.7 Mit synthetischem Testkonto Selbstregistrierung, Erstanmeldung und Passwortreset in Cognito prüfen.
- [ ] 4.8 Frontend über CI ausrollen und anonymen Direktzugriff sowie Anmeldung und Abmeldung am Handy prüfen.
- [ ] 4.9 Nachweise ohne personenbezogene Daten dokumentieren und OpenSpec strikt validieren.
