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

- [x] 3.1 Privates S3-Archiv und geplante Serverless-Abrufe reproduzierbar bereitstellen. Auswahl über GitHub Actions Secrets übergeben und mit synthetischen Kennungen öffentliche Logs und Artefakte auf Offenlegung prüfen (GW-01, GW-02).
- [x] 3.2 Zugriffsschutz, Wiederanlauf nach Abruffehler und Wiederaufbau aus S3 reproduzierbar nachweisen (GW-04, GW-05).
- [x] 3.3 Nachweise für GW-01 bis GW-15 dokumentieren, Diff und neue Dateien auf Standortbezug und Geheimnisse prüfen und erst nach vollständiger Abnahme den Status **Umgesetzt** vergeben.

## Prüfnachweise

- **GW-01, GW-02 (Auswahl, Datenschutz, fehlende Konfiguration):** Lokal mit `StationsTest`, `SourcesTest` und `ImporterTest` (`mvn -B -f backend/pom.xml verify`) geprüft. Im Zielsystem (`eu-north-1`) übergibt `deploy-backend.yml` das GitHub Environment Secret `STATION_IDS` nach Formatprüfung (`^[0-9]{6}(,[0-9]{6})*$`) über OIDC an den SSM SecureString `/grundwasser/main/stations`. Ein Live-Aufruf von `grundwasser-main-importer` ohne vorhandenen Parameter brach mit neutralem `IMPORT_FAILED` ohne S3-Upload ab. Eine Suche über sämtliche öffentlichen GitHub-Actions-Logs (`CI`, `Deploy backend` inkl. PR #1 und Run `50904616942`), das Artefakt `native-lambda` und die Lambda-CloudWatch-Logs ergab 0 Fundstellen der konfigurierten Kennung, stationsbezogener URLs oder Messdaten.
- **GW-03, GW-06, GW-07, GW-12, GW-13 (Historie, Zeitzonen, Fehlwerte, Revisionen, Zuordnung):** Lokal mit `SourcesTest` und `ImporterTest` automatisiert geprüft (eHYD-Monatsmittel und `Lücke` ohne künstliche Werte, OÖ-Export mit festem `UTC+1` und Fehlwert `-777`, Überlappung und spätere Korrektur mit Revisionsfolge, lokaler idempotenter eHYD-CSV-Import ohne Netzwerkzugriff, `STATION_MISMATCH` ohne Stationsangaben).
- **GW-04 (Temporärer Ausfall und Wiederanlauf):** Lokal mit `ImporterTest` sowie live auf `grundwasser-main-importer` geprüft. Während eines simulierten Ausfalls blieben DynamoDB `IMPORT_STATUS/LATEST` (`2026-12-21T21:28:43.534363445Z`), Tabellenbestand (49 Elemente) und S3-Archiv (1 Objekt) unverändert. Nach Wiederherstellung aktualisierte der Lauf `IMPORT_STATUS/LATEST` (`2026-12-21T21:30:32.517078573Z`), archivierte den neuen Export (2 Objekte) und hielt den DynamoDB-Bestand ohne Duplikate konstant bei 49 Elementen. Der stündliche EventBridge Scheduler (`rate(1 hour)`, `MaximumRetryAttempts: 2`) ist `ENABLED` und führte im Fehlerfall zwei automatische Wiederholungen aus.
- **GW-05 (Zugriffsschutz und Wiederaufbau aus S3):** Lokal mit `ImporterTest` (Prüfsumme, Überlappung, Revisionen, Abbruch bei beschädigten Daten) sowie im Zielsystem geprüft. Der S3-Archiv-Bucket ist privat (`aws s3api head-bucket --no-sign-request` und HTTPS-GET liefern `403 Forbidden`, alle vier Public-Access-Block-Flags aktiv, HTTPS-Only-Bucket-Policy, `RemovalPolicy.RETAIN`). Alle Objekte unter `raw/` wurden mit berechtigter Rolle in ein leeres privates Verzeichnis kopiert, per SHA-256 bytegenau verifiziert, am selben MEZ-Stichtag mit `Importer rebuild` neu aufgebaut und zeilenweise mit DynamoDB verglichen (48/48 Punkte identisch in Wert, Qualität, Stunden- und Messanzahl; `Importer status` meldete `OOE_AGE_SECONDS`).
- **GW-08 bis GW-11 (einschließlich GW-09a, GW-09b, GW-10a, GW-10b):** Lokal durch `SeriesViewTest` und `ImporterTest` vollständig abgedeckt (Stundenmittel, Zweijahresgrenze inkl. Schaltjahrstichtag 29.02.2028 MEZ und Sommer-Tageswechsel 22:59/23:00 UTC, unvollständige/leere Tage, eine belegte Stunde, unterschiedliche Messdichte, überlappende Quellen eHYD/OÖ). Die CDK-Vorlage wird mit `npm run typecheck && npm run test:infra` geprüft.
- **GW-14 (Getrennte Berechtigungen auf PRs):** PR #1 (`aws-deploy-hardening` -> `main`) löste ausschließlich `CI/verify (pull_request)` (Run `50904167419`, erfolgreich in 1m23s) ohne AWS-Rolle, ohne Environment `backend` und ohne private Stationskonfiguration aus.
- **GW-15 (Veröffentlichung über OIDC auf main):** Der Merge auf `main` führte `Deploy backend` (Run `50904616942`) vollständig erfolgreich aus (Linux-x86-64-Native-Build `native-lambda` in 3m31s, OIDC-Rollout in 34s mit `ssm:PutParameter`, `lambda:UpdateFunctionCode` und `aws lambda wait function-updated`). Fehlgeschlagene Rollouts (nachgewiesen u. a. in Run `50901922633` vor IAM-/Waiter-Anpassung) melden den Workflow-Lauf als Fehler. Das statische Frontend (`frontend/`, `deploy-frontend.yml`) liegt gemäß Proposal außerhalb dieses Changes.
