# Handleiding: apparaten toevoegen en koppelen

Deze handleiding legt stap voor stap uit hoe je de app **Thuis** installeert en je apparaten
toevoegt. Je hebt geen technische kennis nodig.

---

## Inhoud

1. [De app installeren](#1-de-app-installeren)
2. [Zo werkt de app](#2-zo-werkt-de-app)
3. [Philips Hue koppelen](#3-philips-hue-koppelen)
4. [Govee koppelen](#4-govee-koppelen)
5. [SolarEdge-zonnepanelen koppelen](#5-solaredge-zonnepanelen-koppelen)
6. [Home Assistant koppelen](#6-home-assistant-koppelen)
7. [Shelly, Tasmota en andere apparaten met de hand toevoegen](#7-shelly-tasmota-en-andere-apparaten-met-de-hand-toevoegen)
8. [Apparaten bewerken, verplaatsen of verwijderen](#8-apparaten-bewerken-verplaatsen-of-verwijderen)
9. [Scènes maken](#9-scènes-maken)
10. [Problemen oplossen](#10-problemen-oplossen)

---

## 1. De app installeren

1. Open op je Android-telefoon (Android 8.0 of nieuwer) de pagina
   **[Releases](../../releases)** van deze repository.
2. Tik bij de nieuwste versie op **Thuis.apk** om hem te downloaden.
3. Open het gedownloade bestand. Android vraagt waarschijnlijk of je
   *apps uit onbekende bronnen* wilt toestaan. Sta dit toe voor je browser of bestandsbeheerder.
4. Tik op **Installeren**.

**Bijwerken:** download de nieuwste APK en installeer die op dezelfde manier. Je apparaten en
instellingen blijven bewaard.

---

## 2. Zo werkt de app

Onderin zie je drie tabbladen:

| Tabblad | Wat doe je er |
|---|---|
| **Apparaten** | Je apparaten per kamer bekijken en bedienen |
| **Scènes** | Meerdere apparaten tegelijk aan of uit zetten met één tik |
| **Instellingen** | Hue, Govee, SolarEdge en Home Assistant koppelen |

- **Tik** op een apparaat om het aan of uit te zetten.
- **Houd een apparaat ingedrukt** om het te bewerken of te verwijderen.
- Met de knop **+ Apparaat** (rechtsonder) voeg je een apparaat met de hand toe.
- Met **Alles uit** zet je alle lampen en stopcontacten in het huis (of in de gekozen kamer) uit.

Bij de eerste start staan er een paar **demo-apparaten** in. Daarmee kun je de app uitproberen.
Je verwijdert ze via **Instellingen → Algemeen → Demo-apparaten verwijderen**.

> **Tip:** de makkelijkste manier om apparaten toe te voegen is **importeren** via Instellingen
> (Hue, Govee, SolarEdge, Home Assistant). De app vult dan alles zelf in.

---

## 3. Philips Hue koppelen

Je hebt een **Hue Bridge** nodig (het ronde of vierkante kastje dat aan je router hangt).
Je telefoon moet op **hetzelfde wifi-netwerk** zitten als de bridge.

1. Ga naar **Instellingen → Philips Hue**.
2. Tik op **Zoek bridge**. De app vult het IP-adres van je bridge zelf in.
   - Lukt dat niet? Open de Philips Hue-app → **Instellingen → Bridges → (i)** en neem het
     IP-adres over (bijvoorbeeld `192.168.1.20`).
3. Loop naar de bridge en **druk op de grote ronde knop** bovenop.
4. Tik **binnen 30 seconden** in de app op **Koppelen**. Je ziet "Gekoppeld met de Hue Bridge".
5. Tik op **Lampen importeren**, vink de lampen aan die je wilt, kies een kamer en tik op
   **Importeer**.

Wat kan er met Hue-lampen: aan/uit, dimmen met de schuifregelaar en een kleur of wittint kiezen
(de gekleurde rondjes verschijnen als de lamp aan staat).

---

## 4. Govee koppelen

Govee-lampen worden bediend via de **Govee-cloud**. Daarvoor heb je een gratis **API-sleutel** nodig.

### API-sleutel aanvragen
1. Open de **Govee Home**-app.
2. Ga naar **Profiel** (rechtsonder) → **tandwiel** (Instellingen) rechtsboven.
3. Tik op **Apply for API Key**, vul je naam en een reden in (bijvoorbeeld "eigen app") en verstuur.
4. Je krijgt de sleutel binnen een paar minuten **per e-mail**.

### Koppelen
1. Ga in Thuis naar **Instellingen → Govee**.
2. Plak de API-sleutel.
3. Tik op **Apparaten importeren**, vink je lampen aan en tik op **Importeer**.

Wat kan er: aan/uit, dimmen en kleur kiezen.

> Govee staat een beperkt aantal verzoeken per dag toe. De app haalt de stand van Govee-lampen
> daarom hooguit **één keer per minuut** op. Bedienen gaat wel direct.

---

## 5. SolarEdge-zonnepanelen koppelen

Je hebt een **API-sleutel** en het **Site-ID** van je installatie nodig.

### API-sleutel maken
1. Log in op **[monitoring.solaredge.com](https://monitoring.solaredge.com)**.
2. Ga naar **Beheer (Admin)** → **Site-toegang (Site Access)**.
3. Zet bij **API-toegang** een vinkje bij de voorwaarden, klik op **Nieuwe sleutel genereren**
   en daarna op **Opslaan**.
4. Kopieer de sleutel. Het **Site-ID** staat op dezelfde pagina (of in de adresbalk).

> Zie je het menu *Beheer* niet? Dan heeft je installateur je geen beheerrechten gegeven.
> Vraag de installateur om een API-sleutel of om beheerrechten.

### Koppelen
1. Ga in Thuis naar **Instellingen → SolarEdge zonnepanelen**.
2. Plak de API-sleutel en tik op **Installatie importeren**.
3. Vink je installatie aan en tik op **Importeer**.

**Werkt importeren niet?** Sommige sleutels horen bij één installatie en kunnen de lijst niet
ophalen. Voeg dan zelf een apparaat toe:
**+ Apparaat** → Verbinding **SolarEdge** → vul bij **Site-ID** het nummer in → **Opslaan**.

Je ziet het huidige vermogen en de opbrengst van vandaag, deze maand en in totaal.
SolarEdge werkt de gegevens ongeveer elke 15 minuten bij; de app vraagt ze hooguit elke
5 minuten op.

---

## 6. Home Assistant koppelen

Heb je **Home Assistant**? Dan kun je daar al je apparaten in één keer uit importeren.

1. Open Home Assistant in je browser en klik linksonder op **je naam (Profiel)**.
2. Open het tabblad **Beveiliging** en scrol naar **Langlevende toegangstokens**.
3. Klik op **Token aanmaken**, geef het een naam (bijv. "Thuis-app") en kopieer het token.
   Je ziet het maar één keer!
4. Ga in Thuis naar **Instellingen → Home Assistant**.
5. Vul het adres in, bijvoorbeeld `http://192.168.1.10:8123`, en plak het token.
6. Tik op **Test & opslaan**, daarna op **Importeren**.

Ondersteund: lampen (ook dimmen en kleur), schakelaars, ventilatoren, rolluiken, thermostaten,
sensoren en automatiseringen.

---

## 7. Shelly, Tasmota en andere apparaten met de hand toevoegen

Tik op het tabblad **Apparaten** op **+ Apparaat** en vul in:

- **Naam** – bijvoorbeeld "Lamp bank"
- **Kamer** – kies er een of typ een nieuwe naam
- **Soort** – lamp, stopcontact, ventilator, rolluik, thermostaat, sensor, zonnepanelen of overig
- **Verbinding** – zie hieronder

Deze apparaten werken via je eigen netwerk: je telefoon moet op **hetzelfde wifi-netwerk**
zitten.

### Het IP-adres van een apparaat vinden
Kijk in de app van de fabrikant (bijv. de Shelly-app → apparaat → *Instellingen → Apparaatinfo*)
of in de lijst met verbonden apparaten van je router. Een IP-adres ziet eruit als `192.168.1.40`.

> **Tip:** geef het apparaat in je router een **vast IP-adres**, anders kan het adres na een
> stroomstoring veranderen en vindt de app het apparaat niet meer.

### Shelly (Gen1)
Bijvoorbeeld Shelly 1, Shelly 1PM, Shelly 2.5, Shelly Plug S.
- Verbinding: **Shelly Gen1**
- IP-adres: bijv. `192.168.1.40`
- Kanaal: meestal `0`. Bij een Shelly 2.5 is het tweede relais `1`.

### Shelly (Gen2 / Plus / Pro)
Bijvoorbeeld Shelly Plus 1, Plus Plug S, Pro 4PM.
- Verbinding: **Shelly Gen2 / Plus / Pro**
- IP-adres en kanaal zoals hierboven

### Tasmota
- Verbinding: **Tasmota**
- IP-adres: bijv. `192.168.1.42`
- Relais: `0` bij één relais; bij meerdere relais `1`, `2`, enzovoort
- Een Tasmota-dimmer? Zet **Dimbaar** aan.

### Eigen HTTP-URL's
Voor alles dat met een webadres aan en uit kan (ESPHome, Node-RED, webhooks, zelfbouw):
- **URL voor AAN** – bijv. `http://192.168.1.50/aan`
- **URL voor UIT** – bijv. `http://192.168.1.50/uit`
- **Status-URL** (optioneel) – een adres dat de huidige stand teruggeeft
- **Tekst die 'aan' betekent** – staat deze tekst in het antwoord van de status-URL, dan toont de
  app het apparaat als *aan* (standaard: `on`)

### Hue, Govee of SolarEdge met de hand
Dat kan ook, maar importeren (zie hierboven) is makkelijker.
- **Philips Hue:** het lampnummer op de bridge (bijv. `3`). Koppel eerst de bridge bij Instellingen.
- **Govee:** het apparaat-ID (bijv. `AB:CD:EF:12:34:56:78:90`) en het model (bijv. `H6008`).
- **SolarEdge:** het Site-ID.

Tik op **Opslaan**. Het apparaat verschijnt meteen in de lijst.

---

## 8. Apparaten bewerken, verplaatsen of verwijderen

- **Houd het apparaat ingedrukt** om het bewerkscherm te openen.
- Verander de **Kamer** om het apparaat naar een andere kamer te verplaatsen.
- Onderin staat **Apparaat verwijderen**.

---

## 9. Scènes maken

Met een scène zet je met één tik meerdere apparaten tegelijk aan of uit, bijvoorbeeld
*Filmavond* of *Welterusten*.

1. Ga naar het tabblad **Scènes** en tik op **+ Scène**.
2. Geef de scène een naam.
3. Kies per apparaat **Aan**, **Uit** of **Niets** (niet veranderen).
4. Tik op **Opslaan**. Met de knop **Start** activeer je de scène.

---

## 10. Problemen oplossen

| Probleem | Oplossing |
|---|---|
| Apparaat toont een rood wifi-icoon of "Onbereikbaar" | Controleer of je telefoon op hetzelfde wifi-netwerk zit, of het apparaat stroom heeft en of het IP-adres nog klopt. |
| Hue: "Druk eerst op de ronde knop…" | Druk op de knop op de bridge en tik daarna binnen 30 seconden op **Koppelen**. |
| Hue: "app niet meer gekoppeld" | Koppel opnieuw via **Instellingen → Philips Hue → Koppelen**. |
| Hue: "Zoek bridge" vindt niets | Vul het IP-adres handmatig in (te vinden in de Hue-app). |
| Govee: "Geen toegang" of foutmelding | Controleer de API-sleutel; vraag eventueel een nieuwe aan in de Govee Home-app. |
| Govee-stand loopt achter | Normaal: de stand wordt maximaal één keer per minuut opgehaald. |
| SolarEdge: "geen toegang" | Controleer de API-sleutel en het Site-ID. |
| SolarEdge: "dagelijkse limiet bereikt" | SolarEdge staat 300 verzoeken per dag toe. Wacht tot de volgende dag. |
| Home Assistant: "Geen toegang (controleer het token)" | Maak een nieuw langlevend token aan en plak het opnieuw. |
| De stand ververst te langzaam of te vaak | Pas het aantal seconden aan bij **Instellingen → Algemeen**. |

Kom je er niet uit? Maak een **[issue](../../issues)** aan in deze repository en beschrijf
wat je deed en welke foutmelding je zag.
