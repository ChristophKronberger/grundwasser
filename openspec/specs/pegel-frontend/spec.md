# pegel-frontend Specification

## Purpose

Pegel zeigt am Smartphone den letzten Wasserstand und bietet am Desktop mehr Platz für die Auswertung synthetischer Messungen.

Status **Umgesetzt**. Alle Beispiele sind synthetisch.

## Requirements

### Requirement: Erkennbare Datenquellen (Q-04)
Pegel MUST eigene Messungen und öffentliche Messdaten in deutscher Sprache eindeutig kennzeichnen.

#### Scenario: FE-01 Direkteinstieg
- **WHEN** ein Bereich ohne Sitzung geöffnet wird
- **THEN** erscheint zuerst die Anmeldung, danach derselbe Bereich mit Name, Logo und Seitentitel. Die Analyse zeigt „Brunnen und Messstellen“, Messstellen zeigen „Öffentliche Messdaten“, das Profil „Privates Brunnenprofil“. Übersicht und Messungen zeigen nur eigene Daten oder einen expliziten Leer- oder Fehlerzustand.

#### Scenario: FE-02 Datenquellen
- **WHEN** die statische App genutzt wird
- **THEN** sind neben lokalen Ressourcen nur Cognito und die geschützten Profil-, Mess- und Stationsschnittstellen erlaubt. Der Build enthält keine echten privaten Daten oder Zugangsdaten. Die App enthält keine synthetischen Messreihen.

### Requirement: Responsive Navigation (Q-07)
Die Oberfläche MUST Übersicht, Messungen, Messstellen, Analyse und Einstellungen per Touch und Tastatur erreichbar machen und den aktiven Bereich kennzeichnen.

#### Scenario: FE-03 Smartphone
- **WHEN** bei 360 × 800 CSS-Pixeln alle Bereiche durchlaufen werden
- **THEN** bleibt die Navigation unten erreichbar, jede Zielfläche misst mindestens 44 × 44 CSS-Pixel und weder horizontales Seitenscrollen noch verdeckte letzte Inhalte treten auf.

#### Scenario: FE-04 Desktop
- **WHEN** bei 1280 × 800 CSS-Pixeln mit Tab und Enter navigiert wird
- **THEN** stehen die Links seitlich, der Fokus ist sichtbar und der aktive Link ist auch ohne Farbe eindeutig.

#### Scenario: FE-05 Erscheinungsbild
- **WHEN** das System zwischen hellem und dunklem Modus wechselt
- **THEN** folgen alle Seiten einschließlich Diagrammen und Fokusmarkierungen der Einstellung und bleiben lesbar.

### Requirement: Brunnenübersicht (F-08)
Die Übersicht MUST die letzte manuelle Messung mit nutzbarer Wassersäule als Hauptkennzahl sowie Zeitpunkt, Alter, Veränderung, Gesamtwassersäule, Pumpenüberdeckung und schematischem Querschnitt darstellen.

#### Scenario: FE-06 Letzter Messstand
- **WHEN** am 18.06.2032 die letzte Messung vom 08.06.2032 um 14:35 Uhr 60 cm nutzbar ergibt und die vorherige vergleichbare Messung 48 cm ergab
- **THEN** stehen „Letzte manuelle Messung“, 60 cm nutzbare Wassersäule, 08.06.2032, 14:35, „vor 10 Tagen“ und +12 cm zur Vormessung auf der Übersicht. Zeitraumwechsel ändern die Kennzahl nicht. Nach Speichern wird der Stand aktualisiert.

#### Scenario: FE-07 Unsicherheit
- **WHEN** Maße geschätzt, als Bereich oder unbekannt sind oder die Vormessung eine andere Saugstellenposition hat
- **THEN** werden Unsicherheiten pro Kennzahl sichtbar. Die Skizze erfindet keine Marken. Bei fehlender Vergleichbarkeit gibt es keine numerische Veränderung. Die jüngste Messung bleibt auch bei unbekanntem Nutzwert sichtbar.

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

### Requirement: Statische Auslieferung (Q-07)
Das Frontend MUST mit der vorhandenen Pipeline statisch auslieferbar sein.

#### Scenario: FE-11 Reproduzierbarer Build
- **WHEN** im Frontend unter Node 22 npm ci und npm run build erfolgreich laufen
- **THEN** enthält dist eine nichtleere index.html und alle fünf Bereiche lassen sich auf einem statischen Server direkt öffnen und neu laden.

### Requirement: Tauchpumpe im Querschnitt (F-08)
Pegel MUST die Tauchpumpe schematisch anhand der zum Messzeitpunkt geltenden Überdeckungen im Schacht zeigen.

#### Scenario: PU-01 Lage
- **WHEN** bei 120 cm Wasser die Pumpenoberkante 20 cm und die Saugstelle 60 cm unter Wasser liegen
- **THEN** beginnt die Pumpe mit Steigrohr 100 cm über der Sohle und das Ansauggitter 60 cm über der Sohle. Bei sinkendem Wasser bleiben beide Positionen am Schacht verankert.

#### Scenario: PU-02 Grenzen
- **WHEN** Positionen fehlen, als Intervall vorliegen oder sich widersprechen
- **THEN** entfällt der Pumpenkörper. Einzelne bekannte Marken bleiben sichtbar. Schätzungen sind gekennzeichnet.

#### Scenario: PU-03 Bauform
- **WHEN** Pumpenoberkante und Saugstelle im Schacht eindeutig positionierbar sind
- **THEN** zeigt der Querschnitt einen schlanken Edelstahlkörper mit Anschluss, Ösen und Kabel. Die seitliche Ansaugöffnung beginnt an der Saugmarke. Der schematische Motor darunter bleibt oberhalb der Sohle. Hersteller- und Serienangaben fehlen.
