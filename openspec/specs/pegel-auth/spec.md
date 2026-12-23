# pegel-auth Specification

## Purpose

Pegel ermöglicht dem Betreiber persönlichen Zugang zur bestehenden Anwendung am Smartphone und Desktop.

## Requirements

### Requirement: Persönlicher Zugang (Q-04)
Pegel MUST die Anmeldung per E-Mail und Passwort auf administrativ angelegte Konten begrenzen.

#### Scenario: AUTH-01 Konto
- **WHEN** jemand die Anmeldung öffnet oder direkt eine Selbstregistrierung versucht
- **THEN** fehlt ein Registrierungsangebot und Cognito lehnt die Selbstregistrierung ab.

#### Scenario: AUTH-02 Erstanmeldung
- **WHEN** der eingeladene Nutzer sein temporäres Passwort verwendet
- **THEN** muss er vor dem Öffnen der App ein eigenes Passwort setzen.

#### Scenario: AUTH-03 Wiederherstellung
- **WHEN** der Nutzer sein Passwort vergessen hat
- **THEN** kann er über einen Code an seine verifizierte E-Mail ein neues Passwort setzen und sich anmelden.

#### Scenario: AUTH-04 Fehler
- **WHEN** Zugangsdaten falsch sind oder die Verbindung scheitert
- **THEN** bleibt die App geschlossen und zeigt einen deutschen Hinweis mit erneutem Versuch ohne Auskunft über die Existenz des Kontos.

### Requirement: Sitzung (Q-04, Q-07)
Pegel MUST die Sitzung beim Start und bei Rückkehr in die App prüfen und eine Abmeldung ermöglichen.

#### Scenario: AUTH-05 Fortsetzen
- **WHEN** die Seite mit erneuerbarer Sitzung im selben Browser wieder geöffnet wird
- **THEN** erscheint der angeforderte Bereich ohne erneute Passworteingabe.

#### Scenario: AUTH-06 Ende
- **WHEN** der Nutzer sich abmeldet oder die Sitzung nicht mehr erneuert werden kann
- **THEN** verschwinden App-Inhalte und die Anmeldung bleibt auch nach Zurücknavigation und Neuladen sichtbar.

#### Scenario: AUTH-07 Konfiguration
- **WHEN** die Cognito-Konfiguration fehlt
- **THEN** scheitert die Veröffentlichung und ein fehlerhaft konfigurierter Client bietet keinen Gastzugang an.
