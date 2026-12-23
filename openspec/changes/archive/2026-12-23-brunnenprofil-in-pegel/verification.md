# Abnahme am 23.12.2026

Integriert in `codex/messungen-in-pegel`; sämtliche Eingaben und gespeicherten Testprofile sind synthetisch.

| Kriterium | Nachweis |
| --- | --- |
| BP-01 | WellProfileEditorTest (Erstanlage, stabile Kennungen und optionale Maße), WellProfileHandlerTest (404, bedingte Erstanlage), well-profile.spec.ts (360 und 1280 px) |
| BP-02 | well-profile.test.ts (Punkt, Komma, unbekannt, Null, Qualitätsarten, Intervall); Browser-Erstanlage und Nachtrag |
| BP-03 | WellValidatorTest (Pflichtfelder und Bereichs-/Positionsprüfung), WellProfileHandlerTest (wertfreie Fehlerantwort), well-profile.spec.ts (Feldfehler und erhaltener Entwurf) |
| BP-04 | WellProfileEditorTest (Nachtrag, beide Stichtage, Wiener Tagesgrenze, kein Profilzustand vor erster Phase), Browser-Historie |
| BP-05 | WellProfileEditorTest und WellImporterTest (festes Datum, erhaltene Zusatzfelder und Folgephase, Serverzeit, unveränderte Revision), Browsertest Korrektur |
| BP-06 | WellImporterTest (Doppelstart, konkurrierende Erstanlage, veralteter Lesestand), WellProfileHandlerTest (ETag und Statuscodes), Browsertest Konflikt mit bewusstem Neuladen |
| BP-07 | WellProfileHandlerTest (fremde Betreiberkennung, ID-Token, fehlende Betreiberkonfiguration, kein Speicherzugriff), CDK-Test (JWT auf beiden Routen, begrenzte Rollen). Isolierte AWS-Abnahme siehe unten. |
| BP-08 | Leseprojektion ohne Standort/Höhenangaben; WellProfileHandlerTest (synthetische Markierung in Eingabe und Ausnahme fehlt in Antwort), Browser (Logout, Zurück, Vorwärts, verspätete Antwort, kein Profilwert in Web Storage). Markerprüfung siehe unten. |
| BP-09 | WellProfileHandlerTest und S3WellStoreTest (fehlendes Profil, S3-Lesefehler, fehlender Bucket), Browser (Ausfall, Wiederholung, Entwurf erhalten) |
| FE-01/02 | Navigation und Demo-Trennung im Browser. Der Folgechange messungen-in-pegel erlaubt zusätzlich private Messungen und die geschützte Mess-API. Dessen FE-01/02 bleibt maßgeblich. |

## Integrierte Prüfung

- Maven test im Offline-Modus mit 67 bestandenen Tests. npm run typecheck und acht CDK-Tests erfolgreich. Frontend unter Node 22 mit npm run check ohne Fehler oder Warnungen, 19 Unit-Tests, statischem Build und 34 bestandenen Browserprüfungen.
- Native CI-Pakete aus Lauf 51268034386 in einem separaten AWS-Stack mit synthetischen Konten, Profil und Messwerten geprüft. Erstanlage mit If-None-Match ergab 204, GET lieferte 200 und das erwartete Profil. Fehlende, abgelaufene, pool- oder clientfremde Tokens ergaben bei GET und PUT jeweils 401. Ein fremdes Konto im selben Client erhielt jeweils 403. Die Prüfung umfasste beide privaten Routen.
- Die CloudWatch-Gruppen des Teststacks, die beiden entpackten nativen CI-Programme, frontend/dist und die lokalen Testprotokolle enthielten keine geprüften synthetischen Profil- und Messwertmarker. Backend, Frontend-Quelltext, Tests und CDK-Code stimmen mit dem geprüften Release überein.
- Der integrierte Rollout ist im [Abnahmebericht](../2026-12-23-messungen-in-pegel/verification.md) dokumentiert. API über Lauf 51269129494 vor dem Frontend über 51269928509. Anonyme Zugriffe ergaben 401. Keine produktiven Testdaten geschrieben. Die separate API nutzt den bestehenden Profil-Bucket.
