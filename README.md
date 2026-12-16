# Sports Lite TV

A sports-first Android TV and Fire TV fork of [NuvioPlusIPTV](https://github.com/homelessbrian/NuvioPlusIPTV), based on the upstream dev branch at `519d331f3`. The fork changes the TV navigation, update schedule, playback budgets and packaging. It includes no channels or subscriptions.

## Use

Open **Settings → Live TV → Setup → Playlists** and add an Xtream Codes login. Use a service you have permission to access. In Sports, pick teams and leagues, then open a fixture to see matching channels. Favourites are in the Live TV guide.

* The app checks each playlist on launch or return to the foreground after six hours. An unsuccessful import leaves the cached channels available. Use **Refresh** or **Retry** at the top of Sports to fetch channels and guide data manually.
* The guide checks for updates every 12 hours while the app is running. It keeps 24 hours of history and three days ahead. Automatic work may wait for fullscreen playback to finish.
* Live scores target one-minute updates while Sports or playback is active. Provider coverage, caching and network conditions affect the actual interval. The player tries other matching channels when a live game fails.
* The low-memory profile caps image cache at 12 MiB. Media3 targets a 32 MiB compressed buffer on 1 GB devices and 48 MiB on 2 GB devices. These are component budgets. Total memory includes the guide, player, UI and codec surfaces.
* Sports Lite uses the classic Sports and Live TV interfaces. The menu has Sports, Live TV and Settings. VPN, Multiview, recordings, general add-ons, movie and series browsing, reminders and scoring notifications are excluded. Some shared upstream source and compatibility types remain.

## Build

Use JDK 17, Android SDK platform 36 and build tools 35.0.0. Set `sdk.dir` in the ignored `local.properties` file or set `ANDROID_HOME`. Use the included Gradle wrapper.

```sh
./gradlew :app:assemblePlaystoreDebug --max-workers=2 -Pkotlin.compiler.execution.strategy=in-process
python3 scripts/verify_sports_lite.py
```

The upstream playstore flavour omits the plug-in runtime and self-updater. The APKs go to `app/build/outputs/apk/playstore/debug/`. Choose the matching ARM ABI or the universal APK. The debug ID is `tv.sportslite.player.debug`. The release ID is `tv.sportslite.player`. Both are separate from Nuvio.

For a signed release, run `./gradlew :app:assemblePlaystoreRelease`. Use a private PKCS12 keystore at `.sportslite-signing/release.p12` with alias `sportslite` and its password in `.sportslite-signing/password`, or set `NUVIO_RELEASE_STORE_FILE`, `NUVIO_RELEASE_KEY_ALIAS`, `NUVIO_RELEASE_KEY_PASSWORD` and `NUVIO_RELEASE_STORE_PASSWORD` outside Git. Keep an encrypted backup of the signing material. Future updates need the same key.

Account sign-in requires authorised `NUVIO_SUPABASE_URL` and `NUVIO_SUPABASE_ANON_KEY` values in `local.properties`. Without them this build starts locally. The upstream account and encrypted setup-sync code remain available in configured builds. Do not put private credentials or signing material into the repository. See [the upstream notes](docs/UPSTREAM-README.md) for attribution and project background. Upstream release workflows are archived under docs. The Sports Lite workflow produces debug artifacts only.

## Verification and maintenance

Run `./gradlew -p policy-tests test` with JDK 17 to test the refresh queue, scheduling and video buffer limits. This standalone suite uses the production Kotlin files directly. The broader upstream Android test suite still references removed VPN modules and has not been ported.

* Use a test account with multiple channels carrying the same event. Turn off one test stream mid-game and verify that the next matching channel plays. Check sports standings, team following and the remote's directional pad, OK and Back.
* Check a failed login, empty playlist, manual retry, offline restart and a large guide. Ensure an update cannot discard existing favourites or replace good data with an empty playlist.
* Compare cold start, total PSS from `adb shell dumpsys meminfo tv.sportslite.player.debug`, guide scrolling, 20 channel changes and a 30-minute stream on 1 GB and 2 GB hardware. Test matching upstream and fork builds with the same account and channel. Record device model, app version and results before making performance claims.
* For upstream fixes, fetch `upstream dev`, inspect individual commits and cherry-pick selected changes. Repeat the checks above before shipping.

With ADB connected and the app open, run `python3 scripts/sample_tv_memory.py > build/guide.csv` while browsing. For a 30-minute stream run `python3 scripts/sample_tv_memory.py --samples 360 > build/playback.csv`. Add `--package tv.sportslite.player` for release builds. The script samples proportional set size every five seconds and prints the median and highest observed reading. Short spikes can fall between samples.

Modified December 2026. See [GPLv3](LICENSE). Retain upstream notices and distribute the corresponding source with any distributed binaries as required by the licence.
