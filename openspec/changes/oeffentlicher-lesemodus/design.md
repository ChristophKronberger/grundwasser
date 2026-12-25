## Context
Private GET- und PUT-Routen verlangen weiterhin JWT und Eigentümerprüfung.
## Goals / Non-Goals
Lesen ohne Konto. Keine öffentliche Profilroute oder Veröffentlichung der eHYD-Reihe.
## Decisions
Eine separate Lambda mit eigener Leseberechtigung stellt freigegebene Felder bereit. Profil und Revisionen verbleiben serverseitig. Nur ein Boolescher Wert je Messung markiert die Eignung für die aktuelle Bauphase. Die Browseransicht verwendet die bekannte Überdeckung als Bezug für geschätzte Kennzahlen.
## Risks / Trade-offs
Aus den Werten sind Brunnenmaße und eine ungefähre Region ableitbar. Öffentliche Aufrufe verursachen Kosten. Kein Rückruf bereits kopierter Daten möglich.
## Open Questions
Keine. Freigabe durch den Betreiber liegt vor.
