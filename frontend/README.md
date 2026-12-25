# Pegel

Übersicht, Messliste, OÖ-Stationen und Analyse sind über /public ohne Konto lesbar. Anmelden öffnet die Verwaltung. Nur angemeldete Betreiber sehen das Profil und können schreiben. Messstellen zeigt die zuletzt verfügbaren Stundenmittel der ausgewählten öffentlichen Stationen über die jeweilige API. Die Analyse vergleicht manuelle Messpunkte mit OÖ-Verläufen und nach Anmeldung zusätzlich den eHYD-Monatsmitteln auf einer gemeinsamen Zeitachse. Fehlende Daten werden gekennzeichnet.

## Lokal entwickeln

Node 22 verwenden. Für die Anmeldung die öffentlichen IDs aus [der Einrichtung](../infra/README.md) als PUBLIC_POOL_ID und PUBLIC_CLIENT_ID exportieren. Für die privaten Bereiche PUBLIC_WELL_API_URL auf die Basisadresse der HTTP-API setzen. Ohne Konfiguration bleibt die App geschlossen.

    npm ci
    npm run dev

## Statischen Build prüfen

    npm run check
    npm test
    # Nur für die simulierten Browsertests
    PUBLIC_POOL_ID=eu-north-1_Example PUBLIC_CLIENT_ID=pegeltest PUBLIC_WELL_API_URL=https://testapi.execute-api.eu-north-1.amazonaws.com npm run build
    python3 -m http.server 4173 --bind 127.0.0.1 --directory dist

Im Browser http://127.0.0.1:4173/ öffnen. Die Unterseiten sind als eigene HTML-Verzeichnisse vorgerendert.

## Browserprüfung

Mit installiertem Google Chrome und freiem Port 4173 (den oben gestarteten Server vorher beenden).

    npm run test:browser

Die Browsertests simulieren Cognito sowie die API-Routen /well, /measurements, /stations und die zugehörigen Zeitreihenrouten in Playwright. Nur mit den oben angegebenen Testwerten bauen. Sie starten einen statischen Server und prüfen Navigation, Direktaufrufe, Bildschirmbreiten, Farbschemata, Zeiträume und Messwertauswahl.

Die Zeitraumwahl der Analyse verwendet die lokal übernommenen Toggle- und Toggle-Group-Komponenten aus shadcn-svelte (MIT), mit Pegel-Farbvariablen. Quelle: https://www.shadcn-svelte.com/docs/components/toggle-group

## Akzeptanznachweise

AUTH-01 bis AUTH-07 prüft tests/auth.spec.ts mit simulierten Antworten, einschließlich Erstpasswort, Rücksetzung, Sitzungsablauf und fehlender Pool-ID. Die Buildprüfung erfolgt mit node infra/check-auth.mjs im Projektverzeichnis.

| Szenario | Nachweis |
| --- | --- |
| FE-01 | Browserprüfung aller fünf Direktaufrufe und Neuladen |
| FE-02 | Browserprüfung mit lokalen Ressourcen, Cognito und der privaten HTTP-API. dist enthält nur HTML, bundled JS/CSS, JSON und Favicon |
| FE-03 | 360 × 800, Touch-Test, Zielflächen ≥ 44 px, Prüfung der unteren Navigation und des Inhaltsendes |
| FE-04 | 1280 × 800, Tab-/Enter-Navigation und aktiver Link |
| FE-05 | Light/Dark, Kontrastmessung ≥ 4,5:1 für Textpalette, dynamischer Wechsel ohne Reload |
| FE-06 | Letzte Messung mit 60 cm nutzbar, +12 cm, Wiener Ortszeit und Alter in Kalendertagen |
| FE-07 | Komponenten-Rendering mit unbekannter Pumpenlage und geschätzter Wassersäule |
| FE-08 | Daten-Unit-Tests für Kalendergrenzen, Einzelpunkte und Schätzbereiche; Zeitraumwechsel im Browser |
| FE-09 | Browser- und Touch-Test für Auswahl und Vergleich mit Messungsliste |
| FE-10 | Browserprüfung der Messungsliste, Stationen und Systemeinstellung |
| FE-11 | Neuinstallation, Typprüfung und statischer Build unter Node 22.24.0, alle fünf HTML-Verzeichnisse direkt aus dist getestet |

Die Browserprüfungen liefen mit Chromium/Google Chrome bei 360 × 800 und 1280 × 800 CSS-Pixeln, jeweils im hellen und dunklen Modus. Die Übersicht wurde zusätzlich anhand der erzeugten Screenshots überprüft.

## Auslieferung

Zuerst die drei privaten Lambda-Pakete und JWT-Routen gemäß [Infrastrukturanleitung](../infra/README.md) bereitstellen. GET und PUT auf /well und /measurements sowie GET auf /stations, /stations/coverage, /stations/series und /stations/history isoliert prüfen. Danach PUBLIC_WELL_API_URL im GitHub-Environment frontend setzen und erst dann das Frontend veröffentlichen. Bei einer gemeinsamen Änderung löst ein Push auf main mehrere Workflows aus. Backend und Frontend deshalb in getrennten Schritten freigeben. Die Testadresse darf nicht für die produktive Veröffentlichung verwendet werden.

Für Messungen und Übersicht dokumentiert der [Prüfbericht](../openspec/changes/archive/2026-12-23-messungen-in-pegel/verification.md) den letzten Teststand.

Abhängigkeiten: SvelteKit 3.6.0 und Vitest 4.1.12 wurden gewählt, um die direkt gemeldeten Schwachstellen älterer Versionen zu beheben. Das Online-npm-Audit meldet weiterhin fünf transitive Befunde (vier niedrig, einen hoch) in der von Bits UI mitgebrachten SvelteKit-2-Abhängigkeitskette. Der hohe Befund betrifft serverseitige Remote-Formularverarbeitung, die diese statische Anwendung nicht verwendet. Bei Erweiterung um eine API oder serverseitige Verarbeitung erneut prüfen.
