# Design

## Context

Die vorhandenen Workflows prüfen unter Node 22 ein eigenständiges npm-Projekt und verpacken den Inhalt von frontend/dist für Amplify Hosting. Eine private Browser-API fehlt. Die Brunnenlogik liegt im Java-Backend.

## Goals / Non-Goals

Die Demo soll auf einem kleinen Bildschirm den letzten Messstand erklären und am Desktop längere Verläufe zeigen. Sie bleibt ohne Login öffentlich vorführbar. Kein Zugriff auf S3, lokale Privatdateien oder echte Stationen. Kein Service Worker, Manifest oder Schreibzugriff.

## Decisions

### Statische Seiten

SvelteKit mit TypeScript und adapter-static in frontend/ mit eigener package-lock.json. Alle Routen vorab als Verzeichnisse mit index.html erzeugen, damit Neuladen ohne Serverlogik funktioniert. Gemeinsames Layout für /, /messungen/, /messstellen/, /analyse/ und /einstellungen/. Die bestehende Pipeline weiterverwenden. Keine zweite Build-Stufe oder neue Infrastruktur.

### Gestaltung und Bedienung

Tailwind CSS mit gemeinsamen Farbvariablen, gezielt eingesetzte shadcn-svelte-Komponenten und lokal gebündelte Lucide-Icons. Eigene SVG-Wortbildmarke mit Schacht und Wasserlinie. Petrol (#0F766E), Wasserblau (#0284C7) und helles Blaugrau (#F5F9FA) als Ausgangspalette, dunkle Varianten über prefers-color-scheme. Systemschrift spart externe Downloads. Kontrastziel für normalen Text mindestens 4,5 zu 1.

Mobil eine Spalte mit unterer Navigation, Platz für sichere Bildschirmränder und kurze sichtbare Beschriftungen. Ab 768 CSS-Pixeln Seitenleiste und flexibles Raster. Aktive Links mit aria-current und Formkennzeichnung. Vollständige Bezeichnungen für assistive Technik.

### Daten und Darstellung

Ein typisiertes lokales Modul stellt fertig berechnete Anzeigewerte bereit. Keine zweite fachliche Brunnenberechnung in TypeScript. Synthetische Daten über mehr als ein Jahr, einschließlich expliziter Lücke, Schätzung und unbekannter Werte. Kalenderdaten für Europe/Vienna ausgeben. Differenz aus den zwei letzten vergleichbaren Werten, sonst Hinweis statt Null. Der schematische SVG-Ausschnitt zeigt den unteren Schacht mit beschrifteten Marken und Textalternative.

Für die kleine Datenmenge genügt ein gemeinsames SVG-Liniendiagramm anstelle einer zusätzlichen Diagrammbibliothek. Direkt auswählbare Punkte oder zugängliche Vor-/Zurück-Tasten liefern denselben Textwert. 30 Tage umfassen den letzten Tag und 29 Vorgängertage, ein Jahr die letzten zwölf Kalendermonate bis einschließlich Endtag mit exklusiver Untergrenze. Nur die Analyse filtert. Keine Verbindung über explizite Lücken.

## Risks / Trade-offs

- Eine Demo kann wie ein Livewert wirken. Auf jeder Seite Demo-Hinweis und feste Messzeit statt relativer Aktualität.
- Fünf mobile Ziele brauchen Platz. Bei Engpässen kurze Labels mit vollständigem zugänglichem Namen und Prüfung auf schmalen Geräten.
- Ein öffentlicher Build ist einsehbar. Nur synthetische Module importieren und das erzeugte Paket sowie Netzwerkanfragen prüfen.

## Migration Plan

Lokal aus dist testen, danach regulären CI-Build nutzen. Bei Problemen vorheriges statisches Paket erneut ausliefern. Vor echten Daten ist ein separater Change für Anmeldung und geschützte Schnittstellen erforderlich.

## Open Questions

Keine blockierenden Fragen. Die spätere API und die Bibliothekswahl für umfangreiche Analysen bleiben offen.
