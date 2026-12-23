# Design
Status **Umgesetzt**. Keine offenen Fragen.
## Context
Das SVG kennt Wasserhöhe und vorzeichenbehaftete Überdeckungen.
## Goals / Non-Goals
PU-01 und PU-02 zeigen die Lage ohne Aussage über Pumpenbetrieb oder tatsächliche Gehäuselänge.
## Decisions
Höhen über Sohle aus Wasserhöhe minus Überdeckung berechnen. Beschriftungen getrennt vom Wasserspiegel platzieren.
## Risks / Trade-offs
Bei unklaren Maßen keine Position erfinden. Die Breite bleibt schematisch.

## Nachweise
PU-01 und PU-02 in measurements.spec.ts bei 360 px mit 120 und 60 cm Wasserhöhe sowie fehlender Pumpenposition. well.test.ts prüft Intervalle und widersprüchliche Höhen. 20 Unit- und 35 Browsertests, statischer Build und Typprüfung bestanden.

PU-03. Die separate SVG-Komponente ordnet den Motor unter der seitlichen Ansaugöffnung an und begrenzt seine schematische Länge auf den verfügbaren Raum über der Sohle. Beide mobilen Vorschauen wurden bei 360 Pixeln geprüft. Die 20 Unit- und 35 Browsertests sowie Build und Typprüfung bestanden.
