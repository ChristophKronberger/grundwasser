# Tasks

## 1. Skalen und Zeitfenster

- [x] 1.1 Synthetische Fälle mit Einzelwert, fünf Tagen, Schätzbereich und 720 Stunden samt Lücke anlegen. Vorher-Bilder für 360 und 1280 Pixel sichern (DG-01, DG-04).
- [x] 1.2 Sichtbaren Bereich aus gefilterten Daten berechnen. Einzelwert, fehlende Ränder und Monatsintervalle testen (DG-01).
- [x] 1.3 Y-Skala und eindeutige Ticklabels berechnen. Konstante Werte, Null, Schätzgrenzen und Millimeterabstand testen (DG-02).
- [x] 1.4 Zeitmarken abhängig von Breite und Zeitraum wählen. Jahreswechsel und gleich positionierte Zeitwerte über mehrere Karten prüfen (DG-02, DG-03).

## 2. Gemeinsames Diagramm

- [x] 2.1 SVG-Rahmen mit einheitlichen Rändern, Hilfslinien und beschrifteten Achsen anlegen (DG-02, DG-03).
- [x] 2.2 Manuelle Punkte und Schätzspannen ohne Verbindungen zeichnen (DG-04).
- [x] 2.3 Linien und isolierte Werte anhand der bestehenden Lückenlogik zeichnen. Dichte Reihe mit Spitze testen (DG-04).
- [x] 2.4 Wert, Datum, Einheit und Details oberhalb der Grafik platzieren. Ausgewählten Punkt mit Ring und Linie kennzeichnen (DG-05).
- [x] 2.5 Tippen und horizontales Ziehen mit vertikalem Scrollen vereinbaren. Lücken und Randpunkte testen (DG-05).
- [x] 2.6 Pfeile, Werteliste, Fokus und zugängliche Wertansage ergänzen (DG-05, DG-07).

## 3. Einbindung und Prüfung

- [x] 3.1 MeasurementPoints auf die gemeinsame Darstellung umstellen. Zeitfilter und bestehende Kennzahlen prüfen (DG-01, FE-08, FE-09).
- [x] 3.2 Trend und Analyse auf gemeinsame Zeitgrenzen umstellen. Unabhängige Y-Skalen erhalten (DG-03).
- [x] 3.3 Ausschnitt vergrößern und zurücksetzen. Filterwechsel, Abmeldung und gleichbleibende Anzahl an API-Aufrufen testen (DG-06).
- [x] 3.4 Bei 360 und 1280 Pixeln beide Farbschemata mit Playwright prüfen. Vorher-Nachher-Bilder auf Überlappungen, Kontrast und Touch-Ziele prüfen (DG-07).
- [x] 3.5 Unit-Tests, Build, Browser-Tests und Svelte-Check ausführen. Entscheidungen in docs/architecture.md und Belege je DG-Kriterium in verification.md festhalten. OpenSpec strikt validieren und erst danach den Status aktualisieren.

## 4. Zeitachse und Ladezeit
- [x] 4.1 DG-08 Stabile Zeitgrenzen, Jahresbeschriftung und Messzeitraum prüfen
- [x] 4.2 DG-09 Fenster parallel laden, vorhandene Ergebnisse nutzen und testen
- [x] 4.3 DG-10 Gemeinsame Grafik mit wählbarer Reihe prüfen
- [x] 4.4 DG-11 Ladezustände und Größen prüfen
