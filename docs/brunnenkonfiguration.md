# Brunnenkonfiguration

Das private Brunnenprofil dokumentiert die technischen Maße eines eigenen Brunnens über die Zeit. Alle Beispiele in dieser Anleitung verwenden synthetische Daten. Das echte Brunnenprofil wird **außerhalb** des Git-Repositorys gespeichert (z. B. unter `$GROUNDWATER_HOME/well-profile.json`).

## Lokale Nutzung (offline)

Voraussetzung ist der gebaute Backend-Stand (`mvn -f backend/core/pom.xml -Pcli verify`).

- **Privater Dateipfad:** Die Profil-JSON-Datei darf niemals innerhalb eines Git-Arbeitsverzeichnisses liegen (`PRIVATE_PATH_IN_REPO`). Empfohlen ist ein geschütztes Verzeichnis außerhalb von Git wie `"$GROUNDWATER_HOME/well-profile.json"` mit Dateirechten `600`.
- **Tagesgrenze in `Europe/Vienna`:** Jeder Zustand gilt ab seinem Kalenderdatum `gueltigAb` (`00:00` Uhr lokal in `Europe/Vienna`). Der vorherige Zustand endet mit Ablauf des Vortags exklusiv; ein Wechseldatum gehört vollständig zum neuen Zustand.
- **Rundung:** Interne Berechnungen erfolgen exakt in Metern (`BigDecimal`). Erst die Ausgabe rundet `cm`- und `Liter`-Werte kaufmännisch (`HALF_UP`) auf ganze Zahlen. Schätzungen und Intervallgrenzen bleiben an allen abgeleiteten Kennzahlen sichtbar.

```sh
# 1. Privates Profil lokal prüfen (ohne AWS-Zugriff)
java -cp "backend/core/target/classes:backend/core/target/lib/*" at.grundwasser.WellCli validate "$GROUNDWATER_HOME/well-profile.json"

# 2. Kennzahlen für ein lokales Datum, Messpunkt-ID und Abstich (in m) berechnen
java -cp "backend/core/target/classes:backend/core/target/lib/*" at.grundwasser.WellCli calc "$GROUNDWATER_HOME/well-profile.json" 2032-03-01 MP-2 6.0
```

## Privater Import nach AWS S3 und Revisionen

Das Profil wird lokal außerhalb von Git gepflegt und explizit in den versionierten S3-Bucket (`WellBucketName` aus dem CloudFormation-Stack `WellConfiguration`) unter dem festen neutralen Objektschlüssel `well/profile.json` importiert.

1. **Private AWS-Anmeldung:** Mit dem privaten AWS-Profil anmelden (z. B. `aws login --profile grundwasser` oder temporäre Rolle `WellAccessRoleArn` über `aws sts assume-role`) und temporäre Zugangsdaten für das Java-Werkzeug in die aktuelle Shell-Umgebung übernehmen. Zugangsdaten und `WELL_BUCKET` nicht in Git speichern.
2. **Import mit Vorschau:** Vor dem Schreiben prüft `WellCli` die lokale Datei offline, vergleicht den normalisierten fachlichen Stand ohne technische Zeitstempel gegen S3, zeigt betroffene Zeiträume als Vorschau und schreibt nur bei Änderungen bedingt auf den gelesenen `ETag` (oder erstmalig bei Abwesenheit). Bei unverändertem Inhalt entsteht keine neue Version.

```sh
aws login --profile grundwasser
eval "$(aws configure export-credentials --profile grundwasser --format env)"
export AWS_REGION=eu-north-1
export WELL_BUCKET="<WellBucketName>"

java -cp "backend/core/target/classes:backend/core/target/lib/*" at.grundwasser.WellCli import "$GROUNDWATER_HOME/well-profile.json"
```

3. **Versionen abrufen und Wiederherstellung:** Jede Revision bleibt in S3 als eigene Version abrufbar (`versions` / `get-version`). Um eine frühere Angabe fachlich wiederherzustellen oder zu korrigieren, die gespeicherte Zwischenversion abrufen, in der lokalen Profil-JSON-Datei mit aktuellem `grund` anpassen und als neue Revision mit `import` einspielen (alte Versionen werden nie gelöscht).

```sh
# Alle gespeicherten Versionen auflisten
java -cp "backend/core/target/classes:backend/core/target/lib/*" at.grundwasser.WellCli versions

# Eine bestimmte Version (inkl. Revision-Metadaten) abrufen
java -cp "backend/core/target/classes:backend/core/target/lib/*" at.grundwasser.WellCli get-version "<VersionId>" > "$GROUNDWATER_HOME/recovered-revision.json"
```

## JSON-Schema (Version 1)

| Feld | Ebene | Pflicht | Beschreibung |
| --- | --- | --- | --- |
| `schemaVersion` | Profil | Ja | Schema-Version (`1`) |
| `brunnenId` | Profil | Ja | Stabile interne Brunnenkennung |
| `zustaende` | Profil | Ja | Liste vollständiger Bau- und Ausbauzustände (mindestens 1) |
| `gueltigAb` | Zustand | Ja | Fachlicher Gültigkeitsbeginn (`YYYY-MM-DD`, Kalenderdatum in `Europe/Vienna`) |
| `grund` | Zustand | Ja | Anlass oder Änderungsgrund |
| `bauart` | Zustand | Ja | Bauart (z. B. `Schachtbrunnen`, `Bohrbrunnen`) |
| `material` | Zustand | Nein | Ausbaumaterial (z. B. `Betonringe`) |
| `messpunktId` | Zustand | Ja | Kennung des Bezugspunkts |
| `messpunktBeschreibung` | Zustand | Ja | Beschreibung des Messpunkts |
| `tiefe` | Zustand | Ja | Brunnentiefe in `m` ab Messpunkt (positiv, größer als 0) |
| `pumpenoberkante` | Zustand | Nein | Tiefe der Pumpenoberkante in `m` ab Messpunkt |
| `ansaugkante` | Zustand | Nein | Tiefe der oberen Ansaugkante in `m` ab Messpunkt |
| `innendurchmesser` | Zustand | Nein | Konstanter Innendurchmesser in `m` (positiv, größer als 0) |
| `seehoehe` | Zustand | Nein | Messpunkthöhe (`wert`, `qualitaet`, `bezug`, z. B. `m ü.A.`) |
| `hoeheUeberGelaende` | Zustand | Nein | Messpunkthöhe über Gelände in `m` |
| `standort` | Zustand | Nein | Freiwilliges WGS84-Koordinatenpaar (`lat`, `lon`, `bezug: "WGS84"`) |

Maße (`tiefe`, `pumpenoberkante`, `ansaugkante`, `innendurchmesser`, `hoeheUeberGelaende`) werden als Objekt mit `qualitaet` (`"gemessen"` oder `"geschaetzt"`) und entweder `wert` oder bei Schätzungen mit Grenzen `min` und `max` (`min <= max`) angegeben. Fehlende Felder oder `null` bedeuten **unbekannt** (nicht `0`).

### Minimales Beispiel

```json
{
  "schemaVersion": 1,
  "brunnenId": "TEST-BRUNNEN-1",
  "zustaende": [
    {
      "gueltigAb": "2030-01-01",
      "grund": "Erstaufnahme",
      "bauart": "Schachtbrunnen",
      "messpunktId": "MP-1",
      "messpunktBeschreibung": "Oberkante Schachtring Nord",
      "tiefe": {
        "qualitaet": "gemessen",
        "wert": 8.0
      }
    }
  ]
}
```

### Vollständiges Beispiel mit zwei Zeiträumen

```json
{
  "schemaVersion": 1,
  "brunnenId": "TEST-BRUNNEN-1",
  "zustaende": [
    {
      "gueltigAb": "2030-01-01",
      "grund": "Erstaufnahme vor Umbau",
      "bauart": "Schachtbrunnen",
      "material": "Betonringe",
      "messpunktId": "MP-1",
      "messpunktBeschreibung": "Oberkante Schachtring Nord",
      "tiefe": {
        "qualitaet": "geschaetzt",
        "wert": 7.0
      },
      "pumpenoberkante": {
        "qualitaet": "gemessen",
        "wert": 5.7
      },
      "ansaugkante": {
        "qualitaet": "geschaetzt",
        "min": 5.9,
        "max": 6.2
      },
      "innendurchmesser": {
        "qualitaet": "gemessen",
        "wert": 1.0
      },
      "seehoehe": {
        "qualitaet": "geschaetzt",
        "wert": 310.5,
        "bezug": "m ü.A."
      },
      "hoeheUeberGelaende": {
        "qualitaet": "gemessen",
        "wert": 0.45
      },
      "standort": {
        "lat": 0.0,
        "lon": 0.0,
        "bezug": "WGS84"
      }
    },
    {
      "gueltigAb": "2032-03-01",
      "grund": "Umbau und Nachmessung",
      "bauart": "Schachtbrunnen",
      "material": "Betonringe",
      "messpunktId": "MP-2",
      "messpunktBeschreibung": "Neuer Edelstahldeckel Oberkante",
      "tiefe": {
        "qualitaet": "gemessen",
        "wert": 8.0
      },
      "pumpenoberkante": {
        "qualitaet": "gemessen",
        "wert": 6.5
      },
      "ansaugkante": {
        "qualitaet": "gemessen",
        "wert": 6.8
      },
      "innendurchmesser": {
        "qualitaet": "gemessen",
        "wert": 1.0
      },
      "seehoehe": {
        "qualitaet": "gemessen",
        "wert": 310.65,
        "bezug": "m ü.A."
      },
      "hoeheUeberGelaende": {
        "qualitaet": "gemessen",
        "wert": 0.6
      },
      "standort": {
        "lat": 0.0,
        "lon": 0.0,
        "bezug": "WGS84"
      }
    }
  ]
}
```
