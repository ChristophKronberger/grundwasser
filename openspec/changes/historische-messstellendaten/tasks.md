# Tasks

## 1. Monatsreihe in backend/core

- [x] 1.1 Synthetische eHYD-CSV mit Januar bis April aus HM-04 als Testfixture erstellen und mit Sources.parse einlesen.
- [x] 1.2 Monatsreihen von Jahresextremen abgrenzen. Tests für falsche Einheit, fremde Station und leere Datei ergänzen (HM-02).
- [x] 1.3 Doppelte Monate, ungültige Monatsgrenzen und beschädigte letzte Datenzeile vor Ausgabe ablehnen und testen (HM-02).
- [x] 1.4 Kalendermonate mit Status abbilden. Test für Nullwert, interne Lücke, Schlussmarke und fehlenden Monat ergänzen (HM-04).

## 2. S3-Eingang in backend/lambda

- [x] 2.1 Synthetisches Ereignis mit zwei Records dekodieren. Filter, URL-kodierte Schlüssel und Versionen testen (HM-01).
- [x] 2.2 Leseschnittstelle für Objektversion und retrieved-at implementieren. Fehlende Zeitzone testen (HM-01, HM-02).
- [x] 2.3 SSM-Auswahl mit Stations an die Prüfung aus Abschnitt 1 übergeben. Ablehnung ohne DynamoDB-Aufruf testen (HM-02).
- [x] 2.4 Stabile Eingangs-ID und SHA-256 der Originalbytes berechnen. Identischer Inhalt in zwei Versionen muss zwei IDs ergeben (HM-03).
- [x] 2.5 Original und Manifest vor dem ersten Monatswert sichern. Prüfsumme und Ausfall beim Archivieren testen (HM-03).
- [x] 2.6 Bericht für REJECTED und Erfolg mit den HM-03-Feldern serialisieren. Ausgabe auf sensible Logdaten prüfen (HM-02, HM-09).

## 3. Schreiben und Wiederanlauf

- [x] 3.1 DynamoDB-Abbildung für #MONTH mit SOURCE und GAP implementieren. Schlüssel und Zahlenformat testen (HM-04).
- [x] 3.2 Bedingte Schreibregel für ältere, gleiche und neuere Abrufzeiten testen. Konflikt bei gleichem Zeitpunkt und anderem Inhalt melden (HM-05).
- [x] 3.3 Überlappende Reihen und explizite Korrektur zu GAP testen. Ausgelassene Monate und HOUR, DAY, IMPORT_STATUS müssen unverändert bleiben (HM-05).
- [x] 3.4 Handler historical-import verdrahten. Erfolg erst nach allen Writes melden. Doppelzustellung und Abbruch nach erstem Monat simulieren (HM-06).
- [x] 3.5 Mehrere Records mit einem technischen Fehler erneut zustellen. Prüfen, dass fertige Berichte erhalten bleiben (HM-01, HM-06).
- [x] 3.6 Aus archivierten Bytes und Manifest die Monatsreihe erneut erzeugen und mit dem Erstimport vergleichen (HM-03).

## 4. Private API

- [x] 4.1 GET /stations/history in StationsHandler erkennen und bestehende Autorisierung anwenden. Anonyme und fremde Aufrufe testen (HM-08).
- [x] 4.2 from und to prüfen. Tests für 120 und 121 Monate, umgekehrte Grenzen und Fremdparameter ergänzen (HM-08).
- [x] 4.3 Begrenzte #MONTH-Query pro ausgewählter Station implementieren und zweite Ergebnisseite simulieren (HM-07).
- [x] 4.4 Aufsteigende Monatsliste mit Abdeckung und Herkunft ausgeben. Gemeldete Lücke, fehlenden Monat und leere Reihe testen (HM-07).
- [x] 4.5 no-store und unveränderte Antwort von GET /stations per Regressionstest sichern (HM-08).

## 5. Infrastruktur und CI/CD

- [x] 5.1 Privaten versionierten Bucket mit Verschlüsselung, Zugriffssperre und Retain definieren. Synthese testen (HM-09).
- [x] 5.2 Import-Lambda und IAM auf Eingangsversionen, Archiv, Berichte, Auswahlparameter und #MONTH beschränken. Rechte per Template-Test prüfen (HM-09).
- [x] 5.3 ObjectCreated auf incoming/ und .csv begrenzen. Fehlende Rückkopplung von archive/ und reports/ testen (HM-01).
- [x] 5.4 Begrenzte Wiederholungen und private Fehlerwarteschlange konfigurieren. Fehlerziel in der Synthese prüfen (HM-06).
- [x] 5.5 Private GET-Route mit Authorizer und Query-Recht für #MONTH ergänzen. Fehlende Schreibrechte des Lesers prüfen (HM-08).
- [x] 5.6 Nativen Build für historical-import und Paketprüfung ergänzen. Bestehenden Stationsbuild mit geänderten Pfaden auslösen (HM-09).
- [x] 5.7 OIDC-Codeupdate auf die Historienfunktion beschränken. Erstbereitstellung und Rollback ohne Datenlöschung dokumentieren (HM-09).

## 6. Nachweise und Quellen

- [x] 6.1 Upload-Beispiel mit Abrufzeit, Berichtsauswertung und Wiederanlauf aus der Fehlerwarteschlange in infra/README.md dokumentieren (HM-01, HM-06).
- [x] 6.2 Synthetische Reihe mit 600 Monaten messen und Aufwand, Zugriffsgrenzen und Kostenannahmen in docs/architecture.md festhalten (HM-09).
- [x] 6.3 Parallel in docs/data-sources.md offizielle Tages- und Stundenangebote ab 2020 prüfen. Neutrale Anfragevorlage mit Zeitbasis, Höhenbezug, Lizenz und Qualität ergänzen. Keine Anfrage versenden (F-03, Q-08).
- [ ] 6.4 JVM-, Infrastruktur- und Native-Prüfungen ausführen. In isolierter Umgebung synthetischen Upload, geschützte Abfrage, Zugriffssperren und erneutes Deployment nachweisen (HM-09).
- [ ] 6.5 Ergebnisse HM-01 bis HM-09 in verification.md zuordnen. Diff auf private Daten prüfen und openspec validate --all --strict ausführen. Status erst nach vollständiger Prüfung auf Umgesetzt setzen.
