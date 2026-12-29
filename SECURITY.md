# Security Policy

## Unterstützte Versionen / Supported Versions

| Version | Unterstützt / Supported |
| ------- | ----------------------- |
| 1.x     | ✅ Ja / Yes             |
| < 1.0   | ❌ Nein / No            |

## Sicherheits- & Datenschutzmodell / Security & Privacy Model

**HourCost** ist eine **100 % Offline-App** ohne Server, Benutzerkonten, Telemetrie oder Tracking:

- **Keine Internet-Berechtigung:** Die App fordert im `AndroidManifest.xml` keine `INTERNET`-Berechtigung an.
- **Nur lokale Speicherung:** Alle Einträge und Einstellungen bleiben ausschließlich lokal auf dem Gerät (Room-Datenbank & DataStore).
- **Keine Drittanbieter-Tracker:** Keine Analyse-SDKs, keine Werbenetzwerke, keine proprietären Dienste.
- **Transparente Exporte:** JSON-Backups und CSV-Exporte erfolgen ausschließlich auf ausdrücklichen Wunsch der Nutzer über das Android Storage Access Framework (SAF).

## Sicherheitslücke melden / Reporting a Vulnerability

Bitte melde Sicherheitslücken **nicht** als öffentliches GitHub Issue.

Nutze stattdessen die private Meldung direkt in diesem Repository:
1. Öffne im GitHub-Repository den Tab **Security**.
2. Klicke auf **Advisories** → **Report a vulnerability** (Private Vulnerability Reporting).
3. Beschreibe das Problem möglichst konkret (Schritte zum Nachstellen, betroffene App-Version, mögliche Auswirkungen).

Wir bemühen uns, Meldungen innerhalb von **7 Tagen** zu prüfen und Rückmeldung zu geben. Nach einer Bestätigung wird ein Fix vorbereitet und gemeinsam über die Veröffentlichung abgestimmt.
