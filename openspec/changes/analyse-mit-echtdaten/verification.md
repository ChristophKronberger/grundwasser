# Prüfung der Analyse

Die folgende Prüfung ist lokal mit synthetischen Testdaten erfolgt. Die ausgelieferte Oberfläche enthält keine Testreihen.

| Kriterium | Nachweis |
| --- | --- |
| AN-01 | analysis/model.test.ts prüft Null, Schätzbereich und fehlende Saugstelle. analysis.spec.ts prüft die Auswahl der unverbundenen Messpunkte und die Werte der Messungs-API. |
| AN-02 | model.test.ts trennt echte Lücken und fehlende Monate. Die Browserfälle prüfen genau ein verbundenes Segment und einen Einzelwert sowie das separat beschriftete eHYD-Monatsmittel. |
| AN-03 | model.test.ts prüft Schaltjahr, 30 Tage, leere Daten und 121 Monate. 600 Monatsmittel benötigen fünf Abrufe, beim erneuten Aufruf keinen weiteren. pegel.spec.ts wechselt zwischen allen drei Zeiträumen. |
| AN-04 | analysis.spec.ts prüft 360 und 1280 Pixel, Touch direkt im Diagramm, Enter auf der Wertnavigation, Zeitwechsel und horizontale Überläufe. |
| AN-05 | StationsHandlerTest.seriesGuards prüft Ablehnung vor der Auswahl. coverageAndSeries prüft no-store. well-resources.test.mjs prüft JWT und Leserechte. model.test.ts prüft Zugriffstoken und Abbruchsignal. |
| AN-06 | StationsHandlerTest.coverageAndSeries prüft Randlücke, leere Monatsreihe, Pagination und DAY-Vorrang. model.test.ts prüft Wiener Sommerzeit, Nullwerte und unvollständiges Tagesmittel. |
| AN-07 | analysis.spec.ts prüft leere Listen ohne Beispieldatum, fehlende CSV, Teilausfall und Wiederholung ohne Verlust der anderen Reihen. |
| AN-08 | analysis.spec.ts prüft verzögerte Antworten bei Zeitraumwechsel und Abmeldung einschließlich Zurück-Navigation. |
| FE-01, FE-02, FE-08 bis FE-10, MS-04 | pegel.spec.ts, stations.spec.ts und die Tests der Messungen prüfen Navigation, Beschriftungen, Zugriffsgrenzen, Übersicht und Abmeldung. |

## Prüfläufe

- Maven verify mit Handler stations im JVM-Modus, 60 Core- und 24 Lambda-Tests erfolgreich.
- Nativer Stations-Build mit Rootless-Podman und Mandrel für Linux ARM64 erfolgreich. ZIP-Prüfung bestanden. Für AWS ist das x86_64-Paket aus CI erforderlich.
- Node 22 mit npm run typecheck, npm run test:infra (10 Tests) und Synthese von amplify/private-api.ts einschließlich der vier Stationsrouten.
- Im frontend mit den Testvariablen aus frontend/README.md npm run test (21 Tests), npm run build, npm run test:browser (44 Tests) und npm run check (keine Fehler oder Warnungen).
- Kein Treffer für die früheren festen Demo-Datumsangaben und den Demo-Hinweis in frontend/dist. Gitleaks ohne Fund im Build und in den geänderten Dateien. git diff --check erfolgreich.
- openspec validate --all --strict erfolgreich. Der Archivierungshinweis für pegel-stations bleibt bis zur Übernahme des Vorgängers messstellen-in-pegel bestehen. Die Historie vor der Analyse archivieren.

Produktionsfreigabe separat gemäß infra/README.md. Die lokalen Browserfälle simulieren die API und ersetzen keine Prüfung nach dem Rollout.
