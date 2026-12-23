# Proposal

## Why

Als Betreiber möchte ich am Handy mein Brunnenprofil pflegen und frühere Bauphasen nachtragen. So bleiben die damals gültigen Maße für spätere Auswertungen erhalten, auch wenn ich eine ältere Schätzung heute korrigiere.

## What Changes

- Einstellungen → Mein Brunnen öffnet das private Profil mit aktuellem Stand und datierter Historie.
- Profil anlegen, Bauphase ergänzen und einzelne Bauphase korrigieren. Speichern über eine geschützte API mit Versionsprüfung.
- Messungen, Berechnungen, Standortbearbeitung, Löschen und Freigaben bleiben außerhalb des Changes. Das Dashboard verwendet weiterhin Beispieldaten.

## Capabilities

### New Capabilities

- `pegel-well-profile` verbindet die mobile Profilpflege mit der bestehenden Brunnenlogik (F-07, Q-04, Q-05, Q-07).

### Modified Capabilities

- `pegel-frontend` trennt das private Formular von der schreibgeschützten Demo und erlaubt die Profil-API.

## Impact

SvelteKit, Java-Brunnenmodul, AWS-Zugriffsrechte, Infrastruktur und CI/CD. Die bestehende CLI und das versionierte Speicherformat bleiben kompatibel. Keine echten Profilwerte im Repository.
