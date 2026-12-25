# Anforderungen

Die Anforderungen beschreiben den angestrebten Funktionsumfang. Konkrete technische Ausgestaltung und Reihenfolge können im Zuge der Entwicklung präzisiert werden.

## Funktionale Anforderungen

| ID | Anforderung | Abnahmekriterium |
| --- | --- | --- |
| F-01 | Regionale öffentliche Grundwassermessstellen auswählen und verwalten. | Die Auswahl kann über öffentliche Stationskennungen konfiguriert werden und enthält Herkunft und relevante Stammdaten. |
| F-02 | Aktuelle OGD-Messdaten automatisiert abrufen. | Ein wiederholbarer geplanter Import lädt die verfügbaren Daten der ausgewählten Messstellen und dokumentiert Erfolg oder Fehler. |
| F-03 | Historische Grundwassermessdaten übernehmen. | Vorhandene historische Reihen können mit Quellenangabe, Messgröße, Einheit, zeitlicher Auflösung und Zeitraum importiert werden. |
| F-04 | Langfristiges Datenarchiv aufbauen. | Rohdaten und Metadaten bleiben nachvollziehbar abrufbar. Normalisierte Zeitreihen können daraus wiederhergestellt werden. |
| F-05 | Eigene manuelle Messungen erfassen. | Zeitpunkt, Wert, Einheit, Messbezug und Messmethode lassen sich im geschützten Bereich speichern und bei Bedarf nachvollziehbar korrigieren. |
| F-06 | Eigene Messungen mit öffentlichen Messreihen vergleichen. | Vergleichbare Daten lassen sich im gleichen Zeitbereich visualisieren. Die Höhenreferenz, Einheit und Aggregation sind erkennbar. |
| F-07 | Eigenen Brunnen dokumentieren. | Ein geschütztes Brunnenprofil enthält technische Angaben und ermöglicht die Dokumentation von Messmethodik, Wartung und relevanten Ereignissen. |
| F-08 | Daten auswerten. | Die Entwicklung des Grundwasserstands, jüngste verfügbare Werte, historische Verläufe und erkennbare Lücken sind darstellbar. |
| F-09 | Daten exportieren. | Messreihen können in einem dokumentierten, maschinenlesbaren Format ausgegeben werden. Private Daten bleiben auf autorisierte Nutzer beschränkt. |

## Qualitätsanforderungen

| ID | Anforderung | Abnahmekriterium |
| --- | --- | --- |
| Q-01 | Datenkonsistenz | Wiederholte Abrufe erzeugen keine Duplikate. Fehlwerte werden korrekt behandelt und nachträgliche Änderungen bleiben nachvollziehbar. |
| Q-02 | Nachvollziehbarkeit | Quellen, Messzeitpunkte, Abrufzeitpunkte, Einheiten und verfügbare Qualitätsangaben sind erhalten. |
| Q-03 | Zuverlässigkeit | Zeitweilige Abruffehler können wiederholt werden. Datenlücken und ein veralteter Datenstand sind erkennbar. |
| Q-04 | Datenschutz | Standort, Zugangsdaten, Profil, Revisionen und eHYD bleiben privat. Die ausdrücklich freigegebene Messreihe mit Datum, Uhrzeit, Abstich und berechneten Wasserständen sowie ausgewählte OÖ-Werte sind online lesbar. Reale Messreihen bleiben aus dem Repository ausgeschlossen. |
| Q-05 | Langfristige Nutzbarkeit | Archiv und Zeitreihen bleiben unabhängig vom Frontend exportierbar. Ein Wiederaufbau aus den Rohdaten ist überprüfbar. |
| Q-06 | Kosten | Der Betrieb ist auf niedrige laufende Kosten ausgelegt. Erwartete AWS-Kosten und relevante Grenzen werden vor dem Deployment abgeschätzt. |
| Q-07 | Wartbarkeit und Lernen | Der Serverless-Datenabruf ist nachvollziehbar, lokal testbar und reproduzierbar deploybar. Architekturentscheidungen werden dokumentiert. |
| Q-08 | Lizenz und Quellenangabe | Für jede verwendete Quelle sind Herkunft, Nutzungsbedingungen und gegebenenfalls notwendige Quellenangaben dokumentiert. |

## Umsetzung in Etappen (Vorschlag)

1. **Daten kennenlernen.** Eine öffentliche Quelle und geeignete Messstellen auswählen, Beispielexporte und historische Daten prüfen, Einheiten, Zeitbezug und Qualität dokumentieren.
2. **Lokaler Prototyp.** Quelle abrufen, parsen, Rohdaten archivieren und konsistente Zeitreihen erzeugen. Wiederholbarkeit und Überlappungen testen.
3. **Serverless-Import.** Eine Lambda-Funktion für den Abruf erproben, gegebenenfalls in Quarkus Native. Zeitplanung, Fehlerbehandlung, Datenspeicherung und Kosten bewerten.
4. **Historie und Darstellung.** Historische Reihen ergänzen und öffentliche Messdaten visualisieren.
5. **Private Daten.** Geschützte Erfassung eigener Messungen und Brunnendokumentation sowie Vergleichsfunktionen ergänzen.

## Noch zu klären

- Welche Region und welche öffentlichen Referenzmessstellen sollen beobachtet werden?
- Welche historischen Messreihen sind verfügbar und in welcher zeitlichen Auflösung?
- Wie werden eigene Messungen durchgeführt und gegen welchen Bezugspunkt werden sie gemessen?
- Welche Daten und Dokumente sind für das private Brunnenprofil erforderlich?
- Welche Visualisierungen und Zugriffswege werden benötigt?
- Welche AWS-Kosten sind langfristig akzeptabel und welche Kontingente stehen zur Verfügung?
- Welche konkrete Architektur eignet sich auf Basis des Prototyps?
