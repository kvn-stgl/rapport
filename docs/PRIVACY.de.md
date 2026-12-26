---
permalink: /privacy/de/
title: Rapport Datenschutzerklärung
---

# Datenschutzerklärung

*Gültig ab 26. Dezember 2026. [English version](../)*

Rapport liest Aktivitätsdaten aus Health Connect und macht daraus Berichte. Diese Seite führt genau auf, was die App liest, wozu und wohin die Daten gehen. Sie ist auch die Datenschutzerklärung für den Vertrieb über Google Play. Bei Abweichungen gilt die englische Fassung.

## Kurz gesagt

- Rapport **liest nur** aus Health Connect. Die App schreibt, ändert oder löscht keine Gesundheitsdaten.
- Rapport hat **keine Internet-Berechtigung**. Gesundheitsdaten können das Gerät über die App nicht verlassen, außer in einem Export, den du selbst teilst, speicherst oder druckst.
- Keine Konten, keine Analyse, keine Absturzberichte, keine Werbung.

## Berechtigungen für Health Connect

| Berechtigung | Wofür | Nötig |
|---|---|---|
| `READ_EXERCISE` | Die Aktivitäten selbst: Art, Beginn und Ende, Titel, Notizen, Abschnitte (Übungen, Sätze), Runden | Ja |
| `READ_HEART_RATE` | Durchschnitts-, Minimal- und Maximalpuls je Aktivität, Pulskurve und Zonen | Nein |
| `READ_DISTANCE` | Distanz je Aktivität | Nein |
| `READ_ACTIVE_CALORIES_BURNED`, `READ_TOTAL_CALORIES_BURNED` | Kalorien je Aktivität | Nein |
| `READ_STEPS` | Schritte je Aktivität; ein Hinweis, wenn Spaziergänge nur als Schritte erfasst wurden | Nein |
| `READ_SPEED` | Durchschnittsgeschwindigkeit je Aktivität | Nein |
| `READ_POWER` | Durchschnittsleistung je Aktivität (Radfahren, Rudern) | Nein |
| `READ_ELEVATION_GAINED` | Höhenmeter je Aktivität | Nein |
| `READ_HEALTH_DATA_HISTORY` | Berichte für Zeiträume, die mehr als 30 Tage vor der ersten Freigabe liegen, und der Vergleich mit dem Zeitraum davor | Nein |

Ohne eine optionale Berechtigung funktioniert die App weiter; die passenden Werte bleiben leer. Alle Berechtigungen lassen sich jederzeit in den Einstellungen von Health Connect widerrufen.

Rapport liest keine Routen (GPS), keinen Schlaf, kein Gewicht, keine Ernährung und keine medizinischen Daten.

### Eingeschränkte Nutzung

Die Nutzung von Informationen aus Health Connect folgt der [Richtlinie zu Health-Connect-Berechtigungen](https://support.google.com/googleplay/android-developer/answer/12991134), einschließlich der Anforderungen zur eingeschränkten Nutzung („Limited Use“). Rapport nutzt Gesundheitsdaten nur, um sie dir anzuzeigen und die Berichte zu erstellen, die du anforderst. Die App verkauft sie nicht, nutzt sie nicht für Werbung, gibt sie an niemanden weiter, und kein Mensch liest sie.

## Weitere Berechtigungen

| Berechtigung | Wofür | Nötig |
|---|---|---|
| `POST_NOTIFICATIONS` | Die wöchentliche Erinnerung, wenn du sie in den Einstellungen einschaltest | Nein |
| `RECEIVE_BOOT_COMPLETED` | Die Erinnerung nach einem Neustart des Geräts wieder einplanen | Nein |

Die Erinnerung liest im Hintergrund keine Gesundheitsdaten. Ihre Benachrichtigung nennt nur die Tage der Woche; der Bericht entsteht erst, wenn du darauf tippst.

## Daten auf dem Gerät

- Einstellungen (zum Beispiel der erste Tag der Woche, der Maximalpuls oder die Uhrzeit der wöchentlichen Erinnerung) liegen im privaten Speicher der App.
- Gesundheitsdaten werden gelesen, wenn ein Bildschirm oder Bericht sie braucht, und nur im Arbeitsspeicher gehalten. Die App legt keine Kopie an, mit einer Ausnahme:
- Wenn du das Widget „Diese Woche“ auf den Startbildschirm legst, speichert die App die Summen, die es zeigt (Anzahl der Aktivitäten, aktive Zeit pro Tag, Distanz und Kalorien der laufenden Woche), in ihrem privaten Speicher. Sie werden nur aktualisiert, während die App geöffnet ist, und gelöscht, wenn du das Widget entfernst. Wer deinen Startbildschirm sieht, sieht auch das Widget.
- Exporte (PDF, CSV) entstehen auf deinen Wunsch im privaten Cache der App und werden nach 24 Stunden gelöscht. Du entscheidest, wohin ein Export geht: über das Teilen-Menü, durch Speichern an einem Ort deiner Wahl oder über den Druckdialog von Android an einen Drucker.
- Der optionale Entwicklermodus protokolliert die Zugriffe auf Health Connect: Zeitpunkt, Zeitraum, aufzeichnende Apps, Anzahl der Datensätze und Fehler, aber keine Messwerte. Das Protokoll liegt nur im Arbeitsspeicher, wird gelöscht, wenn du den Modus abschaltest oder die App endet, und verlässt die App nur, wenn du es teilst.
- Die Android-Datensicherung ist für die App abgeschaltet.
- Der PDF-Viewer der App öffnet Berichte in einem isolierten Prozess der App, der auf nichts anderes zugreifen kann.

## Weitergabe

Rapport gibt von sich aus nichts weiter. Ein Export erreicht andere Menschen oder Apps nur, wenn du ihn sendest, speicherst oder druckst; ab dann gilt die Datenschutzerklärung der empfangenden App oder des Druckdienstes.

## Kinder

Rapport richtet sich nicht an Kinder unter 13 Jahren.

## Änderungen

Änderungen werden auf dieser Seite mit neuem Gültigkeitsdatum veröffentlicht. Der Verlauf ist im [Projekt-Repository](https://github.com/kvn-stgl/rapport/commits/main/docs/PRIVACY.de.md) einsehbar.

## Kontakt

Fragen oder Anliegen: Lege ein Issue an unter https://github.com/kvn-stgl/rapport/issues.
