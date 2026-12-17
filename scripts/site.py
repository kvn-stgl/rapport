#!/usr/bin/env python3
"""Writes the project site (docs/index.html and docs/en/index.html) from one template.

The texts of both languages live here, so the pages stay in step. Run after editing:
    python3 scripts/site.py
Images come from scripts/site-images.sh.
"""
from pathlib import Path

PLAY = "https://play.google.com/store/apps/details?id=gdn.stieglitz.rapport"
REPO = "https://github.com/kvn-stgl/rapport"

ICONS = {
    "chart": '<path d="M5 20V10h3v10H5Zm5.5 0V4h3v16h-3ZM16 20v-7h3v7h-3Z"/>',
    "heart": '<path d="M12 20.3 10.6 19C5.6 14.5 2.5 11.7 2.5 8.3 2.5 5.5 4.7 3.3 7.5 3.3c1.6 0 3.1.7 4.5 2 1.4-1.3 2.9-2 4.5-2 2.8 0 5 2.2 5 5 0 3.4-3.1 6.2-8.1 10.7L12 20.3Z"/>',
    "file": '<path d="M7 2h7l6 6v12a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2Zm6 1.5V9h5.5L13 3.5ZM8 18h2v-4H8v4Zm3.5 0h2v-6h-2v6Zm3.5 0h2v-8h-2v8Z"/>',
    "filter": '<path d="M3 5h18l-7 8.5V19l-4 2v-7.5L3 5Z"/>',
    "lock": '<path d="M7 10V7a5 5 0 0 1 10 0v3h1a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2v-8a2 2 0 0 1 2-2h1Zm2 0h6V7a3 3 0 0 0-6 0v3Z"/>',
    "cloud_off": '<path d="M3.3 2.3 2 3.6l3 3A6.5 6.5 0 0 0 6.5 19h11l2.9 2.9 1.3-1.3L3.3 2.3ZM19.4 10.1A7 7 0 0 0 8.2 5.3l11.4 11.4A4.4 4.4 0 0 0 19.4 10.1Z"/>',
    "eye": '<path d="M12 5c5 0 9 4.5 10 7-1 2.5-5 7-10 7S3 14.5 2 12c1-2.5 5-7 10-7Zm0 3a4 4 0 1 0 0 8 4 4 0 0 0 0-8Zm0 2a2 2 0 1 1 0 4 2 2 0 0 1 0-4Z"/>',
    "check": '<path d="m9.5 16.2-4.2-4.2-1.4 1.4 5.6 5.6 11-11-1.4-1.4-9.6 9.6Z"/>',
    "download": '<path d="M11 3h2v9.2l3.3-3.3 1.4 1.4L12 16l-5.7-5.7 1.4-1.4 3.3 3.3V3ZM4 19h16v2H4v-2Z"/>',
    "code": '<path d="m8.6 16.6-4.6-4.6 4.6-4.6L7.2 6 1.2 12l6 6 1.4-1.4Zm6.8 0 4.6-4.6-4.6-4.6L16.8 6l6 6-6 6-1.4-1.4Z"/>',
}


def icon(name):
    return f'<svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">{ICONS[name]}</svg>'


T = {
    "de": dict(
        lang="de", path="", other="en/", other_label="English", root="",
        title="Rapport: Trainingsbericht aus Health Connect",
        description="Rapport macht aus deinen Trainings in Health Connect einen übersichtlichen Bericht als PDF oder CSV. Nur lesen, kein Internet, keine Werbung.",
        nav=["Funktionen", "Screenshots", "Datenschutz"],
        eyebrow="Für Android, kostenlos und quelloffen",
        h1="Deine Trainings als Bericht.",
        lead="Rapport liest deine Aktivitäten aus Health Connect und macht daraus einen klaren Bericht für jeden Zeitraum: für deine Trainerin, deinen Physio, deinen Verein oder dich selbst.",
        play="Bei Google Play laden", source="Quellcode",
        facts=["Nur lesen", "Ohne Internet", "Keine Werbung"],
        alt_screens=["Übersicht einer Woche", "Details einer Radfahrt", "Bericht als PDF erstellt", "Erste Seite des PDF-Berichts", "Datenschutz beim Verbinden"],
        f_kicker="Funktionen", f_h2="Alles, was dein Training ausmacht", f_lead="Die Daten kommen aus Health Connect, wo Apps wie Google Fit, Fitbit, Samsung Health, Garmin oder Strava deine Aktivitäten ablegen.",
        features=[
            ("chart", "i-indigo", "Übersicht", "Diese Woche, letzte Woche, 30 Tage oder ein freier Zeitraum. Anzahl, aktive Zeit, Distanz, Kalorien, Tagesbalken und Anteile je Sportart."),
            ("heart", "i-coral", "Details je Training", "Pulskurve und Zeit in den Zonen, Übungen und Sätze beim Krafttraining, Runden, Pace, Leistung und Höhenmeter."),
            ("file", "i-mint", "PDF und CSV", "A4-Bericht in drei Detailstufen, mit deinem Namen und Kommentar. Im Vollbild ansehen, teilen oder speichern."),
            ("filter", "i-amber", "Filter", "Nach Sportart und aufzeichnender App. Doppelt erfasste Trainings werden zusammengeführt."),
        ],
        g_kicker="Screenshots", g_h2="So sieht Rapport aus", g_lead="Material Design 3, auf Deutsch und Englisch, hell und dunkel.",
        s_kicker="In drei Schritten", s_h2="Vom Training zum Bericht",
        steps=[("Verbinden", "Rapport fragt einmal nach Lesezugriff auf Health Connect. Puls, Distanz und Co. gibst du einzeln frei."),
               ("Zeitraum wählen", "Eine Woche, ein Monat oder ein Quartal. Die Übersicht zeigt sofort, was du geschafft hast."),
               ("Bericht teilen", "PDF oder CSV erstellen und per Messenger, Mail oder Cloud weitergeben, wohin du willst.")],
        p_h2="Deine Daten bleiben bei dir", p_lead="Gesundheitsdaten sind persönlich. Rapport ist so gebaut, dass sie das Handy nur verlassen, wenn du selbst einen Bericht teilst.",
        p_more="Zur Datenschutzerklärung", privacy_href="privacy/de/",
        privacy=[("eye", "Nur lesen", "Rapport schreibt, ändert und löscht nichts in Health Connect."),
                 ("cloud_off", "Kein Internet", "Die App hat keine Internet-Berechtigung, also keine Server, kein Tracking, keine Analyse."),
                 ("lock", "Kaum etwas gespeichert", "Trainings liegen nur im Arbeitsspeicher. Nur wer das Widget nutzt, hat die Wochensummen im privaten Speicher der App. Exporte im privaten Cache werden nach 24 Stunden gelöscht.")],
        c_h2="Probier es aus", c_lead="Rapport ist kostenlos, ohne Werbung und ohne Konto. Der Quellcode ist offen (MIT-Lizenz).",
        footer_note="Rapport ist kein Medizinprodukt.", footer_links=["Datenschutz", "Quellcode", "Änderungen", "Fehler melden"],
    ),
    "en": dict(
        lang="en", path="en/", other="../", other_label="Deutsch", root="../",
        title="Rapport: workout reports from Health Connect",
        description="Rapport turns your workouts in Health Connect into a clear report as PDF or CSV. Read only, no internet, no ads.",
        nav=["Features", "Screenshots", "Privacy"],
        eyebrow="For Android, free and open source",
        h1="Your workouts as a report.",
        lead="Rapport reads your activities from Health Connect and turns them into a clear report of any period: for your coach, your physio, your club or yourself.",
        play="Get it on Google Play", source="Source code",
        facts=["Read only", "No internet", "No ads"],
        alt_screens=["Overview of a week", "Details of a ride", "PDF report created", "First page of the PDF report", "Privacy when connecting"],
        f_kicker="Features", f_h2="Everything your training is made of", f_lead="The data comes from Health Connect, where apps like Google Fit, Fitbit, Samsung Health, Garmin or Strava store your activities.",
        features=[
            ("chart", "i-indigo", "Overview", "This week, last week, 30 days or any period. Count, active time, distance, calories, a bar per day and the share per sport."),
            ("heart", "i-coral", "Details per workout", "Heart rate curve and time in zones, exercises and sets for strength training, laps, pace, power and elevation."),
            ("file", "i-mint", "PDF and CSV", "An A4 report in three detail levels, with your name and a comment. View it full screen, share or save it."),
            ("filter", "i-amber", "Filters", "By sport and by recording app. Workouts recorded twice are merged."),
        ],
        g_kicker="Screenshots", g_h2="What Rapport looks like", g_lead="Material Design 3, in English and German, light and dark.",
        s_kicker="Three steps", s_h2="From workout to report",
        steps=[("Connect", "Rapport asks once for read access to Health Connect. Heart rate, distance and the like are granted one by one."),
               ("Pick a period", "A week, a month or a quarter. The overview shows at once what you achieved."),
               ("Share the report", "Create a PDF or CSV and send it by messenger, email or cloud, wherever you like.")],
        p_h2="Your data stays with you", p_lead="Health data is personal. Rapport is built so that it leaves the phone only when you share a report yourself.",
        p_more="Read the privacy policy", privacy_href="../privacy/",
        privacy=[("eye", "Read only", "Rapport never writes, changes or deletes anything in Health Connect."),
                 ("cloud_off", "No internet", "The app has no internet permission: no servers, no tracking, no analytics."),
                 ("lock", "Almost nothing kept", "Workouts stay in memory only. If you use the widget, the app keeps the totals of the week in its private storage. Exports in the private cache are deleted after 24 hours.")],
        c_h2="Give it a try", c_lead="Rapport is free, without ads and without an account. The source code is open (MIT license).",
        footer_note="Rapport is not a medical device.", footer_links=["Privacy", "Source code", "Changelog", "Report a problem"],
    ),
}


def page(t):
    r = t["root"]
    lang = t["lang"]
    shots = "\n".join(
        f'        <figure><img src="{r}assets/img/screen-{lang}-{i + 1}.webp" width="540" height="960" loading="lazy" alt="{alt}"></figure>'
        for i, alt in enumerate(t["alt_screens"])
    )
    features = "\n".join(
        f'''        <article class="card">
          <div class="icon {cls}">{icon(ic)}</div>
          <h3>{h}</h3>
          <p>{p}</p>
        </article>''' for ic, cls, h, p in t["features"]
    )
    steps = "\n".join(f"        <li><strong>{h}</strong><span>{p}</span></li>" for h, p in t["steps"])
    privacy = "\n".join(f"          <li>{icon(ic)}<div><b>{h}</b><span>{p}</span></div></li>" for ic, h, p in t["privacy"])
    facts = "".join(f"<li>{icon('check')}{f}</li>" for f in t["facts"])
    privacy_href = t["privacy_href"]
    fl = t["footer_links"]
    return f'''<!DOCTYPE html>
<!-- Generated by scripts/site.py; edit the texts there. -->
<html lang="{lang}">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>{t["title"]}</title>
  <meta name="description" content="{t["description"]}">
  <meta name="theme-color" content="#2b2373">
  <link rel="icon" href="{r}logo.svg" type="image/svg+xml">
  <link rel="alternate" hreflang="de" href="https://kvn-stgl.github.io/rapport/">
  <link rel="alternate" hreflang="en" href="https://kvn-stgl.github.io/rapport/en/">
  <meta property="og:title" content="{t["title"]}">
  <meta property="og:description" content="{t["description"]}">
  <meta property="og:image" content="https://kvn-stgl.github.io/rapport/assets/img/feature-{lang}.webp">
  <link rel="stylesheet" href="{r}assets/site.css">
</head>
<body>
  <header class="top">
    <div class="wrap">
      <a class="brand" href="./"><img src="{r}logo.svg" alt="">Rapport</a>
      <nav>
        <a class="hide-sm" href="#features">{t["nav"][0]}</a>
        <a class="hide-sm" href="#screenshots">{t["nav"][1]}</a>
        <a class="hide-sm" href="#privacy">{t["nav"][2]}</a>
        <a href="{t["other"]}" hreflang="{'en' if lang == 'de' else 'de'}">{t["other_label"]}</a>
      </nav>
    </div>
  </header>

  <main>
    <div class="hero">
      <div class="wrap">
        <div class="hero-text">
          <span class="eyebrow">{t["eyebrow"]}</span>
          <h1>{t["h1"]}</h1>
          <p class="lead">{t["lead"]}</p>
          <div class="cta">
            <a class="btn btn-primary" href="{PLAY}">{icon("download")}{t["play"]}</a>
            <a class="btn btn-ghost" href="{REPO}">{icon("code")}{t["source"]}</a>
          </div>
          <ul class="facts">{facts}</ul>
        </div>
        <div class="hero-phones" aria-hidden="true">
          <img src="{r}assets/img/screen-{lang}-2.webp" width="540" height="960" alt="">
          <img src="{r}assets/img/screen-{lang}-1.webp" width="540" height="960" alt="">
        </div>
      </div>
    </div>

    <section id="features">
      <div class="wrap">
        <div class="section-head">
          <span class="kicker">{t["f_kicker"]}</span>
          <h2>{t["f_h2"]}</h2>
          <p>{t["f_lead"]}</p>
        </div>
        <div class="features">
{features}
        </div>
      </div>
    </section>

    <section id="screenshots" class="gallery-section">
      <div class="wrap">
        <div class="section-head">
          <span class="kicker">{t["g_kicker"]}</span>
          <h2>{t["g_h2"]}</h2>
          <p>{t["g_lead"]}</p>
        </div>
        <div class="gallery" tabindex="0">
{shots}
        </div>
      </div>
    </section>

    <section>
      <div class="wrap">
        <div class="section-head">
          <span class="kicker">{t["s_kicker"]}</span>
          <h2>{t["s_h2"]}</h2>
        </div>
        <ol class="steps">
{steps}
        </ol>
      </div>
    </section>

    <section id="privacy">
      <div class="wrap">
        <div class="privacy">
          <div>
            <h2>{t["p_h2"]}</h2>
            <p>{t["p_lead"]}</p>
            <a class="more" href="{privacy_href}">{t["p_more"]} →</a>
          </div>
          <ul>
{privacy}
          </ul>
        </div>
      </div>
    </section>

    <section class="closing">
      <div class="wrap">
        <img src="{r}logo.svg" alt="">
        <h2>{t["c_h2"]}</h2>
        <p>{t["c_lead"]}</p>
        <a class="btn btn-primary" href="{PLAY}">{icon("download")}{t["play"]}</a>
      </div>
    </section>
  </main>

  <footer>
    <div class="wrap">
      <span>© 2026 Rapport. {t["footer_note"]}</span>
      <nav>
        <a href="{privacy_href}">{fl[0]}</a>
        <a href="{REPO}">{fl[1]}</a>
        <a href="{REPO}/blob/main/CHANGELOG.md">{fl[2]}</a>
        <a href="{REPO}/issues">{fl[3]}</a>
      </nav>
    </div>
  </footer>
</body>
</html>
'''


docs = Path(__file__).resolve().parent.parent / "docs"
for t in T.values():
    out = docs / t["path"] / "index.html"
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(page(t), encoding="utf-8")
    print("wrote", out.relative_to(docs.parent))
