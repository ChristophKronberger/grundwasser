# Spec Delta

## MODIFIED Requirements

### Requirement: Erkennbare Demo (Q-04)
Pegel MUST private Übersicht, Messungen und Brunnenprofil klar von den deutschsprachigen schreibgeschützten Beispielansichten trennen.

#### Scenario: FE-01 Direkteinstieg
- **WHEN** ein Bereich ohne Sitzung geöffnet wird
- **THEN** erscheint zuerst die Anmeldung, danach derselbe Bereich mit Name, Logo und Seitentitel. Analyse und Messstellen zeigen „Demo · Beispieldaten“, das Profil „Privates Brunnenprofil“. Übersicht und Messungen zeigen nur eigene Daten oder einen expliziten Leer- oder Fehlerzustand.

#### Scenario: FE-02 Datenquellen
- **WHEN** die statische App genutzt wird
- **THEN** sind neben lokalen Ressourcen nur Cognito und die geschützten Profil- und Messschnittstellen erlaubt. Der Build enthält keine echten privaten Daten oder Zugangsdaten. Beispielreihen bleiben frei von privaten Messungen und Profilwerten.

### Requirement: Brunnenübersicht (F-08)
Die Übersicht MUST die letzte manuelle Messung mit nutzbarer Wassersäule als Hauptkennzahl sowie Zeitpunkt, Alter, Veränderung, Gesamtwassersäule, Pumpenüberdeckung und schematischem Querschnitt darstellen.

#### Scenario: FE-06 Letzter Messstand
- **WHEN** am 18.06.2032 die letzte Messung vom 08.06.2032 um 14:35 Uhr 60 cm nutzbar ergibt und die vorherige vergleichbare Messung 48 cm ergab
- **THEN** stehen „Letzte manuelle Messung“, 60 cm nutzbare Wassersäule, 08.06.2032, 14:35, „vor 10 Tagen“ und +12 cm zur Vormessung auf der Übersicht. Zeitraumwechsel ändern die Kennzahl nicht. Nach Speichern wird der Stand aktualisiert.

#### Scenario: FE-07 Unsicherheit
- **WHEN** Maße geschätzt, als Bereich oder unbekannt sind oder die Vormessung eine andere Saugstellenposition hat
- **THEN** werden Unsicherheiten pro Kennzahl sichtbar. Die Skizze erfindet keine Marken. Bei fehlender Vergleichbarkeit gibt es keine numerische Veränderung. Die jüngste Messung bleibt auch bei unbekanntem Nutzwert sichtbar.

### Requirement: Verlauf und weitere Bereiche (F-08)
Die Übersicht MUST nutzbare Wassersäulen als einzelne manuelle Datenpunkte nach Messzeit darstellen. Die Analyse bleibt eine getrennte Demo.

#### Scenario: FE-08 Zeitraum und Lücken
- **WHEN** zwischen 7 Tagen, 30 Tagen, 1 Jahr und Gesamt gewechselt wird
- **THEN** ist 30 Tage voreingestellt. Der Zeitraum endet am letzten Messtag und enthält nur passende Punkte ohne Verbindungslinie oder Interpolation. Geschätzte Bereiche zeigen ihre Grenzen. Echte Nullwerte sind auswählbar.

#### Scenario: FE-09 Werte nachlesen
- **WHEN** ein Punkt per Touch oder Tastatur ausgewählt wird
- **THEN** stimmen Zeitpunkt, Abstich, nutzbare Wassersäule, Einheit und Unsicherheit mit der Messungsliste überein.

#### Scenario: FE-10 Weitere Seiten
- **WHEN** Messungen, Messstellen und Einstellungen geöffnet werden
- **THEN** zeigen sie die privaten Tageswerte absteigend mit Abstich und beiden Wassersäulen, Beispielstationen mit Zeitpunkt und Einheit sowie die aktive Anzeigeeinstellung und den Zugang zu „Mein Brunnen“.
