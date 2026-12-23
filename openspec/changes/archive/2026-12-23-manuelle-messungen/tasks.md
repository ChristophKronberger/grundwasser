# Tasks

Klammern nennen direkte Vorgänger, – bedeutet unabhängig. MM-IDs beziehen sich auf [die Szenarien](specs/manual-measurements/spec.md). Nur synthetische Beispiele verwenden. Java im Backend unter `at.grundwasser` und Tests im entsprechenden Testpaket ergänzen. Einzeltests aus `backend/` mit `mvn -Dtest=KlassennameTest test` ausführen. Bis einschließlich Gruppe 5 ist kein echtes Brunnenprofil erforderlich.

## 1. CSV und Zeit

- [x] 1.1 (–) In `docs/manuelle-messungen.md` die Drei-Spalten-Vorlage dokumentieren. Kopf und Beispiel mit MM-01 abgleichen.
- [x] 1.2 (1.1) UTF-8-Kopf und Spaltenzahl prüfen. Tests für leere Datei, nur Kopf und zusätzliche Spalte ergänzen (MM-02).
- [x] 1.3 (1.2) Abstich als Dezimalzahl lesen. Ganze Meter, Komma und Null akzeptieren, negative Werte und Leerfeld im Test ablehnen (MM-01, MM-02).
- [x] 1.4 (1.2) Ortsdatum und Uhrzeit streng parsen. Tests für Schaltjahr, ungültigen Tag und fehlende Zeit ergänzen (MM-02).
- [x] 1.5 (1.4) Wiener Offset und UTC ableiten. Test prüft Sommernacht mit abweichendem UTC-Datum und Winterzeit (MM-04).
- [x] 1.6 (1.5) Uneindeutige Ortszeiten abweisen. Beide Zeitwechsel mit getrennten Fehlercodes testen (MM-05).
- [x] 1.7 (1.4) Doppelte Tage erkennen. Test erwartet beide Zeilennummern auch bei verschiedenen Uhrzeiten (MM-03).
- [x] 1.8 (1.3, 1.6, 1.7) Offline-Prüfung in lokaler CLI bündeln. Fehler in letzter Zeile verhindert jede Übergabe an den Speicher im Test (MM-02, MM-03).

## 2. Tagesreihe im Speicher

- [x] 2.1 (1.8) Messrevision mit Originalfeldern, Lichtlot, Einheit und Zeitangaben bilden. Test mit fester Uhr trennt Erfassung und Messung (MM-01, MM-04).
- [x] 2.2 (2.1) Nach privater Kennung und lokalem Tag einordnen. Test trennt unterschiedliche Kennungen und erhält ausgelassene Tage (MM-06).
- [x] 2.3 (2.2) Inhaltlich gleiche Zeilen überspringen. Test mit 6,2 und 6,20 erwartet eine Fassung (MM-06).
- [x] 2.4 (2.3) Geänderte Zeit oder Tiefe als Revision anhängen. Test liest alle drei Fassungen in Reihenfolge und genau einen aktuellen Stand (MM-07).
- [x] 2.5 (2.4) JSON-Rundlauf der Tagesreihe testen. Nach erneutem Einlesen stimmen Originaltexte und Zeitangaben jeder Fassung (MM-07).

## 3. Importablauf ohne AWS

- [x] 3.1 (2.5) Speichervertrag mit lokalem Testdouble anlegen. Test trennt fehlendes Objekt und Lesefehler (MM-08).
- [x] 3.2 (3.1) Brunnenkennung aus privater Laufzeitkonfiguration übernehmen. Test verweigert Kennungswechsel ohne Schreiben (MM-12).
- [x] 3.3 (3.2) Änderungen im CLI-Import zusammenführen. Test prüft Anzahl neuer und korrigierter Tage vor genau einem Schreibaufruf sowie null Aufrufe bei Wiederholung (MM-06, MM-07).
- [x] 3.4 (3.3) Konfliktbehandlung testen. Simulierter paralleler Schreibzugriff verhindert automatisches Überschreiben (MM-08).
- [x] 3.5 (3.3) Fehlerausgaben begrenzen. Marker für Dateipfad, Kennung und Abstich fehlen in Erfolgs- und Fehlerlogs (MM-12).
- [x] 3.6 (3.4, 3.5) Anleitung für Prüfung, Teilimport und Korrekturen ergänzen. Mit Testdouble nachstellen, dass ein geändertes Datum einen weiteren Tag erzeugt (MM-06, MM-07).

## 4. Private AWS-Ablage

- [x] 4.1 (–) Unter `amplify/` separaten Bucket definieren. Template-Test prüft Verschlüsselung, Zugriffssperre und Aufbewahrung (MM-12).
- [x] 4.2 (4.1) Private Rolle auf neutralen Objektschlüssel begrenzen. Policy-Test prüft fehlende Löschrechte und Trennung vom öffentlichen Import (MM-12).
- [x] 4.3 (3.1) S3-Lesen anbinden. Adaptertest prüft ETag und unterscheidet fehlenden Bestand von verweigertem Zugriff (MM-08, MM-12).
- [x] 4.4 (4.3, 3.4) Bedingte Erstanlage und Aktualisierung implementieren. Adaptertest prüft Bedingungen und Konfliktantwort (MM-08).
- [x] 4.5 (4.4, 4.2, 3.6) CLI mit S3 verbinden. Privaten Aufruf dokumentieren und Wiederholung mit simuliertem S3 ohne Profil prüfen (MM-06, MM-09).
- [x] 4.6 (2.5, 4.1) In `docs/architecture.md` Ablage begründen. Kosten für Speicher, Zugriffe, Transfer und Logs mit gemessener synthetischer Dokumentgröße vor Deployment abschätzen (Q-06).

## 5. Private Abfrage mit Profilersatz

- [x] 5.1 (3.1) Aktuelle und frühere Fassungen privat abrufen. Test prüft Originaldaten nach zwei Korrekturen (MM-07).
- [x] 5.2 (5.1) Profiladapter für Kennung, Messtag und Abstich einführen. Test unterscheidet fehlenden Zustand von Zugriffsfehler (MM-09).
- [x] 5.3 (5.2) Abgeleitete Werte mit Messpunkt, Qualität und Profilrevision anzeigen. Testdouble liefert vor und nach Umbau unterschiedliche Ergebnisse (MM-10).
- [x] 5.4 (5.3) Bei jeder Abfrage Profil neu auswerten. Test mit korrigierter Tiefe prüft geänderte Ausgabe ohne Schreibzugriff (MM-11).

## 6. Integration und Nachweise

- [x] 6.1 (4.5, 4.6) In isoliertem AWS-Testbestand zwei konkurrierende Schreibversuche nachstellen. Genau einen Erfolg und vollständigen Bestand dokumentieren (MM-08).
- [x] 6.2 (6.1) Anonymen und fremden Zugriff im Testbestand prüfen. Ablehnungen sowie markerfreie Logs und öffentliche Build-Artefakte dokumentieren (MM-12).
- [x] 6.3 (5.4, Brunnenkonfiguration verfügbar) Echten Adapter anschließen. Mit synthetischem Profil fehlenden Zustand, Umbau und Korrektur testen und Abfrage dokumentieren (MM-09, MM-10, MM-11).
- [x] 6.4 (6.2, 6.3) `mvn test` im Backend sowie `npm run typecheck`, `npm run test:infra` und `openspec validate --all --strict` im Projektstamm ausführen. Nachweise MM-01 bis MM-12 zuordnen und erst bei vollständigem Erfolg Status **Umgesetzt** setzen.
