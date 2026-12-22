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
