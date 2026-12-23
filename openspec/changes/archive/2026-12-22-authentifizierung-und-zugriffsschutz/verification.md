# Nachweise vom 22.12.2026

- AUTH-01 und AUTH-02 wurden im bereitgestellten Cognito-Pool geprüft. Die Selbstregistrierung wurde abgewiesen, die Erstanmeldung erforderte ein neues Passwort.
- AUTH-01 bis AUTH-07 und FE-01 bis FE-11 wurden nach sauberer Installation mit npm 10 und Node 22 geprüft. 6 Unit- und Komponententests und 17 Playwright-Tests bestanden. Typprüfung ohne Befunde. Der statische Build enthält ausschließlich synthetische Messwerte. Die Browserprüfungen überwachen externe Anfragen und simulieren Cognito.
- GitHub-Actions-Lauf 51035333493 hat das Frontend gebaut und die Auslieferung in Amplify bestätigt. Der vorherige Versuch scheiterte am Lockfile. Das korrigierte Lockfile wurde auch lokal mit npm ci geprüft.
- Die fünf Live-Direktlinks zeigten ohne Sitzung jeweils nur den Login. Mit einem temporären Konto wurden Erstpasswort, Anmeldung, Neuladen und Abmeldung in Chrome mit mobiler Emulation (360 × 800, Touch) geprüft. Ein physisches Smartphone wurde nicht eingesetzt.
- AUTH-03 wurde in der Live-App mit dem per E-Mail zugestellten Code abgeschlossen. Erneute Anmeldung mit geändertem Passwort und Abmeldung waren erfolgreich. Das temporäre Konto wurde gelöscht.
- OpenSpec validate --all --strict erfolgreich. Private API-Zugriffe liegen außerhalb dieses Changes. Die statisch ausgelieferten Dateien bleiben öffentlich.

## Nachprüfung AUTH-06

Bei dauerhaft ungültiger Sitzung erscheint die Anmeldung auch nach einem Neuladen. Sechs zusätzliche Browserfälle prüfen gelöschte oder unbestätigte Konten, widerrufene Tokens, erforderliche Passwortänderungen, wiederverwendete Refresh-Tokens und die Wiederholungsoption bei vorübergehender Drosselung. Die Fehlerantworten sind simuliert. Alle 23 Browser-Tests und 6 Unit-Tests bestanden. Typprüfung und Build waren erfolgreich. GitHub-Actions-Lauf 51056637365 bestätigte den Rollout.
