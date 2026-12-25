# pegel-charts Specification

## Purpose

Pegel zeigt zeitliche Veränderungen und einzelne Grundwasserstände auf kleinen und großen Bildschirmen mit ablesbaren Skalen.

## Requirements

### Requirement: Lesbare Achsen und Zeitfenster (F-06, F-08)

Die Diagramme MUST Zeit, Einheit und Größenordnung erkennen lassen, ohne dass der Betreiber zuerst einen Datenpunkt auswählen muss.

#### Scenario: DG-01 Zwei Werte in fünf Tagen
- **WHEN** bei aktivem Jahresfilter nur der 4. und 9. Mai 2031 belegt sind
- **THEN** steht der tatsächliche Zeitraum über der Grafik. Die beiden Punkte liegen mindestens 50 Prozent der nutzbaren Diagrammbreite auseinander. Die Zeitabstände bleiben proportional. Bei genau einem Wert erscheint dieser mittig mit Datum und Wert.

#### Scenario: DG-02 Skalen
- **WHEN** Werte zwischen 42 und 78 cm oder Stationswerte zwischen 312,041 und 312,047 m angezeigt werden
- **THEN** erscheinen mindestens vier gleichmäßig abgestufte, unterscheidbare Höhenbeschriftungen mit Hilfslinien. Einheit, Zeitmarken und Jahresbezug sind sichtbar. Keine Beschriftung überlappt oder wird abgeschnitten. Bei einer konstanten Reihe bleibt eine gültige Skala sichtbar.

#### Scenario: DG-03 Vergleich
- **WHEN** Brunnen und zwei Stationen unterschiedliche Abdeckungen haben
- **THEN** steht derselbe Zeitpunkt in allen Diagrammen auf derselben horizontalen Position. Die äußeren Grenzen umfassen alle belegten Intervalle im Filter. Lücken im Inneren und fehlende Randbereiche einzelner Reihen bleiben frei. Die Skalen für cm, m und m ü.A. bleiben getrennt.

### Requirement: Datenformen und Auswahl (F-08, Q-01, Q-02)

Pegel MUST Einzelmessungen, Schätzungen und zeitlich aggregierte Werte visuell unterscheiden und jeden vorhandenen Wert zugänglich halten.

#### Scenario: DG-04 Dünne und dichte Reihen
- **WHEN** eine Reihe mit 720 Stunden, einer internen Lücke, einer kurzen Spitze und einem isolierten Wert angezeigt wird
- **THEN** besteht die Linie aus getrennten Abschnitten ohne permanente Marker pro Stunde. Spitze und isolierter Wert bleiben erkennbar. Manuelle Messungen bleiben unverbunden, Schätzbereiche haben sichtbare Enden und die Beschriftung „geschätzt“. Null bleibt ein Wert.

#### Scenario: DG-05 Exakten Wert lesen
- **WHEN** der Nutzer die Grafik antippt, horizontal darüberstreicht oder per Tastatur zum nächsten Wert wechselt
- **THEN** kennzeichnen Linie und kontrastierender Ring die Auswahl. Oberhalb der Grafik stehen Wert, Einheit und Zeitpunkt oder Monatsintervall. Abstich beziehungsweise Quelle und Auflösung bleiben ablesbar. Eine Lücke ergibt keinen interpolierten Wert. Vertikales Scrollen bleibt möglich.

#### Scenario: DG-06 Ausschnitt
- **WHEN** eng benachbarte Messungen in der Analyse vergrößert werden
- **THEN** gilt der Ausschnitt für alle Diagramme. Zurücksetzen stellt den gesamten gefilterten Datenbereich wieder her. Filterwechsel entfernen ungültige Auswahlen. Bei Abmeldung bleibt kein Wert sichtbar.

#### Scenario: DG-07 Mobile Ansicht
- **WHEN** die Seite auf 360 oder 1280 Pixel Breite im hellen und dunklen Modus geöffnet wird
- **THEN** sind Achsentexte mindestens 12 CSS-Pixel groß, der ausgewählte Wert mindestens 24 Pixel und die Bedienelemente mindestens 44 mal 44 Pixel. Text erreicht 4,5 zu 1 Kontrast, wesentliche grafische Markierungen 3 zu 1. Tastaturfokus bleibt sichtbar. Es gibt keinen horizontalen Seitenüberlauf.

#### Scenario: DG-08 Stabile Zeitachse
- **WHEN** Stationsdaten nach den Messungen eintreffen
- **THEN** stehen die Grenzen nach dem Laden von Messungen und Abdeckung fest. Jahreszahlen sind eindeutig. In Gesamt lässt sich der Messzeitraum direkt vergrößern.

#### Scenario: DG-09 Ladezeit
- **WHEN** viele Zeitfenster benötigt werden
- **THEN** laden höchstens vier Fenster je Quelle parallel. Wiederverwendbare Daten bleiben innerhalb der Ansicht verfügbar. Reihenfolge, Abbruch und Wiederholung bleiben erhalten.

#### Scenario: DG-10 Gemeinsame Grafik
- **WHEN** mehrere Reihen im Filter liegen
- **THEN** zeigt eine Grafik Lichtlotpunkte in Grün und die blaue Schätzlinie gemeinsam in cm sowie getrennte Stationslinien in Metern. Die Legende wählt die Reihe für Touch- und Tastaturdetails. Zoom und Lücken bleiben erhalten.

#### Scenario: DG-11 Ladezustand
- **WHEN** Messung, Querschnitt, Schätzung oder Analyse ausstehen
- **THEN** reservieren Karten die jeweilige Größe mit beschriftetem Ladeindikator und respektieren reduzierte Bewegung.
