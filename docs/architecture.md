# Architektur

## Ausgangslage

Das Projekt beginnt mit einem Datenimport und einem langfristigen Archiv für öffentliche Grundwasserzeitreihen. Der Serverless-Betrieb ist ein Lernziel. AWS wird als Hosting-Option bevorzugt, wobei laufende Kosten möglichst gering sein sollen.

Die folgende Architektur ist ein Arbeitsentwurf. Die endgültige Auswahl der Komponenten erfolgt nach Prüfung der Datenquellen und einem kleinen Prototyp.

## Logischer Datenfluss

```mermaid
flowchart TD
    OGD["Open Data Land OÖ"] --> FETCH["Regelmäßiger Abruf"]
    FETCH --> RAW["Rohdatenarchiv"]
    HIST["Historische Zeitreihen"] --> RAW
    RAW --> IMPORT["Validieren und normalisieren"]
    IMPORT --> SERIES["Öffentliche Zeitreihen"]
    MANUAL["Manuelle Brunnenmessungen"] --> PRIVATE["Geschützte Datenhaltung"]
    WELL["Private Brunnendokumentation"] --> PRIVATE
    SERIES --> ANALYSIS["Auswertung und Vergleich"]
    PRIVATE --> ANALYSIS
    ANALYSIS --> UI["Geschützter Ansichtszugriff für private Daten"]
    SERIES --> PUBLIC["Öffentliche Ansicht (optional)"]
```

Der Import kann zunächst lokal entwickelt und ausgeführt werden. Die Datenquellen liefern unter anderem überlappende Exporte. Das Archiv soll die Originaldaten mit Abrufzeitpunkt und Herkunft aufbewahren. Aus diesen Daten lassen sich die normalisierten Zeitreihen wiederherstellen.

## AWS-Aufbau für den Datenimport

| Aufgabe | Entscheidung | Begründung |
| --- | --- | --- |
| Abruf | EventBridge Scheduler stündlich, Quarkus Native auf Lambda | Das rollierende 48-Stunden-Fenster erlaubt Wiederholungen. Die tägliche Verdichtung läuft beim ersten erfolgreichen Abruf des neuen MEZ-Tages mit. |
| Archiv | Privates S3 mit GZIP | Die Stichprobe schrumpfte von rund 85 KB auf 10 KB je Export. |
| Zeitreihen | DynamoDB On-Demand | Stationskennung und Auflösung als Partitionsschlüssel, Zeitpunkt als Sortierschlüssel für Bereichsabfragen ohne Scan. |
| Anzeige | Amplify Gen 2, AppSync und Cognito | Authentifizierte Zeitreihenabfragen für ein statisches Frontend auf Amplify Hosting. |
| Auslieferung | GitHub Actions mit OIDC, Amplify Gen 2 und CDK | Native Builds und statische Dateien werden auf Linux-Runnern erzeugt. |

Die technische Möglichkeit, eine native Java-Anwendung in Lambda auszuführen, ist in der offiziellen [Quarkus-Anleitung für AWS Lambda](https://quarkus.io/guides/aws-lambda/) beschrieben. Für Quarkus Native sollen Entwicklungsaufwand, Build-Zeit, Deployment, Startzeit, Speicherbedarf und Kosten anhand eines kleinen Abrufprototyps bewertet werden.

## Datenhaltung und Import

### Logisches Datenmodell (Entwurf)

| Entität | Wesentliche Inhalte |
| --- | --- |
| Messstelle | Quellenkennung, Messstellen-ID, öffentliche Beschreibung, Grundwassergebiet, dokumentierte Einheit und Höhenreferenz, soweit verfügbar |
| Beobachtung | Messstellenbezug, Messzeit in UTC, Originalzeit und Zeitbezug, Messgröße, Wert und Einheit, gegebenenfalls Aggregationsintervall, Qualitätsstatus und Herkunft |
| Import | Quelle, Abrufzeit, Originaldatei bzw. Archivverweis, Prüfsumme, Parser-Version und Ergebnis |
| Private Messung | Interne Brunnen-ID, Messzeit, gemessener Abstand oder Wasserstand, Messbezug, Methode und optionale private Beobachtungen |
| Private Brunnendokumentation | Interne Brunnen-ID, technische Stammdaten, Bezugspunkt, Messmethodik, Wartung und Ereignisse |

Originaleinheiten und ursprüngliche Zeitstempel bleiben für die Kontrolle erhalten.

### Verlässlicher Import

1. Export abrufen und die Quelldatei mit Metadaten und Prüfsumme sichern.
2. Struktur, Kennungen, Messzeitpunkte, Werte, Einheiten und Statusinformationen prüfen.
3. Messzeitpunkte gemäß Quelle in UTC überführen. Fehlwerte als fehlend behandeln.
4. Beobachtungen über Quelle, Messstellen-ID, Messgröße, Zeitstempel und gegebenenfalls Aggregationsintervall identifizieren. Überlappende Exporte idempotent verarbeiten.
5. Nachträgliche Wertänderungen als Revision mit Herkunft dokumentieren. Eine konsistente Auswertungsansicht bereitstellen und das Original erhalten.
6. Importergebnis sowie letzte erfolgreiche Aktualisierung und erkannte Lücken erfassen. Bei temporären Fehlern begrenzt erneut versuchen und Wiederverarbeitung ermöglichen.

Rohdaten können abschnittsweise komprimiert und exportierbar aufbewahrt werden. Ein erfolgreicher Import darf auch bei Wiederholung oder gleichzeitigen Läufen keine doppelten Beobachtungen in der Auswertungsansicht erzeugen.

### Fachlicher Vergleich

Für den Vergleich manueller und öffentlicher Messungen sind ein gemeinsamer Zeitbezug und kompatible Messgrößen nötig. Bei einer Abstichmessung ab einem Bezugspunkt mit bekannter absoluter Höhe lässt sich die Wasserstandshöhe als Bezugspunkthöhe minus gemessenem Abstand berechnen. Voraussetzung sind dieselbe Einheit und ein dokumentiertes Höhenbezugssystem.

Ohne gemeinsamen Höhenbezug können relative Änderungen gegenüber einem definierten Ausgangswert betrachtet werden. Die Eignung von Vergleichsstellen hängt unter anderem von Grundwasserkörper, räumlicher Nähe, Messstellenausbau und lokalen Einflüssen wie Pumpbetrieb ab.

## Schutz privater Daten

Private Messungen, Brunnendaten und gegebenenfalls Standortinformationen werden in einem geschützten Speicher gehalten, mit getrenntem Zugriff zu öffentlichen Messdaten und veröffentlichbaren Auswertungen. Die Zugriffstrennung muss auch für Frontend, Exporte, Backups, Protokolle und API-Antworten gelten.

AWS-Zugriffsrechte sollen auf das jeweils erforderliche Minimum beschränkt sein. Öffentlicher Speicherzugriff ist nur für ausdrücklich freigegebene Inhalte vorgesehen. Zugangsdaten werden außerhalb von Git verwaltet.

## Betrieb und Kosten

Das Ziel ist ein möglichst kostenloser oder sehr günstiger Dauerbetrieb. Kostenlose AWS-Kontingente und Guthaben hängen vom Konto, den Diensten und den jeweils geltenden Bedingungen ab. Vor dem Deployment werden Abrufhäufigkeit, Lambda-Laufzeit, Archivwachstum, Speicheranfragen, Datenübertragung sowie Protokollierung abgeschätzt.

Mögliche Kostenmaßnahmen sind ein angemessenes Abrufintervall, komprimierte Archivdateien, begrenzte Log-Aufbewahrung, sparsame Abfragepfade und Budgetbenachrichtigungen. Das Langzeitarchiv soll unabhängig vom Ablauf eines kostenlosen Kontingents erhalten und exportierbar bleiben.

Offizielle Preisübersichten: [AWS Lambda](https://aws.amazon.com/lambda/pricing/), [EventBridge](https://aws.amazon.com/eventbridge/pricing/), [Amazon S3](https://aws.amazon.com/s3/pricing/) und [AWS Free Tier für Serverless](https://aws.amazon.com/free/serverless/).

## GitHub Actions

Die CI prüft OpenSpec und die vorhandenen Teilprojekte auf Pull Requests und auf main. Für die Veröffentlichung werden Änderungen in den jeweiligen Quellverzeichnissen auf main oder ein manueller Start auf main ausgewertet. Für die erstmalige Bereitstellung zuerst das Backend und danach das Frontend ausführen.

- Backend-Build mit Java 21 und Maven aus `backend/pom.xml`. GitHub Actions baut und prüft das native Lambda-Paket als Artefakt `native-lambda`. Das CDK-Konstrukt in `amplify/backend.ts` verwendet `backend/target/function.zip`. Die erstmalige Infrastrukturinstallation mit Amplify Gen 2 und CDK sowie spätere Infrastrukturänderungen erfordern eine berechtigte AWS-Administratoridentität. Das Build-Artefakt aus GitHub wird dafür an den erwarteten Pfad geladen.
- Frontend-Build mit `npm ci` und `npm run build` in `frontend/`. Die statische Ausgabe unter `dist/` muss eine `index.html` enthalten. Die Hosting-App benötigt einen manuellen Branch main ohne Git-Anbindung. Die Pipeline lädt dessen ZIP per Deployment-API hoch und prüft den Abschluss. Öffentliche API-Konfiguration beim Build bereitstellen. Die Stationsauswahl gehört ausschließlich ins Backend.
- In GitHub die Environments `backend` und `frontend` auf main beschränken. Jeweils `AWS_ROLE_ARN` und `AMPLIFY_APP_ID` als Environment-Variablen für das passende Ziel setzen. Im Backend zusätzlich das Environment-Secret `STATION_IDS` mit sechsstelligen Kennungen, durch Kommas getrennt, hinterlegen.
- In AWS pro Rolle den GitHub-OIDC-Anbieter auf Audience `sts.amazonaws.com` und das Environment-Subject (`repo:OWNER/REPOSITORY:environment:backend` bzw. bei aktivem unveränderlichem GitHub-Subject `repo:OWNER@<owner-id>/REPOSITORY@<repo-id>:environment:backend`, analog `frontend`) beschränken. Die Branch-Beschränkung in GitHub ist erforderlich, da das Environment im Subject steht. Nur die Hosting-Rolle braucht CreateDeployment, StartDeployment und GetJob für das Hosting-Ziel. Die Backend-Rolle erhält ausschließlich UpdateFunctionCode und GetFunctionConfiguration für `grundwasser-main-importer` sowie PutParameter für `/grundwasser/main/stations`. Sie besitzt keine IAM- oder CloudFormation-Deploymentrechte. Für das Warten auf den Rollout nutzt der Workflow `aws lambda wait function-updated` (GetFunctionConfiguration). Nur die Importfunktion soll den SecureString zur Laufzeit entschlüsselt lesen.
- Nach erfolgreicher Erstinstallation die Environment-Variable `IMPORTER_FUNCTION_NAME` auf `grundwasser-main-importer` setzen. Bis dahin erzeugt der Workflow ausschließlich das Build-Artefakt. Weitere reguläre Deployments aktualisieren den Funktionscode per OIDC und prüfen den Abschluss des Updates. IAM- und Infrastrukturänderungen erfolgen separat mit einer berechtigten AWS-Administratoridentität. Auf Konten mit einem initialen Lambda-Parallelitätslimit von 10 entfällt `ReservedConcurrentExecutions`; der stündliche Scheduler, das 2-Minuten-Timeout und idempotente DynamoDB- und S3-Schreibvorgänge sichern den Ablauf ab.
- Die Zielregion ist Stockholm (`eu-north-1`), entsprechend dem bestehenden AWS-Projekt. Die Zielressourcen und die OIDC-Vertrauensbeziehung müssen vor dem ersten Deployment existieren.
- Die CI prüft die synthetischen Importtests und die CDK-Vorlage mit `npm run test:infra` nach dem Maven-Build. Die Deployment-Pipeline baut für Linux x86-64. Der lokal auf macOS mit Podman erzeugte ARM64-Build dient der Build-Prüfung.
- Die CloudFormation-Ausgaben `ArchiveBucketName` und `SeriesTableName` identifizieren die privaten Datenressourcen. DynamoDB enthält unter `series=IMPORT_STATUS` und `time=LATEST` den Zeitpunkt des letzten vollständig verarbeiteten Abrufs. Aus dieser Zeit kann die Datenaktualität abgeleitet werden. Archivobjekte lassen sich mit einer berechtigten AWS-Rolle für den lokalen Wiederaufbau herunterladen.

[Amplify Gen 2 in eigenen Pipelines](https://docs.amplify.aws/react/deploy-and-host/amplify-hosting/custom-pipelines/) · [Statisches Hosting](https://docs.aws.amazon.com/amplify/hosting/userguide/manual-deploys.html)

## Kostenrahmen

Planungsannahme für Stockholm bei einer Messstelle und privater Nutzung. 730 Aufrufe mit 512 MiB und drei Sekunden pro Monat ergeben 1.095 GB-Sekunden. Im realen Betrieb in `eu-north-1` maß Quarkus Native rund 338 ms Kaltstart (145 ms Quarkus-Start), 1,33 s Laufzeit, 93 MB Spitzenspeicher und rund 10,3 KB je komprimiertem Export – deutlich unter den Planungsannahmen. Das Archiv wächst bei stündlicher Ablage um rund 90 MB pro Jahr. Zwei Jahre umfassen rund 17.520 Stundenwerte, danach kommen jährlich 365 bis 366 Tageswerte hinzu.

Für den Import kalkulieren wir monatlich in USD rund 0,02 für Lambda, 0,05 für DynamoDB (35.000 Schreib- und 100.000 Leseeinheiten), 0,01 für S3 einschließlich Anfragen und 0,03 für 50 MB Logs bei 14 Tagen Aufbewahrung. Mit etwa 0,04 für 10.000 AppSync-Aufrufe und 0,15 für 1 GB statische Auslieferung sind das rund 0,30 USD vor Steuern. Scheduler und ein Cognito-Direktlogin liegen bei verfügbaren Freikontingenten im kostenlosen Bereich. Standard-Runner für öffentliche Repositories sind kostenlos. Zusätzliche Kosten für Domains, SMS, Bereitstellungsartefakte und private Fotos separat prüfen.

[Amplify Hosting](https://aws.amazon.com/amplify/amplifyhosting/) · [DynamoDB](https://aws.amazon.com/dynamodb/pricing/on-demand/) · [AppSync](https://aws.amazon.com/appsync/pricing/) · [GitHub Runner](https://docs.github.com/en/actions/reference/runners/github-hosted-runners)
