# Design

Status **Umgesetzt** am 23.12.2026. Abnahme und Rollout sind in verification.md dokumentiert.

## Context

Die Übersicht importiert demo.ts. WellTimeline und WellCalculator sind vorhanden. WellCalculator liefert eine vorzeichenbehaftete suctionCoverCm. Der CSV-Change definiert Tageswerte, Revisionen, Wiener Zeit und bedingtes Schreiben. Der Profil-Change plant API Gateway, Cognito und Betreiberprüfung. Das sind Abhängigkeiten, keine bereits verfügbaren Endpunkte.

## Goals / Non-Goals

Ein Messwert pro lokalem Tag. Rohwert ist der Abstich. Pumpenbetrieb, Messpunkt, Wetter und berechnete Höhe benötigen keine Formularfelder. Keine Persistenz berechneter Kennzahlen. Keine Prognose oder vermischte Datenreihe.

## Decisions

### Rechenvertrag

Pro Abfrage einen Profilstand laden. Je Messdatum WellTimeline auswählen und WellCalculator verwenden. Bei Widerspruch zuerst den Fehler behandeln. Für bekannte suctionCoverCm beide Grenzen einzeln auf mindestens null begrenzen. In Zentimetern weiterarbeiten, keine zweite Umrechnung. Qualität und Bereich beibehalten, erst in der Anzeige runden. Die vorzeichenbehaftete fachliche Überdeckung bleibt unverändert. Unbekannt ist null im JSON, ein gemessener Nullwert hat min und max gleich 0.

Für die Veränderung nur die unmittelbar vorherige Messung heranziehen. Bei verschiedenen Messpunkten oder Saugstellenpositionen, fehlenden Werten oder Intervallen entfällt die Differenz. Bei geschätzten Einzelwerten auch die Differenz kennzeichnen. Keine Änderung der Saugstellenposition als Wasseranstieg interpretieren.

### Vorgeschlagener API-Vertrag

Die private HTTP-API aus brunnenprofil-in-pegel um GET und PUT /measurements ergänzen. Bestehende Betreiberprüfung nutzen. Die Messfunktion darf das Brunnenprofil nur lesen. Keine Browserrechte auf S3. Übertragung im Body, Cache-Control no-store. Den gemeinsamen Messbestand der CLI wiederverwenden. Bei der erwarteten kleinen Tagesreihe genügt zunächst eine vollständige Abfrage der aktuellen Fassungen. Keine früheren Revisionen im Listen-Download.

- GET liefert 200, ETag des Messbestands und ein Objekt mit rows. Leerer Bestand hat rows=[] und bei noch fehlendem Objekt kein ETag. Eine Zeile enthält date (YYYY-MM-DD), time (HH:mm), depthM (Dezimaltext), waterCm, usableCm, pumpCoverCm, changeCm und reasonCode. Die Skizze erhält nur erforderliche Maße der damaligen Phase, ohne Standort oder Freitext. Maße sind null oder {min, max, estimated, interval}. Sortierung nach lokalem Datum absteigend.
- PUT erhält {mode, date, time, depthM}. mode ist create oder correct. Datum identifiziert den Tag. Komma oder Punkt ohne Tausendertrennzeichen akzeptieren und zur vorhandenen Validierung normalisieren. Keine vom Browser gelieferten Kennungen oder Berechnungen übernehmen. Bei bestehendem Messbestand If-Match mit geladenem ETag, sonst If-None-Match: *. Beim Schreiben atomar prüfen, auch gegenüber CSV. 428 bei fehlender Bedingung, 412 bei veraltetem Stand, 409 bei belegtem oder fehlendem Zieltag, 422 mit wertfreiem Feldcode. Nach 204 neu lesen. Bei fehlgeschlagenem Neuladen klar zwischen bestätigter Speicherung und Ladefehler unterscheiden.
- Fehlende Bauphase ist fachlich unbekannt. Infrastrukturfehler getrennt melden. Nur aktueller Bestand und Entwurf im flüchtigen Sitzungsspeicher. Bei Profiländerung oder Rückkehr zur Übersicht neu laden. Bei Logout Anfragen abbrechen und veraltete Antworten verwerfen.

### Anzeige

„+ Messung“ führt zum gemeinsamen Formular unter Messungen. Nach Speichern Liste und Übersicht aktualisieren. Datum und Alter anhand Wiener Kalendertage berechnen, heute, gestern, vor N Tagen. Keine Altersschwelle. Keine Rückrechnung auf den heutigen Stand.

30 Tage als vorgeschlagener Standard. Anker ist der letzte Messtag auch bei fehlendem Nutzwert. Einschließlich Anker und der vorausgehenden 6 bzw. 29 Tage. Für 1 Jahr gilt größer als das kalendarische Vorjahresdatum und bis einschließlich Anker, bei 29. Februar im Vorjahr auf 28. Februar begrenzen. Gesamt umfasst alle Tage. X-Achse nach tatsächlichem Zeitabstand. Einzelwerte als Punkte, Intervalle als auswählbare vertikale Spanne ohne erfundenen Mittelwert. Keine Linie zwischen Messungen. Keine fehlenden Werte als Null einfügen. Analyse behält eigene Demodaten und bisherige Filter.

## Risks / Trade-offs

- Erst die überlappende FE-01/02-Änderung aus brunnenprofil-in-pegel integrieren, dann diese Fassung abgleichen. Nur synthetische Fixtures. Keine produktiven Testschreibvorgänge.
- Vor Integration prüfen, ob ETag und Speicherschnittstelle der Vorgänger das Modell abdecken. Bei Abweichung Vertrag abstimmen, keine zweite Tageslogik implementieren. API vor Frontend bereitstellen. Rücknahme darf keine gespeicherten Messungen ändern.
- Eine nutzbare Höhe ist ein geometrischer Wert. Keine Betriebsfreigabe oder Garantie für die Förderung ableiten.
