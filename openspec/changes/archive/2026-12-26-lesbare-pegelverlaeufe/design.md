# Design

Status **Umgesetzt** für DG-01 bis DG-07.

## Context

MeasurementPoints.svelte positioniert Punkte in Prozent und beschriftet nur den Höchstwert. Trend.svelte reserviert links 65 Pixel, zeichnet 120 Pixel hoch und beschriftet die Zeitachse nur an den Enden. Auf 360 Pixel Breite bleiben rund 215 Pixel für die Daten. Fünf Tage im Jahresfenster ergeben damit knapp drei Pixel. In der Stationsansicht fallen mehrere Stundenpunkte auf dasselbe Pixel.

## Goals / Non-Goals

Ein Messwert und sein Datum sind sofort lesbar. Ein Fingertipp reicht zum Nachschlagen. Die Zeitachse bleibt zwischen allen Vergleichsreihen synchron. Keine Korrelation, Glättung, neue Aggregation oder Änderung der Nutzbarkeitsberechnung.

## Decisions

### Entwurf für 360 Pixel

Synthetische Messungen, dargestellt als eigenständige Punkte. Der Ring und die senkrechte Linie markieren die Auswahl.

```text
Nutzbare Wassersäule
04.–09. Mai 2031

54 cm                    09. Mai · 08:15
Abstich 6,42 m

80 ─ ● ────────────────────────────┊─
70 ─────────── ● ──────────────────┊─
60 ────────────────────────────────┊─
                                   ◉
50 ───────────────── ● ────────────┊─
40 ────────────────────────────────┊─
    04. Mai        06. Mai      09. Mai

[ ‹ ]      Messung 4 von 4       [ › ]
```

Der Zeitfilter steht einmal oberhalb der Karten. Die Übersicht behält ihre Zeiträume. Die Analyse zeigt daneben Vergrößern und im vergrößerten Zustand Zurücksetzen. Die bisherige Werteliste bleibt als kompakte Auswahl zwischen den Pfeilen erreichbar. Datum und Messwert stehen über der Grafik, damit der Finger beim Ablesen keine Details verdeckt.

### Zeit und Skalen

- Filter wie bisher auf die Daten anwenden. Erst danach die belegten Zeitgrenzen bestimmen. Bei Monatswerten den überlappenden Teil des gesamten Intervalls berücksichtigen. Keine fiktiven Nachbarwerte. Bei nur einem Zeitpunkt eine zentrale Markierung setzen.
- In der Analyse teilen alle Reihen dieselbe X-Projektion und dieselbe linke Achsenbreite. Pro Diagramm bleibt eine eigene Y-Skala. Schrittweite aus 1, 2, 2,5 oder 5 mal einer Zehnerpotenz wählen. Enden auf volle Schritte runden. Ausreichende Genauigkeit für Millimeterunterschiede. Bei konstanten Werten mindestens eine Einheit der Quellenpräzision als Abstand verwenden.
- Etwa 200 Pixel reine Zeichenhöhe auf dem Handy, 250 Pixel auf großen Bildschirmen. Drei bis fünf Zeitmarken je nach verfügbarer Breite. Zeitlabels anhand der Textbreite ausdünnen. Bei Tageswechsel Datum, bei Jahreswechsel Jahreszahl sichtbar halten. Farbvariablen der Anwendung mit beiden Farbschemata prüfen.

### Darstellung und Bedienung

- Gemeinsame SVG-Komponente mit berechneten Achsen, Hilfslinien und Auswahl. Eigene Messungen als ausgefüllte Punkte, geschätzte als hohle Punkte oder vertikale Spanne mit Querstrichen. Öffentliche Werte als schmale Linie je zusammenhängendem Abschnitt, einzelne isolierte Werte als Punkt. Keine dauerhafte Markierung jedes Stützpunkts.
- Pointerposition auf die Zeitachse projizieren. Den nächstliegenden Originalpunkt innerhalb des gewählten Abschnitts bestimmen. Bei fehlenden Intervallen Lücke kennzeichnen. Tastatur und Pfeile erlauben auch zwischen Punkten auf demselben Pixel zu wechseln. Änderungen der Auswahl für Screenreader ankündigen.
- Vergrößern halbiert die sichtbare Spanne um den ausgewählten Zeitpunkt, begrenzt auf den verfügbaren Bereich. Alle Reihen folgen dem Ausschnitt. Bei Filterwechsel die Vergrößerung zurücksetzen. Lokaler Zustand endet mit der Sitzung. Keine zusätzlichen API-Aufrufe beim Ändern der Ansicht.

## Risks / Trade-offs

Eine engere Höhenskala kann kleine Änderungen groß wirken lassen. Beschriftete Skalen, genaue Werte und die Einheit bleiben deshalb dauerhaft sichtbar. Ein abgeschnittener Zeitbereich darf fehlende Messungen nicht verschleiern. Das tatsächliche Zeitfenster steht zusätzlich zum Filter über der Grafik.

## Open Questions

Keine blockierenden Fragen. Die Auswahl der Skalen und Abstände anhand der Vorher-Nachher-Bilder mit synthetischen Testreihen prüfen.
