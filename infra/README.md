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

Die Stack-Vorlage referenziert die Parameternamen. Den Zugriff auf den Parameter mit der Betreiberkennung auf berechtigte Administratoren/CloudFormation beschränken. Die Kennung darf weder in CI noch im statischen Build erscheinen. Änderungen an Parametern erfordern eine Stack-Aktualisierung der betroffenen Eigenschaften.

Für den ersten Rollout mit Node 22 und installierten Projektabhängigkeiten `node --import tsx amplify/private-api.ts > /tmp/private-api.json` ausführen. Die Artefakte aus Deploy well profile als `pegel-api/<Commit-SHA>/well-profile.zip`, `pegel-api/<StationRelease>/stations.zip` und `pegel-api/<Commit-SHA>/measurements.zip` im privaten CDK-Asset-Bucket bereitstellen. Die Vorlage über CloudFormation mit CAPABILITY_IAM und der CDK-Ausführungsrolle ausrollen. ProfileBucket ist der bestehende Profil-Bucket, AssetBucket der CDK-Asset-Bucket und Release die vollständige Commit-SHA. SeriesTableName ist der Name der vorhandenen DynamoDB-Zeitreihentabelle des Importers. StationRelease bezeichnet die vollständige Commit-SHA des Stationspakets.

Beim Erweitern des bestehenden Stacks vor dem Frontend-Rollout folgende Schritte durchführen.

1. Über `release/pegel-api` die Pakete bauen und aus `native-stations` die ZIP als `pegel-api/<StationRelease>/stations.zip` im Asset-Bucket ablegen.
2. Die neu erzeugte Vorlage mit `aws cloudformation deploy` für `grundwasser-private-api` wie oben mit SeriesTableName und StationRelease ausrollen. Den bisherigen Release-Wert für Profil und Messungen beibehalten.
3. Den Rollenstack `grundwasser-well-profile-deployment` mit der aktualisierten Vorlage `infra/well-profile-deployment.yaml` aktualisieren. GET /stations mit und ohne Betreiberzugang prüfen. Erst dann im Environment well-profile `STATIONS_FUNCTION_NAME=grundwasser-main-stations` setzen und das Frontend über main veröffentlichen.

Für Code-Deployments die Rolle aus `infra/well-profile-deployment.yaml` einmalig mit dem GitHub-OIDC-Subject des Environments `well-profile` bereitstellen. Das Environment auf main einschränken und die dortige Variable `AWS_ROLE_ARN` auf die neue Rolle setzen. Nach erfolgreicher API-Bereitstellung die Variable `WELL_FUNCTION_NAME=grundwasser-main-well-profile` setzen. Der Workflow Deploy well profile aktualisiert zuerst die Profilfunktion und danach grundwasser-main-measurements. Bei gesetztem STATIONS_FUNCTION_NAME folgt die Stationsfunktion. Die Funktion für den öffentlichen Import bleibt separat.

Die URL aus `WellApiUrl` als Environment-Variable `PUBLIC_WELL_API_URL` für frontend setzen. Vor dem Frontend-Deployment mit einem isolierten Stack, eigenem synthetischen Profil und eigenen Testkonten 404 bei fehlendem Profil, Zugriff mit gültigem Betreiber-Access-Token sowie Ablehnung fehlender, abgelaufener, poolfremder und kontofremder Tokens prüfen. Danach Deploy frontend starten und den anonymen Profilzugriff ohne Schreibvorgang prüfen.

Zur Rücknahme die API-Routen oder den Lambda-Zugriff deaktivieren und die letzte funktionierende Frontend-Version veröffentlichen. Der existierende S3-Bucket mit allen Profilversionen und die CLI bleiben erhalten. Zur Wiederherstellung eines älteren Profilstands das CLI-Verfahren aus `docs/brunnenkonfiguration.md` nutzen.
