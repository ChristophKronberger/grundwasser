# Pegel auf Amplify

Der Workflow Deploy frontend veröffentlicht Änderungen unter `frontend/**` auf main. Für einen erneuten Rollout in GitHub Actions den Workflow auf main manuell starten.

## Einmalige Einrichtung

Voraussetzungen sind ein GitHub-OIDC-Provider in AWS mit Audience `sts.amazonaws.com` und eine manuell bereitgestellte Amplify-App in eu-north-1 mit Branch main. Falls sie fehlen, App und Branch einmalig anlegen.

```sh
APP_ID=$(aws amplify create-app --region eu-north-1 --name grundwasser --platform WEB --query app.appId --output text)
aws amplify create-branch --region eu-north-1 --app-id "$APP_ID" --branch-name main --stage PRODUCTION
```

Bei einer vorhandenen App deren ID als APP_ID setzen. Für GitHub mit unveränderlichen Repository-IDs im OIDC-Subject im Projektverzeichnis ausführen.

```sh
SUBJECT=$(gh api 'repos/{owner}/{repo}' --jq '"repo:\(.owner.login)@\(.owner.id)/\(.name)@\(.id):environment:frontend"')
aws cloudformation deploy --region eu-north-1 --template-file infra/frontend-deployment.yaml \
  --stack-name grundwasser-frontend-deployment --capabilities CAPABILITY_NAMED_IAM \
  --parameter-overrides "AppId=$APP_ID" "GitHubSubject=$SUBJECT"
```

In GitHub unter Settings → Environments das Environment frontend auf den Branch main beschränken. Als Environment-Variablen AMPLIFY_APP_ID auf die App-ID und AWS_ROLE_ARN auf den Stack-Output DeploymentRoleArn setzen. Die Rolle nutzt kurzlebige Anmeldedaten. Das statische Angebot ist öffentlich und darf nur synthetische Daten enthalten.

## Anmeldung

Ein eigener CloudFormation-Stack hält Cognito unabhängig von Importer und Frontend-Releases. Die folgende Einrichtung einmalig mit dem passenden AWS-Profil im Projektverzeichnis ausführen.

```sh
export AWS_REGION=eu-north-1
aws cloudformation deploy --stack-name grundwasser-pegel-auth --template-file infra/auth.json
outputs=$(aws cloudformation describe-stacks --stack-name grundwasser-pegel-auth --query 'Stacks[0].Outputs')
export PUBLIC_POOL_ID=$(jq -er '.[]|select(.OutputKey=="PoolId").OutputValue' <<< "$outputs")
export PUBLIC_CLIENT_ID=$(jq -er '.[]|select(.OutputKey=="ClientId").OutputValue' <<< "$outputs")
node infra/check-auth.mjs
gh variable set PUBLIC_POOL_ID --env frontend --body "$PUBLIC_POOL_ID"
gh variable set PUBLIC_CLIENT_ID --env frontend --body "$PUBLIC_CLIENT_ID"
```

Danach Deploy frontend auf main starten. Änderungen an infra allein starten keinen Rollout. Bei Problemen den Pool behalten und das Frontend korrigieren. Vor Freigabe Direktlinks ohne Sitzung und danach Anmeldung, Neuladen und Abmeldung am Smartphone prüfen.

In Cognito den Pool anhand der Pool-ID auswählen und unter Benutzer ein Konto für die zuvor bestätigte Adresse mit Einladung per E-Mail anlegen. Nur bei bestätigtem Besitz die E-Mail als verifiziert markieren. Beim ersten Login innerhalb von sieben Tagen das temporäre Passwort ersetzen. Für die Wiederherstellung dient die verifizierte E-Mail. Keine Kontodaten im Repository, in Stack-Parametern oder in CI hinterlegen.

## Privates Brunnenprofil

Der bestehende `WellConfiguration`-Stack behält den Profil-Bucket. Die API und der Messspeicher liegen im eigenen Stack `grundwasser-private-api`. Vor der erstmaligen Infrastrukturänderung sicherstellen, dass dessen vorhandener `WellProfileBucket` mit Versionierung und Retain erhalten bleibt. Das Objekt `well/profile.json` niemals für Testaufrufe im Produktivkonto verwenden.

Die folgenden Standard-String-Parameter in AWS Systems Manager in eu-north-1 über eine berechtigte Administratorsitzung außerhalb von Git anlegen:

| Parameter | Inhalt |
| --- | --- |
| `/grundwasser/main/well/id` | Stabile Brunnenkennung für beide Funktionen und MANUAL_WELL_ID der CSV-CLI. Vorab mit vorhandenem Profil und Messbestand abgleichen. Nur bei leerem Bestand neu vergeben. |
| `/grundwasser/main/well/owner-sub` | Cognito-Attribut sub des berechtigten Betreibers |
| `/grundwasser/main/well/cognito-issuer` | Issuer-URL des vorhandenen Pools |
| `/grundwasser/main/well/cognito-client` | öffentlicher Client des Pools |
| `/grundwasser/main/well/pegel-origin` | HTTPS-Origin der bestehenden Pegel-App ohne Pfad oder abschließenden Schrägstrich |
| `/grundwasser/main/well/proxy-origin` | Zusätzliche vertrauenswürdige HTTPS-Origin des Reverse Proxy ohne Wildcard, Pfad oder abschließenden Schrägstrich |

Die Stack-Vorlage referenziert die Parameternamen. Den Zugriff auf den Parameter mit der Betreiberkennung auf berechtigte Administratoren/CloudFormation beschränken. Die Kennung darf weder in CI noch im statischen Build erscheinen. Änderungen an Parametern erfordern eine Stack-Aktualisierung der betroffenen Eigenschaften.

Für den ersten Rollout mit Node 22 und installierten Projektabhängigkeiten `node --import tsx amplify/private-api.ts > /tmp/private-api.json` ausführen. Die Artefakte aus Deploy well profile als `pegel-api/<Commit-SHA>/well-profile.zip`, `pegel-api/<StationRelease>/stations.zip` und `pegel-api/<Commit-SHA>/measurements.zip` im privaten CDK-Asset-Bucket bereitstellen. Die Vorlage über CloudFormation mit CAPABILITY_IAM und der CDK-Ausführungsrolle ausrollen. ProfileBucket ist der bestehende Profil-Bucket, AssetBucket der CDK-Asset-Bucket und Release die vollständige Commit-SHA. SeriesTableName ist der Name der vorhandenen DynamoDB-Zeitreihentabelle des Importers. StationRelease bezeichnet die vollständige Commit-SHA des Stationspakets.

Beim Erweitern des bestehenden Stacks vor dem Frontend-Rollout folgende Schritte durchführen.

1. Über `release/pegel-api` die Pakete bauen und aus `native-stations` die ZIP als `pegel-api/<StationRelease>/stations.zip` im Asset-Bucket ablegen.
2. Die neu erzeugte Vorlage mit `aws cloudformation deploy` für `grundwasser-private-api` wie oben mit SeriesTableName und StationRelease ausrollen. Den bisherigen Release-Wert für Profil und Messungen beibehalten.
3. Den Rollenstack `grundwasser-well-profile-deployment` mit der aktualisierten Vorlage `infra/well-profile-deployment.yaml` aktualisieren. GET /stations mit und ohne Betreiberzugang prüfen. Erst dann im Environment well-profile `STATIONS_FUNCTION_NAME=grundwasser-main-stations` setzen und das Frontend über main veröffentlichen.

Für Code-Deployments die Rolle aus `infra/well-profile-deployment.yaml` einmalig mit dem GitHub-OIDC-Subject des Environments `well-profile` bereitstellen. Das Environment auf main einschränken und die dortige Variable `AWS_ROLE_ARN` auf die neue Rolle setzen. Nach erfolgreicher API-Bereitstellung die Variable `WELL_FUNCTION_NAME=grundwasser-main-well-profile` setzen. Der Workflow Deploy well profile aktualisiert zuerst die Profilfunktion und danach grundwasser-main-measurements. Bei gesetztem STATIONS_FUNCTION_NAME folgt die Stationsfunktion. Die Funktion für den öffentlichen Import bleibt separat.

Die URL aus `WellApiUrl` als Environment-Variable `PUBLIC_WELL_API_URL` für frontend setzen. Vor dem Frontend-Deployment mit einem isolierten Stack, eigenem synthetischen Profil und eigenen Testkonten 404 bei fehlendem Profil, Zugriff mit gültigem Betreiber-Access-Token sowie Ablehnung fehlender, abgelaufener, poolfremder und kontofremder Tokens prüfen. Danach Deploy frontend starten und den anonymen Profilzugriff ohne Schreibvorgang prüfen.

Zur Rücknahme die API-Routen oder den Lambda-Zugriff deaktivieren und die letzte funktionierende Frontend-Version veröffentlichen. Der existierende S3-Bucket mit allen Profilversionen und die CLI bleiben erhalten. Zur Wiederherstellung eines älteren Profilstands das CLI-Verfahren aus `docs/brunnenkonfiguration.md` nutzen.

## Historische Stationsdaten

### Erstbereitstellung und Rücknahme

1. Über den Branch `release/pegel-api` die Artefakte native-history und native-stations für denselben Commit bauen. Auf einem Linux-x86_64-Runner prüfen und die ZIPs im privaten CDK-Asset-Bucket unter `history/<SHA>/historical-import.zip` und `pegel-api/<SHA>/stations.zip` hinterlegen. Die vollständige Commit-SHA verwenden.
2. Mit Node 22 und installierten Projektabhängigkeiten `node --import tsx amplify/history.ts > history.json` in einem privaten Arbeitsverzeichnis aus dem Projektstamm ausführen (Ausgabe dorthin umleiten). Diese Vorlage als eigenen Stack grundwasser-history mit CAPABILITY_IAM und CDK-Ausführungsrolle ausrollen. AssetBucket, HistoryRelease und SeriesTableName angeben. Die Tabelle und /grundwasser/main/stations stammen vom laufenden Import. HistoryBucketName und HistoryFailureQueue aus den Stack-Ausgaben privat übernehmen.
3. Den privaten API-Stack wie oben mit neuem StationRelease und unveränderten übrigen Parametern aktualisieren. Die neue JWT-Route GET /stations/history benötigt Query auf #MONTH. Vor der Produktionsfreigabe in einer isolierten Umgebung mit eigener Tabelle, eigener Auswahl und Testidentität prüfen. Keine echten Eingaben in CI.
4. Environment history auf main beschränken. Die Vorlage infra/history-deployment.yaml mit CAPABILITY_NAMED_IAM und dem exakten GitHubSubject für das Environment ausrollen. DeploymentRoleArn als AWS_ROLE_ARN setzen. Erst nach erfolgreichem Test HISTORY_FUNCTION_NAME auf grundwasser-main-history setzen. Der Workflow aktualisiert nur den Funktionscode. Infrastrukturänderungen separat ausrollen.
5. Zur Rücknahme automatische Updates durch Entfernen der Funktionsvariable stoppen. Das S3-Ereignis vorübergehend im Stack deaktivieren, letztes geprüftes Paket über HistoryRelease wiederherstellen und Ereignis wieder aktivieren. Bei direktem Codeupdate und unverändertem Stackparameter das frühere Paket über UpdateFunctionCode einspielen. Während der Pause eingegangene Versionen gezielt nachholen. Bucket und Tabelle behalten. Eine Coderücknahme ändert bereits importierte Werte nicht.

### Privater Upload

Originaldatei außerhalb des Repositorys ablegen. HISTORY_BUCKET und EXPORT_FILE lokal setzen. RETRIEVED_AT ist der tatsächliche Downloadzeitpunkt mit Offset. Synthetisches Beispiel für eine Monatsreihe in m ü.A.

```sh
RETRIEVED_AT=2032-05-01T10:00:00+02:00
KEY="incoming/$(uuidgen).csv"
VERSION=$(aws s3api put-object --bucket "$HISTORY_BUCKET" --key "$KEY" \
  --body "$EXPORT_FILE" --metadata "retrieved-at=$RETRIEVED_AT" --query VersionId --output text)
ID=$(printf '%s\0%s\0%s' "$HISTORY_BUCKET" "$KEY" "$VERSION" | shasum -a 256 | cut -d' ' -f1)
aws s3 cp "s3://$HISTORY_BUCKET/reports/$ID.json" - | jq '{status,reason,counts}'
```

Der Import ist asynchron. Bei fehlendem Bericht später erneut lesen. SUCCESS kann bereits bekannte oder ältere Monate enthalten. REJECTED bedeutet ungültige Eingabe ohne Monatsschreibvorgang. CONFLICT bedeutet abweichender Export mit identischer Abrufzeit. Die betroffenen Bestandswerte bleiben erhalten. Quelle und Zeit prüfen und korrigierte Datei als neue Version hochladen. Für den Wiederaufbau die Originalbytes aus archive/ehyd/ anhand des Manifests prüfen und mit ursprünglichem retrieved-at unter neuem Schlüssel hochladen.

### Technische Fehler

Nach zwei asynchronen Wiederholungen landen endgültig fehlgeschlagene Ereignisse in HistoryFailureQueue (14 Tage). Auch DestinationDeliveryFailures kontrollieren. Fehler beheben, Nachricht privat über ReceiveMessage lesen und nur das ursprüngliche requestPayload nochmals zustellen. Beispiel im privaten temporären Verzeichnis mit umask 077 und gesetzter HISTORY_QUEUE_URL.

```sh
aws sqs receive-message --queue-url "$HISTORY_QUEUE_URL" --max-number-of-messages 1 \
  --visibility-timeout 900 --output json > message.json
jq -e '.Messages[0].Body | fromjson | .requestPayload | select(.Records | length > 0)' message.json > event.json &&
aws lambda invoke --function-name grundwasser-main-history --cli-binary-format raw-in-base64-out \
  --payload file://event.json --cli-read-timeout 660 result.json
```

Nur bei fehlendem FunctionError und nach Kontrolle aller Berichte die Nachricht über DeleteMessage mit ihrem ReceiptHandle bestätigen. Bei erneutem Fehler die Nachricht zur Wiederholung stehen lassen. Versions-IDs unverändert lassen. Lokale Dateien vertraulich behandeln und anschließend entfernen.

## Rollout der Analyse

Den Stations-Build zuerst auf release/pegel-api ausführen. native-stations wie oben unter dem neuen StationRelease bereitstellen. Die Vorlage aus amplify/private-api.ts für grundwasser-private-api mit neuer StationRelease und unveränderten übrigen Parametern prüfen und ausrollen. Nur die beiden neuen JWT-Routen, Stationscode, zugehörige Integrationen und das erweiterte Query-Recht für DAY sind erforderlich. Der Historienimport bleibt unverändert.

Vor dem Frontend-Release mit Testidentität GET /stations/coverage und GET /stations/series?from=2032-01-01&to=2032-01-31 sowie die vorhandenen Stationsrouten prüfen. Anonym 401, mit berechtigtem Token 200, bei 32 Tagen 400 erwarten. Erst nach dieser Prüfung das Frontend über main freigeben. Bei einer Rücknahme zuerst die vorige Frontend-Version und anschließend bei Bedarf die vorige Stationsvorlage samt Stationspaket wiederherstellen.

### Öffentliche Lese-API

Vor dem Einrichten die Freigabe der Messreihe einschließlich Uhrzeiten und der gewählten OÖ-Messstellen klären. Der bestehende private API-Stack enthält eine getrennte öffentliche Java-21-Lambda. Mit `mvn -f backend/pom.xml clean package` ohne Native-Profil bauen. Die SHA-256-Prüfsumme der Datei `backend/lambda/target/function.zip` in Kleinbuchstaben als Parameter PublicRelease verwenden und dieselbe Datei im privaten AssetBucket als `pegel-api/<PublicRelease>/public-read.zip` ablegen. Die Vorlage wie oben synthetisieren und mit den übrigen bisherigen Parametern über CloudFormation aktualisieren. Bei reinen privaten Updates PublicRelease beibehalten. Der bisherige Native-Workflow aktualisiert diese separate JVM-Funktion nicht. Das Entfernen der vier öffentlichen Routen beendet die Freigabe für künftige Aufrufe.
