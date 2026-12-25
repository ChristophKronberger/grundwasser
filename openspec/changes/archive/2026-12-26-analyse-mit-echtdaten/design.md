# Design

Status **Umgesetzt**. Keine offenen Produktfragen für AN-01 bis AN-08.

## Context

Die Analyse importiert readings aus frontend/src/lib/demo.ts. GET /stations liefert nur den jüngsten Stationswert. GET /stations/history liefert private eHYD-Monatsfenster bis 120 Monate. Die Betreiber-API für Messungen kennt die jeweils gültige Bauphase. Die reale Verfügbarkeit hängt vom Eingang der manuellen Daten, dem Beginn des laufenden Archivs und den tatsächlich hochgeladenen CSV-Dateien ab.

Die bereits ausgelieferten Changes messstellen-in-pegel und historische-messstellendaten bilden die Grundlage. Vor der Archivierung dieses Changes deren Specs synchronisieren und zuerst die Vorgänger archivieren. Insbesondere existiert pegel-stations bislang nur als Delta. Das neue Delta ersetzt später die verbleibende Demo-Vorgabe aus MS-04. Die bereits erledigten Vorgänger bleiben unverändert.

## Goals / Non-Goals

Der Betreiber soll erkennen, wie sich die Reserve über der Saugstelle parallel zu den Stationen verändert. Die Analyse bleibt lesend. Keine automatische Korrelation, Prognose, Interpolation oder Gleichsetzung der Höhenbezüge. Die Übersicht behält ihre eigene Zeitraumwahl.

## Decisions

1. Zwei neue geschützte GET-Routen im Stationshandler. /stations/coverage liefert je konfigurierter Station und Auflösung die erste und letzte belegte Periode. Per sortierter DynamoDB-Query in beide Richtungen mit kleinen Seiten nach gültigen Randwerten suchen. Leere Reihen ausweisen. Keine Scans. /stations/series liefert ausschließlich OÖ-Daten für from und to als inklusive MEZ-Kalendertage, höchstens 31 Tage pro Anfrage. JWT, Betreiberprüfung, no-store und SSM-Auswahl wiederverwenden. Keine freie Stationskennung. IAM für Query um #DAY ergänzen. Bestehende Antworten bleiben kompatibel.
2. #HOUR und #DAY je Fenster nach Schlüssel paginieren. Bei Überschneidungen hat der verdichtete Tag Vorrang. Für 30 Tage verfügbare Stunden anzeigen, für längere Ansichten vorhandene Stunden pro MEZ-Tag gleich gewichtet mitteln. Fehlende Stunden, unvollständige Tage und Lücken kennzeichnen. Kalenderdaten für Monate beibehalten, Stunden zur Anzeige nach Europe/Vienna umrechnen. Öffentliche Angaben aus docs/data-sources.md übernehmen.
3. Im Frontend GET /measurements und Abdeckung unabhängig laden. Nutzbare Wassersäule mit der bestehenden Logik der Übersicht bestimmen. Den neuesten tatsächlichen Wert aller Reihen als Zeitanker verwenden, bei Monatsmitteln das Intervallende bis maximal heute. 30 Tage einschließlich Endtag, ein Kalenderjahr rückwärts mit exklusiver Untergrenze oder Gesamt ab der frühesten belegten Periode. Fenster ohne Überlappung überspringen, eHYD in maximal 120 Monaten je Anfrage laden. Anfragen begrenzt parallel ausführen und beim Verlassen abbrechen. Teilfehler pro Reihe anzeigen. Bei fehlgeschlagener Abdeckung bleibt die manuelle Reihe bedienbar.
4. Übereinanderliegende Diagramme mit gemeinsamer horizontaler Zeitachse und eigenen beschrifteten Skalen für Brunnen, OÖ und eHYD vermeiden einen irreführenden absoluten Höhenvergleich. Kennung und Legende pro Station. Nur benachbarte Intervalle derselben Reihe verbinden. Monatsmittel als Intervall beschriften. Auswahl auch über eine per Tastatur bedienbare Werteliste. Header, Demo-Importe und Dokumentation bereinigen. Synthetische Daten bleiben in Testdateien.
5. Die beiden neuen Routen vor dem Frontend ausrollen. Erst die Stationsfunktion und Infrastruktur prüfen, danach den statischen Build veröffentlichen. Bei Rücknahme zuerst die Oberfläche zurücksetzen.

## Risks / Trade-offs

Gesamt kann zahlreiche Abfragen auslösen. Abdeckungsgrenzen, Abbruch, begrenzte parallele Fenster und sitzungsgebundene Wiederverwendung minimieren sie. Bei einer Jahresansicht sind pro Station bis zu zwölf 31-Tage-Fenster nötig. API-Kosten, Speicherverbrauch und Darstellung mit langer synthetischer Reihe prüfen. Die Herkunft der bestehenden Messdaten und das private Zugriffsmodell bleiben unverändert.
