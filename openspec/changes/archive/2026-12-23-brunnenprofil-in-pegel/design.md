# Design

Status **Umgesetzt**. Keine offenen fachlichen Fragen für diesen Umfang.

## Context

WellCli nutzt WellValidator, WellImporter und S3WellStore. Der Importer liest die Revision unmittelbar vor dem Schreiben. Für ein länger geöffnetes Formular ist zusätzlich der beim Anzeigen gelesene Stand entscheidend. Die vorhandene Backend-Pipeline aktualisiert den Importer für öffentliche Messstellen. Das lokale Brunnenmodul ist gegenüber origin/main noch unveröffentlicht.

## Goals / Non-Goals

Ein Profil für den Betreiber, alle Bauphasen bearbeitbar. Keine Benutzerverwaltung, Karten, Messwerterfassung oder Revisionswiederherstellung. Kein Löschvorgang. Standort- und Höhenfelder bleiben serverseitig erhalten.

## Decisions

- Eigene HTTP-API mit API Gateway und separater Java-Lambda für das vorhandene Brunnenmodul. Zwei Operationen genügen. AppSync bleibt für Zeitreihen offen. Ressourcen als Code, Wiederverwendung des bestehenden Profil-Buckets nach Bestandsprüfung. Kein Zugriff für den öffentlichen Importer.
- [JWT-Prüfung in API Gateway](https://docs.aws.amazon.com/apigateway/latest/developerguide/http-api-jwt-authorizer.html) mit Cognito-Issuer und Client-ID. Funktion prüft zusätzlich token_use=access und sub gegen die außerhalb des Repositorys konfigurierte Betreiber-ID. Bei fehlender Zuordnung Zugriff verweigern. CORS nur für Pegel, Cache-Control no-store, keine Request- oder Response-Inhalte in Logs.
- GET /well liefert editierbare Felder und ETag, 404 nur bei nachweislich fehlendem Profil. PUT /well überträgt eine Phase mit Aktion Anlegen, Ergänzen oder Korrigieren. Erstanlage mit If-None-Match *, sonst If-Match. ETag für den Browser exponieren. Fehlende Vorbedingung 428, veralteter Stand 412, Datumsduplikat 409, Feldfehler 422.
- Bedingung gegen genau den für die Änderung verwendeten Snapshot prüfen. Diesen in WellImporter weiterreichen und beim S3-Schreiben atomar absichern. Keine zweite unbedingte Leseoperation als neue Basis. CLI-Verhalten beibehalten. Kennungen bei Erstanlage serverseitig erzeugen. Bei Ergänzungen gleiche Referenz übernehmen, bei Korrekturen unberührte Attribute erhalten.
- Profil im Einstellungsbereich erst beim Öffnen laden. Heute nach Europe/Vienna mit WellTimeline bestimmen. Formulardaten nur im Speicher halten und bei Logout auch verspätete Antworten verwerfen. Historie mit „Bauphase hinzufügen“ und „Angaben korrigieren“. Startdatum bei Korrektur gesperrt.

## Risks / Trade-offs

Zusätzliche Kosten durch API-Aufrufe, Lambda und Logs vor dem Rollout abschätzen. Keine dauerhaft laufenden Server. Infrastruktur einmalig bereitstellen, Codeänderungen getrennt vom öffentlichen Importer ausrollen. Vor Veröffentlichung lokale Backend-Differenzen prüfen. Produktiv keine Testschreibvorgänge am echten Profil. Bei Ausfall Zugang zum Formular sperren, vorhandene S3-Versionen erhalten.
