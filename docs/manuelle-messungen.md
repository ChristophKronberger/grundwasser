# Manuelle Lichtlotmessungen

Die private CSV-Datei wird lokal validiert, bevor ein Speicher angesprochen wird. Sie muss UTF-8-kodiert sein und exakt diese drei Spalten enthalten:

```csv
datum;uhrzeit;abstich_m
15.08.2032;17:30;6,25
```

Datum und Zeit sind Ortszeit in `Europe/Vienna`; der Abstich ist nicht negativ und in Metern angegeben. Erlaubt sind Dezimalkomma oder ganze Meter. Es gibt höchstens eine Zeile pro lokalem Kalendertag. Fehlerausgaben enthalten Zeilennummer und Fehlercode. Sommerzeitlücken und doppelte Herbststunden werden abgewiesen.

Die CLI darf nur die vollständige gültige Datei importieren. Ein erneuter Import derselben Uhrzeit und desselben numerischen Abstichs ist ohne Änderung; Korrekturen erzeugen eine neue Fassung. Vor dem Import sind neue und korrigierte Tage privat zu prüfen. Niemals private CSV-Dateien, Kennungen oder Messwerte in das öffentliche Repository aufnehmen.

## Lokale Prüfung und Import

Im Projektstamm kann die CLI mit den gebauten Java-Klassen und Abhängigkeiten ausgeführt werden. Die CSV liegt außerhalb des Repositorys. `MANUAL_WELL_ID` enthält die private stabile Kennung, `MANUAL_BUCKET` den privaten Bucket-Namen. Für den Import lokale AWS-Anmeldedaten mit der privaten Messrollen-Berechtigung verwenden.

```sh
mvn -f backend/core/pom.xml -Pcli package
java -cp "backend/core/target/classes:backend/core/target/lib/*" at.grundwasser.ManualMeasurements validate "$GROUNDWATER_HOME/measurements.csv"
java -cp "backend/core/target/classes:backend/core/target/lib/*" at.grundwasser.ManualMeasurements import "$GROUNDWATER_HOME/measurements.csv"
```

Der Import meldet die Anzahl neuer und korrigierter Tage vor dem bedingten Schreibversuch. Ein identischer Teilimport meldet null Änderungen und lässt die anderen Tage bestehen. Für eine Korrektur dieselbe Datumsspalte mit der gewünschten Uhrzeit oder dem Abstich verwenden. Ein geändertes Datum erzeugt eine zusätzliche Tagesmessung. Bei `CONFLICT` den aktuellen Bestand erneut privat prüfen, bevor die Datei erneut importiert wird.

## Private Abfrage

Die CLI schreibt die Exporte ausschließlich in eine neue Datei außerhalb des Repositorys mit Dateirechten `600`. `history` enthält den vollständigen Messbestand einschließlich aller Korrekturen. `query` liefert für den aktuellen Messwert pro Tag den Abstich, Messpunkt, Profilrevision, Wassersäule in cm mit Qualitätsmerkmal und möglichen Widerspruchshinweisen. Dazu muss `WELL_BUCKET` auf den privaten Profilbucket zeigen und der verwendete AWS-Zugang beide privaten Objekte lesen können. Ohne Profilkonfiguration bleiben Messpunkt und Wassersäule unbekannt. Die Auswertung liest bei jeder Abfrage das aktuelle Profil; die Messreihe wird dabei nicht verändert.

```sh
java -cp "backend/core/target/classes:backend/core/target/lib/*" at.grundwasser.ManualMeasurements history "$GROUNDWATER_HOME/measurement-history.json"
java -cp "backend/core/target/classes:backend/core/target/lib/*" at.grundwasser.ManualMeasurements query "$GROUNDWATER_HOME/measurement-query.json"
```

Synthetisches Beispiel: Bei 6 m Abstich ergibt ein geschätzter Brunnentiefenwert von 7 m eine geschätzte Wassersäule von 100 cm. Ein Umbau auf 8 m gemessene Tiefe ab dem Folgetag liefert 200 cm. Eine spätere Profilkorrektur der ersten Tiefe auf 7,10 m liefert bei der nächsten Abfrage 110 cm geschätzte Wassersäule. Die Ausgabe enthält jeweils die Profilrevisionskennung. Zugriff verweigert wird als eigener Fehlercode gemeldet.

## Lokale Nachweise

| Kriterium | Reproduzierbarer Nachweis |
| --- | --- |
| MM-01 bis MM-05 | `ManualMeasurementsTest`, CSV, Duplikate, ursprüngliche Felder, Ortszeit und Zeitwechsel |
| MM-06 und MM-07 | `ManualMeasurementsTest` und `S3ManualMeasurementStoreTest`, Teilimport, Wiederholung, Korrekturen und exakter JSON-Rundlauf |
| MM-08 | `ManualMeasurementsTest` und `S3ManualMeasurementStoreTest`, Konflikt mit veraltetem ETag und bedingte Erstanlage |
| MM-09 bis MM-11 | `ManualMeasurementQueryTest`, tatsächlicher Profiladapter mit lokalem `WellStore`-Testdouble, fehlender Zustand, Zugriffsfehler, Umbau und Korrektur |
| MM-12 | `ManualMeasurementsTest`, neutrale Ausgaben mit synthetischen Markern, `npm run test:infra`, Rollen- und Bucket-Trennung |

Der [AWS-Prüfbericht](../openspec/changes/archive/2026-12-23-manuelle-messungen/verification.md) dokumentiert konkurrierende Schreibzugriffe, Zugriffstrennung und Datenschutz im isolierten Testbestand.
