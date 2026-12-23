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
