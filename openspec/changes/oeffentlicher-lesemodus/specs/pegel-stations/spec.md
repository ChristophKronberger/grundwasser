## MODIFIED Requirements

### Requirement: Stationsauswahl schützen (Q-04, F-01)
Pegel MUST die private Stationsschnittstelle schützen und öffentliche OÖ-Lesewerte getrennt ausliefern.

#### Scenario: MS-01 Zugriff
- **WHEN** ein Aufruf der privaten Schnittstelle ohne berechtigtes Zugriffstoken erfolgt
- **THEN** wird er vor jedem Speicherzugriff abgewiesen. Die private Übersicht bietet GET /stations, ohne freie Wahl von Stationskennungen und ohne Cache.
