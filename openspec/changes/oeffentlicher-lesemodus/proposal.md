## Why
Leser sollen Pegel und bisherige Messungen ohne Konto ablesen (F-05, F-06, F-08, Q-04).
## What Changes
Öffentliche Leseansicht und isolierte GET-Routen. Der Betreiber gibt die Messreihe einschließlich Abstich und genauer Uhrzeit ausdrücklich frei.
## Capabilities
### New Capabilities
- pegel-public
### Modified Capabilities
- pegel-frontend und pegel-auth trennen Lesen und Verwaltung.
## Impact
Frontend, API Gateway, lesende Lambda und Datenschutzanforderung.
