## MODIFIED Requirements

### Requirement: Sitzung (Q-04, Q-07)
Pegel MUST die Sitzung beim Start und bei Rückkehr in die App prüfen und eine Abmeldung ermöglichen.

#### Scenario: AUTH-05 Fortsetzen
- **WHEN** die Seite mit erneuerbarer Sitzung im selben Browser wieder geöffnet wird
- **THEN** erscheint der angeforderte Bereich ohne erneute Passworteingabe.

#### Scenario: AUTH-06 Ende
- **WHEN** der Nutzer sich abmeldet oder die Sitzung nicht mehr erneuert werden kann
- **THEN** verschwinden private Inhalte. Einstellungen verlangen auch nach Zurücknavigation und Neuladen die Anmeldung. Öffentliche Seiten bleiben lesbar.

#### Scenario: AUTH-07 Konfiguration
- **WHEN** die Cognito-Konfiguration fehlt
- **THEN** scheitert die Veröffentlichung und ein fehlerhaft konfigurierter Client bietet keinen Gastzugang an.
