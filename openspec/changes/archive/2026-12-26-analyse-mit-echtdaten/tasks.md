# Tasks

## 1. Lesende Stations-API

- [x] 1.1 Im StationsHandler GET /stations/coverage und GET /stations/series hinter die Betreiberprüfung setzen. Abweisung ohne Speicherzugriff testen (AN-05).
- [x] 1.2 Für series genau from und to mit maximal 31 Tagen validieren. Fremdparameter, vertauschte Daten und 32 Tage testen (AN-05).
- [x] 1.3 Abdeckungsgrenzen für MONTH, HOUR und DAY per Query bestimmen. Leere Reihen und Randlücken testen (AN-03).
- [x] 1.4 HOUR und DAY für das angeforderte Fenster paginieren. Zeitgrenzen und Überlappungen mit zwei Testseiten prüfen (AN-06).
- [x] 1.5 Beide JWT-Routen und Query-Recht für DAY in amplify/well-resources.ts ergänzen. Synthese und unveränderte bestehende Routen testen (AN-05).

## 2. Zeitbereiche und Quellen

- [x] 2.1 In frontend/src/lib/private-api.ts nur die drei zusätzlichen GET-Pfade und ihre erlaubten Parameter freigeben. Token und AbortSignal testen (AN-05, AN-08).
- [x] 2.2 Manuelle Messungen auf die bestehende Zeitreihendarstellung abbilden. Null, geschätzte Saugstelle und fehlende Bauphase testen (AN-01).
- [x] 2.3 Zeitanker und Fenster berechnen. Schaltjahr, Monatsende, leere Daten und 121 Monate prüfen (AN-03).
- [x] 2.4 OÖ-Stunden zu Tagesmitteln gruppieren. Sommerzeit, fehlende Stunden und vorhandenen DAY-Vorrang testen (AN-06).
- [x] 2.5 Monatswerte aus /stations/history laden. SOURCE, GAP und MISSING getrennt behandeln und Linien an Lücken trennen (AN-02).
- [x] 2.6 Laden und Wiederholen pro Quelle implementieren. Abbruch, veraltete Antworten und Abmeldung simulieren (AN-07, AN-08).

## 3. Analyse in SvelteKit

- [x] 3.1 In analyse/+page.svelte den Demo-Import durch die echten Quellen ersetzen. Zeitraumwahl mit einem Jahr starten (AN-03).
- [x] 3.2 Manuelle Punkte mit Zeitabstand und Unsicherheitsgrenzen zeichnen. Unberechenbare Werte nachlesbar machen (AN-01).
- [x] 3.3 Stationslinien mit getrennten Skalen und gemeinsamer Zeitachse zeichnen. Einzelwerte, Einheiten, Quellen und Qualität anzeigen (AN-02, AN-06).
- [x] 3.4 Touch- und Tastaturauswahl mit zugänglicher Werteliste ergänzen. Auswahl bei Zeitraumwechsel prüfen (AN-04).
- [x] 3.5 Lade-, Leer- und Fehlerzustände einschließlich Teilerfolg und Wiederholung einbauen (AN-07).
- [x] 3.6 Demo-Kennzeichnung und ungenutzten Demo-Code entfernen. Verbleibende gemeinsame Hilfsfunktionen erhalten. Navigation und Übersicht prüfen (FE-01, FE-02, FE-08 bis FE-10, MS-04).

## 4. Nachweise und Auslieferung

- [x] 4.1 Browserfälle mit synthetischen Antworten für 360 und 1280 Pixel, Touch, Tastatur, Zeiträume und Lücken ergänzen (AN-01 bis AN-04).
- [x] 4.2 Fehlende CSV, leere Messliste, API-Ausfall und verspätete Antwort nach Logout prüfen. Ohne Daten darf kein 10.03.2032 erscheinen (AN-07, AN-08).
- [x] 4.3 Backend-, Infra-, Frontend- und Browsertests sowie statischen Build prüfen. Ausgelieferte Dateien auf Demo-Reihen und private Daten untersuchen (FE-02, AN-05, AN-06).
- [x] 4.4 README, Architektur, Abrufkosten und Rollout-Reihenfolge aktualisieren. Nachweise je Kriterium in verification.md festhalten. OpenSpec strikt validieren und Status erst nach vollständiger Prüfung umstellen.
