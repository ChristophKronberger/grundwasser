## Purpose
Freigegebene Brunnenstände und OÖ-Vergleichsdaten sind ohne Betreiberkonto lesbar.

## ADDED Requirements
### Requirement: Lesender Zugang (F-05, F-06, F-08, Q-04)
Pegel MUST öffentliche Lesedaten von privater Verwaltung trennen.

#### Scenario: PUB-01 Freigabe
- **WHEN** ein Gast die App öffnet
- **THEN** sind Übersicht, Messliste mit Datum, Uhrzeit und Abstich, OÖ-Messstellen, Analyse und Schätzung lesbar. Die Herkunft ist erkennbar.

#### Scenario: PUB-02 Zugriff
- **WHEN** ein Gast Einstellungen öffnet oder Änderungen versucht
- **THEN** bleiben Profil und Änderungen geschützt. Öffentliche Endpunkte akzeptieren ausschließlich GET auf Messliste, Stationen, Abdeckung und OÖ-Reihen und liefern weder Revisionsdaten noch Profil, Standort oder eHYD-Monate.

#### Scenario: PUB-03 Anmeldung
- **WHEN** der Betreiber sich anmeldet oder abmeldet
- **THEN** werden Ansicht und Datenspeicher gewechselt. Nur angemeldet sind Erfassung und Korrektur verfügbar.
