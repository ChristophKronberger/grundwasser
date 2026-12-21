# Tasks

## 1. Quellen und Entscheidungen

- [x] 1.1 Offizielle Downloads und Nutzungsbedingungen prüfen. Originalexporte privat auf Kennungen, Zeiträume, Einheiten, Bezug, Status und Lücken untersuchen. Quellenangaben ohne Stationsbezug dokumentieren (GW-03, GW-06, GW-11).
- [x] 1.2 Tagesgrenzen, Zweijahresstichtag, Gewichtung, Mindestabdeckung und Quellenpriorität anhand der Exporte festlegen. Synthetische Grenzfälle einschließlich Schaltjahr ergänzen (GW-08 bis GW-11).
- [x] 1.3 Speicherbedarf, Laufzeit und AWS-Kosten abschätzen, Intervalle und Persistenz wählen und in docs/architecture.md begründen. Nach Klärung der relevanten Fragen die Spezifikation auf **Bereit** setzen.

## 2. Lokaler Import

- [x] 2.1 Private Auswahl und Stationszuordnung umsetzen. Filter, leere Konfiguration und bereinigte Fehlerausgaben automatisiert testen (GW-01, GW-02).
- [x] 2.2 Manuellen eHYD-CSV-Import, automatischen OÖ-Abruf und normalisierte Zeitreihen entwickeln. Historie, Lücken, Abruffehler, Zeitumrechnung, Fehlwerte, Offline-Wiederholung und unklare Zuordnung mit synthetischen Exporten testen (GW-03, GW-04, GW-06, GW-12, GW-13).
- [x] 2.3 Komprimiertes Archiv und Revisionsfolge implementieren. Wiederaufbau, überlappende Abrufe und verspätete Korrekturen automatisiert vergleichen (GW-05, GW-07).
- [x] 2.4 Verdichtung implementieren und Mittelwerte, Alterswechsel, Abbruch mit Wiederholung, fehlende Stunden und konkurrierende Quellen testen (GW-08 bis GW-11).

## 3. Betrieb und Abnahme

- [ ] 3.1 Privates S3-Archiv und geplante Serverless-Abrufe reproduzierbar bereitstellen. Auswahl über GitHub Actions Secrets übergeben und mit synthetischen Kennungen öffentliche Logs und Artefakte auf Offenlegung prüfen (GW-01, GW-02).
- [ ] 3.2 Zugriffsschutz, Wiederanlauf nach Abruffehler und Wiederaufbau aus S3 reproduzierbar nachweisen (GW-04, GW-05).
- [ ] 3.3 Nachweise für GW-01 bis GW-15 dokumentieren, Diff und neue Dateien auf Standortbezug und Geheimnisse prüfen und erst nach vollständiger Abnahme den Status **Umgesetzt** vergeben.

## Prüfnachweise

- GW-01, GW-02, GW-04 und GW-13 werden lokal mit StationsTest, SourcesTest und ImporterTest geprüft. Der Fehlertest simuliert einen fehlgeschlagenen Abruf und prüft die unveränderte Ausgabe sowie einen erfolgreichen Wiederholungsversuch.
- GW-03, GW-05 bis GW-07 und GW-12 werden mit SourcesTest und ImporterTest geprüft. Der Wiederaufbau prüft die Prüfsumme, überlappende Exporte, spätere Revisionen und den Abbruch bei beschädigten Daten.
- GW-08 bis GW-11 einschließlich der Unterfälle werden lokal durch SeriesViewTest und ImporterTest abgedeckt. Ausführung aller lokalen Tests mit `mvn -f backend/pom.xml verify`.
- Die CDK-Prüfung `npm run test:infra` untersucht die erzeugte CloudFormation-Vorlage auf S3-Zugriffsschutz, Aufbewahrung, DynamoDB-Schlüssel, Lambda-Konfiguration und den stündlichen Scheduler. Ein nativer Linux-ARM64-Build mit Quarkus und Podman war erfolgreich. Der Java-Importer hat in einem temporären Linux-Container den laufenden OÖ-Export erfolgreich abgerufen, archiviert und verarbeitet. Die anschließende Statusabfrage meldete einen aktuellen Datenstand. Der macOS-Java-Vertrauensspeicher erfordert für den direkten Abruf eine gesonderte Prüfung der Zertifikatskette.
- Für GW-01, GW-02, GW-04, GW-05, GW-14 und GW-15 stehen die Prüfungen im Zielsystem aus. Mit synthetischer Konfiguration den PR-Lauf ohne AWS-Rechte und die Deployments auf main prüfen. Öffentliche Logs und Build-Artefakte auf die synthetischen Kennungen durchsuchen. Zugriff ohne Berechtigung auf S3 muss scheitern. Bei einem simulierten Ausfall letzten Datenstand prüfen, erneut abrufen und auf Duplikate kontrollieren. Für den Wiederaufbau mit berechtigter Rolle die Objekte unter `raw/` in ein leeres privates Archiv kopieren, `rebuild` am selben MEZ-Stichtag ausführen und Zeitreihen und Quellenstatus mit dem Referenzlauf vergleichen.
