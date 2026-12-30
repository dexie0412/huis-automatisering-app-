# Thuis – huisautomatisering voor Android

Een eenvoudige, Nederlandstalige app om je slimme apparaten thuis te bedienen.

<p>
<img src="screenshots/8-weer-thuis.png" width="200">
<img src="screenshots/2-bediening.png" width="200">
<img src="screenshots/3-toevoegen.png" width="200">
<img src="screenshots/9-weerbericht.png" width="200">
</p>

## Functies
- Welkomstscherm met eigen account (lokaal op de telefoon, wachtwoord veilig gehasht)
- Startscherm met favorieten en tegels per kamer – tik om te schakelen, veeg om te dimmen
- Bedieningspaneel (tegel ingedrukt houden) met helderheid, kleur, thermostaat en zonnepanelen
- Apparaten toevoegen en koppelen via de **+**: Hue-bridge wordt automatisch gevonden en gekoppeld
- Het weer in je woonplaats op het startscherm, met verwachting per uur en per dag (Open-Meteo, geen account nodig)
- "Alles uit" per huis of per kamer
- Scènes: meerdere apparaten met één tik aan/uit (bijv. *Filmavond*, *Welterusten*)
- Automatisch verversen van de status (instelbaar)
- Licht en donker thema, Material You-kleuren op Android 12+

## Ondersteunde apparaten
| Verbinding | Wat vul je in |
|---|---|
| Shelly Gen1 | IP-adres (+ kanaal) |
| Shelly Gen2 / Plus / Pro | IP-adres (+ kanaal) |
| Tasmota | IP-adres (+ relais), dimmen mogelijk |
| Eigen HTTP-URL's | URL voor aan, uit en (optioneel) status – voor ESPHome, webhooks, Node-RED… |
| Home Assistant | Adres + langlevend toegangstoken; entiteiten importeren met één knop |
| **Philips Hue** | Bridge zoeken of IP invullen, knop op de bridge indrukken, *Koppelen*, lampen importeren. Aan/uit, dimmen, kleur en wittinten |
| **Govee** | API-sleutel uit de Govee Home-app; apparaten importeren. Aan/uit, dimmen, kleur (via de Govee-cloud, status max. 1×/min) |
| **SolarEdge** | API-sleutel + site uit het SolarEdge-monitoringportaal. Toont huidig vermogen en opbrengst vandaag / maand / totaal (max. 1×/5 min) |
| Demo | Gesimuleerde apparaten om de app te proberen |

## Handleiding
Lees **[USERMANUAL.md](USERMANUAL.md)** voor stap-voor-stapuitleg over het installeren van de app
en het toevoegen en koppelen van apparaten (Hue, Govee, SolarEdge, Home Assistant, Shelly, Tasmota…).

## Installeren
1. Download `Thuis.apk` bij **Releases** (of als artifact van de laatste Actions-run).
2. Open het bestand op je Android-telefoon (Android 8.0 of nieuwer) en sta "Installeren uit onbekende bronnen" toe.

## Schermafbeeldingen bijwerken
```bash
./gradlew testDebugUnitTest
```
Dit tekent de schermen met Robolectric en zet ze in `screenshots/`.

## Zelf bouwen
```bash
./gradlew assembleRelease
```
De APK staat dan in `app/build/outputs/apk/release/app-release.apk`.
Bij elke push naar `main` bouwt GitHub Actions automatisch een nieuwe APK en zet die bij Releases.

> De ondertekeningssleutel (`app/thuis.keystore`) staat bewust in de repository, zodat elke build
> als update over de vorige heen te installeren is. Wil je de app publiek verspreiden, vervang hem dan door een eigen, geheime sleutel.
