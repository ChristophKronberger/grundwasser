# Proposal

## Why

Am Brunnen möchte ich nur den Abstich eingeben und später erkennen, wie viel Wasser bei der letzten Lichtlotmessung über der Saugstelle stand. Auch nach einem Umbau soll der damalige Zustand nachvollziehbar bleiben.

## What Changes

- Tagesmessungen in Pegel anlegen, nachtragen, korrigieren und nachlesen (F-05).
- Nutzbare Wassersäule am Messtag, Zeitpunkt, Alter und Verlauf auf der Übersicht anzeigen (F-07, F-08).
- Abstich und Messbezug für spätere Vergleiche erhalten (F-06). Private Daten bleiben im geschützten Bereich (Q-01, Q-02, Q-04, Q-07).
- Analyse und Messstellen bleiben Beispielansichten. Stationsabgleich, Prognosen, Umbau-Markierungen, Pumpenbetrieb, Wetter und Löschen folgen hier nicht.

## Capabilities

### New Capabilities

- `pegel-measurements` verbindet mobile Tagesmessungen mit der privaten Messreihe und der historischen Brunnenkonfiguration.

### Modified Capabilities

- `pegel-frontend` zeigt echte Tageswerte in Messungen und Übersicht und trennt sie von den Beispieldaten.

## Impact

SvelteKit, Java, private API, IAM, CI und Tests. Abhängig von manuelle-messungen und brunnenprofil-in-pegel. Deren Implementierungen liegen erst teilweise in getrennten Worktrees vor. Vor Integration müssen die Schnittstellen zusammengeführt sein. Kein zweiter Messspeicher.
