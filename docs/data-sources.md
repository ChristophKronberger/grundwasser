# Datenquellen

Quellenprüfung vom 21.12.2026. Die OÖ- und eHYD-Originalexporte wurden privat für eine Messstelle geprüft.

## 1. Land Oberösterreich – aktuelle Messdaten

Die primäre Quelle ist der Hydrographische Dienst des Landes Oberösterreich für quantitative Grundwasserstände.

| Quelle | Verwendung |
| --- | --- |
| [Hydro-Website OÖ](https://hydro.ooe.gv.at/) | Öffentliche Messstellen, aktuelle Grundwasserstände, Karten und Zeitreihen |
| [Hydrographie – Messdaten auf data.gv.at](https://www.data.gv.at/katalog/datasets/586e08a5-1ca6-400b-b2e2-dfd8fd3f429d) | OGD-Katalogeintrag mit Ressourcen für Grundwasserstand und Messstellenübersicht |
| [Beschreibung der OÖ-Datenexporte (PDF)](https://www.land-oberoesterreich.gv.at/files/ogd/hydro/ogw_beschreibung.pdf) | Exportformat und Hinweise zur Interpretation |
| [Messstellen des Hydrographischen Dienstes OÖ](https://www.land-oberoesterreich.gv.at/187895.htm) | Übersicht des hydrographischen Messnetzes |
| [Beschreibung der Hydro-Website (PDF)](https://www.land-oberoesterreich.gv.at/files/ogd/hydro/HDOOE_Dokumente/20230314_Beschreibung_HydroWebsite.pdf) | Nutzung der Stationsansichten und Downloadmöglichkeiten |

### Geprüfter Originalexport

Der [maschinenlesbare OGD-Katalog](https://www.data.gv.at/api/hub/repo/datasets/586e08a5-1ca6-400b-b2e2-dfd8fd3f429d.rdf) führt den [Grundwasserstand des Hydrographischen Dienstes OÖ](https://data.ooe.gv.at/files/Hydro/HDOOE_Export_GWS.zrxp) unter CC BY 4.0. Der Sammelabruf benötigt keine Stationskennung in der URL. Die private Auswahl erfolgt anhand von `SANR` innerhalb der Datei.

Im geprüften Segment stimmte `SANR` mit der HZB-Nummer überein. Der Kopf enthielt `CNRGWLVL`, `CNAMEGWS`, `CUNITm`, `TZUTC+1`, `RINVAL-777` und das Layout Zeitstempel, Wert, Status. Die Stichprobe umfasste 48 stündliche Zeitpunkte ohne Fehlwert, jeweils mit Status 140. Den Status unverändert aufbewahren. Seine fachliche Bedeutung, der Höhenbezug und die Unterscheidung zwischen Momentanwert und Stundenmittel lassen sich aus diesen Feldern allein nicht ableiten.

### Dokumentiertes Exportformat

Laut offizieller Exportbeschreibung werden aktuelle Daten im zeilenorientierten WISKI-ZRXP-Format bereitgestellt. Eine Datei kann mehrere Zeitreihen enthalten, jeweils mit einem Kopfbereich und den Messwerten.

| Eigenschaft | Dokumentierter Stand |
| --- | --- |
| Grundwasser-Export | Stündlich, abhängig von der Datenverfügbarkeit |
| Zeitfenster | Die jüngsten 48 Stunden im beschriebenen Export |
| Zeitbezug | Durchgehend MEZ (UTC+1), auch während der Sommerzeit |
| Datenzeile | Zeitstempel, Messwert, gegebenenfalls Statuscode |
| Fehlwert | Standardwert -777 laut Exportbeschreibung |
| Messgröße und Einheit | Aus dem jeweiligen Zeitreihen-Kopf und den Stationsinformationen übernehmen |
| Datenqualität | Der OGD-Katalog beschreibt die Daten als ungeprüft. Nachträgliche Änderungen sind möglich. |
| Lizenz | Creative Commons Namensnennung 4.0 International (CC BY 4.0), laut OGD-Katalog |

Quellen für diese Angaben sind der [OGD-Katalogeintrag](https://www.data.gv.at/katalog/datasets/586e08a5-1ca6-400b-b2e2-dfd8fd3f429d) und die [Exportbeschreibung](https://www.land-oberoesterreich.gv.at/files/ogd/hydro/ogw_beschreibung.pdf).

Die rollierenden 48-Stunden-Exporte machen eine regelmäßige lokale Archivierung besonders relevant. Das tatsächliche Messintervall pro Station ist vom Exportintervall zu unterscheiden. Ein erstes mögliches Abrufintervall beträgt eine bis drei Stunden. Es wird nach Prüfung von Datenverfügbarkeit und Nutzungsbedingungen festgelegt.

Bei der Weiterverwendung der OGD-Daten werden Datenanbieter, Datensatz, Quellenlink, Lizenz und gegebenenfalls Änderungen angegeben. [Lizenz CC BY 4.0](https://creativecommons.org/licenses/by/4.0/deed.de).

## 2. Historische Daten

### Land Oberösterreich

Die Beschreibung der Hydro-Website nennt für verschiedene Stationen den Download von Messwerten für bis zu ein Jahr als Excel-Datei. Diese Werte können vorläufig sein. Für geprüfte Daten und weitere historische Reihen kann der Hydrographische Dienst OÖ angefragt werden. Die Zeitabdeckung muss für jede ausgewählte Grundwassermessstelle geprüft werden. [Beschreibung der Hydro-Website, Abschnitt Download von Messparametern (PDF)](https://www.land-oberoesterreich.gv.at/files/ogd/hydro/HDOOE_Dokumente/20230314_Beschreibung_HydroWebsite.pdf#page=12).

### eHYD – Hydrographie Österreich

Für den Erstimport und spätere Aktualisierungen in der Grundwasserkarte unter „Messstellen und Daten“ die gewünschte Station auswählen. Die gesamte verfügbare Reihe der Monatsmittel als CSV und die Stammdaten als TXT herunterladen. Originale unverändert außerhalb des Repositorys aufbewahren und den Downloadzeitpunkt mit Zeitzone privat festhalten. Der regelmäßige Abruf greift ausschließlich auf den OÖ-Sammelexport zu.

Die geprüften CSV-Dateien enthalten einen Metadatenblock mit HZB-Nummer, Exportzeitraum und Einheit (m ü.A.). Ab der Zeile `Werte:` folgen durch Semikolon getrennte Felder mit deutschem Dezimalkomma und optionalen Anmerkungen. Die Monatsmittel gelten jeweils bis zur folgenden Intervallgrenze. Ein abschließendes `Lücke` am Exportende begrenzt das letzte Intervall. Interne Lücken und der Zeitraum bis zum ersten OÖ-Export bleiben sichtbar. Die Jahresminima und Jahresmaxima enthalten Ereigniszeitpunkte und bilden eigene Größen. Die Höhenreferenz der OÖ-Reihe muss vor einem direkten Vergleich separat bestätigt werden.

Das österreichweite Portal eHYD ist eine ergänzende Quelle für historische hydrographische Messreihen und Stammdaten. Im Bereich der geprüften Daten lassen sich je nach Station Zeitreihen aus dem hydrographischen Datenarchiv beziehen. Die offizielle Beschreibung führt TXT für Stammdaten und CSV für Zeitreihen an. Je nach Messstelle können beispielsweise Tagesmittel des Grundwasserstands verfügbar sein. Der Zeitraum reicht bei den angebotenen Reihen vom Beginn der digitalen Verfügbarkeit bis zum jeweils veröffentlichten hydrographischen Jahrbuch.

- [eHYD – Hydrographische Daten Österreichs](https://ehyd.gv.at/)
- [Beschreibung von eHYD, Abschnitt Datendownload (PDF)](https://ehyd.gv.at/assets/documents/eHYD_Allgemein.pdf#page=13)

Die HZB-Nummer und Stationsstammdaten können helfen, öffentliche Landesmessstellen den eHYD-Daten zuzuordnen. Die Zuordnung, tatsächliche Verfügbarkeit, Aggregation, Einheit und Nutzungsbedingungen sind je Station zu prüfen. eHYD gestattet den Abruf der ausdrücklich zum Download bereitgestellten Inhalte. Weitere automatisierte Zugriffsarten und eine Weiterveröffentlichung sind anhand der jeweiligen Bedingungen zu beurteilen.

## 3. Eigene Messungen und Brunnendokumentation

Die private Datenquelle umfasst manuell erhobene Wasserstände oder Abstände zum definierten Messbezugspunkt. Pro Beobachtung sind mindestens folgende Informationen vorgesehen.

- Interne Brunnen-ID.
- Messzeitpunkt mit Zeitzone.
- Messwert, Einheit, Messgröße und Messmethode.
- Definierter Messbezugspunkt und gegebenenfalls dessen Höhe samt eindeutigem Höhenbezugssystem.
- Optional relevante Umstände wie Pumpbetrieb, Wartung oder auffällige Messbedingungen.

Eine gesonderte Brunnendokumentation kann Angaben zu Brunnenausbau, Tiefe, Bezugspunkt, Wartung und Ereignissen enthalten.

Eigene reale Messwerte, Brunnenkoordinaten, Standortangaben und identifizierende Unterlagen werden privat gespeichert. Beispiele und Testdateien im öffentlichen Repository verwenden synthetische Werte.

## 4. Import- und Qualitätsprüfung

- Die Originaldatei, Quelle und Abrufzeit speichern, um die Datenverarbeitung nachvollziehen zu können.
- Zeitstempel je Quelle interpretieren. Beim dokumentierten OÖ-ZRXP-Export ist das feste UTC+1 relevant. Die lokale Anzeige kann später in Europe/Vienna erfolgen.
- Den Fehlwert aus der Quelle in eine fehlende Beobachtung mit entsprechendem Status übersetzen.
- Einheit, Messgröße, Statuscode und Höhenbezug erhalten. Für Vergleiche nur fachlich kompatible Daten umrechnen.
- Überlappende Exporte zusammenführen. Änderungen gegenüber früheren Veröffentlichungen nachvollziehbar halten.
- Geprüfte historische Tagesmittel, aktuelle Rohdaten und eigene Einzelmessungen entsprechend ihrer zeitlichen Auflösung und Qualität kennzeichnen.
- Die Zuordnung öffentlicher Stationen zur eigenen Vergleichsregion außerhalb öffentlich sichtbarer privater Standortdaten konfigurieren, falls diese Rückschlüsse auf den Brunnen ermöglicht.

## 5. Offene Quellenprüfung für den ersten Prototyp

- Die [eHYD-Nutzungshinweise](https://ehyd.gv.at/assets/documents/eHYD_Allgemein.pdf#page=14) beschränken die Verwendung auf eigene Zwecke. Originale und abgeleitete Daten privat halten.
- Öffentliche Messstellenkennungen, Messgrößen, Einheiten, Höhenbezug und Statuswerte anhand der Stammdaten prüfen.
- Messstellen anhand von Grundwassergebiet, Lage und Eignung für den Vergleich auswählen.
- Historische Reihen und ihre Überschneidungen mit aktuellen Exporten erheben.
- Unterstützte Formate, Zeitfenster, Abrufgrenzen und die Nutzungsbedingungen verifizieren.
- Synthetische Testdateien für überlappende Exporte, Fehlwerte, Zeitumrechnung und korrigierte Beobachtungen erstellen.

## 6. Tages- und Stundenarchive ab 2020

Stand 25.12.2026. Für die Monatsreihe gilt weiterhin der manuelle eHYD-Download. Der private S3-Import unterstützt ausschließlich Monatsmittel. Die feinere Auflösung bleibt separat zu prüfen.

- Die [Beschreibung von Hydro OÖ, Abschnitt Download](https://www.land-oberoesterreich.gv.at/files/ogd/hydro/HDOOE_Dokumente/20230314_Beschreibung_HydroWebsite.pdf#page=12) nennt stationsabhängige Excel-Downloads bis zu einem Jahr. Damit ist eine durchgängige Zeitreihe seit 2020 nicht belegt.
- [eHYD Aktuelle Daten, Seite 4](https://ehyd.gv.at/assets/eHYD/pdf/Aktuelle_Daten.pdf#page=4) beschreibt die Darstellung der Tagesmittel über elf Monate. Die Grafik belegt keinen maschinenlesbaren Langzeitexport.
- Im [eHYD-Archiv](https://ehyd.gv.at/assets/documents/eHYD_Allgemein.pdf#page=13) die angebotenen Reihen je Station prüfen. Für eine durchgängige feinere Reihe die Verfügbarkeit beim [Hydrographischen Dienst des Landes OÖ](https://www.land-oberoesterreich.gv.at/hydro.htm) klären. Vor einer Übernahme Originaleinheit, Bezugssystem, Zeitstempel, Messintervall, Prüfung, Lücken und Nutzungsrechte dokumentieren.

### Anfragevorlage für den privaten Gebrauch

Betreff – Historische Grundwasserstände ab 1. Jänner 2020

Sehr geehrte Damen und Herren,

für einen privaten Vergleich mit eigenen Messungen suche ich für die Messstellen [HZB-Nummern] die verfügbaren Grundwasserstände vom 1. Jänner 2020 bis heute. Können Sie mir Stundenwerte oder alternativ Tagesmittel als CSV samt Stammdaten bereitstellen oder eine Downloadmöglichkeit nennen?

Ich benötige Angaben zu Einheit und Höhenbezug, Zeitbasis einschließlich Sommerzeit, Intervallgrenzen, Mittelwertbildung, Qualitätskennzeichen, Fehlwerten und etwaigen Änderungen des Messbezugs. Welche Zeiträume sind geprüft und welche Lücken sind bekannt? Welche Bedingungen und allfälligen Kosten gelten für private Speicherung, Auswertung und Aktualisierung?

Vielen Dank und freundliche Grüße
