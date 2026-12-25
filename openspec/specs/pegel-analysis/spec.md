# pegel-analysis Specification

## Purpose

Angemeldete Betreiber vergleichen eigene Einzelmessungen und öffentliche Zeitreihen im selben Zeitraum, ohne unterschiedliche Messbezüge zu vermischen.

## Requirements

### Requirement: Zeit und Messbezug (F-06, F-08, Q-01, Q-02)

Die Analyse MUST Zeitpositionen nach Kalenderabstand berechnen und die Einheiten der Quellen getrennt darstellen.

#### Scenario: AN-01 Eigene Daten
- **WHEN** manuelle Messungen mit 0 cm, geschätztem Bereich und unbekannter Saugstelle vorliegen
- **THEN** erscheinen die bekannten nutzbaren Wassersäulen als unverbundene Punkte einschließlich Null und Bereichsgrenzen. Nicht berechenbare Messungen bleiben mit Abstich und Hinweis nachlesbar.

#### Scenario: AN-02 Öffentliche Verläufe
- **WHEN** eine Station zwei aufeinanderfolgende Werte, eine Lücke und einen Einzelwert liefert
- **THEN** verbindet eine Linie nur die ersten beiden Werte. Der Einzelwert bleibt sichtbar. Stationskennung, Quelle, Auflösung, Einheit und Qualität sind erkennbar. OÖ-Werte in m und eHYD-Monatsmittel in m ü.A. werden weder verbunden noch mit Brunnenwerten in cm verrechnet.

#### Scenario: AN-03 Zeitraum
- **WHEN** der Nutzer zwischen 30 Tagen, einem Jahr und Gesamt wechselt
- **THEN** ist ein Jahr voreingestellt. Der letzte reale Messzeitraum bestimmt das Ende. Gesamt umfasst alle verfügbaren Daten einschließlich mehr als zehn Jahren. Kein Tageswert wird aus einem Monatsmittel erzeugt.

#### Scenario: AN-04 Bedienung
- **WHEN** ein Nutzer bei 360 oder 1280 Pixel Breite einen Wert per Touch oder Tastatur auswählt
- **THEN** sind Zeitpunkt oder Kalenderintervall, Messgröße, Wert, Einheit und Herkunft lesbar. Die Diagramme verwenden eine gemeinsame Zeitachse. Ein Zeitraumwechsel entfernt ungültige Auswahlen.

### Requirement: Geschützte Zeitreihen (Q-03, Q-04, Q-06, Q-08)

Pegel MUST die Zeitreihen nur für den Betreiber lesen und unvollständige Daten kenntlich machen.

#### Scenario: AN-05 Zugriff
- **WHEN** ein Zeitreihenaufruf ohne gültige Betreiberberechtigung, mit fremder Stationswahl oder ungültigem Zeitfenster eingeht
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
