# Design
Status **Umgesetzt**. Keine offenen Fragen für MS-01 bis MS-04.
## Context
Die Auswahl stammt aus dem geschützten SSM-Parameter des Importers. DynamoDB speichert Stundenmittel in Metern unter Stationskennung#HOUR und lokaler Quellstunde in fester MEZ.
## Goals / Non-Goals
Aktuelle Stationskarten und begrenzte Abfragen. Keine Auswahlverwaltung, Korrelation, neuen Ortsnamen oder Höhenumrechnung.
## Decisions
Eigene Lambda hinter vorhandenem JWT-Authorizer mit Betreiberprüfung, nur GetParameter und Query. Eine absteigende Abfrage je Kennung mit Limit 48. Den jüngsten beobachteten Wert samt Abrufzeit liefern, neuere Lücken kennzeichnen. Ausgabe der Quellzeit mit +01:00, Anzeige in Europe/Vienna.
## Risks / Trade-offs
Die Auswahl ist klein. Fehlende Konfiguration ist ein Fehler. Die begrenzte Suche garantiert keinen historischen Letztwert. Keine Testdaten in der produktiven Ansicht.
