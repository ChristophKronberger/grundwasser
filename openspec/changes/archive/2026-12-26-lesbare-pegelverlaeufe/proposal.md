# Proposal

## Why

Als Betreiber möchte ich auf dem Handy sofort erkennen, wie viele Zentimeter Wasser über der Saugstelle stehen, wann ich gemessen habe und ob eine Station im selben Zeitraum steigt oder fällt. In der Übersicht fehlt eine beschriftete Skala. In der Analyse liegen zwei Messungen mit fünf Tagen Abstand in der Jahresansicht auf einem 360-Pixel-Gerät nur rund drei Pixel auseinander. Die öffentlichen Kurven verdichten sich durch einen Punkt pro Stunde zu dicken Bändern.

## What Changes

- Gemeinsame Diagrammdarstellung für Übersicht und Analyse mit lesbaren Achsen, Einheiten, Zeitmarken und einem deutlich markierten Messwert.
- Den gewählten Zeitraum als Filter beibehalten. Die gemeinsame sichtbare Achse auf vorhandene Daten begrenzen und die tatsächlichen Grenzen anschreiben.
- Manuelle Einzelmessungen und geschätzte Bereiche zeigen. Bei öffentlichen Reihen Linien ohne Punktteppich zeichnen und Lücken offen lassen.
- Messwerte per Tippen, Ziehen und Tastatur ablesen. Bei Bedarf einen Ausschnitt für alle Reihen vergrößern und zurücksetzen.

## Capabilities

### New Capabilities

- `pegel-charts` – gemeinsame Darstellung und Bedienung der Zeitreihen in Übersicht und Analyse.

### Modified Capabilities

Keine. Die bisherigen Zeitfilter und fachlichen Regeln aus FE-08, FE-09 und AN-01 bis AN-08 gelten weiter.

## Impact

F-06, F-08, Q-01, Q-02 und Q-04. Betroffen sind die beiden Svelte-Diagramme, die Analyseansicht und Frontendtests. Keine Änderung an AWS, Messdaten, API oder Berechnungen. Der Brunnenquerschnitt bleibt erhalten.
