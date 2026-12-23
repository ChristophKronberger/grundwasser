# Messungen in Pegel – Nachweise vom 23.12.2026

Branch `codex/messungen-in-pegel`, integriert bis `0242ecb` (Profil) und `0ef7602` (CSV). Ausgangspunkt der Nachprüfung war `8765491`. Keine produktiven Messwerte verwendet. Die beiden zuvor fehlgeschlagenen Fälle zur Erstanlage, zum Nachtrag und zur Korrektur bestehen auf 360 und 1280 Pixel Breite.

## Lokale Ergebnisse

| Bereich | Ergebnis |
| --- | --- |
| Java | 67 Tests bestanden, Quarkus-JVM-Paket mit Handler measurements gebaut |
| Infrastruktur | Typprüfung und 8 CDK-Tests bestanden |
| SvelteKit | 0 Fehler und 0 Warnungen, 19 Tests bestanden, statischer Build erfolgreich |
| Chrome | 34 Playwright-Tests bestanden, simulierte Cognito- und API-Antworten |
| OpenSpec | Strikte Prüfung aller sieben Einträge bestanden |

## Abdeckung

- MP-01 bis MP-05 und FE-10. tests/measurements.spec.ts prüft Wiener Formularvorgaben, Nachtrag, Korrektur, Fehler und Konflikte. MeasurementHandlerTest.csvAndApiShareHistory ruft die CLI-Kommandos import, history und query mit einem temporären Verzeichnis und isoliertem Speicher im Prozess auf. Die API schreibt eine Korrektur, die CLI liest beide Fassungen. Nach weiterem Import antwortet die API auf den veralteten Stand mit 412.
- MP-06 bis MP-08 und FE-06 bis FE-09. UsableWaterTest, MeasurementViewTest, MeasurementHandlerTest, measurements.test.ts und well.test.ts prüfen Untergrenze, Intervalle, historische Zuordnung, Vergleich und fehlende Werte. Der Browser prüft Alter, Messzeit, Zeitraum, Punktdetails und getrennte Beispielanalyse.
- MP-09. Der Handler verweigert fehlende Claims, falsche Tokenart und fremde Konten vor dem Speicherzugriff. CDK-Tests prüfen die JWT-Routen und Rechte. Isolierte AWS-Abnahme mit API Gateway, zwei temporären Cognito-Pools und getrennten Test-Buckets bestanden. Für GET und PUT auf /well und /measurements jeweils ohne Token, mit abgelaufenem Zugriffstoken, anderem Pool oder anderem Client HTTP 401 (16 Fälle). Anderes Konto im richtigen Client jeweils HTTP 403 (4 Fälle). Positivkontrolle mit berechtigtem Testkonto für GET und PUT mit leerem JSON-Objekt als PUT-Body ergab auf /well 404 und 428, auf /measurements 200 und 422. Der Test verwendete Java 21 und das JVM-Paket mit separater Handlerauswahl je Lambda. Native Auslieferung separat prüfen.
- MP-10, MP-11 und FE-01 bis FE-05. Playwright prüft Logout, Zurück, verspätete Antworten, Fehler, Neuversuch, Bildschirmbreiten und externe Ziele. store.test.ts prüft insbesondere einen bestätigten PUT mit anschließendem GET-Fehler. Synthetische Marker wurden weder im statischen Build noch in den lokalen Testprotokollen gefunden. Lokale Maven-Protokolle enthalten Rechnerpfade und bleiben außerhalb des Repositorys.
- FE-11. Statischer Build und Direktlinks mit Node 22 und Chrome getestet. Keine physische Geräteprüfung.

## Wiederholen

Im Integrationsworktree zuerst die Backend-Pakete und Infrastruktur prüfen. Ein Synthesetest verwendet die ZIP-Datei des lokalen JVM-Builds als Test-Asset. Die Java-Tests laden synthetische Profile aus backend/src/test/resources.

    mvn -o -f backend/pom.xml verify -Dquarkus.lambda.handler=measurements
    npm run typecheck
    npm run test:infra
    openspec validate --all --strict
    cd frontend
    export PUBLIC_POOL_ID=eu-north-1_Example PUBLIC_CLIENT_ID=pegeltest PUBLIC_WELL_API_URL=https://testapi.execute-api.eu-north-1.amazonaws.com
    npm run check
    npm test
    npm run build
    npm run test:browser

## Produktivabnahme vom 23.12.2026

- Release-Build 51268034386 hat beide nativen ZIPs erstellt. Integrität und bootstrap geprüft. Separater API-Stack mit bestehendem leerem Profil-Bucket, neuem versioniertem Messspeicher und gemeinsamer serverseitiger Brunnenkennung. Die temporären AWS-Teststacks, Pools und das JVM-Testpaket wurden entfernt.
- Backend 4548d32 über GitHub Actions 51269129494 bereitgestellt. CI 51269129562 erfolgreich. Der Importer blieb unverändert. Anonyme GET- und PUT-Anfragen an beide Routen ergaben jeweils 401. Beide CORS-Preflights erlaubten die Pegel-Origin. Direkter Aufruf der nativen Funktionen mit leerem Ereignis ergab jeweils 403.
- Frontend 5b96edf über GitHub Actions 51269928509 nach dem Backend ausgerollt. Chrome mit 360 × 800 Pixeln in einem leeren Kontext auf /, /messungen/, /messstellen/, /analyse/, /einstellungen/ und /einstellungen/brunnen/ geöffnet. Alle sechs Antworten lieferten HTTP 200 und das Anmeldeformular. Keine Navigation, privaten API-Aufrufe oder JavaScript-Fehler vor der Anmeldung.
- Die authentifizierten Schreibabläufe wurden mit synthetischen Testdaten lokal geprüft. Kein produktiver Testeintrag und keine Anmeldung mit dem persönlichen Konto. Die Nachweise oben decken MP-01 bis MP-11 und FE-01 bis FE-11 ab.
- CI 51269928506 bestanden. Alle sieben Einträge mit openspec validate --all --strict erfolgreich geprüft.
