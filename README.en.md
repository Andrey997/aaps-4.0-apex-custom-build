# AAPS 4.0.1 + Apex pump + Sibionics

A build of AndroidAPS 4.0.1 with a driver for the Apex pump, a direct link to Sibionics
sensors and the changes of the Russian-speaking group. This repository holds the source code
and a button that builds the APK on GitHub. You need no computer with Android Studio, only
a browser.

Русский: [README.md](README.md)

> **Important.** This is not an official build. The AndroidAPS team does not answer for it
> and takes no questions about it. You build the app yourself and use it at your own risk.
> There are no ready APK files here: by the AAPS rules everybody builds the app on their own.

## How to build the APK: 4 steps

You need an account on [github.com](https://github.com/signup) (free). A build takes 15 to 20
minutes. You do not have to watch it.

### Step 1. Make your own copy

1. Sign in to github.com.
2. On this page, top right, press **Fork**.
3. Change nothing and press the green button **Create fork**.

Your copy opens. Its address is `github.com/YOUR_NAME/aaps-4.0-apex-custom-build`.
All the next steps are done in it.

### Step 2. Think of a signing password (once)

Every APK is signed with a key. The phone puts an update over the old app only when the key
is the same. The build makes the key for you; you only give a password for it.

1. In your copy open **Settings** (the top row of tabs).
2. On the left: **Secrets and variables** → **Actions**.
3. Press **New repository secret**.
4. In **Name** type exactly: `SIGNING_PASSWORD`
5. In **Secret** type a password of your own: **12 characters or more**, a long phrase of
   letters and digits is best.
6. Press **Add secret**.

**Write the password down and do not change it later.** With another password the build stops
with an error.

### Step 3. Start the build

1. Open the **Actions** tab.
2. If GitHub asks, press the green button
   **I understand my workflows, go ahead and enable them**.
3. On the left pick **Build APK**.
4. On the right press **Run workflow**. A small window opens:
   - **App to build** — what to build:
     - `aaps` — the full app with the loop (the default);
     - `aapsclient` — the client: it shows the data of another AAPS through Nightscout
       and runs no loop;
     - `aapsclient2` — a second client with another package name, to follow two people
       on one phone;
     - `pumpcontrol` — pump control with no loop.
   - **Build the watch app too** — clear the box if you have no watch. The build is faster.
5. Press the green **Run workflow**.

A line with a yellow circle shows up: the build is running. A green tick means it is done.
A red cross means an error, see "If it did not work".

**Build one app at a time.** Start the next build (the client, PumpControl) only when the one
before it has finished. While one build runs, only one more can wait: if you start another one,
GitHub cancels the waiting one, and its app is not built.

### Step 4. Download and install

1. **On the phone** open the main page of your copy.
2. Find **Releases** (on a phone it is below the list of files) and open the top entry.
3. Tap the file `aaps-4.0.1-apex-….apk` to download it.
4. Open the downloaded file and allow the install.

The file `wear-aaps-….apk` is the watch app. It goes to the watch, not to the phone.

For the client the files are `aapsclient-4.0.1-apex-….apk` and `wear-aapsclient-….apk`.
The client has its own package name: it installs next to AAPS and does not replace it.

## Before the install: if AAPS is already on the phone

Your new key is not the key of the old app, so this build **cannot** be installed over it.
This is true for any earlier install: your own build from Android Studio or an APK you got
from somebody. Do this:

1. In the old AAPS: **Maintenance → Export settings**. Check that the settings file is saved.
2. Uninstall the old AAPS.
3. Install the new APK.
4. In the new AAPS: **Maintenance → Import settings**.

After that, your own builds from this copy install over each other.

If you have your own key from earlier builds, you can sign with it and uninstall nothing.
See "Your own signing key".

## How to update

When changes come out here:

1. Open your copy. Above the list of files press **Sync fork** → **Update branch**.
2. Do step 3 and step 4 again.

The same password gives the same key, so the update installs over the app.

## If it did not work

Open the **Actions** tab and press the line with the red cross. The error text is at the top
of the page.

| What it says | What to do |
|---|---|
| `The secret SIGNING_PASSWORD is not set` | Step 2 is not done, or the name of the secret is wrong. The name must be exactly `SIGNING_PASSWORD`. |
| `SIGNING_PASSWORD is too short` | The password is shorter than 12 characters. Open the secret, press **Update** and type a longer one. You can do this only before the first good build. |
| `SIGNING_PASSWORD does not open your signing key` | The password is not the one of the first build. Put the old one back. |
| No **Actions** tab or no **Run workflow** button | You are on somebody else's page, not in your copy. Check the address: it must have your name in it. |
| The phone says "App not installed" | An AAPS with another key is on the phone. See "Before the install". |
| Another error | Press **Re-run all jobs**: GitHub servers sometimes fail while downloading. If the error comes back, write to the group and add the link to the page with the error. |

## Where your key is kept

The first build makes a signing key. It is encrypted with your password and saved in your
copy, in a branch named `signing-key`. Without the password it is useless, and the password
is kept in the GitHub secrets where nobody can see it.

- **Do not delete your copy or the branch `signing-key`.** Without the key the next build
  will not install over the app: you will have to export the settings, uninstall and import.
- **Use a long password.** Everybody can see the encrypted file; only the password guards it.

## Your own signing key (for experienced users)

If you already have the key your AAPS is signed with, the build takes it in place of a new
one. The secret names are those of the official AAPS browser build:

- one secret `KEYSTORE_SET`,
- or four: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.

`SIGNING_PASSWORD` is then not needed.

## What is in this build

The base is [AndroidAPS 4.0.1](https://github.com/nightscout/AndroidAPS). Added:

- **Apex pump** — a Bluetooth pump driver (module `pump/apex`).
- **Sibionics** — a direct link to Sibionics sensors with no other app
  (module `plugins/source/sibionics`), with the sensor's own calibration. While another
  calibration plugin is selected in AAPS, the Sibionics calibration is paused and the plugin
  screen says so: two calibrations are never added up. Low and high glucose alarms: each has
  its own threshold and snooze time, the plugin screen snoozes them and ends a snooze, and one
  schedule says when they may sound. They are urgent AAPS alarms with sound, and off by default.
- **JugglucoNG calibration** — the calibration algorithms of JugglucoNG as an AAPS calibration
  plugin (module `plugins/calibration`). Its own screen with the calibration points, and a notice
  about the gap after a sensor change. The correction is kept within ±3 mmol/L (54 mg/dL);
  a switch turns this limit off.
- **Custom main screen** — a second look of the main screen: Settings → "Main screen look" →
  "Custom". It has every function of the standard screen, only the look is different:
  - a large BG value in a dial with zones, tiles for IOB, COB, basal, loop, sensitivity and
    deltas, and on top the profile and the target, marked when they are changed;
  - a graph with a scale that fits the data; boluses over the curve, carbs under it, a mark
    grows with the dose; the basal on its own scale with the highest rate written on it;
  - a belt of events under the graph: profile switch, cannula and sensor change, notes,
    exercise, loop mode; a tap shows a card with the details;
  - the graphs below the main one follow the rules of the standard screen: up to two series a
    graph, the second with its own scale on the right, the same colours and lines, the pencil
    and "Add graph";
  - the loop decision on a long press on the graph, the profile sheet with an edit button;
  - your own quick launch buttons at the bottom.
- **Temp basal in U/h** — the standard main screen can show the temp basal as a rate in U/h
  instead of %: Settings → "Temp basal in U/h", next to "Main screen look".
- **Urgent alarms in the shade** — the buttons of an urgent alarm are in its notification too,
  with no need to open the app.
- **Client and other apps** — the **Build APK** button builds not only AAPS, but also the client
  AAPSClient (and a second one, AAPSClient2) and PumpControl, each with its watch app, see step 3.
- **Russian translation** — extended and fixed; the objective questions are translated.
- **Glucose sources** — the user can vouch for a source that AAPS does not know.
- **RileyLink** — the RileyLink battery is shown next to the pump battery.
- **SMS** — a choice of who gets which messages.
- **Version check** — the check and the old-version warnings can be turned off.

## Authors and sources

- **AndroidAPS** — the AndroidAPS and Nightscout team, <https://github.com/nightscout/AndroidAPS>.
  All the other code of the app is theirs. Their readme: [README_AndroidAPS.md](README_AndroidAPS.md).
- **Apex driver** — russoturisto2026-create, <https://github.com/russoturisto2026-create/aaps-apex-driver>.
- **Sibionics:**
  - Juggluco — Jaap Korthals Altes, <https://github.com/j-kaltes/Juggluco>, GPL-3.0;
  - JugglucoNG — <https://github.com/ctqvva/JugglucoNG>, GPL-3.0;
  - the port to AAPS — Vladimir Yashin (JetFoxy), <https://github.com/JetFoxy/AndroidAPS-1>,
    branch `feature/sibionics-native-source`;
  - the move to 4.0.1, the pairing wizard and the plugin screen — russoturisto2026-create.
- **JugglucoNG calibration** — the algorithms of JugglucoNG, <https://github.com/ctqvva/JugglucoNG>,
  GPL-3.0; the AAPS plugin — russoturisto2026-create.

  In detail, with the list of changes: [plugins/source/sibionics/NOTICE](plugins/source/sibionics/NOTICE).
- **The custom main screen, the other changes and the build** — russoturisto2026-create.

## License

GNU AGPL-3.0, as AndroidAPS: [LICENSE.txt](LICENSE.txt). The parts taken from Juggluco and
JugglucoNG are under GPL-3.0 and go into the combined build on the terms of AGPL-3.0.

## Thanks

- **@JetFoxy, @Lisabeta, @AleksandrSmolkov** — for their help with the development.
- **@ivalkou** — for bringing the exchange protocol to a usable state.
