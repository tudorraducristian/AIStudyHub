# Ghidul de instalare

Cum se pornește AI Study Hub pe alt calculator și cum se leagă telefonul. Restul
ghidului, adică serverul, baza și web-ul, vine la faza 5.

## Android și conexiunea

### 1. Android Studio și aplicația

1. Instalezi Android Studio de pe https://developer.android.com/studio, cu
   opțiunile implicite. La prima pornire alegi **Standard** și aștepți descărcarea
   SDK-ului.
2. Deschizi folderul `android\` din proiect și aștepți **Gradle Sync**.
3. Versiunile folosite: AGP 9.5.1, Gradle 9.6.0, `compileSdk` și `targetSdk` 37,
   `minSdk` 26, adică Android 8.0 sau mai nou.

### 2. Telefonul prin USB, pentru instalare

1. Pe telefon: **Setări → Despre telefon → Informații software → Build number**,
   apăsat de 7 ori.
2. **Setări → Opțiuni dezvoltator → Depanare USB**, pornit.
3. Legi cablul și accepți „Permiți depanarea USB?”.
4. În Android Studio alegi telefonul sus și apeși **Run ▶**. Din terminal, merge
   și `./gradlew installDebug`, din `android\`.

### 3. Firewall-ul, o singură dată pe laptop

Telefonul vine la server pe portul 8083, iar Windows îl blochează implicit.
Într-un PowerShell deschis cu **Run as administrator**:

```powershell
New-NetFirewallRule -DisplayName "AI Study Hub 8083" -Direction Inbound -Protocol TCP -LocalPort 8083 -Action Allow -Profile Private,Public
```

Trebuie să apară `DisplayName : AI Study Hub 8083` și `Enabled : True`.

### 4. Hotspot-ul laptopului, pentru prezentare

1. Pe laptop: **Setări → Rețea și internet → Hotspot mobil**, pornit.
2. Pe telefon te conectezi la rețeaua laptopului.
3. În aplicație, la „Adresa serverului”: `192.168.137.1:8083`. Aceasta e adresa
   pe care Windows o dă mereu laptopului în hotspot-ul lui.
4. La primul „Intră” pe o adresă din rețea, Android 17 cere permisiunea
   „Dispozitive din apropiere” (`ACCESS_LOCAL_NETWORK`). Fără ea, aplicația nu
   ajunge la laptop, deși telefonul e în aceeași rețea. Prin cablu, cu
   `localhost`, permisiunea nu e cerută.

**Dacă telefonul tot nu ajunge la server,** caută în firewall o regulă de
**blocare** pentru `java.exe`. Pe laptopul lui Tudor există una pentru Java-ul
Adoptium, din `AppData\Local\Programs\Eclipse Adoptium`, iar blocarea bate
permiterea. IntelliJ pornește serverul cu `C:\Program Files\Java\jdk-21`, care
e permis. Din terminal, `mvn spring-boot:run` folosește `JAVA_HOME`, deci acolo
`JAVA_HOME` trebuie să fie `C:\Program Files\Java\jdk-21`.

### 5. Wi-Fi-ul de acasă

1. Pe laptop rulezi `ipconfig` și cauți, la adaptorul Wi-Fi, rândul **IPv4
   Address**, de exemplu `192.168.1.23`.
2. În aplicație pui `192.168.1.23:8083`.

Telefonul și laptopul trebuie să fie în aceeași rețea. Regula de firewall acoperă
și rețelele marcate „Publice”.

### 6. Rezerva prin cablu

Dacă rețeaua nu merge, telefonul se poate lega prin USB:

```
adb reverse tcp:8083 tcp:8083
```

`adb` stă în `%LOCALAPPDATA%\Android\Sdk\platform-tools\`. În aplicație pui
`localhost:8083`. Portul 8083 de pe telefon duce atunci la portul 8083 de pe
laptop.

### Ce se vede pe telefon cât ești logat

În bara de notificări stă „Conectat. Notificările vin și cu aplicația în fundal.”
Acesta e serviciul care ține linia live deschisă. Fără el, Android 14+ îngheață
aplicația la câteva secunde după ce iese de pe ecran. Dispare la „Ieșire”.

## Ollama, AI-ul local

1. Instalezi Ollama, fie de pe https://ollama.com/download (`OllamaSetup.exe`, cu
   opțiunile implicite), fie din terminal:
   ```
   winget install --id Ollama.Ollama -e
   ```
   După instalare, Ollama pornește singur, cu o iconiță lângă ceas, și ascultă pe
   `http://localhost:11434`.
2. Descarci modelele:
   ```
   ollama pull gemma3:1b
   ollama pull gemma3:4b
   ```
   Dacă descărcarea cade din cauza rețelei, o repornești cu aceeași comandă;
   continuă de unde a rămas.
3. Verifici cu `ollama list`: trebuie să apară `gemma3:1b` (806 MB) și `gemma3:4b`
   (3,4 GB).
4. În `server\application-local.properties` pui `app.ai.provider=ollama` și
   `app.ai.model=<modelul ales>`. Cu `app.ai.provider=fake`, serverul merge din nou
   cu AI-ul fals, fără Ollama.

Pe laptopul lui Tudor, din 10 noiembrie 2026: Ollama 0.40.16, fără placă video
NVIDIA, deci modelele rulează pe procesor.
