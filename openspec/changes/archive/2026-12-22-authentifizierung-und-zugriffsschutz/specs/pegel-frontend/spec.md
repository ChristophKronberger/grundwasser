# Spec Delta

## MODIFIED Requirements

### Requirement: Erkennbare Demo (Q-04)
Pegel MUST nach der Anmeldung in allen Bereichen deutschsprachig und als schreibgeschützte Demo mit synthetischen Daten erkennbar sein.

#### Scenario: FE-01 Direkteinstieg
- **WHEN** ein beliebiger Bereich ohne Sitzung direkt geöffnet wird
- **THEN** erscheint vor allen App-Inhalten die Anmeldung und danach derselbe Bereich mit Name, Logo, Seitentitel und „Demo · Beispieldaten“ ohne Eingabe für echte Messungen.

#### Scenario: FE-02 Datenquellen
- **WHEN** alle Bereiche im statischen Build aufgerufen werden
- **THEN** werden neben lokalen Ressourcen nur Cognito-Anfragen ausgeführt und der Build enthält weder private Daten noch Zugangsdaten.
