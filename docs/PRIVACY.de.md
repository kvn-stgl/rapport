---
permalink: /privacy/de/
title: Rapport Datenschutzerklärung
---

# Datenschutzerklärung

*Gültig ab 27. Dezember 2026. [English version](../)*

Rapport liest Aktivitätsdaten aus Health Connect und macht daraus Berichte. Diese Seite führt genau auf, was die App liest, wozu und wohin die Daten gehen. Sie ist auch die Datenschutzerklärung für den Vertrieb über Google Play. Bei Abweichungen gilt die englische Fassung.

## Kurz gesagt

- Rapport **liest nur** aus Health Connect. Die App schreibt, ändert oder löscht keine Gesundheitsdaten.
- Rapport hat **keine Internet-Berechtigung**. Gesundheitsdaten können das Gerät über die App nicht verlassen, außer in einem Export, den du selbst teilst, speicherst oder druckst.
- Keine Konten, keine Analyse, keine Absturzberichte, keine Werbung.

## Berechtigungen für Health Connect

| Berechtigung | Wofür | Nötig |
|---|---|---|
| `READ_EXERCISE` | Die Aktivitäten selbst: Art, Beginn und Ende, Titel, Notizen, Abschnitte (Übungen, Sätze), Runden | Ja |
| `READ_HEART_RATE` | Durchschnitts- und Maximalpuls, Pulskurve und Zeit in den Pulszonen je Aktivität, damit du siehst, wie intensiv sie war: in den Details, im ausführlichen PDF und (Durchschnitt und Maximum) in der CSV. Der Minimalpuls erscheint nur in den Rohdaten des Entwicklermodus | Nein |
| `READ_DISTANCE` | Distanz je Aktivität, je Sportart und als Summe eines Zeitraums sowie die Veränderung zum Zeitraum davor, damit du deinen Trainingsumfang verfolgen kannst: in Übersicht, Details, Widget, PDF und CSV | Nein |
| `READ_ACTIVE_CALORIES_BURNED` | Kalorien je Aktivität und als Summe eines Zeitraums sowie die Veränderung zum Zeitraum davor, damit du den Aufwand einschätzen kannst: in Übersicht, Details, Widget, PDF und CSV | Nein |
| `READ_TOTAL_CALORIES_BURNED` | Derselbe Kalorienwert für Aktivitäten, bei denen die aufzeichnende App nur die Gesamtkalorien speichert; er bliebe sonst leer | Nein |
| `READ_STEPS` | Schritte während einer Aktivität: in den Details, im ausführlichen PDF und in der CSV. Außerdem ein Hinweis in der Übersicht, wenn Spaziergänge nur als Schritte erfasst wurden und deshalb fehlen | Nein |
| `READ_SPEED` | Durchschnittliche Pace (Laufen, Gehen, Wandern) oder Geschwindigkeit (andere Sportarten) einer Aktivität, damit du siehst, wie schnell sie war: in den Details | Nein |
| `READ_POWER` | Durchschnittsleistung einer Aktivität, zum Beispiel von einem Leistungsmesser beim Radfahren oder Rudern, um die Intensität zu vergleichen: in den Details und im ausführlichen PDF | Nein |
| `READ_ELEVATION_GAINED` | Höhenmeter einer Aktivität, damit du siehst, wie anspruchsvoll eine Strecke war: in den Details, im ausführlichen PDF und in der CSV | Nein |
| `READ_HEALTH_DATA_HISTORY` | Übersicht und Berichte für Zeiträume, die mehr als 30 Tage vor der ersten Freigabe liegen, und der Vergleich mit dem Zeitraum davor. Ohne sie fehlen ältere Aktivitäten | Nein |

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
- Aktivitäten, die du aus Berichten weglässt, merkt sich die App, bis du sie schließt. Damit sie auch dann weggelassen bleiben, wenn Android die App im Hintergrund beendet, übergibt die App Android die Kennung, die Art, den Beginn und das Ende dieser Aktivitäten als Teil des gespeicherten Bildschirmzustands, ohne Messwerte. Android verwirft ihn, wenn du die App schließt.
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
