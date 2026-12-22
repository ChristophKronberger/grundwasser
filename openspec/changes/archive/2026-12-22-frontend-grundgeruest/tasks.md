# Tasks

Klammern nennen direkte Vorgänger, – bedeutet unabhängig. Pfade relativ zu `frontend/`, sofern nicht anders angegeben. FE-IDs verweisen auf [die Szenarien](specs/pegel-frontend/spec.md). Prüfschritte und Ergebnisse in `frontend/README.md` festhalten.

## 1. Statisches Projekt

- [x] 1.1 (–) SvelteKit mit TypeScript und eigenem Lockfile anlegen. Unter Node 22 npm ci und npm run check ausführen (FE-11).
- [x] 1.2 (1.1) adapter-static für dist und vorgerenderte Verzeichnisse konfigurieren. Nach npm run build nichtleere dist/index.html prüfen (FE-11).
- [x] 1.3 (1.2) In src/routes die fünf Seiten aus dem Entwurf mit deutschen Titeln anlegen. Für jede Route erzeugte HTML-Datei prüfen (FE-01, FE-11).
- [x] 1.4 (1.3) Lokalen Start und statische Vorschau dokumentieren. Befehle aus frischer Installation nachvollziehen und Buildentscheidung in docs/architecture.md im Projektstamm festhalten (FE-11).

## 2. Gemeinsames Layout

- [x] 2.1 (1.1) Tailwind und gemeinsame Farbvariablen in src/app.css einrichten. Helle und dunkle Systemvorgabe im Browser umschalten und Kontrast messen (FE-05).
- [x] 2.2 (1.3, 2.1) In +layout.svelte Logo, deutsche Dokumentsprache und Demo-Hinweis ergänzen. Alle Routen direkt öffnen und Kennzeichnung prüfen (FE-01).
- [x] 2.3 (2.2) Linkliste mit lokalen Lucide-Icons und aria-current erstellen. Beim Wechsel genau einen aktiven Link prüfen (FE-04).
- [x] 2.4 (2.3) Untere Navigation mit sicherem Rand und Inhaltsabstand gestalten. Bei 360 × 800 Zielflächen messen und letzte Zeile prüfen (FE-03).
- [x] 2.5 (2.3) Seitenleiste ab 768 px ergänzen. Bei 1280 × 800 alle Ziele per Tastatur erreichen und Fokus prüfen (FE-04).

## 3. Synthetische Daten

- [x] 3.1 (1.1) In src/lib typisierte Demozeitreihe und Beispielstationen anlegen. Test prüft Zeitspanne über ein Jahr, Lücke und die zwei letzten Werte aus FE-06 (FE-02, FE-08).
- [x] 3.2 (3.1) Deutsches Zahlen- und Zeitformat ergänzen. Tests prüfen Einheiten, Ortszeit, Schätzung und unbekannten Wert (FE-07, FE-10).
- [x] 3.3 (3.1) Letzte Messung und Differenz auswählen. Tests für unsortierte Daten, +12 cm und fehlende Vormessung ergänzen (FE-06).
- [x] 3.4 (3.1) Zeitraumfilter implementieren. Grenztage für 30 Tage, Jahr und Gesamt mit festem Enddatum testen (FE-08).

## 4. Übersicht und Detailseiten

- [x] 4.1 (2.2, 3.2, 3.3) Wassersäule, Zeitpunkt und Differenz auf der Übersicht darstellen. Beispielwerte mit FE-06 abgleichen.
- [x] 4.2 (4.1) Überdeckungen getrennt beschriften. Test mit geschätztem Stand und fehlender Pumpe erwartet keinen Ersatzwert (FE-07).
- [x] 4.3 (4.2) Schacht als schematisches SVG mit Textalternative ergänzen. Wasserlinie und Ausblenden unbekannter Marken prüfen (FE-06, FE-07).
- [x] 4.4 (2.2, 3.2) Messungsliste erstellen. Reihenfolge sowie Abstich und Wassersäule mit Beispieldaten vergleichen (FE-10).
- [x] 4.5 (2.2, 3.2) Messstellenansicht ergänzen. Pro Station letzten Zeitpunkt und Einheit prüfen (FE-10).
- [x] 4.6 (2.2) Aktive Systemdarstellung in Einstellungen anzeigen. Wechsel ohne Neuladen und ohne Speicheraktion prüfen (FE-05, FE-10).

## 5. Diagramm

- [x] 5.1 (3.1, 2.1) Gemeinsame SVG-Verlaufskomponente erstellen. Test prüft getrennte Linienabschnitte bei expliziter Lücke (FE-08).
- [x] 5.2 (5.1, 4.1, 3.4) Kurzverlauf der letzten 30 Tage einbetten. Letzten Punkt mit Hauptwert vergleichen (FE-06, FE-08).
- [x] 5.3 (5.1, 3.4, 2.2) Analyse mit zugänglicher Zeitraumwahl auf Basis von shadcn-svelte ergänzen. Alle drei Zeiträume gegen Filterergebnisse prüfen (FE-08).
- [x] 5.4 (5.2, 5.3, 4.4) Punktwahl mit Touch und Tastatur ermöglichen. Datum und Wert in beiden Diagrammen mit der Liste abgleichen (FE-09).

## 6. Integration

- [x] 6.1 (2.4, 2.5, 4.3, 4.5, 4.6, 5.4) Alle Seiten bei beiden Prüfgrößen und Farbschemata durchlaufen. Überlauf, Fokus, Beschriftungen und Kontrast dokumentieren (FE-01, FE-03, FE-04, FE-05).
- [x] 6.2 (6.1, 1.4) CI-Schritte unter Node 22 nachstellen, dist statisch ausliefern und jede Route neu laden. Build-Inhalte und Netzwerkanfragen auf private oder fremde Quellen prüfen (FE-02, FE-11).
- [x] 6.3 (6.2) Prüfungen für FE-01 bis FE-11 zuordnen und openspec validate --all --strict im Projektstamm ausführen. Status erst nach vollständiger Prüfung auf Umgesetzt setzen.
