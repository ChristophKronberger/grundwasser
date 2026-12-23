# manual-measurements Specification

## Purpose

Private Lichtlotmessungen bleiben als Tagesreihe erhalten und liefern mit dem jeweils gültigen Brunnenprofil die historische Wassersäule.

Status **Umgesetzt**. Alle Beispiele sind synthetisch.

## Requirements

### Requirement: Private CSV prüfen (F-05, Q-01)
Das Werkzeug MUST eine private UTF-8-Datei mit Kopfzeile `datum;uhrzeit;abstich_m` vollständig offline prüfen. Pflichtwerte sind ein gültiges Datum TT.MM.JJJJ, Uhrzeit HH:mm und ein nichtnegativer dezimaler Meterwert mit Komma als Dezimaltrennzeichen.

#### Scenario: MM-01 Minimale Eingabe
- **WHEN** für TEST-A die Zeile `15.08.2032;17:30;6,25` vorliegt
- **THEN** entsteht ein Messwert von 6,25 m mit Methode Lichtlot ohne weitere Eingabespalten.

#### Scenario: MM-02 Fehlerhafte Datei
- **WHEN** der Kopf abweicht, Daten fehlen oder eine Zeile ein ungültiges Datum, eine ungültige Uhrzeit oder einen negativen Abstich enthält
- **THEN** scheitert die gesamte Datei ohne Schreibzugriff mit Zeilenangabe und Fehlercode.

#### Scenario: MM-03 Doppelter Tag
- **WHEN** dieselbe Datei einen Kalendertag zweimal enthält, auch bei verschiedenen Uhrzeiten
- **THEN** wird sie vollständig abgelehnt und beide Zeilennummern werden genannt.

### Requirement: Lokaler Messtag (Q-02)
Das System MUST die Ortszeit in Europe/Vienna interpretieren und lokales Datum, Uhrzeit, UTC-Zeitpunkt, Offset und Erfassungszeit getrennt erhalten.

#### Scenario: MM-04 Tagesgrenze
- **WHEN** die Messung am 15.08.2032 um 00:15 Ortszeit stattfindet
- **THEN** gehört sie zum 15.08. und ihr UTC-Zeitpunkt ist 14.08.2032 22:15 UTC.

#### Scenario: MM-05 Zeitumstellung
- **WHEN** eine Ortszeit beim Zeitwechsel nicht existiert oder zweimal vorkommt
- **THEN** scheitert die Prüfung mit einem spezifischen Hinweis ohne automatische Zeitverschiebung.

### Requirement: Tageswerte und Revisionen (F-05, Q-01, Q-02)
Der Import MUST je Brunnenkennung und lokalem Datum höchstens eine aktuelle Messung führen und vorherige Fassungen mit Originalangaben und Erfassungszeit abrufbar halten.

#### Scenario: MM-06 Wiederholung und Teilimport
- **WHEN** nach zwei Tagen nur der zweite Tag mit numerisch gleichem Abstich und gleicher Uhrzeit erneut importiert wird
- **THEN** bleiben beide Tage unverändert und es entsteht keine Revision.

#### Scenario: MM-07 Korrekturen
- **WHEN** in getrennten Importen erst die Uhrzeit und dann der Abstich eines Tages geändert werden
- **THEN** ist nur die letzte Fassung aktuell und beide Vorgänger sind mit den ursprünglichen Eingaben abrufbar.

#### Scenario: MM-08 Schreibkonflikt
- **WHEN** sich der Bestand zwischen Lesen und Schreiben ändert
- **THEN** bricht der veraltete Schreibversuch ohne Teilübernahme ab und meldet einen Konflikt.

### Requirement: Wassersäule zur Abfragezeit (F-05, F-06)
Das System MUST den Abstich unabhängig vom Profil speichern und Messpunkt sowie Wassersäule aus dem für den lokalen Messtag gültigen Profil mit dessen Unsicherheit ableiten.

#### Scenario: MM-09 Fehlendes Profil
- **WHEN** ein Abstich ohne passenden Profilzustand importiert und abgefragt wird
- **THEN** bleibt der Abstich abrufbar und Messpunkt und Wassersäule sind ausdrücklich unbekannt.

#### Scenario: MM-10 Nachtrag und Umbau
- **WHEN** für zwei Tage mit je 6 m Abstich nachträglich eine geschätzte Tiefe von 7 m und ab dem zweiten Tag eine gemessene Tiefe von 8 m hinterlegt werden
- **THEN** liefert die nächste Abfrage geschätzte 100 cm bzw. 200 cm mit zugehörigem Messpunkt ohne neue Messrevision.

#### Scenario: MM-11 Profilkorrektur
- **WHEN** die geschätzte Tiefe für den ersten Tag auf 7,10 m korrigiert wird
- **THEN** erscheinen geschätzte 110 cm für diesen Tag und der Originalabstich bleibt unverändert.

### Requirement: Vertrauliche Speicherung (Q-04)
Das System MUST Originaldaten und Revisionen in AWS auf autorisierte private Zugriffe beschränken und private Angaben aus Logs und öffentlichen Artefakten fernhalten.

#### Scenario: MM-12 Zugriffstrennung
- **WHEN** eine Datei erfolgreich importiert oder abgelehnt wird
- **THEN** enthalten Logs und öffentliche Artefakte weder Kennung, Dateipfad noch Messwerte und weder anonyme Nutzer noch die öffentliche Importfunktion können die Reihe lesen oder ändern.
