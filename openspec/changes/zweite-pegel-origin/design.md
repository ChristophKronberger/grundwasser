## Context
Die private API verwendet einen JWT-Authorizer und eine explizite Hosting-Origin.
## Goals / Non-Goals
Zusätzlicher Browserzugang bei gleichem Zugriffsschutz. Keine Änderung der DNS- oder Proxy-Konfiguration.
## Decisions
Beide Origins als getrennte SSM-Parameter referenzieren und die Stackänderung auf CORS begrenzen.
## Risks / Trade-offs
Auch der Proxy liefert Anmeldecode aus und muss vertrauenswürdig sein. Bei Rücknahme zuerst die zweite Referenz aus der Vorlage entfernen und ausrollen.
## Open Questions
Keine für die Domain.
