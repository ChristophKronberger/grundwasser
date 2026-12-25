# Grundwasser Monitoring

Dieses Projekt soll die Entwicklung des Grundwasserstands in einer Region Oberösterreichs nachvollziehbar machen. Dazu werden öffentliche Messreihen mit historischen Daten und eigenen Brunnenmessungen zusammengeführt. Ein langfristiges Archiv ermöglicht den Vergleich über mehrere Jahre.

## Ziele

- Aktuelle Grundwasserstände ausgewählter öffentlicher Messstellen aus den Open Government Data (OGD) des Landes Oberösterreich regelmäßig abrufen.
- Verfügbare historische Zeitreihen importieren und fortlaufend archivieren.
- Eigene manuelle Brunnenmessungen erfassen und mit geeigneten regionalen Referenzmessstellen vergleichen.
- Den eigenen Brunnen, die Messmethodik und relevante Veränderungen im Zeitverlauf privat dokumentieren.
- Serverless Data Fetching praktisch erlernen und einen möglichst kostengünstigen AWS-Betrieb anstreben.

## Projektstand

Der lokale Java-Importer verarbeitet eHYD-CSV und OÖ-ZRXP. Der stündliche Serverless-Abruf mit Quarkus Native auf AWS Lambda, privatem S3-Archiv, DynamoDB-Zeitreihen und OIDC-Deployment über GitHub Actions läuft in `eu-north-1` und ist für GW-01 bis GW-15 verifiziert.

Pegel zeigt ohne Anmeldung den letzten manuellen Messstand und die nutzbare Wassersäule. Unter [Mein Brunnen](openspec/specs/pegel-well-profile/spec.md) lassen sich Bauphasen pflegen. Die [Messungen](openspec/specs/pegel-measurements/spec.md) können einzeln erfasst oder per [CSV](docs/manuelle-messungen.md) importiert werden. Messstellen zeigt die zuletzt verfügbaren Stundenmittel der ausgewählten öffentlichen Stationen über die öffentliche Lese-API. Die Analyse vergleicht manuelle Messpunkte mit OÖ-Verläufen und nach Anmeldung zusätzlich den eHYD-Monatsmitteln auf einer gemeinsamen Zeitachse. Fehlende Daten werden gekennzeichnet. Die [lokale Frontend-Anleitung](frontend/README.md) beschreibt den Start und die Prüfungen.

## Lokaler Import

Java 21 oder neuer und Maven werden benötigt. Für den lokalen Import reicht `mvn -f backend/core/pom.xml verify`. Der vollständige Build einschließlich der Lambda-Adapter läuft mit `mvn -f backend/pom.xml verify`. Ein bestehendes privates Verzeichnis außerhalb von Git als `GROUNDWATER_HOME` wählen. `STATION_IDS` enthält die sechsstelligen HZB-Kennungen, durch Kommas getrennt. Das folgende Beispiel liest die Auswahl unter zsh verdeckt ein.

```sh
export GROUNDWATER_HOME="$HOME/.grundwasser"
mkdir -p -m 700 "$GROUNDWATER_HOME"
read -rs 'STATION_IDS?Private Stationsauswahl: '
export STATION_IDS
java -cp backend/core/target/classes at.grundwasser.Importer fetch
java -cp backend/core/target/classes at.grundwasser.Importer status
```

Der Abruf benötigt eine gültige HTTPS-Zertifikatskette im Java-Vertrauensspeicher. Falls der lokale Abruf wegen des Vertrauensspeichers fehlschlägt, lässt sich der offizielle Export im Browser herunterladen und mit dem unten beschriebenen Dateiimport übernehmen.

Für den manuellen Import die Originaldatei über `EXPORT_FILE` und den tatsächlichen Downloadzeitpunkt als ISO-8601-Zeit mit Offset über `RETRIEVED_AT` übergeben. Beispiel für das Zeitformat ist `2025-03-05T12:00:00Z`.

```sh
java -cp backend/core/target/classes at.grundwasser.Importer ehyd "$EXPORT_FILE" "$RETRIEVED_AT"
java -cp backend/core/target/classes at.grundwasser.Importer rebuild
```

Für einen lokalen ZRXP-Export `ooe` anstelle von `ehyd` verwenden. Der eHYD-Import liest die HZB-Kennung aus dem CSV-Kopf. Monatsmittel und veröffentlichte Jahresextreme bleiben getrennte Quellreihen. Die TXT-Stammdaten dienen der manuellen Gegenprüfung.

Das Verzeichnis `raw/` enthält GZIP-Originale mit Abrufzeit, Quelle und SHA-256 im Dateinamen. `rebuild` prüft die Originale und ersetzt `series.csv` atomar. Die OÖ-Zeitspalte verwendet feste MEZ, eHYD behält die Kalendereinträge der Quelle. `status` meldet das Alter des letzten verarbeiteten OÖ-Abrufs in Sekunden. Ein Exitcode von 1 signalisiert einen Fehler. Für unterschiedliche Stationsauswahlen separate private Verzeichnisse verwenden.

## Dokumentation

| Datei | Inhalt |
| --- | --- |
| [AGENTS.md](AGENTS.md) | Projektkontext und Hinweise für die Entwicklung mit Codex |
| [Anforderungen](docs/requirements.md) | Funktionsumfang, Qualitätsziele und offene Fragen |
| [Architektur](docs/architecture.md) | Datenfluss, Architekturvorschlag und technische Optionen |
| [Datenquellen](docs/data-sources.md) | Offizielle Quellen, historische Daten und Importhinweise |

## Spec-Driven Development

Mit OpenSpec dokumentieren wir [Vorschlag](openspec/changes/archive/2026-12-21-datenimport/proposal.md), [Entwurf](openspec/changes/archive/2026-12-21-datenimport/design.md), [Spezifikation](openspec/specs/groundwater-import/spec.md) und [Aufgaben](openspec/changes/archive/2026-12-21-datenimport/tasks.md).

Für jede Funktion beschreiben wir zuerst das gewünschte Verhalten mit prüfbaren Beispielen. Daraus leiten wir Aufgaben und Tests ab. Der [Entwicklungsablauf](AGENTS.md#spec-driven-development) gilt auch für spätere Änderungen.

Die [Spezifikation zum Grundwasserimport](openspec/specs/groundwater-import/spec.md) beschreibt unter anderem, wie der Import mit überlappenden Dateien und korrigierten Messwerten umgehen soll. Die [Pegel-Spezifikation](openspec/specs/pegel-frontend/spec.md) beschreibt die mobile Oberfläche mit Brunnenquerschnitt und Pumpendarstellung. Der zugehörige [Change](openspec/changes/archive/2026-12-22-frontend-grundgeruest/proposal.md) ist archiviert.

## Datenschutz

Dieses Repository ist öffentlich. Private Brunnenkoordinaten, Adressen, personenbezogene Daten, eigene reale Messreihen, identifizierende Fotos oder Dokumente sowie Zugangsdaten gehören ausschließlich in zugriffsgeschützte Speicher außerhalb des öffentlichen Repositorys. Für Beispiele und Tests werden öffentliche, entsprechend lizenzierte oder synthetische Daten verwendet.

## Nächste Schritte

1. Laufenden Betrieb, Archivwachstum und monatliche AWS-Kosten im Zielkonto beobachten.
2. Höhenreferenz der OÖ-Werte vor dem direkten Vergleich mit eHYD-Daten und eigenen Messungen klären.
3. Manuelle Messungen, Authentifizierung, Datenanbindung für Pegel, Vergleichsansicht und private Brunnendokumentation in separaten OpenSpec-Changes umsetzen.
