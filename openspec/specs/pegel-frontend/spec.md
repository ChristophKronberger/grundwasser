# pegel-frontend Specification

## Purpose

Pegel zeigt am Smartphone den letzten Wasserstand und bietet am Desktop mehr Platz für die Auswertung synthetischer Messungen.

Status **Umgesetzt**. Alle Beispiele sind synthetisch.

## Requirements

### Requirement: Erkennbare Demo (Q-04)
Pegel MUST in allen Bereichen deutschsprachig und als schreibgeschützte Demo mit synthetischen Daten erkennbar sein.

#### Scenario: FE-01 Direkteinstieg
- **WHEN** ein beliebiger Bereich direkt geöffnet wird
- **THEN** erscheinen Name, Logo, Seitentitel und der sichtbare Hinweis „Demo · Beispieldaten“ und es gibt keine Eingabe für echte Messungen.

#### Scenario: FE-02 Datenquellen
- **WHEN** alle Bereiche im statischen Build aufgerufen werden
- **THEN** werden nur lokale statische Ressourcen geladen und weder private Daten noch Zugangsdaten benötigt oder ausgeliefert.

### Requirement: Responsive Navigation (Q-07)
Die Oberfläche MUST Übersicht, Messungen, Messstellen, Analyse und Einstellungen per Touch und Tastatur erreichbar machen und den aktiven Bereich kennzeichnen.

#### Scenario: FE-03 Smartphone
- **WHEN** bei 360 × 800 CSS-Pixeln alle Bereiche durchlaufen werden
- **THEN** bleibt die Navigation unten erreichbar, jede Zielfläche misst mindestens 44 × 44 CSS-Pixel und weder horizontales Seitenscrollen noch verdeckte letzte Inhalte treten auf.

#### Scenario: FE-04 Desktop
- **WHEN** bei 1280 × 800 CSS-Pixeln mit Tab und Enter navigiert wird
- **THEN** stehen die Links seitlich, der Fokus ist sichtbar und der aktive Link ist auch ohne Farbe eindeutig.

#### Scenario: FE-05 Erscheinungsbild
- **WHEN** das System zwischen hellem und dunklem Modus wechselt
- **THEN** folgen alle Seiten einschließlich Diagrammen und Fokusmarkierungen der Einstellung und bleiben lesbar.

### Requirement: Brunnenübersicht (F-08)
Die Übersicht MUST die letzte Beispielmessung mit Zeitpunkt, daraus berechneter Wassersäule, Veränderung zur Vormessung, beiden Überdeckungen und einem schematischen Brunnenquerschnitt zeigen.

#### Scenario: FE-06 Letzter Messstand
- **WHEN** auf 120 cm Wassersäule 132 cm folgen und die Überdeckungen 32 und 72 cm betragen
- **THEN** stehen 132 cm und +12 cm zur Vormessung mit Messdatum und Uhrzeit im Vordergrund, beide Überdeckungen sind eindeutig beschriftet und die Skizze zeigt Wasser über beiden Marken.

#### Scenario: FE-07 Unsicherheit
- **WHEN** die Wassersäule geschätzt ist und die Pumpenlage fehlt
- **THEN** ist die Schätzung gekennzeichnet und die unbekannte Überdeckung erscheint ohne Zahlenwert und ohne erfundene Pumpenmarke.

### Requirement: Verlauf und weitere Bereiche (F-08)
Pegel MUST auf der Übersicht einen kurzen Verlauf und in der Analyse eine nach Zeitraum filterbare Detailansicht derselben Beispielreihe zeigen.

#### Scenario: FE-08 Zeitraum und Lücken
- **WHEN** zwischen 30 Tagen, einem Jahr und Gesamt gewechselt wird
- **THEN** endet der Zeitraum am letzten Beispieldatum, die dargestellten Punkte passen zum Zeitraum und explizite Datenlücken werden nicht verbunden.

#### Scenario: FE-09 Werte nachlesen
- **WHEN** ein Punkt per Touch oder Tastatur ausgewählt wird
- **THEN** sind Datum und Wert mit Einheit ablesbar und stimmen mit der Messungsliste überein.

#### Scenario: FE-10 Weitere Seiten
- **WHEN** Messungen, Messstellen und Einstellungen geöffnet werden
- **THEN** zeigen sie jeweils eine chronologisch absteigende Messungsliste mit Abstich und Wassersäule, Beispielstationen mit Zeitpunkt und Einheit sowie die aktive Anzeigeeinstellung ohne vorgetäuschte Speicherfunktion.

### Requirement: Statische Auslieferung (Q-07)
Das Frontend MUST mit der vorhandenen Pipeline statisch auslieferbar sein.

#### Scenario: FE-11 Reproduzierbarer Build
- **WHEN** im Frontend unter Node 22 npm ci und npm run build erfolgreich laufen
- **THEN** enthält dist eine nichtleere index.html und alle fünf Bereiche lassen sich auf einem statischen Server direkt öffnen und neu laden.
