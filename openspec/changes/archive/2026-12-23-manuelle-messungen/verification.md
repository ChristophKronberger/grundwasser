# Abnahme am 23.12.2026

Alle Daten im isolierten AWS-Testbestand waren synthetisch. Geprüft wurde der integrierte Stand mit gemeinsamer Tagesreihe für CSV und Pegel.

| Kriterien | Nachweis |
| --- | --- |
| MM-01 bis MM-03 | ManualMeasurementsTest prüft CSV-Format, Pflichtwerte, doppelte Tage und Ablehnung vor dem ersten Speicherzugriff. |
| MM-04 und MM-05 | handlesViennaOffsetAndDstTransitions prüft Tagesgrenze, UTC-Offset und beide Zeitumstellungen. |
| MM-06 und MM-07 | mergesRevisionsAndKeepsFormattingEquivalentValuesUnchanged prüft Teilimport, Wiederholung und Revisionen. MeasurementHandlerTest.csvAndApiShareHistory liest Korrekturen über die CLI. |
| MM-08 | cliReportsChangesAndDoesNotOverwriteConflictsOrExposeInput sowie der unten beschriebene AWS-Test prüfen Schreibkonflikte. |
| MM-09 bis MM-11 | ManualMeasurementQueryTest prüft fehlenden Zustand, Umbau und korrigierte Tiefe ohne Änderung der Originalreihe. |
| MM-12 | CLI-Test für wertfreie Ausgaben, CDK-Tests, Zugriffstests und Markerprüfung im isolierten Stack. |

## AWS und Datenschutz

1. Im isolierten Stack über die native Messfunktion einen Tag anlegen. Den ETag aus GET /measurements für zwei zeitgleich gestartete PUT-Aufrufe mit unterschiedlichen weiteren Tagen als If-Match verwenden.
2. Ergebnisse waren 204 und 412. GET lieferte genau den Ausgangstag und den erfolgreichen neuen Tag mit den erwarteten Abstichen und einem neuen ETag. S3 enthielt genau zwei Objektversionen.
3. Anonymes GET auf das Messobjekt und anonyme GET- und PUT-Aufrufe auf einen separaten Prüfschlüssel im gesperrten Test-Bucket ergaben 403. Die IAM-Simulation der tatsächlichen öffentlichen Importer-Rolle ergab für GetObject und PutObject auf dem Messobjekt jeweils explicitDeny. Die API lehnte das fremde Konto für GET und PUT mit 403 ab.
4. Beide CloudWatch-Gruppen des Teststacks, die beiden entpackten nativen CI-Programme, frontend/dist und die lokalen Maven- und Browser-Testprotokolle enthielten keine getesteten synthetischen Profil-, Messwert- oder Kennungsmarker.

## Gesamtlauf

Maven test im Offline-Modus mit 67 bestandenen Tests, npm run typecheck und npm run test:infra mit acht bestandenen Tests. openspec validate --all --strict erfolgreich.
