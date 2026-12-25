## Umgesetzt
- WS-01 und WS-04 – frontend/src/lib/analysis/estimate.test.ts prüft Median, Ausreißer, Lücken, Schätzwerte und Phasenwechsel.
- WS-02 bis WS-04 – frontend/tests/estimate.spec.ts prüft die mobile Übersicht, Vergleichspunkte, Abweichung und isolierten Abruffehler.
- Node 22, npm test (27), npm run check (keine Diagnosen), npm run build mit Testkonfiguration aus frontend/README.md und npm run test:browser (49) erfolgreich.
- Einschränkung – die empirische Schätzung ist nicht unabhängig validiert. Der Browsernachweis verwendet synthetische Daten.

## WS-05
estimate.spec.ts prüft auf 360 Pixeln Reihenfolge, Kennzahlen aus synthetischen Profilmaßen, reservierte Höhe während einer verzögerten Antwort und Ausfall der Station. Der Vergleich enthält zwei getrennte Pfade und einzelne Lichtlotwerte.
