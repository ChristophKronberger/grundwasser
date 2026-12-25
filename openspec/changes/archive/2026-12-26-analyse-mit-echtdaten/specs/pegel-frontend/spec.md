# Spec Delta

## RENAMED Requirements

- FROM: `### Requirement: Erkennbare Demo (Q-04)`
- TO: `### Requirement: Erkennbare Datenquellen (Q-04)`

## MODIFIED Requirements

### Requirement: Erkennbare Datenquellen (Q-04)
Pegel MUST eigene Messungen und öffentliche Messdaten in deutscher Sprache eindeutig kennzeichnen.

#### Scenario: FE-01 Direkteinstieg
- **WHEN** ein Bereich ohne Sitzung geöffnet wird
- **THEN** erscheint zuerst die Anmeldung, danach derselbe Bereich mit Name, Logo und Seitentitel. Die Analyse zeigt „Brunnen und Messstellen“, Messstellen zeigen „Öffentliche Messdaten“, das Profil „Privates Brunnenprofil“. Übersicht und Messungen zeigen nur eigene Daten oder einen expliziten Leer- oder Fehlerzustand.

#### Scenario: FE-02 Datenquellen
- **WHEN** die statische App genutzt wird
- **THEN** sind neben lokalen Ressourcen nur Cognito und die geschützten Profil-, Mess- und Stationsschnittstellen erlaubt. Der Build enthält keine echten privaten Daten oder Zugangsdaten. Die App enthält keine synthetischen Messreihen.

### Requirement: Verlauf und weitere Bereiche (F-08)
Die Übersicht MUST nutzbare Wassersäulen als einzelne manuelle Datenpunkte nach Messzeit darstellen. Die Analyse zeigt ausschließlich echte Messdaten oder die zugehörigen Leer- und Fehlerzustände.

#### Scenario: FE-08 Zeitraum und Lücken
- **WHEN** zwischen 7 Tagen, 30 Tagen, 1 Jahr und Gesamt gewechselt wird
- **THEN** ist 30 Tage voreingestellt. Der Zeitraum endet am letzten Messtag und enthält nur passende Punkte ohne Verbindungslinie oder Interpolation. Geschätzte Bereiche zeigen ihre Grenzen. Echte Nullwerte sind auswählbar.

#### Scenario: FE-09 Werte nachlesen
- **WHEN** ein Punkt per Touch oder Tastatur ausgewählt wird
- **THEN** stimmen Zeitpunkt, Abstich, nutzbare Wassersäule, Einheit und Unsicherheit mit der Messungsliste überein.

#### Scenario: FE-10 Weitere Seiten
- **WHEN** Messungen, Messstellen und Einstellungen geöffnet werden
- **THEN** zeigen sie die privaten Tageswerte absteigend mit Abstich und beiden Wassersäulen, konfigurierte OÖ-Stationen mit Zeitpunkt, Einheit und Datenstatus sowie die aktive Anzeigeeinstellung und den Zugang zu „Mein Brunnen“.
