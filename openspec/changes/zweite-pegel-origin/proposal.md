## Why
Pegel soll hinter einem vorhandenen Reverse Proxy erreichbar sein (Q-04, Q-07).
## What Changes
Zusätzliche explizite HTTPS-Origin für die private API.
## Capabilities
### Modified Capabilities
- pegel-auth erhält eine Anforderung für die Browserfreigabe.
## Impact
API Gateway und SSM. Keine neue Route oder öffentliche Datenfreigabe.
