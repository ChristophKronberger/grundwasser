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

Für das private Brunnenprofil ergänzt `amplify/well-resources.ts` einen getrennten, SSE-S3-verschlüsselten und versionierten S3-Bucket (`WellProfileBucket`) mit `BLOCK_ALL`, `enforceSSL` und `RemovalPolicy.RETAIN`. Das Profil liegt unter dem festen neutralen Objektschlüssel `well/profile.json`, sodass weder Bucket-Name noch Pfad Standort- oder Brunnenmerkmale verraten. Eine dedizierte Rolle (`WellAccessRole`) besitzt ausschließlich `s3:GetObject`, `s3:GetObjectVersion`, `s3:PutObject` auf `well/profile.json` sowie `s3:ListBucketVersions` (auf den Schlüssel eingeschränkt) und ausdrücklich kein Löschrecht. Die öffentliche Import-Lambda (`grundwasser-main-importer`) und die GitHub-OIDC-Deploymentrollen besitzen keinerlei Berechtigung auf diesen Bucket. Gegenüber DynamoDB entfällt bei kleinen vollständigen JSON-Dokumenten die Verwaltung mehrerer Revisionseinträge; bedingtes Schreiben per `IfNoneMatch` / `IfMatch` (ETag) und S3-Versionierung sichern Historie und Nebenläufigkeit ohne zusätzliche Lambda- oder Datenbankkosten.

AWS-Zugriffsrechte sollen auf das jeweils erforderliche Minimum beschränkt sein. Öffentlicher Speicherzugriff ist nur für ausdrücklich freigegebene Inhalte vorgesehen. Zugangsdaten werden außerhalb von Git verwaltet.

## Betrieb und Kosten

Das Ziel ist ein möglichst kostenloser oder sehr günstiger Dauerbetrieb. Kostenlose AWS-Kontingente und Guthaben hängen vom Konto, den Diensten und den jeweils geltenden Bedingungen ab. Vor dem Deployment werden Abrufhäufigkeit, Lambda-Laufzeit, Archivwachstum, Speicheranfragen, Datenübertragung sowie Protokollierung abgeschätzt.

Mögliche Kostenmaßnahmen sind ein angemessenes Abrufintervall, komprimierte Archivdateien, begrenzte Log-Aufbewahrung, sparsame Abfragepfade und Budgetbenachrichtigungen. Das Langzeitarchiv soll unabhängig vom Ablauf eines kostenlosen Kontingents erhalten und exportierbar bleiben.

Offizielle Preisübersichten: [AWS Lambda](https://aws.amazon.com/lambda/pricing/), [EventBridge](https://aws.amazon.com/eventbridge/pricing/), [Amazon S3](https://aws.amazon.com/s3/pricing/) und [AWS Free Tier für Serverless](https://aws.amazon.com/free/serverless/).

## Backend-Module

Der Maven-Reaktor in `backend/pom.xml` baut zuerst `core` und dann `lambda`. Der Kern ist ein Java-21-JAR und lässt sich ohne Lambda-Runtime und Quarkus-Build testen. Die Pakete `at.grundwasser.importer`, `at.grundwasser.well` und `at.grundwasser.measurements` bündeln die Fachlogik mit ihren jeweiligen Tests. Die Messungen verwenden die Zeitachse und Berechnungen des Brunnenprofils. S3 bleibt über die Store-Schnittstellen angebunden. Für lokale CLI-Aufrufe stellt das Maven-Profil `cli` die Laufzeitbibliotheken unter `backend/core/target/lib` bereit. Die bisherigen drei Hauptklassen delegieren an die Fachpakete.

`lambda` enthält den geplanten Import in `lambda.importer` und die privaten API-Gateway-Handler in `lambda.http`. Die HTTP-Handler teilen Autorisierung, Header-Verarbeitung und Fehlerantworten. Nur dieses Modul erzeugt mit Quarkus die Lambda-ZIP. Die Auswahl erfolgt weiterhin über `quarkus.lambda.handler` mit `scheduled-import` als Standard, `well-profile`, `measurements` oder `stations`. Für den Lambda-Build vom Projektstamm aus `mvn -f backend/pom.xml -pl lambda -am verify` ausführen, damit das Kernmodul im selben Lauf bereitsteht.

## GitHub Actions

Die CI prüft OpenSpec und die vorhandenen Teilprojekte auf Pull Requests und auf main. Für die Veröffentlichung werden Änderungen in den jeweiligen Quellverzeichnissen auf main oder ein manueller Start auf main ausgewertet. Für die erstmalige Bereitstellung zuerst das Backend und danach das Frontend ausführen.

- Backend-Build mit Java 21 und Maven aus `backend/pom.xml`. GitHub Actions baut und prüft das native Lambda-Paket als Artefakt `native-lambda`. Das CDK-Konstrukt in `amplify/backend.ts` verwendet `backend/lambda/target/function.zip`. Die erstmalige Infrastrukturinstallation mit Amplify Gen 2 und CDK sowie spätere Infrastrukturänderungen erfordern eine berechtigte AWS-Administratoridentität. Das Build-Artefakt aus GitHub wird dafür an den erwarteten Pfad geladen.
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

### Kostenabschätzung Brunnenkonfiguration (privates S3-Archiv)

Planungsannahme für `eu-north-1`: Ein JSON-Profil mit mehreren Bauzuständen belegt rund 2 bis 5 KB. Bei 10 Revisionen pro Jahr (ca. 50 KB Gesamtspeicher über alle S3-Versionen), etwa 20 `PUT`/`GET`/`ListVersions`-Anfragen pro Jahr und wenigen Kilobyte Übertragung liegen S3-Speicher, Anfragen und Datentransfer unter 0,01 USD pro Jahr (effektiv 0,00 USD monatlich). Für den lokalen Import über `WellCli` fallen keine Lambda-Laufzeiten oder zusätzlichen CloudWatch-Logs an.

### Pegel – statisches Frontend

Das Teilprojekt `frontend/` verwendet SvelteKit mit TypeScript, Tailwind CSS und Adapter Static. Die fünf Hauptbereiche sowie das private Brunnenprofil werden mit abschließendem Schrägstrich als HTML-Verzeichnisse nach `frontend/dist/` gebaut. Damit passt die Ausgabe zum bestehenden Node-22-Workflow für Amplify Hosting. Messdaten werden erst nach der Anmeldung über die private API geladen. Die Zeitreihen und der Brunnenquerschnitt werden als SVG dargestellt. Das Frontend berechnet keine fachlichen Brunnenparameter aus privaten Daten.

### Pegel – Anmeldung

Ein separater Cognito-Lite-Pool in eu-north-1 mit administrativer Kontoanlage und öffentlichem SRP-Client bleibt bei Frontend-Releases bestehen. Das spart einen eigenen Anmeldeserver und vermeidet SMS. Amplify Auth verwaltet die Sitzung im Browser. Das statische Layout zeigt vor der Sitzungsprüfung nur einen Ladezustand. Die öffentlichen Dateien enthalten keine Messreihen. Die private API prüft Token und Berechtigung. Der Browser erhält keine AWS-Speicherrechte. Einrichtung und Rollout sind in [infra](../infra/README.md) dokumentiert.

## Private manuelle Messungen

Manuelle Lichtlotmessungen werden als zusammenhängendes JSON-Tagesdokument im eigenen privaten S3-Bucket gespeichert. Der Bucket nutzt S3-verwaltete Verschlüsselung, vollständige öffentliche Zugriffssperre, TLS und Versionierung; der Stack behält den Bestand beim Abbau. Die private Rolle erhält `GetObject` und `PutObject` auf dem neutralen Schlüssel `measurements/daily.json` sowie `ListBucket` mit genau diesem Präfix, um fehlende Objekte von Zugriffsfehlern zu unterscheiden; es gibt keine Löschberechtigung. Bedingte Schreibvorgänge mit ETag bzw. `If-None-Match: *` verhindern verlorene parallele Änderungen. Der separate Stack hält diese Daten vom öffentlichen Import getrennt.

`ManualMeasurementsTest.measuresSyntheticThreeYearDocumentSize` erzeugt 1.095 Tage mit je zwei Revisionen. Das tatsächlich serialisierte JSON umfasst 618.703 Byte. Für EU (Stockholm) wird mit 0,023 USD pro GB-Monat, 0,005 USD pro 1.000 PUT/LIST und 0,0004 USD pro 1.000 GET kalkuliert. Bei 4 Importen und 30 Abfragen pro Monat entstehen höchstens 4 PUTs, 34 LISTs und 34 GETs (rund 0,000204 USD pro Monat). Wegen S3-Versionierung ergibt sich nach einem Jahr mit 48 Korrekturen bei gleichbleibender maximaler Dokumentgröße eine konservative Speichergröße von rund 0,030 GB bzw. 0,0007 USD pro Monat. Der Download zur lokalen CLI umfasst maximal rund 0,021 GB pro Monat und kostet bei angenommenen 0,09 USD pro GB rund 0,0019 USD vor Berücksichtigung von Freikontingenten. Zusätzliche CloudWatch-Logs oder Lambda-Laufzeiten fallen beim lokalen Import nicht an. Damit liegt die Planungsgröße unter 0,004 USD pro Monat im ersten Jahr; Wachstum der tatsächlich gespeicherten Versionen, Profilzugriffe und Tarifänderungen sind vor dem Deployment erneut zu berücksichtigen. [AWS S3-Preise](https://aws.amazon.com/s3/pricing/), [regionale Preise Stockholm](https://costfluent.com/tools/storage/aws/eu-north-1), Stand 22.12.2026.
### Privates Brunnenprofil

Der eigenständige CloudFormation-Stack `grundwasser-private-api` bindet den Profil-Bucket über seinen Namen ein. Damit können API und Messspeicher unabhängig vom bestehenden Amplify-Stack bereitgestellt werden. Die getrennte Profil-API verwendet die bestehende Ressource `WellConfiguration/WellProfileBucket` mit Versionierung und festem Schlüssel `well/profile.json`. Die Nachweise der initialen Bucket- und Rollenprüfung stehen in `openspec/changes/archive/2026-12-22-brunnenkonfiguration/tasks.md`. Die HTTP-API reicht ausschließlich autorisierte JWT-Anfragen an die eigene Lambda weiter. Diese prüft Betreiberkennung und Tokenart vor einem Zugriff auf S3. Der Profil-Lesezugriff liefert nur editierbare Felder und die aktuell gültige Phase mit ETag; beim Schreiben prüfen API und versionierter S3-Speicher die Vorbedingung. Die Rolle der Profil-Lambda hat GetObject/PutObject auf das Profilobjekt und ListBucket mit genau dessen Präfix zur Unterscheidung zwischen fehlendem Objekt und Lesefehler. Die bestehende Importer-Rolle erhält keine zusätzlichen Rechte.

Der Handler wird beim Quarkus-Build über `-Dquarkus.lambda.handler=well-profile` ausgewählt. Der CI-Workflow für die Profil-Lambda verwendet eine eigene OIDC-Rolle und ein eigenes Deployment-Ziel. Die Betreiberkennung, Cognito-Issuer, Client-ID und Pegel-Origin werden aus außerhalb des Repositorys verwalteten SSM-Parametern aufgelöst. Die Frontend-Buildkonfiguration enthält zusätzlich nur die öffentliche API-Adresse. CloudWatch-Logs haben eine Aufbewahrung von zwei Wochen. Die Kosten entstehen pro HTTP-Anfrage, Lambda-Aufruf samt Laufzeit, S3-Lese-/Schreibzugriff und gespeicherter Profilversion sowie für Protokolle; es ist keine dauerhaft laufende Infrastruktur vorgesehen. Planungsannahme je Monat: 100 HTTP-Aufrufe, 50 GB-Sekunden Lambda (512 MiB bei durchschnittlich einer Sekunde), 120 Lese- und 10 Schreibanfragen, 1 MB Logs und 1 MB Datentransfer. Mit gerundeten Planungspreisen (1,50 USD je Million HTTP-Aufrufe, 0,20 USD je Million Lambda-Aufrufe, 0,00002 USD je GB-Sekunde, 1 USD je GB Logs) ergeben sich für HTTP, Lambda und Logaufnahme zusammen etwa 0,0022 USD monatlich. Für S3-Speicher, Abfragen, Logspeicher und Datentransfer kommt bei dieser geringen Nutzung weniger als 0,01 USD monatlich hinzu. Der geplante zusätzliche Betrag liegt somit unter 0,02 USD monatlich vor Steuern und ohne Freikontingente. Die Beispielrechnung verwendet gerundete Annahmen und wird zur Live-Abnahme anhand der regionalen Preise, tatsächlichen Aufrufzahl und Laufzeit überprüft. Unberechtigte Requests können die HTTP-Aufrufzahl erhöhen. [API Gateway](https://aws.amazon.com/api-gateway/pricing/) · [Lambda](https://aws.amazon.com/lambda/pricing/) · [CloudWatch](https://aws.amazon.com/cloudwatch/pricing/) · [S3](https://aws.amazon.com/s3/pricing/).

### Private Messreihe in Pegel

GET und PUT /measurements teilen die HTTP-API und den JWT-Authorizer der Profilfunktion. Die Messfunktion prüft zusätzlich Tokenart und Betreiberkennung. Sie darf nur das Messobjekt lesen und schreiben und das Profil lesen. Listenrechte sind auf die jeweiligen Objektschlüssel beschränkt. Der Browser erhält weder S3-Rechte noch Standortdaten. Er speichert die Messantworten nur für die Lebensdauer der jeweiligen Ansicht.

Die CSV-CLI und die Messfunktion verwenden dasselbe versionierte Objekt measurements/daily.json und dieselbe Brunnenkennung. Ein bedingter Schreibzugriff verhindert verlorene Änderungen. Pro GET wird die aktuelle Fassung pro Tag mit einem gemeinsamen Profilstand ausgewertet. Für die Anzeige zählt der zum Messtag gültige Abstand über der Saugstelle. Negative Überdeckungen werden nur für den Nutzwert auf null begrenzt. Die Skizze verwendet die vorzeichenbehaftete Überdeckung.

Die vollständige Reihe pro Abfrage vereinfacht Nachträge und historische Neuberechnungen. Bei 100 Lese- und 10 Schreibvorgängen monatlich entstehen zusätzlich rund 110 HTTP- und Lambda-Aufrufe, bis zu 110 Abrufe der Reihe, 100 Profilabrufe, 10 neue S3-Versionen und die zugehörigen Listen-, Log- und Transferkosten. Bei 512 MiB und angenommener Laufzeit von einer Sekunde sind das 55 GB-Sekunden. Die Antwortgröße wächst mit der Zahl der Messtage. Vor größeren Importen Laufzeit und Datenmenge prüfen. Es gibt keinen periodischen Abruf.

Die schematische Tauchpumpe im SVG verwendet die vorhandenen vorzeichenbehafteten Überdeckungen. Wasserhöhe minus Überdeckung ergibt die jeweilige Höhe über der Sohle. So bleibt die Darstellung ohne zusätzliche API-Felder an die historische Bauphase gebunden.

### Öffentliche Messstellen in Pegel

Die Auswahl der Stationen ist privat. GET /stations verwendet daher den JWT-Authorizer und die Betreiberprüfung. Die eigene Lambda liest pro Aufruf einmal den Auswahlparameter des Importers aus SSM und fragt je Station höchstens 48 Stundenwerte absteigend aus DynamoDB ab. Bei 100 Aufrufen für drei Stationen sind das 100 Lambda-Aufrufe, 100 Parameterabrufe und 300 Queries. Tabellen-Scans, Schreibrechte und Zugriff auf das Roharchiv sind nicht erforderlich.

Die Karten zeigen das jüngste beobachtete Stundenmittel in Metern, dessen Abrufzeit und gegebenenfalls neuere Lücken. Fehlt im Suchfenster ein Wert, bleibt die Anzeige ohne Messwert. Die API kennzeichnet die feste MEZ der Quellstunden mit +01:00. Pegel zeigt Zeiten in Europe/Vienna und nennt Quelle, Lizenz und vorläufigen Datenstatus. Eine Umrechnung auf den Bezugspunkt des Brunnens erfolgt nicht.

### Historische Messstellendaten

Ein separater, versionierter S3-Bucket trennt den privaten eHYD-Eingang vom regelmäßigen OÖ-Abruf. Nur neue Objekte unter incoming/ mit Endung .csv starten historical-import. Die Funktion verarbeitet genau die angegebene Version. Der Betreiber setzt retrieved-at auf den Downloadzeitpunkt mit Offset. Die Verarbeitungszeit sagt nichts über die Aktualität des Exports aus. Die Auswahl stammt aus dem vorhandenen SSM-Parameter.

Der Import prüft die ganze Datei, archiviert die Originalbytes nach SHA-256 und legt pro Version ein Herkunftsmanifest ab. Schreibzugriffe mit If-None-Match verhindern versehentliches Überschreiben durch Wiederholungen. Die Lambda darf nur Eingangsversionen lesen, den Bericht zum Eingang suchen sowie Archive und Berichte anlegen. Technische Fehler führen zu Wiederholungen und zuletzt zu einer privaten SQS-Nachricht. Keine Eingaben in Logs schreiben.

DynamoDB trennt Monatswerte über die Partition <Kennung>#MONTH. Der Zeitwert ist der kalendarische Monatsbeginn. Bedingte Einzelzugriffe vergleichen die Abrufzeit in UTC mit fester Nachkommastellenzahl. Während eines Wiederanlaufs können einzelne aktualisierte Monate schon sichtbar sein. Ein erfolgreicher Bericht bestätigt den vollständigen Durchlauf. Fehlende Monate überschreiben keine Bestandswerte. Bei gleichem Abrufzeitpunkt mit verschiedenen Prüfsummen bleibt der bisherige Wert bestehen und der Bericht markiert den Konflikt.

GET /stations/history?from=2032-01&to=2032-03 verwendet dieselbe Betreiberprüfung wie GET /stations. Pro ausgewählter Station wird nur der angeforderte Bereich gelesen, höchstens 120 Kalendermonate einschließlich der Grenzen. coverage enthält die gemeldeten Monate einschließlich expliziter Lücken. SOURCE bezeichnet einen veröffentlichten Wert, GAP eine gemeldete Lücke und MISSING einen Monat ohne Datensatz. Höhenbezug und Monatsauflösung müssen bei Vergleichen erhalten bleiben.

#### Aufwand und Kostenrahmen

HistoryImportTest.fiftyYears verarbeitete lokal 600 synthetische Monate (18 686 Bytes) mit In-Memory-Speicher in einem JVM-Lauf in 29 ms. Darin fehlen Netzwerk, Kaltstart und echte AWS-Schreibzeit. Bei angenommenen 50 ms pro serieller DynamoDB-Operation ergeben sich rund 30 s und mit 512 MiB rund 15 GB-s zuzüglich Start und S3. Vor Freigabe mit einem isolierten Stack messen. Kein dauerhafter Worker.

Pro erstmaligem 600-Monats-Upload mit einem Ereignis fallen regulär ein Lambda-Aufruf, ein SSM-Abruf, ein S3-List-, ein Get- und drei Put-Aufrufe zusätzlich zum Upload sowie 600 bedingte PutItem an. Bei höchstens 1 KiB je Eintrag sind es bis zu 600 Standard-Schreibeinheiten. Eine neue Dateiversion verursacht weitere Prüfungen und bei fehlgeschlagenen Bedingungen Lesekosten. S3 speichert Eingangsversionen, eindeutige Originale, Manifeste und Berichte dauerhaft. Laufende Kosten hängen von deren Größe, API-Abfragen, Übertragung und Logs (14 Tage) ab. Die Fehlerwarteschlange hält Nachrichten 14 Tage. Vor einem Rollout regionale Preise und Budget prüfen.

### Analyse mit echten Messreihen

Die Analyse verwendet die nutzbare Wassersäule der Messungs-API in cm. Jeder Punkt steht für eine manuelle Messung mit den zur Messzeit gültigen Brunnenparametern. Schätzbereiche behalten ihre Grenzen. Fehlende Saugstellen liefern keinen berechenbaren Punkt. Eine gemeinsame Grafik zeigt Lichtlot und Schätzung in cm sowie OÖ-Werte in m und eHYD-Monatsmittel in m ü.A. Die Legende wählt die aktive Reihe für Detailwerte. Station und Brunnen haben getrennte vertikale Skalen. Die Zeitachse ist gemeinsam. Daraus folgt keine direkte Vergleichbarkeit der Höhen.

GET /stations/coverage liest die erste und letzte belegte Periode aus HOUR, DAY und MONTH. Je Richtung werden höchstens 16 Einträge pro DynamoDB-Seite gelesen, bei Lücken folgen weitere Seiten. GET /stations/series mit from und to im Format YYYY-MM-DD liefert bis zu 31 inklusive MEZ-Kalendertage aus HOUR und DAY. Ein vorhandener verdichteter Tag ersetzt die Stunden desselben Tages. Beide Routen verwenden die Stations-Lambda, JWT, Betreiberprüfung, SSM-Auswahl und ausschließlich Query. Die Monatsroute bleibt auf 120 Monate begrenzt.

Bei 30 Tagen zeigt Pegel verfügbare Stunden mit Wiener Ortszeit in der Werteliste. Tagesgrenzen und Gruppen im OÖ-Archiv bleiben in fester MEZ. Für längere Zeiträume zählt jede belegte Stunde im Tagesmittel gleich viel. Die Anzeige nennt bei unvollständigen Tagen die Anzahl. Es gibt keine Verbindung über fehlende Perioden oder zwischen unterschiedlichen Auflösungen. Monatsmittel behalten ihre Kalenderbeschriftung. Die letzte belegte Periode bestimmt das Ende des Zeitfensters. Die Ansicht ist auch ohne eHYD-Upload nutzbar.

Die Oberfläche lädt die Abdeckung und die manuellen Messungen unabhängig. Danach läuft je öffentlicher Quelle maximal eine Fensterabfrage gleichzeitig. Bei einem vollständig belegten Jahr reichen zwölf OÖ-Fenster und ein eHYD-Fenster. Dazu kommen die Abdeckung und der Abruf der manuellen Daten. Pro Station und OÖ-Fenster entstehen zwei DynamoDB-Queries zuzüglich etwaiger Folgeseiten. Bei 600 zusammenhängenden Monatswerten genügen fünf Monatsfenster. Leere Randbereiche werden übersprungen. Erfolgreiche Fenster bleiben nur während des Besuchs der Analyse im Arbeitsspeicher. Verlassen der Seite und Abmeldung verwerfen diesen Speicher und brechen laufende Anfragen ab.

### Lesbare Pegelverläufe

Übersicht und Analyse verwenden dieselbe SVG-Komponente Trend. Die Zeitraumwahl begrenzt weiterhin die geladenen Daten. Erst danach berechnet das Frontend den sichtbaren Zeitraum aus den vorhandenen Werten. Die Analyse bildet eine gemeinsame Zeitachse aus allen geladenen Reihen. Ein belegtes Intervall trägt nur mit dem Teil bei, der in das gewählte Zeitfenster fällt. Ein einzelner manueller Wert steht mittig. Lücken zwischen Werten behalten ihren zeitlichen Abstand.

Die Höhenachsen bleiben unabhängig und passen sich an die sichtbaren Messwerte einschließlich geschätzter Grenzen an. Gut unterscheidbare Abstufungen aus 1, 2, 2,5 und 5 mal einer Zehnerpotenz verhindern gleichlautende Achsenbeschriftungen bei kleinen Differenzen. Der Messwert über dem Diagramm bleibt der Originalwert der ausgewählten Beobachtung. Die Grafik verbindet nur unmittelbar benachbarte Intervalle derselben Auflösung. Kurze Spitzen und isolierte Werte werden nicht weggefiltert. Das schützt die Lesbarkeit, ohne die fachliche Auflösung zu verändern.

Das Vergrößern halbiert den sichtbaren Zeitraum um die Auswahl und begrenzt ihn auf die vorhandenen Daten. Der ursprüngliche Zeitfilter bleibt gleich, dadurch entfallen zusätzliche API-Zugriffe. Beim Wechsel des Zeitfilters und beim Verlassen der Sitzung wird der Ausschnitt verworfen. Touch-Eingaben verwenden Pointer Events mit vertikalem Seitenscrollen. Pfeiltasten in der nativen Werteliste sowie die beiden Schaltflächen erlauben das genaue Ablesen dicht liegender Werte.

### Schätzung über der Saugstelle

Die geschützte Oberfläche nutzt bei genau einer Station deren letztes Datenjahr und die aktuelle Profilphase. Sie vergleicht veröffentlichte Tageswerte oder vollständige MEZ-Tagesmittel mit positiven, exakten nutzbaren Zentimetern desselben Wiener Kalenderdatums. Null kann eine Unterschreitung der Ansaugkante verdecken. Solche Werte bleiben in der manuellen Reihe und entfallen bei der Anpassung. Der Kalendervergleich ist im Sommer um eine Stunde versetzt.

Ab fünf Paaren addiert Pegel zum Stationsstand in Zentimetern den Median der Differenzen (Brunnen minus Station) und begrenzt das Ergebnis auf mindestens null. Die feste Steigung eins ist eine Annahme. Der Median begrenzt den Einfluss einzelner Ausreißer. Abweichungen zur Anpassungsreihe belegen keine Vorhersagegenauigkeit. Die Übersicht nennt den jüngsten verwendbaren Tag. Die Analyse behält die Anpassung beim Zoomen und Filtern bei. Die Berechnung bleibt im Browser und benötigt keine neuen AWS-Ressourcen.

Die Analyse bestimmt die Achsengrenzen vor dem Zeichnen aus den eigenen Messungen und der gemeldeten Stationsabdeckung im Filter. Tagesgrenzen bleiben auch beim Nachladen von Stunden stabil. In Gesamt fokussiert der Messzeitraum die belegten Brunnentage. OÖ-Fenster werden vom letzten Tag rückwärts aufgeteilt, damit identische Abschnitte beim Filterwechsel aus dem Speicher der Ansicht kommen. Je Quelle laden bis zu vier Fenster gleichzeitig. Die Verarbeitung erfolgt anschließend in Zeitreihenfolge. Fehlgeschlagene Abrufe bleiben wiederholbar.

Die Übersicht verwendet dieselbe Karte für manuelle Messung und Schätzung. Grün kennzeichnet die Messung, Blau die Schätzung. Der Querschnitt dazwischen bezieht sich auf die Messung. Die geschätzte Überdeckung ergibt sich aus der nutzbaren Höhe plus der Tiefendifferenz zwischen jeweiliger Marke und Saugstelle. Bei null nutzbaren Zentimetern ist die Tiefe unter der Saugstelle unbekannt. Die Änderung bezieht sich auf den vorherigen verfügbaren Schätztag. Gemeinsame Mindesthöhen für Ladezustand und Ergebnis reservieren den Platz. Längere Texte können die Karten erweitern.

Für den Zugriff über einen Reverse Proxy erlaubt API Gateway zusätzlich die exakt konfigurierte Proxy-Origin aus SSM. Beide Browserzugänge verwenden weiterhin dieselben JWT-geschützten Routen. Der Proxy liefert das Frontend aus. Browser kontaktieren die API direkt.

### Öffentlicher Lesezugriff

Der Betreiber gibt die Messreihe einschließlich aller künftigen Einträge, Uhrzeit, Abstich, abgeleiteter Kennzahlen und der ausgewählten OÖ-Vergleichsstationen zum Lesen frei. Die ungefähre Region sowie technische Maße können ableitbar sein. Die private Datenhaltung bleibt unverändert. Unter /public liefert eine eigene Java-21-Lambda nur freigegebene GET-Antworten. Die JVM verwendet das vorhandene Maven-Paket mit direktem Handler. Ihre Rolle liest genau die beiden S3-Dokumente, Stationsauswahl und OÖ-Daten ohne Monatszugriff. Kein Profil, keine Revisionen, kein ETag und keine Schreiboperation gelangen in die Gast-API. Pro Messung kennzeichnet currentPhase, ob sie zur aktuellen Bauphase zählt. Für die Schätzung werden veröffentlichte Höhenunterschiede benutzt. Die Rollenwahl im Browser steuert nur die Anzeige. Zugriffskontrolle für die Verwaltung bleibt serverseitig bei JWT und Eigentümerprüfung.
