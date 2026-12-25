## MODIFIED Requirements

### Requirement: Geschützte Zeitreihen (Q-03, Q-04, Q-06, Q-08)

Pegel MUST die privaten Zeitreihen und eHYD-Monate nur für den Betreiber lesen und unvollständige Daten kenntlich machen.

#### Scenario: AN-05 Zugriff
- **WHEN** ein privater Zeitreihenaufruf ohne gültige Betreiberberechtigung, mit fremder Stationswahl oder ungültigem Zeitfenster eingeht
- **THEN** folgen 401 oder 403 für unberechtigte und 400 für fehlerhafte berechtigte Anfragen vor dem Lesen von Messwerten. Nur konfigurierte Stationen sind verfügbar. Die Antworten sind nicht cachebar.

#### Scenario: AN-06 Laufendes Archiv
- **WHEN** ältere Tageswerte und neuere Stundenwerte über mehrere Ergebnisseiten vorliegen
- **THEN** erscheinen sie chronologisch ohne Doppelzählung mit ausgewiesener Auflösung, fester MEZ als Quellbezug und sichtbaren unvollständigen Intervallen. Die Monatsreihe behält ihren Kalenderbezug.

#### Scenario: AN-07 Fehlende Daten
- **WHEN** eine Quelle lädt, leer ist oder fehlschlägt
- **THEN** bleiben andere verfügbare Reihen nutzbar. Es gibt getrennte Lade-, Leer- und Fehlerhinweise mit Wiederholung bei Fehlern. Ohne Werte erscheint kein fiktiver Zeitraum und kein Beispieldiagramm.

#### Scenario: AN-08 Sitzung
- **WHEN** eine Antwort nach Abmeldung oder nach einer neueren Zeitraumwahl eintrifft
- **THEN** kann sie keine Daten der alten Ansicht einblenden. Bei Abmeldung werden alle privaten Reihen und Auswahlen verworfen.
