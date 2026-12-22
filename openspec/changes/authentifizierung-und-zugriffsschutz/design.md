# Design

Status **Umgesetzt**. Keine offenen Fragen für diesen Umfang.

## Context

Das statische SvelteKit-Layout rendert die Navigation und fünf Routen vorab. Der Backend-Workflow aktualisiert den Importer. Derzeit gibt es keine private Web-API.

## Goals / Non-Goals

Ein persönlicher Zugang vor allen bestehenden Ansichten. Keine parallele Demo, keine Rollenverwaltung, keine zusätzlichen Datenrechte.

## Decisions

- Eigener CloudFormation-Stack in eu-north-1 wie bei der Frontend-Rolle. Damit bleiben Konto und Importer unabhängig. Cognito User Pool mit Bestandsschutz, administrativer Benutzeranlage, verifizierter E-Mail zur Wiederherstellung und öffentlichem SRP-Client ohne Secret. Konto außerhalb von Git und CI anlegen.
- Pool- und Client-ID aus Stack-Ausgaben als öffentliche Buildvariablen im Environment frontend. Einmalige Einrichtung vor dem ersten Rollout, danach bestehender Workflow. Keine SMS oder dauerhaften Server.
- Amplify Auth im Browser mit deutscher Anmeldemaske im gemeinsamen Layout. Beim Prerendern nur neutralen Ladezustand erzeugen. Erst nach Sitzungsprüfung Navigation und Seiten einhängen. Aktuelle Route beibehalten, keine externen Weiterleitungsziele.
- SDK übernimmt persistente Sitzung und Erneuerung. Bei Ablauf, Fokuswechsel und Wiederherstellung aus dem Browsercache erneut prüfen. Abmeldung räumt lokalen Zustand auf. Keine Tokens in Logs, URLs oder eigenen Speichern.

## Risks / Trade-offs

Statische Dateien bleiben öffentlich. Nur synthetische Inhalte bündeln. Jede künftige private API muss Token und Berechtigung serverseitig prüfen. Bei Rolloutproblemen Auth-Version korrigieren, Pool erhalten und keinen automatischen Gastmodus aktivieren. Vor Freigabe privater Daten ist eine eigene Zugriffskontrollprüfung erforderlich.
