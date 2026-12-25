## MODIFIED Requirements

### Requirement: Private Messreihe (Q-04)
Das System MUST die private Messschnittstelle und Revisionen nur dem Betreiber zugänglich machen und Eingaben unabhängig von Ableitungen erhalten.

#### Scenario: MP-09 Zugriff
- **WHEN** ein privater Lese- oder Schreibaufruf ohne gültiges Zugriffstoken des richtigen Pools, Clients und Betreiberkontos erfolgt
- **THEN** wird der Zugriff vor dem Speicherzugriff abgewiesen. Profiländerungen sind über die Messschnittstelle ausgeschlossen.

#### Scenario: MP-10 Sitzungsende
- **WHEN** der Betreiber sich abmeldet oder die Sitzung endet
- **THEN** verschwinden private Messantworten und Entwürfe auch bei Zurücknavigation und verspäteten Antworten. Private Inhalte fehlen in URLs, Logs, statischen Dateien und persistenten Browserdaten.

#### Scenario: MP-11 Leerstand und Ausfall
- **WHEN** der Bestand leer ist oder ein Zugriff scheitert
- **THEN** bietet nur der bestätigte Leerstand die erste Erfassung an. Bei Fehler gibt es eine Wiederholungsmöglichkeit ohne Demo-Ersatz, falsche Erfolgsmeldung oder Verlust des Entwurfs bei bestehender Sitzung.
