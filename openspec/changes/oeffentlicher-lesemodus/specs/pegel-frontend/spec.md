## MODIFIED Requirements

### Requirement: Erkennbare Datenquellen (Q-04)
Pegel MUST eigene Messungen und öffentliche Messdaten in deutscher Sprache eindeutig kennzeichnen.

#### Scenario: FE-01 Direkteinstieg
- **WHEN** ein Bereich ohne Sitzung geöffnet wird
- **THEN** sind freigegebene Ansichten direkt lesbar. Einstellungen verlangen die Anmeldung. Die Analyse zeigt „Brunnen und Messstellen“, Messstellen zeigen „Öffentliche Messdaten“, das Profil „Privates Brunnenprofil“. Übersicht und Messungen zeigen nur eigene Daten oder einen expliziten Leer- oder Fehlerzustand.

#### Scenario: FE-02 Datenquellen
- **WHEN** die statische App genutzt wird
- **THEN** sind neben lokalen Ressourcen nur Cognito, freigegebene Leseendpunkte und die geschützten Profil-, Mess- und Stationsschnittstellen erlaubt. Der Build enthält keine echten privaten Daten oder Zugangsdaten. Die App enthält keine synthetischen Messreihen.
