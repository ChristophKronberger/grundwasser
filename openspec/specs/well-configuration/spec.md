# well-configuration Specification

## Purpose

Das private Brunnenprofil ermöglicht die Berechnung von Wasserständen mit den zum Messdatum gültigen technischen Maßen.

Status **Umgesetzt**. Alle Beispiele sind synthetisch.

## Requirements

### Requirement: Privates Profil validieren (F-07)
Das System MUST eine private JSON-Datei mit Brunnenkennung, Bauart, Messpunktbeschreibung, Gültigkeitsbeginn, Änderungsgrund und positiver Tiefe in Metern ab Messpunkt lokal prüfen.

#### Scenario: BK-01 Minimales Profil
- **WHEN** ein vollständiger Pflichtdatensatz für einen Schachtbrunnen ohne Pumpe, Material, Durchmesser, Standort und Höhenangaben vorliegt
- **THEN** gelingt die Prüfung offline und fehlende Angaben bleiben unbekannt.

#### Scenario: BK-02 Ungültige Angaben
- **WHEN** ein Pflichtfeld fehlt, ein Bereich umgekehrt ist, ein Durchmesser nicht positiv ist oder die Saugstelle sicher unter der Sohle liegt
- **THEN** scheitert die gesamte Datei vor dem Schreiben mit einem wertfreien Feldhinweis.

### Requirement: Zeitliche Zuordnung (F-07)
Das System MUST pro Messdatum die ab diesem oder einem früheren Tag zuletzt gültige Konfiguration auswählen und den Messpunkt prüfen.

#### Scenario: BK-03 Umbau
- **WHEN** bei 6 m Abstich die Tiefe ab 2032-03-01 von geschätzten 7 m auf gemessene 8 m wechselt
- **THEN** ergeben sich am Vortag geschätzte 100 cm und am Stichtag 200 cm Wassersäule.

#### Scenario: BK-04 Fehlender Bezug
- **WHEN** die Anfrage vor dem ersten Beginn liegt oder einen abweichenden Messpunkt nennt
- **THEN** bleibt das Ergebnis mit Begründung aus.

### Requirement: Nachvollziehbarer Import (F-07, Q-05)
Das System MUST die vollständige Historie privat in AWS speichern und Erfassungszeit, Änderungsgrund und fachlichen Gültigkeitsbeginn getrennt erhalten.

#### Scenario: BK-05 Wiederholung und Korrektur
- **WHEN** dieselbe Historie zweimal und anschließend mit einer korrigierten früheren Tiefe importiert wird
- **THEN** existieren zwei abrufbare Revisionen mit Erfassungszeit und Grund, die spätere Bauphase bleibt fachlich unverändert.

#### Scenario: BK-06 Konflikt
- **WHEN** ein Startdatum doppelt vorkommt oder ein konkurrierender Import den gelesenen Stand bereits geändert hat
- **THEN** scheitert der widersprüchliche Import ohne Teiländerung.

### Requirement: Wasserstand und Unsicherheit (F-07, F-05)
Das System MUST aus dem Abstich die Wassersäule und die vorzeichenbehaftete Überdeckung von Pumpenoberkante und oberer Ansaugkante in cm getrennt berechnen und Schätzungen einschließlich Grenzen erhalten.

#### Scenario: BK-07 Bereich und Vorzeichen
- **WHEN** bei 6 m Abstich die Pumpenoberkante bei 5,7 m und die Ansaugkante geschätzt bei 5,9 bis 6,2 m liegen
- **THEN** beträgt die Pumpenüberdeckung −30 cm und die Ansaugüberdeckung geschätzt −10 bis +20 cm.

#### Scenario: BK-08 Unbekannte Pumpe
- **WHEN** bei 8 m Tiefe der Abstich 8 m beträgt und Pumpenmaße fehlen
- **THEN** beträgt die Wassersäule 0 cm und beide Überdeckungen bleiben unbekannt.

#### Scenario: BK-09 Unplausibler Abstich
- **WHEN** der Abstich negativ ist oder die gesamte angegebene Tiefenspanne überschreitet
- **THEN** wird ein Widerspruch gemeldet und keine negative Wassersäule ausgegeben.

### Requirement: Geometrisches Volumen (F-07)
Das System MUST nur bei bekanntem konstantem Innendurchmesser das geometrische Volumen in Litern mit der Unsicherheit der Eingaben ausgeben.

#### Scenario: BK-10 Zylinder
- **WHEN** bei 100 cm Wassersäule ein konstanter Innendurchmesser von 1 m angegeben ist
- **THEN** ergeben sich gerundet 785 Liter geometrisches Volumen, bei fehlendem Durchmesser bleibt nur das Volumen unbekannt.

### Requirement: Zugriffsschutz (Q-04)
Das System MUST Profile einschließlich optionaler Koordinaten auf autorisierte private Zugriffe beschränken.

#### Scenario: BK-11 Vertraulichkeit
- **WHEN** ein Profil mit Standort importiert oder abgewiesen wird
- **THEN** enthalten Logs und öffentliche Artefakte keine Profilwerte, externe Kartendienste erhalten keine Daten und anonyme Nutzer sowie der öffentliche Datenimport haben keinen Profilzugriff.
