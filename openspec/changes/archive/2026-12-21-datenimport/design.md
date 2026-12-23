# Design

## Context

Das [Importvorhaben](proposal.md) verbindet historische Reihen mit rollierenden Exporten. Die [Quellenübersicht](../../../../docs/data-sources.md) beschreibt ein 48-Stunden-Fenster und ganzjährig UTC+1 für OÖ. Die tatsächliche Abdeckung muss je Quelle überprüft werden.

## Goals / Non-Goals

Ziel ist ein lokal reproduzierbarer Import mit dauerhaftem privatem Archiv und kostengünstigem Serverless-Betrieb. Die [Szenarien](specs/groundwater-import/spec.md) definieren die Abnahme. Visualisierung und private Brunnenmessungen liegen außerhalb dieses Changes.

## Decisions

Die eHYD-Historie wird über den offiziellen Download manuell beschafft. Beim lokalen Import werden Originaldatei, tatsächlicher Downloadzeitpunkt und gegebenenfalls separate Stammdaten privat übergeben. Die Dateibezeichnung allein genügt für die Zuordnung nicht. Importzeit und Downloadzeit bleiben getrennt. Auch spätere Jahrgänge und Korrekturen nutzen diesen Weg. Der geplante Serverless-Abruf betrifft ausschließlich die OÖ-Daten.

- GitHub Actions übergibt die Stationsauswahl aus einem Secret an die private Laufzeitkonfiguration. Lokal kommt sie aus der Umgebung. Öffentliche Builds arbeiten mit synthetischen Daten. Fehlerausgaben verwenden neutrale Fehlercodes, da auch URLs und Dateinamen die Auswahl verraten können.
- Getrennte Adapter für eHYD und OÖ entkoppeln Abruf, Parsen und Normalisierung. Eine explizite Zuordnung anhand geprüfter Stammdaten verbindet die Kennungen. Zeitpunkte werden in UTC verglichen. Tagesmittel behalten ihren fachlichen Bezugszeitraum.
- Vor der Verarbeitung wird jeder Export verlustfrei komprimiert und mit privatem Abrufprotokoll in S3 gesichert. Identische Inhalte können über die Prüfsumme wiederverwendet werden. Jeder Abruf bleibt nachvollziehbar. Das Archiv ermöglicht Neuberechnungen auch nach der Verdichtung.
- Quelle, Stations- und Reihenkennung, Messgröße, Bezug, Zeitraum und Auflösung identifizieren eine Beobachtung. Nach Einheitenprüfung erzeugen Änderungen an Wert oder Status eine Revision. Beim Wiederaufbau entscheidet die dokumentierte Revisionsfolge unabhängig von der Lesereihenfolge.
- Die Verdichtung erzeugt aus gültigen Beobachtungen eine neue Fassung für den betroffenen Zeitraum. Erst nach erfolgreicher Prüfung und Veröffentlichung dürfen ersetzte Stundenwerte entfallen. Ein erneuter Lauf nach Abbruch muss denselben Bestand ergeben. Tageswerte enthalten keine Extremwerte.
- Die [Architektur](../../../../docs/architecture.md) legt DynamoDB, S3, Quarkus Native und stündliche Abrufe fest. GitHub Actions baut alle Komponenten. Pull Requests verwenden synthetische Eingaben. Nur Deployments von main nutzen kurzlebige AWS-Rollen über OIDC. Die Stationsauswahl gelangt ausschließlich in die private Backend-Laufzeit.
- Die GitHub-Deploymentrolle kann ausschließlich den Code der Importfunktion aktualisieren, ihren Update-Status lesen und den Stationsparameter schreiben. Die AWS-Infrastruktur wird mit der angemeldeten Administratoridentität aus CDK und einem in GitHub Actions gebauten Paket bereitgestellt. So erhält das öffentliche Repository keine dauerhaften IAM- oder CloudFormation-Administrationsrechte.

### Verdichtung der OÖ-Reihe

Der Messtag reicht von 00 Uhr MEZ bis ausschließlich 00 Uhr MEZ des Folgetags. Der feste Quelloffset UTC+1 ergibt auch bei Sommerzeitwechseln 24 Stunden. Stichtag ist das aktuelle MEZ-Datum minus zwei Kalenderjahre. Fehlt der 29. Februar im Zieljahr, gilt der 28. Februar. Nur Tage vor dem Stichtag werden verdichtet.

Innerhalb einer Stunde zählen gültige, revisionsbereinigte Messungen gleich. Jede belegte Stunde trägt gleich viel zum Tageswert bei, damit eine höhere Messfrequenz einzelne Stunden nicht übergewichtet. Eine belegte Stunde genügt. Messanzahl und belegte Stunden bleiben getrennt erhalten. Fehlende Stunden werden ausgelassen. Bei weniger als 24 belegten Stunden gilt der Tag als unvollständig.

Für die Stundenreihe und ihre Verdichtung ist OÖ maßgeblich. eHYD bleibt für die veröffentlichten Monatsmittel maßgeblich. Beide Reihen behalten ihre Herkunft und Auflösung, auch bei Überschneidungen. Ein monatlicher Wert kann keine Tageslücke schließen.

## Risks / Trade-offs

Ein Ausfall über das Exportfenster hinaus kann Lücken hinterlassen. Die Abdeckung beider Quellen wird verglichen und fehlende Zeiträume bleiben sichtbar. Eine dauerhafte Rohdatenablage erhöht den Speicherbedarf. Die Kostenrechnung umfasst auch überlappende Exporte, Anfragen, Übertragung und Logs.

## Open Questions

- Die [Quellenprüfung](../../../../docs/data-sources.md) bestätigt Monatsmittel und eine zeitliche Lücke zum OÖ-Export. Vor einem direkten Vergleich die Höhenreferenz der OÖ-Werte klären.
