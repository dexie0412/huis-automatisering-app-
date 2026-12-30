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
10. [Het weer bij jou thuis](#10-het-weer-bij-jou-thuis)
11. [Problemen oplossen](#11-problemen-oplossen)

---

## 1. De app installeren

1. Open op je Android-telefoon (Android 8.0 of nieuwer) de pagina
   **[Releases](../../releases)** van deze repository.
2. Tik bij de nieuwste versie op **Thuis.apk** om hem te downloaden.
3. Open het gedownloade bestand. Android vraagt waarschijnlijk of je
   *apps uit onbekende bronnen* wilt toestaan. Sta dit toe voor je browser of bestandsbeheerder.
4. Tik op **Installeren**.

### Account aanmaken
Bij de eerste start zie je het **welkomstscherm**.
1. Tik op **Account aanmaken**.
2. Vul je naam, e-mailadres en een wachtwoord van minstens 8 tekens in.
3. Tik op **Account aanmaken**. Je komt meteen in de app.

Je account wordt **alleen op je telefoon** bewaard; er gaat niets naar internet. Je blijft
ingelogd tot je zelf uitlogt via **Instellingen → Account → Uitloggen**. Daar kun je ook je
wachtwoord wijzigen.

> **Wachtwoord vergeten?** Omdat het account alleen op je telefoon staat, kan het wachtwoord niet
> per e-mail worden hersteld. Tik op het inlogscherm op **Wachtwoord vergeten? → Opnieuw instellen**.
> Je account, apparaten, koppelingen en scènes worden dan gewist en je begint opnieuw.

**Bijwerken:** download de nieuwste APK en installeer die op dezelfde manier. Je apparaten en
instellingen blijven bewaard.

---

## 2. Zo werkt de app

Onderin zie je drie tabbladen: **Thuis**, **Scènes** en **Instellingen**.

Op het startscherm **Thuis** zie je bovenaan een paar statusknopjes (hoeveel lampen aan zijn,
wat je zonnepanelen leveren, de binnentemperatuur en **Alles uit**). Daaronder staan je
**Favorieten** en daarna al je apparaten **per kamer**.

- **Tik** op een tegel om een apparaat aan of uit te zetten.
- **Veeg** met je vinger naar links of rechts over een dimbare lamp om hem te dimmen.
- **Houd een tegel ingedrukt** voor alle bediening: helderheid, kleur, thermostaat, favoriet (ster)
  en bewerken (potlood).
- Met de ronde **+** rechtsboven voeg je apparaten toe en koppel je Hue, Govee, SolarEdge of
  Home Assistant.

Bij de eerste start staan er een paar **demo-apparaten** in. Daarmee kun je de app uitproberen.
Je verwijdert ze via **Instellingen → Demo-apparaten verwijderen**.

> **Alles toevoegen gaat via de +.** Je kiest eerst het merk; de app leidt je daarna stap voor
> stap door het koppelen.

---

## 3. Philips Hue koppelen

Je hebt een **Hue Bridge** nodig (het kastje dat aan je router hangt).
Je telefoon moet op **hetzelfde wifi-netwerk** zitten als de bridge.

1. Tik op het startscherm op de ronde **+** en kies **Philips Hue**.
2. De app **zoekt je bridge automatisch**. Gevonden? Tik op **Volgende**.
   - Niet gevonden? Vul het IP-adres in. Je vindt het in de Philips Hue-app onder
     **Instellingen → Bridges → (i)** (bijvoorbeeld `192.168.1.20`).
3. De app vraagt je nu om **op de grote ronde knop bovenop de bridge te drukken**.
   Doe dat gewoon – de app wacht een minuut lang en koppelt vanzelf zodra je drukt.
4. Je ziet **Gekoppeld!** en daarna de lijst met je lampen. Ze zijn al aangevinkt.
   Kies een kamer en tik op **Toevoegen**.

Later meer Hue-lampen toevoegen? Tik op **+ → Philips Hue**: de bridge is al gekoppeld en je
komt meteen bij de lijst met lampen.

Wat kan er met Hue-lampen: aan/uit, dimmen (veeg over de tegel) en een kleur of wittint kiezen
(houd de tegel ingedrukt).

---

## 4. Govee koppelen

Govee-lampen worden bediend via de **Govee-cloud**. Daarvoor heb je een gratis **API-sleutel** nodig.

### API-sleutel aanvragen
1. Open de **Govee Home**-app.
2. Ga naar **Profiel** (rechtsonder) → **tandwiel** (Instellingen) rechtsboven.
3. Tik op **Apply for API Key**, vul je naam en een reden in (bijvoorbeeld "eigen app") en verstuur.
4. Je krijgt de sleutel binnen een paar minuten **per e-mail**.

### Koppelen
1. Tik in Thuis op de ronde **+** en kies **Govee**.
2. Plak de API-sleutel en tik op **Verbinden**.
3. Je lampen verschijnen in een lijst. Kies een kamer en tik op **Toevoegen**.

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
1. Tik in Thuis op de ronde **+** en kies **SolarEdge**.
2. Plak de API-sleutel en tik op **Verbinden**.
3. Je installatie verschijnt in de lijst. Tik op **Toevoegen**.

**Verschijnt je installatie niet?** Sommige sleutels horen bij één installatie en kunnen de
lijst niet ophalen. Vul dan op hetzelfde scherm bij **Of vul je Site-ID in** het nummer in en tik
op **Toevoegen**.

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
4. Tik in Thuis op de ronde **+** en kies **Home Assistant**.
5. Vul het adres in, bijvoorbeeld `http://192.168.1.10:8123`, en plak het token.
6. Tik op **Verbinden**, kies de apparaten en tik op **Toevoegen**.

Ondersteund: lampen (ook dimmen en kleur), schakelaars, ventilatoren, rolluiken, thermostaten,
sensoren en automatiseringen.

---

## 7. Shelly, Tasmota en andere apparaten met de hand toevoegen

Tik op de ronde **+** en kies **Shelly**, **Tasmota** of **Ander apparaat**. Vul daarna in:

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
Dat kan ook via het bewerkscherm (kies daar de verbinding), maar koppelen via de **+** is makkelijker.
- **Philips Hue:** het lampnummer op de bridge (bijv. `3`). Koppel eerst de bridge bij Instellingen.
- **Govee:** het apparaat-ID (bijv. `AB:CD:EF:12:34:56:78:90`) en het model (bijv. `H6008`).
- **SolarEdge:** het Site-ID.

Tik op **Opslaan**. Het apparaat verschijnt meteen in de lijst.

---

## 8. Apparaten bewerken, verplaatsen of verwijderen

- **Houd de tegel ingedrukt** en tik in het paneel op het **potlood**.
- Verander de **Kamer** om het apparaat naar een andere kamer te verplaatsen.
- Onderin staat **Apparaat verwijderen**.
- Tik op de **ster** om een apparaat bij je **Favorieten** bovenaan te zetten.

### Koppelingen beheren
Onder **Instellingen → Koppelingen** zie je welke merken gekoppeld zijn en hoeveel apparaten erbij
horen. Met **Ontkoppelen** haal je een koppeling weg; opnieuw koppelen doe je via de **+**.

---

## 9. Scènes maken

Met een scène zet je met één tik meerdere apparaten tegelijk aan of uit, bijvoorbeeld
*Filmavond* of *Welterusten*.

1. Ga naar het tabblad **Scènes** en tik op de ronde **+**.
2. Geef de scène een naam.
3. Kies per apparaat **Aan**, **Uit** of **Niets** (niet veranderen).
4. Tik op **Opslaan**. **Tik op de gekleurde tegel** om de scène te starten; houd hem ingedrukt
   (of tik op het potlood) om hem te bewerken.

---

## 10. Het weer bij jou thuis

Bovenaan het startscherm staat een weerkaart met de temperatuur, het weer, de hoogste en laagste
temperatuur van vandaag, de kans op regen en de wind.

1. Tik op de kaart **Weer bij jou thuis** (of ga naar **Instellingen → Weer → Instellen**).
2. Typ je woonplaats, bijvoorbeeld `Zwolle`, en tik op **Zoek**.
3. Tik op de juiste plaats in de lijst. Het weer verschijnt meteen.

**Tik op de weerkaart** voor het uitgebreide weerbericht: hoe warm het voelt, luchtvochtigheid,
wind (met windkracht), neerslag, UV-index, zonsopkomst en -ondergang, het weer per uur voor de
komende 24 uur en de verwachting voor de komende dagen.

Het weer wordt elke 15 minuten bijgewerkt. Je hebt geen account nodig; de gegevens komen van
[Open-Meteo](https://open-meteo.com). Een andere plaats kiezen? Tik in het weerbericht op **Wijzigen**.

---

## 11. Problemen oplossen

| Probleem | Oplossing |
|---|---|
| Apparaat toont een rood wifi-icoon of "Onbereikbaar" | Controleer of je telefoon op hetzelfde wifi-netwerk zit, of het apparaat stroom heeft en of het IP-adres nog klopt. |
| Hue: "Geen knopdruk gezien" | Tik op **Opnieuw proberen** en druk dan op de ronde knop bovenop de bridge. |
| Hue: "app niet meer gekoppeld" | Koppel opnieuw via **+ → Philips Hue → Andere bridge koppelen**. |
| Hue: bridge wordt niet gevonden | Vul het IP-adres handmatig in (te vinden in de Hue-app). |
| Govee: "Geen toegang" of foutmelding | Controleer de API-sleutel; vraag eventueel een nieuwe aan in de Govee Home-app. |
| Govee-stand loopt achter | Normaal: de stand wordt maximaal één keer per minuut opgehaald. |
| SolarEdge: "geen toegang" | Controleer de API-sleutel en het Site-ID. |
| SolarEdge: "dagelijkse limiet bereikt" | SolarEdge staat 300 verzoeken per dag toe. Wacht tot de volgende dag. |
| Home Assistant: "Geen toegang (controleer het token)" | Maak een nieuw langlevend token aan en plak het opnieuw. |
| Weer: "Geen plaats gevonden" | Controleer de spelling, of probeer een grotere plaats in de buurt. |
| Weer: "niet beschikbaar" | Controleer je internetverbinding en tik op de kaart om het opnieuw te proberen. |
| De stand ververst te langzaam of te vaak | Pas het aantal seconden aan bij **Instellingen → Algemeen**. |

Kom je er niet uit? Maak een **[issue](../../issues)** aan in deze repository en beschrijf
wat je deed en welke foutmelding je zag.
