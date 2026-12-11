# Ranní Hlásič (MorningBriefing)

Android aplikace v Kotlinu a Jetpack Compose (Material 3) navržená pro **Motorola Edge 50 Fusion (Android 16)** a **Xiaomi 15T Pro (Android 16/17 HyperOS)**. Automaticky se probudí v individuálně nastavený čas pro každý kalendářní den (i v režimu Doze se zamčenou obrazovkou), sesbírá ranní souhrn **bez jakýchkoli placených API klíčů** a celý přehled přečte nahlas v češtině pomocí nativního `TextToSpeech` enginu.

## Hlavní funkce
- **Kalendářní plánovač budíku (`AlarmManager.setAlarmClock`):** Individuální čas `HH:mm` a zapnutí/vypnutí pro každé datum zvlášť + hromadné nastavení pro pracovní dny a víkendy.
- **Android 17 Background Audio Hardening:** `BriefingPlaybackService` (`foregroundServiceType="mediaPlayback"`) spouští `startForeground()` před inicializací TTS, `AudioFocusRequest` i změnou hlasitosti `STREAM_ALARM` a používá `AudioAttributes.USAGE_ALARM`.
- **Počasí podle aktuální polohy (GPS):** Získání polohy přes `LocationManager` + český `Geocoder` (fallback OpenStreetMap Nominatim), předpověď z Open-Meteo pro aktuální souřadnice a záložní HTML parser pro `in-pocasi.cz`.
- **Zprávy bez API klíčů:** Konfigurovatelné české RSS kanály (výchozí ČT24 a iROZHLAS) přes OkHttp + Jsoup.
- **Kalendář, úkoly, balíky a hlídač cen:**
  - Události ze systémového kalendáře (`CalendarContract.Instances`) na dnes a další 3 dny.
  - Lokální úkoly v Room databázi.
  - Pasivní zachytávání notifikací o balících a slevách (`NotificationListenerService` – Zásilkovna, Balíkovna, PPL, DPD, Alza, SMS, Gmail).
  - Hlídač cen produktů pomocí JSON-LD (`@type: Product`) a OpenGraph meta značek.
- **Xiaomi HyperOS průvodce:** Automatická detekce zařízení Xiaomi/Redmi/POCO s rychlými přechody do Autostartu, omezení baterie a zamykací obrazovky.

## Technický stack
- **SDK:** `compileSdk = 37`, `targetSdk = 37`, `minSdk = 31`
- **Architektura:** Clean Architecture (Data / Domain / Presentation) + UDF (MVVM)
- **DI & Persistence:** Hilt, Room (KSP), Jetpack DataStore (Preferences), Kotlin Coroutines & Flow
- **UI:** Jetpack Compose Material 3 (barevné téma *Ranní spektrum*, adaptivní `NavigationBar` / `NavigationRail`)

## Sestavení projektu
1. Nastavte `JAVA_HOME` na JDK 17 nebo JDK 21 a `sdk.dir` v `local.properties`.
2. Spusťte jednotkové testy a debug sestavení:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```
3. Pro podepsané release sestavení vytvořte lokálně `keystore.properties` (není součástí Gitu) s klíči `storeFile`, `storePassword`, `keyAlias`, `keyPassword` a spusťte:
   ```bash
   ./gradlew assembleRelease
   ```
