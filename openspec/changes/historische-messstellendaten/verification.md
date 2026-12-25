# Prüfung der historischen Messstellendaten

Stand 25.12.2026. **Lokal geprüft, AWS-Nachweis offen.** Getestet wurde ausschließlich mit synthetischen Eingaben. Der Status bleibt Bereit.

| Kriterium | Nachweis |
| --- | --- |
| HM-01 | HistoryImportTest.versions prüft zwei Versionen, Dekodierung und Filter. Der CDK-Test kontrolliert die einzige ObjectCreated-Regel. |
| HM-02 | MonthlySeriesTest.rejectWholeFile und HistoryImportTest.rejection prüfen ungültige Zeilen, Station, Typ, Einheit, Zeit und die Ablehnung vor Schreibzugriffen. |
| HM-03 | HistoryImportTest.versions, storageFailure und recover prüfen Prüfsumme, Bericht, Archiv vor Writes und Wiederaufbau aus Original und Manifest. |
| HM-04 | MonthlySeriesTest.calendar prüft 0, interne Lücke, fehlenden Monat und exklusive Schlussmarke. |
| HM-05 | MonthStoreTest.overlapAndCorrections simuliert ConditionalCheckFailedException und prüft Wiederholung, Reihenfolge, Konflikt, Überschneidung und explizite Korrektur. IAM-Trennung per Synthese geprüft. |
| HM-06 | HistoryImportTest.recover simuliert Abbruch nach erstem Monat und Wiederholung mit mehreren Records. SQS-Ziel und Wiederholungsgrenzen per CDK-Test geprüft. |
| HM-07 | StationsHandlerTest.pages und window prüfen Seitengrenze, leere Abdeckung und die drei Zustände. |
| HM-08 | StationsHandlerTest prüft Zugriffs- und Fenstergrenzen vor Datenzugriff, no-store und bestehende Stationsantworten. JWT-Route in beiden Templates für die private API und deren Testaufbau kontrolliert. |
| HM-09 | Lokal bestanden sind JVM, ARM64-Native-Pakete, simulierte Dienstaufrufe und CDK-Tests. Der isolierte AWS-Test und erneute Rollout stehen aus. |

## Lokale Prüfungen

- Maven verify mit beiden Handlern. Je Lauf 60 Core- und 22 Lambda-Tests erfolgreich. HistoryImportTest.fiftyYears verwendete 600 Monate. Keine Addition der wiederholten Läufe.
- Node 22 mit npm run typecheck und npm run test:infra (10 Tests). Synthese über node --import tsx mit amplify/history.ts und amplify/private-api.ts. YAML-Syntax geprüft.
- Podman Rootless mit Mandrel. Für historical-import und stations jeweils den folgenden Befehl mit gesetztem HANDLER ausführen und die ZIP vor dem nächsten Build getrennt sichern.

```sh
mvn -B -f backend/pom.xml verify -Dnative -Dquarkus.lambda.handler="$HANDLER" \
  -Dquarkus.native.container-build=true -Dquarkus.native.container-runtime=podman \
  -Dquarkus.native.native-image-xmx=2200m \
  -Dquarkus.native.additional-build-args-append=-J-XX:ActiveProcessorCount=2
unzip -tq backend/lambda/target/function.zip
```

Beide ZIPs enthielten ARM64-Bootstraps. Diese Pakete nicht auf den x86_64-Funktionen einsetzen. Für den lokalen Zusatztest liefen beide Bootstraps in der Linux-VM gegen einen temporären HTTP-Simulator für Lambda Runtime API, SSM, S3 und DynamoDB. Der synthetische Eingang erzeugte drei Monatsdatensätze sowie Original, Manifest und Bericht. Ohne Claims antwortete der Leser mit 403, mit simulierten Betreiber-Claims mit 200 und SOURCE, GAP, SOURCE, MISSING für Januar bis April. Der Test prüft keine echten JWTs oder AWS-Berechtigungen.

## Offene Freigabeprüfung für HM-09

Nur lokal testen war die Vorgabe. Kein AWS-Stack wurde angelegt. Vor einer späteren Freigabe in einer getrennten Umgebung mit eigenen Ressourcen, synthetischer Auswahl und eigenem Authorizer die x86_64-Pakete ausrollen. Nach Anleitung in infra/README.md hochladen, Bericht und Monatswerte kontrollieren, anonymen Bucket- und API-Zugriff sowie HOUR-Schreibversuch unter der Testrolle auf Ablehnung prüfen. Logs auf private Daten kontrollieren. Code erneut ausrollen und die unveränderte Prüfsumme des archivierten Originals bestätigen. Erst nach dokumentiertem Erfolg 6.4 und die Statusfreigabe in 6.5 abschließen.
