# Design
Status **Umgesetzt**. Keine offenen Fragen.
## Context
Importer, Profil und Messungen teilen sich einen Build und ein Java-Paket.
## Goals / Non-Goals
BE-01 (F-05/F-07) core separat ohne Lambda-Runtime bauen und testen. BE-02 (Q-04) Lambda-Adapter und gemeinsame HTTP-Autorisierung separat testen. BE-03 alle Handler bauen und lokale CLI sowie CI-Artefaktpfade prüfen. Kein Wechsel der Speicher oder Schnittstellen.
## Decisions
Der Maven-Reaktor baut core vor lambda. Nur lambda wendet das Quarkus-Plugin an. Die Fachpakete bilden die Abhängigkeit von Messungen zum Profil ab. Bestehende CLI-Namen bleiben als delegierende Einstiegspunkte erhalten.
## Risks / Trade-offs
Neue Pfade betreffen beide Deployment-Workflows sowie die Infrastruktur. Ein sauberer Build darf keine alten Artefakte voraussetzen.

## Nachweise
- BE-01. `mvn -o -f backend/core/pom.xml clean verify -Pcli` mit 58 Tests. Importer mit synthetischem ZRXP und rebuild, WellCli und ManualMeasurements mit validate aus dem Core-Klassenpfad aufgerufen.
- BE-02. 11 Tests im Lambda-Modul einschließlich HandlerContractTest. Beide privaten Handler über QuarkusStreamHandler mit leerem Ereignis lokal gestartet und ACCESS_DENIED geprüft.
- BE-03. `mvn -o -f backend/pom.xml -pl lambda -am verify` mit jeder der drei Handler-Auswahlen erfolgreich. ZIP-Integrität und enthaltenes Core-JAR geprüft. Typprüfung und acht CDK-Tests erfolgreich. Keine native Kompilierung und kein Deployment bei dieser lokalen Prüfung.
