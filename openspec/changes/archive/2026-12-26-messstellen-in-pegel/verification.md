# Lokale Verifikation

- MS-01 bis MS-03 – StationsHandlerTest prüft Zugriff, Abfragegrenze, Messwerte, Lücken und Fehler. Maven verify mit dem Handler stations im JVM-Modus erfolgreich (58 Core- und 14 Lambda-Tests).
- MS-01 – npm run typecheck, npm run test:infra (9 Tests) und Synthese von amplify/private-api.ts erfolgreich. Route und Leserechte geprüft.
- MS-02 bis MS-04 – frontend/tests/stations.spec.ts mit synthetischen API-Antworten prüft Sommerzeit, Nullwert, Quelle, Lücken, leere Auswahl, Wiederholung und Abmeldung. Im frontend bestanden npm run test (20), npm run build, npm run test:browser (38) und npm run check ohne Warnungen.
- Native Pakete, CloudFormation-Rollout und Prüfung mit echten AWS-Daten stehen aus. Reihenfolge siehe infra/README.md.
