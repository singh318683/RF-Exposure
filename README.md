# Vikiran: EMF Body Exposure

Vikiran is an Android app from Ikshana Solutions. It calculates EMF exposure reaching the person holding the phone: energy from nearby Wi-Fi, Bluetooth, and cellular radios, plus the phone’s own transmissions.

The launcher name is **Vikiran**. The full name is **Vikiran: EMF Body Exposure**. The app opens with a short explanation and a **Get my reading** button. After a few seconds of checking, the main screen shows one word — Normal, Moderate, or High — and one sentence. **Check again** repeats the scan. Numbers sit behind **See details**.

Calculated from your phone's signals using the selected safety standard. Close, but not a lab-grade meter. Vikiran makes no health claim.

The result screen has a Standard control: FCC (USA) or India (DoT). Until you pick one, the app follows the network country, then the SIM country, then the phone language: India uses DoT, every other country uses FCC. Outside signals are compared with that standard's power-density limit. The phone limit stays 1.6 W/kg over 1 g either way, labeled with the selected authority. India's tower limits are one-tenth of the ICNIRP 1998 general-public levels (DoT, from 1 September 2012): 0.2 W/m² from 10–400 MHz, f/2000 W/m² from 400–2000 MHz, and 1 W/m² from 2–300 GHz. When outside sources alone reach 10% of the limit, the reading can be reported to the FCC, or, on the India standard, to DoT through Tarang Sanchar. The app language can be English or Hindi.

Package id: `com.ikshana.vikiran`. Version 1.0.0 (versionCode 1). Minimum Android 8.0 (API 26). Target and compile SDK 36. No ads, no analytics, and no network permission. Measurements are not uploaded.

## Open the project in Android Studio

1. Install a current Android Studio on Windows, with Android SDK 36. Android Studio’s bundled JDK works, including JDK 25. This project uses Gradle 9.6.0, Android Gradle Plugin 9.4.1, and Kotlin 2.5.0, which run on JDK 17, 21, or 25. App bytecode still targets Java 17.
2. Clone this repository and choose **File → Open**. Select the folder that contains `settings.gradle.kts`, not the `app` folder inside it.
3. Wait for Gradle sync. If Android Studio asks to install SDK 36 or the matching build tools, accept.
4. The run configuration is the `app` module.

To build a debug APK from a terminal, in the project folder:

```bat
gradlew.bat assembleDebug
```

On macOS or Linux use `./gradlew assembleDebug`. The APK is `app/build/outputs/apk/debug/app-debug.apk`.

Unit tests for the exposure math:

```bat
gradlew.bat testDebugUnitTest
```

## Run it on a phone

1. On the phone, open Settings → About phone and tap the build number until developer options turn on.
2. In Developer options, turn on **USB debugging**.
3. Connect the phone with a data cable. Accept the “Allow USB debugging?” prompt.
4. In Android Studio, choose the phone in the device menu and press **Run**.
5. Keep location services on. Android will not return Wi-Fi scan results or cell-tower signal without them.
6. Read the permission explanations in the app, then allow location, nearby devices, and phone. Denying one of them does not close the app. The screen says what it cannot measure. If Android stops showing the dialog, use **App settings** on that screen.
7. Leave Vikiran in the foreground. Each check scans for about 4 seconds, then stops. Tap **Check again** for a new reading. Wi-Fi scans are throttled by Android to a handful per minute, so that list in Details moves more slowly than Bluetooth and cell readings. Nothing runs in the background.

Tablets without a cellular radio still include Wi-Fi and Bluetooth. The phone’s own cellular share stays at the idle or Wi-Fi level.

## If your model is not in the table

You do not have to type anything to see a result. An unrecognized phone uses 1.6 W/kg, the FCC maximum, so the calculated reading is not shown as lower than a phone tested at the legal limit.

If the model is in the bundled table, See details shows the published head and body rating and which of the two this check used. A call uses the head rating. Everything else uses the body rating.

If you want to replace that, open **See details** and type both numbers. The manual form mentions `*#07#` only as an optional hint. Those numbers stay on the device and replace the built-in row.

The table is limited to 1 g values checked against an FCC grant, an FCC SAR report, or the manufacturer's safety page. A model that could not be checked is left out, including many India-only variants. A US FCC figure (averaged over 1 g) is not the same test as a 10 g figure used in some other countries.

## How the numbers are calculated

The same description is in the app under **How it's calculated**.

### Outside sources

Wi-Fi access points (`WifiManager` scan results, RSSI in dBm), Bluetooth LE devices (scan RSSI), and cell towers (`TelephonyManager.getAllCellInfo`, for GSM, UMTS, LTE, TD-SCDMA, and 5G NR) are each converted from received power to a calculated power density.

The phone’s antenna gain is unknown. Vikiran assumes an isotropic antenna, gain = 1, and divides received power by that antenna’s effective aperture. This is the approach used by [ElectroSmart](https://github.com/arnaudlegout/electrosmart) (Inria, Arnaud Legout, BSD 3-Clause). Vikiran reimplements the method; it does not contain ElectroSmart source code. The same conversion is the isotropic case of the Liao (1977) formula used in Boussad, Chen, Legout, Chaintreau, and Dabbous, “Longitudinal study of exposure to radio frequencies at population scale.”

```
P (watts) = 10 ^ ((dBm - 30) / 10)
λ         = c / f
A_e       = λ² / (4π)
S         = P / A_e           power density, W/m²
E         = sqrt(S × 120π)    electric field, V/m
```

`S` is compared with the FCC general-population maximum permissible exposure for power density, 47 CFR 1.1310(e) Table 1(B). The rules average that over 30 minutes. A live glance is not that average. `f` is the frequency in MHz. 1 mW/cm² = 10 W/m².

| Frequency | Power density |
| --- | --- |
| 0.3–1.34 MHz | 100 mW/cm² |
| 1.34–30 MHz | 180 / f² mW/cm² |
| 30–300 MHz | 0.2 mW/cm² |
| 300–1,500 MHz | f / 1,500 mW/cm² |
| 1,500–100,000 MHz | 1.0 mW/cm² |

```
source percent  = S / S_limit × 100
outside percent = sum of the source percents
```

The handset antenna is not isotropic, RSSI is not a laboratory detector, and the far-field formula is less reliable very close to a router or a handset.

Wi-Fi frequency comes from the scan result. Bluetooth is taken as 2440 MHz. Cellular frequency comes from the channel number (LTE EARFCN, NR-ARFCN, UARFCN, GSM ARFCN) using the 3GPP downlink formulas. If a channel cannot be mapped, a typical frequency for that technology is used and the row is marked “assumed”.

LTE dBm from Android is often RSRP, the power of one resource element, not the whole channel. When RSSI is missing and the bandwidth is known, Vikiran calculates channel power as `RSRP + 10 log10(12 × resource blocks)`. 5G is shown as SS-RSRP and is not widened into a channel power.

### This phone

Android does not report transmit power. Vikiran starts from the declared head and body SAR (the compliance test at full power) and scales it.

Uplink power control turns the transmitter down when the downlink is strong. The app uses two anchors, not a measurement of the amplifier:

```
backoff  = 0 dB at -110 dBm or weaker     (near full power)
backoff  = 20 dB at -70 dBm or stronger   (1% of full power)
           linear in dB between the anchors
fraction = 10 ^ (-backoff / 10)
```

The serving level for this fraction is RSRP or SS-RSRP when the platform provides it.

What the phone is doing changes the duty cycle, and whether head or body SAR is used:

| Situation | SAR | Duty |
| --- | --- | --- |
| Cellular call | Head | 1.0 |
| Mobile data (active network is cellular) | Body | 0.4 |
| Wi-Fi, or idle | Body | 0.02 |

```
calculated value = declared SAR × fraction × duty
phone percent = calculated value / 1.6 × 100
```

1.6 W/kg is the FCC general-population limit, averaged over 1 g, for the head and the body (47 CFR 2.1093). The 0.4 and 0.02 duty cycles are stand-ins (data is bursty; on Wi-Fi the cellular radio is mostly quiet). They are not measured. Wi-Fi transmit power is not measured at all. A call with no visible tower does not turn the cellular share up. A call when cell info cannot be read is treated as a cellular call; if the serving level is also missing, the fraction is 1. Otherwise a missing serving level uses 0.1.

### The headline

```
combined percent = outside percent + phone percent
```

Normal is under 10%. Moderate is from 10% through 50%, inclusive. High is over 50%. Those words describe this calculated reading. They are not FCC enforcement categories. The main screen shows the word and one sentence, not the percent. If the combined percent is over 100, the sentence says the calculated reading is over the FCC safety limit. An unrecognized phone still produces a reading, using 1.6 W/kg as the declared value.

## Before publishing on Google Play

The project is ready to open and run. Publishing still needs a few things only you can do:

- Create an upload keystore and add a release signing config. Do not commit the keystore or the passwords. Debug builds are signed with the debug key, which Play will reject.
- In Play Console, create the app with package name `com.ikshana.vikiran` and store title **Vikiran: EMF Body Exposure**. The launcher name on the phone stays Vikiran. Target API is 36.
- Write a privacy policy and put its URL on the store listing. The location permission exists only so Android will return Wi-Fi and cell measurements. Vikiran does not store or transmit location. Say that plainly. Play also expects a Data safety form: no data collected off the device, location permission used but not collected.
- Add screenshots, a short description, and a content rating. There are no ads.
- The SAR table is not a certification file. It only includes models whose 1 g head and body figures were checked against a published grant or safety page.

## Credits

Nearby-signal calculations follow ElectroSmart by Arnaud Legout, Inria, BSD 3-Clause: https://github.com/arnaudlegout/electrosmart

FCC general-population limits: 47 CFR 1.1310 (power density) and 47 CFR 2.1093 (1.6 W/kg over 1 g).
