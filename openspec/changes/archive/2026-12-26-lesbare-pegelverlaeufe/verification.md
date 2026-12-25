# Prüfung der Pegelverläufe

Für den Vergleich dienten synthetische Messungen über fünf Tage mit einer Schätzspanne und ein 30-Tage-Fenster mit 720 möglichen Stunden, Lücke, isoliertem Wert und kurzer Spitze. Vorher-Bilder mit dem ursprünglichen statischen Build und Nachher-Bilder mit dem neuen Build wurden lokal erzeugt. Die Bilder enthalten keine produktiven Messwerte.

| Kriterium | Nachweis |
| --- | --- |
| DG-01 | chart.test.ts prüft leere Bereiche, Einzelwert, fünf Tage, proportionale Abstände und überlappende Monate. charts.spec.ts prüft den Abstand der äußeren Punkte. |
| DG-02 | chart.test.ts prüft konstante, sehr kleine und geschätzte Werte. charts.spec.ts prüft die tatsächlichen Textrechtecke auf Überschneidungen. |
| DG-03 | Die Projektion erhält für alle Diagramme dieselben Zeitgrenzen. charts.spec.ts vergleicht den sichtbaren Zeitraum nach dem Vergrößern. Separate Messgrößen und Einheiten sind im Bildvergleich sichtbar. |
| DG-04 | measurements.spec.ts prüft Schätzbereich, fehlende Saugstelle und Null. analysis.spec.ts prüft die getrennten Abschnitte. charts.spec.ts prüft den isolierten Punkt und die auswählbare Spitze von 312,047 m. |
| DG-05 | charts.spec.ts zieht über die Lücke und tippt auf die Spitze. analysis.spec.ts und measurements.spec.ts prüfen Auswahl per Tastatur, Touch und sichtbare Werte. |
| DG-06 | charts.spec.ts prüft synchrones Vergrößern, Zurücksetzen ohne weitere Requests und Filterwechsel. analysis.spec.ts prüft den Sitzungswechsel. |
| DG-07 | Browserfälle mit 360 und 1280 Pixeln in beiden Farbschemata. Screenshotkontrolle, Tests der Schaltflächen und Auswahlfelder, Textgröße, Kontraste und Seitenbreite. |

## Lokal reproduzieren

Im frontend mit den Testvariablen der README nacheinander npm run test, npm run build, npm run test:browser und npm run check ausführen. Die Bilder liegen anschließend in test-results unter detail-, curve-, well- und series- mit Breite und Farbschema im Namen.

25 Unit-Tests und 48 Browserfälle bestanden. Statischer Build erfolgreich und Svelte-Check ohne Fehler oder Warnungen. Die Diagramme benötigen keine neuen Endpunkte oder AWS-Ressourcen.

## DG-08 und DG-09
chart.test.ts und analysis.spec.ts prüfen Jahresangaben, stabile X-Position bei verzögerter Antwort und Zoom auf die Messreihe. model.test.ts prüft vier parallele Abrufe und die Wiederverwendung von zwölf Fenstern. 29 Unit-Tests, 50 Browser-Tests, Svelte-Check und Build erfolgreich. Keine Messung der Produktionslatenz.

## DG-10 und DG-11
analysis.spec.ts prüft die gemeinsame Grafik, Legendenwechsel und Höhe bei verzögerter Antwort. charts.spec.ts prüft Auswahl, Achsen und Lücken in beiden Farbschemata bei 360 und 1280 Pixeln. estimate.spec.ts prüft die beiden Linien und Lichtlotpunkte. 29 Unit-Tests, 50 Browser-Tests, Build und Svelte-Check erfolgreich.
