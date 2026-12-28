# Xonos: appunti per chi ci lavora

Xonos è un'app Android che fa girare un server Music Assistant (MA) sul telefono, un aggregatore di
servizi (Spotify, SoundCloud, Plex, Jellyfin, podcast, radio, i file del telefono), e porta la musica nel
lettore di Gearslip (alternativa ad Android Auto) e di myCar, anche in vista doppia con le mappe; si collega
anche a un MA di casa, come lettore privato. Non chiede un account Google né i servizi Google Play: va sui
telefoni senza Google (l'utente usa GrapheneOS). La musica esce dal telefono, quindi dall'auto via Bluetooth:
mai dalle casse di casa. Serve anche ad aggirare Spotify, che a Gearslip non mostra la libreria: Spotify si
aggiunge come servizio in MA. Dal 1° novembre 2026 la presentazione (README, About di GitHub, testi per
F-Droid) mette al centro il server sul telefono, i servizi in un'unica libreria e l'assenza di Google, detta per
chi non conosce Music Assistant: Spotify e tutta la musica su un telefono senza Google e senza un server esterno,
perché il server è il telefono stesso (Music Assistant spiegato in mezza frase: un server musicale libero). Scelta
dell'utente, che ha rinominato il repository di conseguenza.

L'utente (SirioNero) parla italiano e prova l'app sul telefono con Obtainium. Leggi tutto questo file
prima di cominciare: le cose scritte qui sono già state verificate, non vanno riscoperte.

## Regole

- Il repository si chiama `SirioNero/MusicAssistantServer-on_Android` dal 1° novembre 2026 (prima
  `Music-Assistant-on-Gearslip`: GitHub rimanda, anche git, le API e i download delle release, ma i link si scrivono col nome nuovo).
- Codice, commenti, commit e log in italiano, con frasi semplici come nel resto del codice. README in
  inglese, poi spagnolo, francese, tedesco, italiano e portoghese: stesse sezioni, con i nomi dei menu e
  dei tasti presi dalle stringhe dell'app in quella lingua; come si compila e la mappa del codice solo in
  inglese (le altre lingue ci rimandano). Un cambio al README va fatto in tutte e sei. L'interfaccia è
  in 9 lingue (vedi sotto), con l'inglese come predefinita.
- Si lavora su un ramo `claude/...`. In `main` si pubblica solo quando l'utente lo chiede (anche con
  "fai un aggiornamento"): ogni push in `main` che cambia l'app crea una release.
- All'utente si danno **sempre i link per rilasciare**, appena una versione è pronta e senza aspettare
  che li chieda: quello per unire il ramo in `main`
  (`https://github.com/SirioNero/MusicAssistantServer-on_Android/compare/main...<ramo>`, poi Create pull
  request e Merge: la release parte da sola), e dopo il link della release.
- Niente pull request se non richiesta.
- Niente copie offline o permanenti dei brani di Spotify, Tidal, YouTube Music e degli altri servizi
  in streaming: vorrebbe dire aggirare le loro protezioni (termini d'uso e diritto d'autore). L'offline
  si fa per podcast e librerie proprie (Jellyfin, Plex, Subsonic/Navidrome, Audiobookshelf, file).
  Un buffer temporaneo per la riproduzione in corso va bene; un archivio da ascoltare dopo no.
- Prima di dire che una cosa funziona, provala (vedi "Come si verifica"). Quello che non si è potuto
  provare (sul telefono, con Gearslip, con Spotify vero) va detto all'utente.
- Nel logcat niente dati personali (regola di myCar, dalla 0.1.55 anche qui): titoli, artisti, album, uri e id dei
  servizi, parole cercate, nomi (utenti, lettori, server, servizi), indirizzi, token, né i testi d'errore del server o
  della rete, che li possono contenere. Si passa da `data/Logged.kt` (`Logged.error/id/text/trace`); i dettagli solo
  nella build di prova (`Logged.details = BuildConfig.DEBUG`). Il registro di Music Assistant resta in
  musicassistant.log; nel logcat le righe del server passano da `server/ServerLines.kt`. La CI ("Server MA",
  `privacy()` in `tools/server/emulator.sh`) si ferma se nel logcat compaiono i nomi della musica di prova.

## Compilare e pubblicare

- In questa sandbox non c'è l'SDK Android (dl.google.com, cioè il Maven di Google, è bloccato): l'app
  si compila solo su GitHub Actions, workflow "Compila Xonos" (`.github/workflows/build.yml`), a ogni push.
- Lo stato dei workflow: gli strumenti GitHub (`actions_list`, `get_job_logs` a job finito) o
  `curl https://api.github.com/repos/SirioNero/MusicAssistantServer-on_Android/actions/runs?branch=...`
  (senza token: `gh` qui non è autenticato). Gli errori di compilazione finiscono anche in
  un'annotazione del check run. Non si può leggere l'elenco dei secret.
- Release: solo da `main`, solo se l'app è cambiata, solo con la chiave. File `Xonos.apk` e il pacchetto di
  Music Assistant per il telefono, `xonos-server-arm64-v8a.zip` con la sua firma `.sig` (vedi "Il server di
  Music Assistant sul telefono"; se non si costruisce la release non parte, così escono sempre insieme), tag
  `v<versionName>`. Obtainium vede un APK solo. La versione è scritta in `app/build.gradle.kts` e **va alzata
  a mano a ogni pubblicazione** che cambia l'app: `versionCode` +1 e `versionName` = `0.1.<versionCode>` (fino alla
  v0.1.36 il numero era quello del workflow; la prima scritta nel sorgente è la 37). Insieme si scrivono
  le note `fastlane/metadata/android/{en-US,it-IT}/changelogs/<versionCode>.txt` (massimo 500 caratteri),
  che diventano anche il testo della release. Se il tag c'è già il workflow si ferma con un errore.
- La chiave è nel secret `XONOS_KEYSTORE` (è quella di Plancia, alias `plancia`), la sua password nel
  secret `XONOS_KEYSTORE_PASSWORD`: senza, la compilazione si ferma. Repository e log dei workflow sono
  pubblici: le password non si scrivono nei file e non passano da `GITHUB_ENV` (nei log un secret
  diventa `***`, una variabile no). Senza chiave la release resta non firmata (come la vuole F-Droid);
  con `XONOS_DEBUG_SIGNING=true` (le misure) si firma con la chiave di debug.
- Licenza AGPL-3.0-or-later (`LICENSE`). Tutte le librerie sono Apache 2.0, compatibili; il carattere Manrope (dalla
  0.1.58, `res/font`, istanze statiche 600 e 800 fatte da `tools/font/make_font.py`) è OFL 1.1, testo in
  `app/src/main/assets/licenses/OFL-Manrope.txt`. F-Droid: testi,
  icona e schermate in `fastlane/metadata/android/` (inglese e italiano), ricetta da proporre a
  fdroiddata in `tools/fdroid/it.xonos.ma.yml` (toglie `tools/` prima di compilare: le prove usano un
  mirror di Maven Central che lo scanner di F-Droid non accetta), workflow "Come F-Droid" che compila
  senza chiave e passa ricetta e APK a `fdroid lint` e `fdroid scanner`. `dependenciesInfo` è spento
  (F-Droid rifiuta quel blocco). Build riproducibili: il workflow "Riproducibile" compila la release
  come F-Droid (la loro immagine `fdroidserver:buildserver-trixie`, OpenJDK 21, Gradle del wrapper,
  senza `tools/`) e la confronta byte per byte con l'APK della release tolta la firma: per la 0.1.38, la
  0.1.42, la 0.1.49, la 0.1.50, la 0.1.52, la 0.1.53, la 0.1.56 e la 0.1.57 identici; la 0.1.58 no (sotto). Così la ricetta ha `Binaries` e `AllowedAPKSigningKeys` (SHA-256 del certificato
  `18ef3fc3…2c836`): F-Droid pubblica l'APK con la nostra firma e si passa da GitHub/Obtainium a F-Droid
  senza disinstallare. Dalla 0.1.59 "Riproducibile" parte da solo dopo "Compila Xonos" in main, solo se quel giro ha
  fatto la release (il tag è sul suo commit); va guardato: una versione non identica F-Droid non la pubblica. La
  0.1.58 non è identica: il dex sì, il profilo ART (`assets/dexopt/baseline.prof`) ha nella release una regola in più,
  il costruttore `<init>(I)V` di `kotlin/LazyKt__LazyJVMKt` che R8 crea fondendo classi. Sette build rifatte da capo
  (come F-Droid due volte, come la release con JDK 17 e 21 senza cache, tre volte con la cache di Gradle) danno tutte il
  profilo senza quella regola: un caso della sola build della release (forse una corsa nel profilo riscritto da R8),
  non il JDK. Se torna, si vede subito. Se è diverso il profilo, il log di Riproducibile dice se cambia il contenuto o
  solo la compressione, lo mette in base64, elenca i profili intermedi e rifà la build per vedere se cambia fra due
  build di fila (`.github/scripts/profilo.py`). Il modello delle richieste di fdroiddata vuole in `commit` l'hash completo e
  chiede di decidere le build riproducibili prima dell'inclusione (dopo non si può). `apksigcopier`
  di Debian non verifica gli APK firmati solo v2 (cerca `META-INF/MANIFEST.MF`).
- La richiesta a fdroiddata (verificato il 26 ottobre 2026): l'Inclusion Policy vuole tre mesi di
  sviluppo attivo, salvo utenti dimostrati o altre app dello stesso autore già su F-Droid (di SirioNero
  non ce ne sono), e i manutentori chiudono in poche ore le richieste più giovani. Il repository è nato
  il 24 ottobre 2026: non prima del 24 gennaio 2027. Il modello (`Default.md`) chiede anche cosa ha
  l'app in più di quelle simili, e chiudono anche per questo: su F-Droid ci sono già MassDroid
  (`net.asksakis.massdroidv2`, anche Android Auto e Sendspin) ed Ensemble (`com.collotsspot.ensemble`).
  Contro il codice scritto con l'IA non c'è una regola (una proposta aperta, fdroid/admin#699,
  incoraggia a dirlo). Se GitLab chiede telefono o carta per la CI non si danno: si lascia una nota
  nella richiesta. Un connettore GitLab non c'è: o a mano, o un token GitLab nelle impostazioni
  dell'ambiente.
- Strumenti: AGP 8.11.1, Kotlin 2.2.0, Gradle 8.14.3, compileSdk 36, targetSdk 34, minSdk 26,
  Media3 1.11.1, OkHttp 4.12.0, coroutines 1.10.2, Compose 1.9.4, Material 3 1.4.0, activity-compose
  1.10.1, Coil 3.3.0 (con coil-svg per le icone dei servizi), profileinstaller 1.4.1. Pacchetto `it.xonos.ma`.
- NDK fissato (`ndkVersion` 27.3.13750724, cioè r27d) dalla 0.1.49: compila proot (`app/native/proot.sh`, task
  `buildProot`) per arm64-v8a e x86_64, dentro l'APK come `libproot.so` e `libproot-loader.so`; le librerie si
  estraggono all'installazione (`useLegacyPackaging`). Sorgenti scaricati da versioni fissate con lo SHA-256 (quelli
  di Termux): termux/proot 5.1.107.101 e talloc 2.5.0 di Samba, compilato da solo con `talloc-replace.h` al posto
  di waf; percorsi tolti, niente build-id, pagine da 16 KB. Nella ricetta di F-Droid le build nuove vogliono
  `ndk: r27d` e `sudo: [apt-get update, apt-get install -y make gawk binutils]` (l'immagine `buildserver-trixie` non
  ha make né binutils, e il suo awk è mawk, senza lo `strtonum` che usa `loader/loader-info.awk` di proot);
  "Riproducibile" fa le stesse due cose. Il GNUmakefile di proot chiama `readelf` del sistema (non quello dell'NDK)
  per l'offset di `pokedata_workaround` (solo arm64, usato se PTRACE_POKEDATA non va): senza readelf non dà errore,
  l'offset diventa 0, `libproot.so` arm64 è sbagliato e l'APK non è identico (Riproducibile, 1° novembre 2026).
  Nella 0.1.49 della release è giusto (1016, controllato dal caricatore), e con binutils Riproducibile la dà
  identica. Dalla 0.1.50 `proot.sh` mette
  nel GNUmakefile il `llvm-readelf` dell'NDK e al posto dello script di proot `app/native/loader-info.awk` (stesso
  file generato, con ogni awk; si ferma se mancano i simboli), controlla l'offset e scrive le impronte SHA-256 delle
  quattro librerie nel log: in CI uguali a quelle della 0.1.49, e Riproducibile dà la 0.1.50 identica. gawk e binutils allora non dovrebbero più servire
  (da provare con Riproducibile prima di toglierli dalla ricetta). In locale (sandbox) non si compila né si esegue:
  solo in CI.
- R8 è acceso nella release (`isMinifyEnabled` e `isShrinkResources`, regole in `app/proguard-rules.pro`,
  `-dontobfuscate` così gli errori restano leggibili). L'APK ridotto si prova sull'emulatore con le misure
  (sotto): parte, si collega, suona Opus, nessun arresto.
- Baseline Profile: il modulo `baselineprofile/` (Macrobenchmark 1.4.1, UiAutomator) lo genera
  sull'emulatore; il profilo sta in `app/src/main/generated/baselineProfiles/baseline-prof.txt` e va
  rigenerato (commit con `[profilo]`) quando cambiano molto avvio, Home, Libreria o lettore.
- Compose e Material 3 hanno le versioni di Compose Multiplatform 1.9.3 / material3 1.9.0 (lo dicono i
  file `.module` di CMP su Maven Central): così `tools/screens` disegna le stesse composable. Coil 3.3.0
  è l'ultimo compilato con Kotlin 2.2 (il 3.4 vuole la stdlib 2.3).

## Come è fatta

| File | Cosa fa |
|---|---|
| `data/MaClient.kt` | WebSocket `/ws` di MA: accesso con token, comandi con risultati a pezzi, eventi. Ogni errore è un `MaException` con un `Problem` |
| `data/MaRepository.kt` | Prova l'indirizzo di casa poi quello remoto, si ricollega, smista gli eventi; dice se Music Assistant carica ancora i servizi (`starting`) |
| `data/Library.kt` | I comandi di libreria e coda. Elenchi interi a pagine di 500; ricerca divisa per tipo |
| `data/Model.kt` | `MaItem`, `QueueItem`, `QueueState`, `Connection`, `Problem` |
| `data/Settings.kt` | Preferenze: indirizzi, token, nome e id del lettore, volume, lingua |
| `sendspin/SendspinClient.kt` | Il telefono come lettore Sendspin (protocollo audio di MA), sincronia dell'orologio |
| `sendspin/AudioEngine.kt` | Suona i pacchetti al momento giusto; piccole correzioni un campione alla volta |
| `sendspin/AndroidAudio.kt` | AudioTrack e decoder Opus/FLAC di MediaCodec (OpusHead ricostruito, pre-skip 0) |
| `playback/PlaybackService.kt` | MediaLibraryService di Media3 che Gearslip apre: sessione, focus audio, notifica, rete |
| `playback/MaPlayer.kt` | SimpleBasePlayer che rispecchia la coda di MA |
| `playback/Menu.kt` | Il menu e la ricerca, senza Media3 (si prova sulla JVM). Gli id dicono cosa fare: vedi il commento in testa |
| `playback/BrowseTree.kt`, `ResourceLabels.kt` | Il menu come MediaItem; le sue scritte dalle risorse |
| `playback/Artwork.kt` | Copertine servite a Gearslip, alla notifica e al lettore come `content://` firmati; i file li tiene `data/ArtCache.kt` (una copertina chiesta da più parti insieme si scarica una volta sola) |
| `data/SkipSender.kt` | Avanti, indietro e "salta a" mandati a MA uno alla volta, sempre verso l'ultimo brano chiesto; raccolti solo con i servizi a un flusso (`QueueItem.singleStream`): 400 ms, 250 col server sul telefono (dalla 0.1.53) |
| `playback/SkipPlan.kt` | Avanti e indietro: play_index sul brano noto (next/previous di MA aspettano 1 s), next/previous solo per ripeti, fine della coda e simili; il ritorno a capo della finestra con ripeti tutto; durante un salto in viaggio dal brano mostrato. Senza Media3 (`SkipCheckKt`) |
| `data/SkipTrace.kt` | L'orologio di un salto per il registro: si azzera al tocco, le righe "Salto:", "Sendspin:" e "Uscita audio" dicono i ms dal tocco |
| `data/PlaylistRemover.kt` | Toglie brani da una playlist: i tocchi vicini in un giro, il giro dopo solo quando il primo è applicato |
| `data/SoloistUnlock.kt` | Spotify (Soloist) "già occupato" da un ascolto appeso: se nessun altro lettore lo suona, ricarica il servizio e riprova il comando (play, play_media, salti, ripresa dopo un calo di rete) |
| `data/Lyrics.kt` | Il testo di un brano: lettore LRC (più tempi per riga, offset, tag, parole a tempo) e testo semplice |
| `data/Cache.kt` | `ScreenCache`: le ultime schermate (Home, prime pagine della Libreria) su disco, mostrate subito all'apertura |
| `data/Account.kt` | Accesso con nome utente e password (auth/login, poi un token suo con auth/token/create), primo account (POST /setup) |
| `data/Services.kt` | I servizi (provider) di MA: elenco, tipi, icone, opzioni, pulsanti, flussi a passi; i campi come `ConfigField` |
| `data/Devices.kt` | I lettori di MA su cui suonare ("Suona su"), il passaggio della coda, i comandi a una coda |
| `data/AccountProvider.kt` | L'account (indirizzi, token, nome utente) per myCar, che ha Xonos dentro di sé: `content://it.xonos.ma.account`, metodo `account`; risponde solo a `io.github.sirionero.mycar` (e `.dev`) firmati col certificato di myCar (SHA-256 `e477a479…cccc31`), a nessun altro |
| `data/MyCarBridge.kt` | Il ponte per myCar lasciata fuori da Tailscale (dalla 0.1.40): myCar si lega al servizio (azione `io.github.sirionero.mycar.BRIDGE`) e gli chiede una connessione verso Music Assistant; Xonos la apre e le passa l'altro capo di un socket locale. Solo a myCar firmata col suo certificato (la build di prova anche a myCar `.dev`), solo verso gli indirizzi scritti qui. Risposte: OK 1, NOT_MYCAR 2, NOT_OURS 3, NO_ANSWER 4, OTHER 0 |
| `phone/MainActivity.kt` | L'app sul telefono: Compose, lingua, MediaController verso il servizio finché è in vista |
| `playback/MyGlass.kt`, `playback/Searches.kt`, `playback/QuickSearches.kt`, `playback/Silences.kt` | Chi è myGlass, che cerca da fuori ma non è un'auto; i risultati delle ricerche da fuori finché non vengono ritirati, mai più di quattro; le risposte a myGlass, che non aspetta: subito quello che c'è, il resto pronto per la domanda dopo finché vive il servizio; quando nessuno ci riesce, il silenzio e la chiusura dopo (`MyGlassCheckKt`) |
| `phone/model/ServerKeeper.kt` | Quando il server sul telefono serve (schermo, musica, auto, myCar, account, una domanda di myGlass): lo avvia e lo ferma dopo un'attesa (dalla 0.1.55, `KeeperCheckKt`) |
| `data/Logged.kt` | Cosa può finire nel logcat: tipi d'errore e forme degli id, mai titoli, nomi, indirizzi (`LoggedCheckKt`) |
| `server/ServerLines.kt` | Le righe del server verso il logcat: solo `XONOS_LOG`, stati e uscita grezza, mai i record di Music Assistant (`ServerLinesCheckKt`) |
| `phone/ControllerLink.kt` | `PlayerLink` dal MediaController: lo stesso `MaPlayer` che vede Gearslip |
| `phone/model/` | `PhoneModel` (schede con pile di pagine, caricamenti, ricerca, suona/dopo/in coda, preferiti, testi, impostazioni, "Suona su"), `Pages.kt`, `Player.kt` (`NowPlaying`, `PlayerLink`), `ConnectionCheck.kt`, `Discovery.kt` (server trovati con mDNS), `ServicesModel.kt` e `ServicePages.kt` (i servizi), `RemoteLink.kt` (un lettore di MA comandato dallo schermo). Senza Android: si prova sulla JVM |
| `phone/NsdFinder.kt` | Cerca Music Assistant nella rete con NsdManager (`_mass._tcp`) |
| `phone/ui/` | Le schermate in Compose/Material 3. Tutto comune tranne `Platform.kt` (indietro, pixel della copertina, "schermata piena" per le misure, id per UiAutomator). `ServicesScreens.kt` disegna i moduli di MA dai campi; `Markdown.kt` i loro testi; `DevicesSheet.kt` "Suona su"; `PlaylistSheet.kt` "Aggiungi a una playlist" |
| `baselineprofile/` | Le prove sull'emulatore: avvio, scorrimento di Home e Libreria, lettore, playlist lunga; genera il Baseline Profile |
| `phone/model/HomeRows.kt` | Le righe di `music/recommendations` messe nelle sezioni della Home (Riprendi, scelte recenti, Per te, Riscopri, Dalla tua libreria, Altro), riconosciute dal servizio e dall'item_id; lo stesso ordine nel menu dell'auto (`forCar`) |
| `data/LastListen.kt`, `phone/model/ResumePlan.kt` | Riprendi: la copia sul telefono dell'ultimo ascolto (`last-listen.json`) e la decisione fra play della coda, play_index, coda da rifare, primo brano (`ResumeCheckKt`) |
| `data/taste/Journal.kt`, `playback/Listening.kt` | La cronologia degli ascolti (un file JSONL al mese per server in `noBackupFilesDir/per-te/`, un anno) e i viaggi in auto; `Listening` la scrive dallo stato del lettore (`JournalCheckKt`, `ListeningCheckKt`) |
| `phone/ui/ArtPalette.kt`, `Motion.kt`, `Space.kt`, `HomeCards.kt` | Colori dalla copertina (OKLCH, contrasti controllati da `PaletteCheckKt`), movimenti, spazi, le schede della Home |
| `Language.kt`, `Texts.kt` | Le lingue (senza Android); `wrap()` e `describe()`, che racconta un `Problem` nella lingua scelta |

## Music Assistant: cose verificate (2.10.8 e 2.11.0b7)

- API: `/ws`, primo messaggio `server_info`, poi `auth` con il token. Codici d'errore: 12 comando
  sconosciuto (MA più vecchio della 2.7), 20/21/23 token, 22 permessi.
- `music/<tipo>/library_items`: `limit` (500 di base), `offset`, `order_by`; risultati "summary" che
  includono `provider_mappings`. `music/search`: `limit` per tipo (25 di base), cerca in libreria e in
  tutti i servizi, un servizio lento (oltre 8 s) resta fuori da quella risposta.
- Per un artista della libreria `artist_albums`/`artist_tracks` danno solo ciò che è in libreria:
  per la discografia intera si chiede a ogni `provider_mapping` (lo fa `Library.everywhere`).
  `album_tracks` dà già i brani di tutti i servizi. `top_tracks` c'è dalla 2.10.
- Generi (2.10+): `music/genres/library_items` con `hide_empty=true` e `content_type="music"`.
- Episodi dei podcast: `provider_mappings[].url` è l'indirizzo diretto del file dell'episodio.
- Immagini: `/imageproxy/<proxy_id>?size=256&fmt=jpg` (o 512), senza token. Le misure accettate sono
  solo 0, 80, 160, 256, 512 e 1024 (0 = originale): con le altre MA risponde 400.
- `order_by` di `library_items`: `sort_name`, `sort_name_desc`, `timestamp_added_desc`,
  `last_played_desc`, `play_count_desc`, `year`. `search` filtra per nome.
- Testi: `metadata/get_track_lyrics` (c'è dalla 2.7.5) vuole l'oggetto brano intero (quello di
  `music/item_by_uri`) e risponde `[testo semplice, testo LRC]`. Il filesystem legge il tag LYRICS
  (anche in formato LRC: allora finisce nel primo campo) e un file `.lrc` accanto al brano. Se il brano
  non ha testo MA lo cerca nei servizi di metadati (LRCLIB ecc.): senza rete può metterci decine di secondi.
- `play_media` con `start_item` (2.10.8): toglie dalla coda i brani prima di quello scelto (se il
  casuale è spento). `shuffle` in `play_media` c'è solo dalla 2.10, e le versioni vecchie ignorano gli
  argomenti che non conoscono: per mescolare si accende prima `player_queues/shuffle`. Dalla 2.10 un
  album suona in ordine anche con il casuale acceso, se non si passa `shuffle`.
- `music/recommendations` (2.10.8): 17 righe (cartelle) senza contenuto; il contenuto con
  `music/recommendations/items`. La riga `recently_played` ripete gli ascolti recenti.
- Gli indirizzi HTTP dei brani in coda (`/single/<session>/...`, porta 8097) sono protetti da un
  codice di sessione interno che l'API non dà; `music/tracks/preview` è solo un assaggio di 30 s.
- Accesso: `auth/login` (username, password, device_name) apre una sessione; con quella
  `auth/token/create` dà un token a lunga durata, poi `auth/logout`. Agli ospiti niente token: resta
  la sessione. Senza utenti MA risponde 200 a `GET /setup` e all'API `setup_required` (codice 503); il
  primo account si crea con `POST /setup`. Password di almeno 8 caratteri. Ruoli: admin, user, guest.
- `auth` accetta `locale` (e c'è `translations/set_locale`): MA traduce da sé etichette dei moduli,
  errori e titoli (pt_PT è molto più completa di pt_BR; l'italiano ha poche voci, il resto resta inglese).
- MA si annuncia con mDNS `_mass._tcp`; nei TXT le informazioni di `server_info` (internal_url, base_url,
  external_url, server_version...).
- Servizi (solo admin): `config/providers` (dalla 2.10 `last_error` è un oggetto con `message`),
  `providers/manifests`, `providers/icon` (data URI, di solito SVG), `config/providers/get` + `get_entries`
  (l'ordine dei campi), `save` (solo i valori cambiati; una password salvata torna come
  `this_value_is_encrypted`), `remove`, `invoke_action`. Dalla 2.10 (schema 63) si aggiunge con
  `config/providers/setup` e i flussi (`config/flows/submit|get|abort`, `config/providers/reconfigure`):
  passi form/external/progress/finish/abort, anche con l'evento `setup_flow_updated`. L'accesso nel
  browser torna a `{base_url}/setup_flow/callback/<flow>`. I flussi restano vivi 15 minuti anche se la
  connessione cade. Nei moduli dei flussi non ci sono pulsanti; i segreti non tornano mai.
- Bug di MA: dopo `save` il servizio si ricarica un secondo più tardi (`call_later(1, ...)`); un
  `remove` in quel momento lascia in settings.json una voce senza `domain` e da lì `config/providers`
  risponde `'domain'` per sempre. `Services.remove` aspetta 3 s dal salvataggio e la fine del
  caricamento. Nel Docker di prova la voce rotta si toglie a mano da `data/settings.json` (MA fermo).
- Playlist: `music/playlists/create_playlist` (`name`; senza servizio la crea "builtin", cioè di MA, che
  accetta brani di tutti i servizi; di base solo brani). `add_playlist_tracks` (`db_playlist_id`, `uris`)
  apre album e playlist nei loro brani, salta i doppioni e per la playlist di un servizio cerca lì lo
  stesso brano; `remove_playlist_tracks` (`db_playlist_id`, `positions_to_remove`) vuole le posizioni
  da 1, il campo `position` dei brani di `playlist_tracks`. Dalla 2.10 aggiunta e rimozione girano in
  disparte (MA risponde prima di farle) e lo stato dei lavori (`tasks/get`) è solo per gli admin.
  `playlist_tracks` passa da una cache che dopo una modifica può restare vecchia per più di 15 s:
  `force_refresh: true` la salta. Nelle playlist di MA i brani hanno l'uri del loro servizio, non quello
  della libreria. `is_editable` è nei risultati di `library_items`. Per cancellare una playlist:
  `music/library/remove_item` (`media_type`, `library_item_id`); `music/playlists/remove` vuole `item_id`.
- Coda: `player_queues/delete_item` (`item_id_or_index`), `move_item` (`queue_item_id`, `pos_shift`;
  0 = in testa ai prossimi), `move_item_end`. Il brano in corso e quelli fino a `index_in_buffer` (già
  mandati al lettore) non si toccano: `delete_item` lo ignora in silenzio, `move_item` dà errore.
- Lettori: `players/all` dà anche `private` (i lettori delle app, come il telefono: non si offrono) e
  `hide_in_ui`; i lettori di tipo `protocol` non compaiono. Una cassa Sendspin che non è un'app diventa
  un Universal Player (`up...`) circa 15 s dopo. `player_queues/transfer` sposta coda, punto e casuale,
  svuota e ferma la coda di prima, e riparte se quella suonava.

### Sendspin (come arriva l'audio)

- Si usa la modalità non cifrata ("legacy") attraverso `/sendspin` sulla porta di MA: primo messaggio
  `{"type":"auth","token":...,"client_id":...}`, poi `client/hello`. L'API va collegata prima di
  Sendspin. `product_name` "Mobile Application" rende il lettore privato (id = client_id);
  `unpaired_access.enabled=false`, altrimenti alla riconnessione il server lo rifiuta.
- Ai client legacy l'intestazione dei pacchetti audio è di 9 byte (tipo + tempo), senza il
  `send_ahead` della specifica nuova: con 13 byte Opus diventa rumore.
- Il server tiene al massimo 30 s di audio in anticipo per lettore (`max_duration_us` in aiosendspin,
  fisso). Più di così si può avere solo cambiando Music Assistant/aiosendspin.
- Il primo suono arriva circa `required_lead_time_ms` − 150 ms dopo l'inizio del flusso (misurato:
  800 → 0,65 s, 1500 → 1,3 s, 300 → subito). Xonos chiede 300 ms in Wi-Fi e 600 in rete mobile: il
  margine si paga a ogni play e a ogni salto, le gallerie le copre l'anticipo che il server manda dopo.
- L'uscita del telefono ci mette di più ad aprirsi (sull'emulatore l'avvio era in ritardo di 1042, 652,
  169 ms; con il Bluetooth si aggiunge il suo ritardo). Fino alla 0.1.37 l'audio in ritardo all'avvio si
  saltava (l'inizio del brano tagliato): ora si suona tutto un po' dopo e si recupera piano (0,4%), e la
  posizione mostrata è quella del server meno `AudioEngine.lateMs`. L'AudioTrack di suo parte solo con il
  buffer pieno: da Android 12 Xonos gli fa bastare 40 ms (`setStartThresholdInFrames`) e mentre aspetta
  i suoi tempi tiene in coda solo 50 ms di silenzio (`StartCheckKt` lo simula).
- Il decoder Opus di MediaCodec con gli ingressi pieni aspetta che gli si prendano le uscite: prima si
  prendono quelle, poi si riprova (fino alla 0.1.37 il pacchetto si buttava: un buco di 20 ms, 18–26
  volte per giro di misure). Con la correzione, sull'emulatore: nessun pacchetto buttato, avvii a 195,
  −213 e −8 ms dal momento giusto, poi scarto medio 0 ms.

### Avvio e limiti dei servizi (misurati con `LatencyCheckKt`)

- Prima di far partire un brano MA aspetta audio nel suo buffer: 2 s di solito, 5 con la
  normalizzazione dinamica, 8 con la dissolvenza incrociata; per le sorgenti "realtime" (Spotify
  Soloist) 1 s, 2 con la normalizzazione dinamica, 5 all'inizio di un brano sotto il minuto. Con una
  sorgente che arriva alla velocità della musica (`/slow/<n>.flac` del finto server) il play aspetta
  6–7 s e ogni avanti 3–4 s; con un file locale il play 0,1 s, ma ogni avanti costa sempre ~1 s.
- `max_concurrent_streams` per servizio: Spotify con librespot 3, con Soloist 1, Tidal 1, YouTube Music
  3, gli altri servizi in streaming 5, file e server propri senza limite. Con 1 non c'è il precarico del
  brano dopo, e una raffica di salti finiva in "has reached its limit of 1 simultaneous streams":
  con quei servizi Xonos raccoglie avanti/indietro premuti in fretta in un salto solo (`SkipSender`).
  Due comandi insieme MA li esegue in parallelo e vince l'ultimo a finire: i salti vanno uno alla volta.
- Spotify in MA ha due motori: librespot (parte prima, 3 flussi, ma va solo con gli account creati
  prima di dicembre 2024) e Soloist (quello ufficiale: tutti gli account Premium, un flusso, audio alla
  velocità della musica). Si sceglie riconfigurando il servizio.
- Soloist occupato (verificato nel codice di MA 2.10.8 e nel registro dell'utente, 30 ottobre 2026, su umbrel):
  un'esecuzione sola per volta (`SoloistBackend._acquire_run`); se ne è in corso una per un altro brano, ogni
  play riceve `soloist_session_busy` ("… is already playing something else. Spotify Soloist plays one thing at a
  time, so stop the other player first"), con `translation_args` il nome del servizio. Un flusso che nessuno
  ritira (il telefono scollegato a metà brano) tiene l'esecuzione finché il servizio non si ricarica. Attraverso
  `/ws` gli errori di MA 2.10 arrivano già tradotti nella lingua della connessione e senza `translation_key` e
  `translation_args` (`ErrorResultMessage.__post_serialize__` li toglie: il traduttore è sempre legato in
  `websocket_client`), quindi `MaException.key`/`args` restano vuoti e `SoloistUnlock.busy` riconosce il testo in
  ogni lingua in cui MA lo traduce (de, es, nl, ru_RU, sr_Latn; le altre restano in inglese) e in quella italiana di
  `server/ma/ma-strings.json` (da tenere uguali; `SoloistCheckKt` usa i testi veri). `SoloistUnlock`: se nessun
  altro lettore suona Spotify (`player_queues/all`: `state` playing, `available`, brano con fonte spotify)
  ricarica il servizio (`config/providers/reload`, solo admin) e riprova una volta; più errori entro 15 s, una
  ricarica sola. `SoloistCheckKt` lo prova col servizio dei file al posto di Spotify (errore finto). In
  `config/providers` il `name` dei servizi è spesso null: si ricaricano tutti quelli del dominio.

## Gearslip: cosa conta

- Elenca le app con `MediaBrowserService` e il descrittore `automotive_app_desc` (`<uses name="media"/>`).
- Sfoglia con il MediaBrowser del sistema, senza pagine: vuole l'elenco intero. Cerca con
  MediaBrowserCompat, i cui risultati passano in un solo messaggio Binder (circa 1 MB): tenerli corti.
- Non è un'app di sistema: Media3 gli darebbe solo la lettura, serve `onConnectAsync` con tutti i comandi.
- Le copertine `http://` non le carica (targetSdk 37): passano da `content://`.
- La vista doppia compare solo con un brano attivo. I testi li cerca Gearslip da sé.

## myCar

- myCar (`SirioNero/MyCar`, il fork di Gearslip) ha Xonos dentro di sé dalla 0.5.11: lo stesso motore
  (`data/`, `sendspin/`, `playback/`) copiato nel suo pacchetto `xonos`, senza le schermate del telefono,
  con il PCM che va dritto nel canale musicale di Android Auto quando l'audio passa da myCar. L'app Xonos
  resta per Gearslip e per chi la preferisce. Le correzioni al motore qui vanno portate anche là.
- Dalla 0.1.39 Xonos passa a myCar il suo account (`AccountProvider`), così in myCar non si riscrive niente.
- Dalla 0.1.40 Xonos fa da ponte a myCar (`MyCarBridge`): per collegarsi all'auto senza fili myCar va lasciata
  fuori da Tailscale, e allora le sue connessioni verso un Music Assistant sulla tailnet (API, Sendspin, copertine)
  le apre Xonos, che resta dentro Tailscale. Il legame di myCar tiene Xonos sveglio e con la rete per il viaggio.
  Verificato in CI dal lato di myCar (Car preview con `xonos_ref`, Release check `tailscale-out`): con
  Tailscale vero e myCar esclusa, myCar si collega a Music Assistant attraverso Xonos; nell'anteprima
  suona un album con Sendspin dal ponte.

## Il server di Music Assistant sul telefono (`server/`, ramo `claude/server-ma`)

Per chi non ha un Music Assistant. L'app è una sola (`Xonos.apk`, la stessa per F-Droid): nelle impostazioni
(e nel benvenuto) la scheda "Music Assistant su questo telefono" ha il tasto "Fai diventare Xonos il tuo server
Music Assistant"; dopo una domanda con quanto pesa (circa 70 MB) e un sì, Xonos scarica il pacchetto che porta
Music Assistant sul telefono, lo controlla e lo avvia. L'utente l'ha scelto al posto di due APK (Xonos e
Xonos-server, 72 MB solo arm64, che c'erano prima nel ramo). Verificato sull'emulatore (workflow "Server MA",
0.1.42, risultati in `refs/xonos/server/<ramo>`): Xonos scarica il pacchetto (72 MB per x86_64) dal server HTTP
del runner, controlla la firma, lo estrae e avvia Python con `linker64` (download ed estrazione circa 20 s, poi
Music Assistant risponde in circa 10 s); crea il primo account, legge una cartella con ffprobe, un lettore
Sendspin riceve PCM 16 bit/48 kHz 0,5 s dopo play; ffmpeg (sempre con `linker64`) apre https; la build di prova
di Xonos suona dal server sul telefono; la release ridotta con R8, da capo come una persona (il tasto, "Scarica",
"Consenti" per la musica), si collega da sola e il suo lettore suona 15 s dalla cartella Music del telefono.

- **Il pacchetto** (`server/package/make_payload.py`, a partire dall'AAR del modulo `:server`): uno zip per ABI,
  sempre uguale a parità di contenuto. Dentro: `bin/` (`python3`, compilato con l'NDK da `python3.c` che chiama
  `Py_BytesMain`; `ffmpeg`, `ffprobe`, `librespot`), `lib/` (`libpython3.13.so` e le altre librerie, la libreria
  standard in `python313.zip`, i moduli nativi in `python3.13/lib-dynload`, `cacert.pem`), `app/` (Music
  Assistant preparato e `xonos_server.py`), `site-packages/` (i pacchetti di Chaquopy), `payload.json` (versione,
  ABI, Python). La versione è `xonosServerPackage` in `gradle.properties` (es. `2.10.8-1`): si alza quando cambia
  il server (Music Assistant, pacchetti, `xonos_server.py`, `make_payload.py`). L'app la confronta con quella
  scaricata: se è cambiata la scheda dice di aggiornarlo, con la stessa domanda.
- **Da dove e con quale firma**: dalla release di GitHub della stessa versione di Xonos
  (`releases/download/v<versionName>/xonos-server-<abi>.zip` e `.sig`, `BuildConfig.SERVER_PACKAGE_URL`). Il
  workflow di release lo costruisce per arm64-v8a e lo firma con la chiave delle app (`keytool -importkeystore`,
  `openssl dgst -sha256 -sign`); Xonos lo usa solo se la firma corrisponde alla chiave del certificato che ha
  firmato Xonos stesso (`ServerPackage.signedLikeXonos`, SHA256withRSA o con ECDSA; la chiave vera è RSA 2048):
  nessun altro può metterne uno al suo posto. Il peso si chiede con un HEAD. Prima di scaricare si guarda lo
  spazio (4 volte lo zip); lo zip si estrae in `noBackupFilesDir/music-assistant-server/<versione>.new`
  (niente voci fuori dalla cartella, i file di `bin/` eseguibili), si controlla `payload.json`, poi si rinomina
  e le versioni vecchie si tolgono: mai niente a metà. Le prove mettono un altro indirizzo nel file
  `files/server-package-url` dell'app (vale solo per un pacchetto firmato come l'app).
- **F-Droid**: scaricare codice eseguibile è permesso solo se la persona lo chiede esplicitamente e le si dice
  che F-Droid non lo controlla: lo dice la domanda prima del download. Con la build riproducibile F-Droid
  pubblica l'APK con la nostra firma, quindi la firma del pacchetto torna anche lì. La ricetta e i workflow
  che la imitano tolgono ancora `server/`: il modulo serve solo a costruire il pacchetto.
- **Processo a sé** (`PhoneServer`): `python3 -m xonos_server --data <files/music-assistant> --cache
  <cache/music-assistant>`, figlio di Xonos (vive quanto il processo dell'app). Da Android 10 un'app con target
  29 o più non può avviare i file che ha scaricato (W^X), ma può caricarli come librerie: i programmi si avviano
  col linker di sistema, `/system/bin/linker64 <programma> argomenti` (come Termux). Anche ffmpeg, ffprobe e
  librespot, quando li lancia Music Assistant: `xonos_server.py` sostituisce `subprocess.Popen` (lo usa anche
  asyncio) e per i programmi di `XONOS_BIN` mette davanti `XONOS_LINKER`. Ambiente: `PYTHONHOME`, `PYTHONPATH`
  (`app` e `site-packages`), `LD_LIBRARY_PATH`, `PATH`, `SSL_CERT_FILE`, `HOME`, `TMPDIR`. Lo stato arriva con
  righe `XONOS_STATE starting|running|stopped|failed <perché>` sull'uscita; il resto va nel logcat col tag
  `XonosServer`. Si ferma con SIGTERM (Music Assistant chiude database e servizi), dopo 15 s SIGKILL; l'avvio si
  aspetta al massimo 180 s. I dati di Music Assistant (account, servizi, libreria) restano in `files/` quando
  il pacchetto cambia; "Togli dal telefono" toglie pacchetto e dati.
- **Python 3.13 di Chaquopy 17.2.0** (MIT), modulo Gradle `:server`: serve solo a costruire il pacchetto
  (Python per Android e i pacchetti compilati per Android); il ponte Java di Chaquopy non si usa più. Non il
  3.14 che Music Assistant dichiara: per Android Chaquopy compila Pillow (11.0.0), cryptography (42.0.8), cffi
  (1.17.1), numpy (1.26.2) solo fino al 3.13 (il suo indice, `chaquo.com/pypi-13.1`, dalla sandbox dà 403).
  Del 3.14 MA usa due cose: `except A, B:` senza parentesi e le annotazioni lette tardi; `server/ma/prepare.py`
  le riscrive (parentesi, `from __future__ import annotations`) e controlla che ogni file si compili col 3.13.
- `prepare.py` prende MA 2.10.8 dal tag su GitHub, tiene il nucleo e i servizi della lista `PROVIDERS` e
  applica modifiche controllate (il testo deve esserci una volta sola, sennò si ferma): niente
  installazioni di pacchetti, DNS di Android al posto di c-ares, API (8095) e flussi (8097) solo su
  127.0.0.1, niente mDNS né UPnP, Zeroconf legato a 127.0.0.1, Sendspin in PCM 16 bit (sotto).
- **Sendspin senza PyAV**: MA prepara l'audio in float e aiosendspin lo converte con PyAV, che per Android
  non c'è. La sessione si prepara già in PCM 16 bit 48 kHz (lo fa ffmpeg) e aiosendspin la passa così com'è;
  `av` è un modulo vuoto che si lascia importare (Opus e FLAC risultano non disponibili e il server li
  scarta da solo: Xonos non deve cambiare i formati che annuncia). numpy serve solo agli import del
  visualizzatore di aiosendspin.
- Al posto di pacchetti senza versione Android: `orjson`, `aiodns` (moduli in Python, `server/wheels`),
  `zeroconf` in Python puro dal sorgente, `modern_colorthief` (Pillow), `music_assistant_frontend` (una
  pagina sola). `server/ma/wheels.py` ne fa wheel identiche byte per byte; pip le trova con `--find-links`.
  `requirements.txt`: tutte le versioni fissate. Chaquopy installa solo wheel (`--only-binary`).
- **ffmpeg 7.1.5** (+ mbedTLS 3.6.5 per https) compilato dall'NDK in `server/ffmpeg/build.sh`, librerie
  condivise e i programmi chiamati `libffmpeg.so`/`libffprobe.so` (i nomi di quando stavano nell'APK: il
  pacchetto li rimette in `bin/ffmpeg` e `bin/ffprobe`). MA senza ffmpeg 7 non parte. In CI ffmpeg si compila
  in pochi minuti e resta in cache finché lo script non cambia.
- `music_assistant` è in `extractPackages` di Chaquopy: MA cerca `setup_flow.py` sul disco per sapere quali
  servizi hanno una procedura (nel pacchetto tutto è comunque estratto).
- Pesa 68,5 MB lo zip per arm64 (165 MB estratto), 72 MB per x86_64 (179 MB), fino al 2.10.8-3; dal 2.10.8-4 c'è anche
  `rootfs.tar` (+6,4 MB nello zip, 16,7 MB il tar e altrettanto estratto: circa 75 MB e 200 MB in tutto, stima da
  verificare sulla release; Soloist, scaricato da MA quando serve, altri 34 MB). Xonos chiede libero 4 volte lo zip,
  per zip ed estratto insieme. Solo 64 bit: Python 3.13 per Android non c'è
  per armeabi-v7a; su un telefono a 32 bit la scheda non c'è (`PhoneServer.create` dà null).
- **Servizi** (`PROVIDERS` in `prepare.py`): 59, cioè tutti quelli le cui librerie esistono per Android, che
  si importano col 3.13 e che non entrano con le chiavi di Music Assistant (sotto); fuori, con il motivo scritto
  lì, Apple Music (DRM), Deezer (per ora), NFS e SMB (vogliono mount), YouTube Music (deno), nicovideo
  (pydantic 2), QQ Music (cryptography 47), BBC Sounds e iBroadcast (solo 3.14), Qobuz, Tidal, fanart.tv e
  TheAudioDB (dalla 2.10.8-2). `LIBRARIES`: cartelle importate da altri ma non proponibili (Spotify Connect, senza
  manifest). Per aggiungere un servizio: le sue `requirements` del manifest in `requirements.txt` con tutta
  la chiusura fissata. La chiusura per Android si calcola nella sandbox con `uv pip compile --python-version
  3.13 --python-platform aarch64-linux-android --only-binary :all: --find-links <wheel di wheels.py>
  --find-links <segnaposto>`, dove i segnaposto sono wheel vuote con nome, versione e dipendenze dei pacchetti
  che solo Chaquopy ha (numpy, pillow, cryptography, cffi, pycryptodome...). Poi si prova l'import di ogni
  servizio in un ambiente 3.13 con quegli stessi pacchetti. Dipendenze non dichiarate dai manifest esistono
  (WebDAV vuole `defusedxml`).
- **Le chiavi di Music Assistant** (`helpers/app_vars.py`: Client ID di Spotify, chiavi di Tidal, Qobuz, Last.fm,
  fanart.tv, TheAudioDB, AcoustID...) ci sono solo nelle sue build ufficiali (`app_secrets.json`, da un
  repository privato), e Music Assistant chiede esplicitamente di non prenderle da lì: mai. Nel pacchetto
  compilato dal sorgente `app_var()` dà "": Spotify rispondeva "client_id: not present" (segnalato dall'utente
  sul telefono, 0.1.42). Quindi via i servizi che senza chiave non vanno (Qobuz, Tidal: niente alternativa per
  la persona; fanart.tv e TheAudioDB, builtin, avrebbero fatto solo richieste rifiutate), i consigli di Last.fm
  non si aggiungono più da soli (`DEFAULT_PROVIDERS`; con la chiave Last.fm della persona si aggiungono a mano),
  e Spotify usa il Client ID della persona (sotto). Le configurazioni dei servizi tolti restano in
  `settings.json` e Music Assistant le ignora (provato con i dati di un server 2.10.8-1).
- **Spotify con il Client ID della persona** (`_spotify` in `prepare.py`, pacchetto 2.10.8-2, Xonos 0.1.43): il
  flusso chiede per primo il Client ID di un'app Spotify della persona (passo `xonos_client_id`, 32 caratteri
  esadecimali, salvato nei dati dell'account come `xonos_client_id` e riproposto quando si riconfigura), con
  Redirect URI `https://music-assistant.io/callback` (la pagina di Music Assistant che rimanda al server, qui
  `http://127.0.0.1:8095/setup_flow/callback/<flusso>`, che il browser del telefono raggiunge). Con quello entra e
  rinnova i token (`login()` del provider), con i limiti di una chiave propria (30 richieste ogni 30 s invece di
  1 ogni 2). Niente passo facoltativo per una chiave sviluppatore (è già quella), niente scelta del motore (solo
  librespot), e la seconda approvazione (librespot) sempre nel browser: un passo `xonos_playback` la spiega e
  mostra gli errori, poi il browser torna da solo a librespot su `127.0.0.1:5588` (atteso 5 minuti invece di 30 s);
  l'abbinamento dall'app Spotify non troverebbe Music Assistant, che sul telefono non si annuncia. I testi dei
  passi nuovi (e di "authenticate" e "playback_browser_open", che Music Assistant non traduce in italiano) sono in
  `server/ma/strings.json` nelle 9 lingue di Xonos, coi nomi di Music Assistant (`pt_PT`, `el_GR`, `ru_RU`,
  `zh_CN`); `_texts` li mette nei suoi `translations/*.json`. Verificato col server sul computer: il flusso
  attraverso l'API (primo passo, Client ID sbagliato, link di Spotify col Client ID e il ritorno giusto, testi in
  italiano), il flusso intero con la rete finta (anche riconfigura ed errore del browser) e il rinnovo col
  Client ID della persona; in CI (Server MA, ramo `claude/spotify-telefono`) sull'emulatore Android il primo passo
  `xonos_client_id` e il link di Spotify col Client ID (`check.py --spotify`), `librespot --version` del pacchetto
  ("librespot 0.8.0") e la release che suona dal server sul telefono. Non provato: l'accesso vero a Spotify, la
  pagina di ritorno di music-assistant.io (dalla sandbox non si raggiunge) e librespot con un account vero.
  Regole di Spotify per le app personali (febbraio 2026): Premium del proprietario, al massimo 5 utenti
  (aggiunti in User Management), un Client ID in Development Mode per persona, e meno API: niente playlist di
  Spotify stesso (Daily Mix...), top tracks degli artisti, novità; `GET /me` senza `product` né `country`
  (allora il controllo del Premium di Music Assistant si salta). Music Assistant 2.10.8 manda quelle chiamate
  alla "sessione globale", che qui è la chiave della persona: rispondono "non trovato" (400/403/404 diventano
  `MediaNotFoundError`), senza fermare il servizio.
- **Perché non suona** (pacchetto 2.10.8-3, Xonos 0.1.45): collegato Spotify, l'utente riceveva a ogni brano
  "There is nothing to play here." (`no_playable_items` di `queue_loader.play_media`): Music Assistant scarta il
  perché (un `MusicAssistantError` del servizio) e lo scrive solo nel suo registro. `_reasons` in `prepare.py` lo
  fa dire: `xonos_no_playable_items` col motivo come argomento ("There is nothing to play here: track not found in
  library: 999999"), `xonos_not_available` se il servizio non ha dato brani suonabili, e un errore `xonos_*` già
  spiegato passa com'è. Con un'app personale (Development Mode) Spotify dà i brani (`playlists/{id}/items`) solo
  delle playlist della persona (o collaborative): per le altre (seguite, di Spotify come Daily Mix) Music
  Assistant passa alla sua chiave, che qui non c'è; ora `xonos_playlist_not_yours` (owner `provider.spotify`) dice di
  copiare i brani in una propria playlist. Nella scheda del server sul telefono "Condividi il registro del
  server sul telefono" (`PhoneServer.log`: le ultime 96 KB di `musicassistant.log`, versioni in testa,
  condivisione di Android come testo). Prima diceva solo "del registro di Music Assistant" e l'utente, collegato a
  umbrel, mandava quello del telefono: dalla 0.1.48 per qualsiasi altro Music Assistant c'è nelle Impostazioni
  "Registro di Music Assistant" (sotto i servizi, solo admin), che lo prende dal server collegato con
  `logging/get` (scope `SYSTEM_MANAGE`; risponde con tutto il file, `Library.serverLog` tiene le ultime 96 KB da
  una riga intera; `LogCheckKt`) e dice di quale server è (il nome, o l'indirizzo se si chiama solo "Music Assistant"). Verificato: col server sul computer il motivo nel messaggio (`check.py`, anche in CI), con la rete finta
  il messaggio solo per le playlist non proprie (non per le proprie né per i brani piaciuti); il banco JVM compila.
  Poi l'utente: "qualsiasi brano non funziona". Un brano della libreria al play non passa da Spotify
  (`get_library_item_by_prov_id`, poi `[track]`): se non suona è la sua mappatura `available` falsa, cioè
  `is_playable` false da Spotify (`parsers.parse_track`), o il servizio non caricato (`available_providers`; per
  esempio dopo un INVALID_CREDENTIALS di librespot, che lo scarica). Con l'app della persona Spotify non dà più
  `country`/`product` dell'account: probabile che `is_playable` (con `market=from_token`) venga falso. Quindi
  (`_xonos_playable` in `parsers.py`) un brano "non suonabile" si prova comunque, con un avviso nel registro (i primi
  5), tranne `restrictions.reason == "explicit"` (il filtro della persona). Non scavalca i limiti per paese:
  librespot li controlla da sé col paese e il catalogo dell'account (`available_for_user` in `metadata`, poi
  "is not available"); il filtro degli espliciti invece con `--single-track` no, per questo resta qui. Al primo avvio
  del servizio `_xonos_playable_again` rimette `available = 1` alle tracce Spotify di quell'istanza in
  `provider_mappings`, tranne quelle esplicite (`json_extract(metadata, '$.explicit') = 1`: le rivede la
  sincronizzazione), e svuota la sua cache, solo quella volta (segno `.xonos-playable-<istanza>` nei dati); se non
  riesce lo scrive nel registro e il servizio parte lo stesso. E `xonos_service_down` dice quale servizio non è caricato.
  Provato col server sul computer (servizio dei file spento: "Filesystem (local disk) isn't working right now", anche
  in italiano), con la rete finta e col database vero di Music Assistant (`DatabaseConnection`). Da confermare col
  registro dell'utente.
- **Spotify**: il fork di librespot di Music Assistant (`music-assistant/librespot`, ramo `mass`, 0.8.0)
  compilato per Android in `server/librespot/build.sh` (Rust con cargo-ndk, rustls al posto di OpenSSL, senza
  uscite audio), nel pacchetto `bin/librespot`; `prepare.py` fa cercare a MA `librespot` nel PATH. Va solo con
  gli account Premium creati prima di dicembre 2024. Per gli altri c'è Soloist (sotto).
- **Soloist sul telefono** (Xonos 0.1.49, pacchetto 2.10.8-4; "strada B", voluta dall'utente: "deve funzionare per
  tutti"). Soloist è il motore ufficiale di Spotify (tutti gli account Premium; 1.3.10.31 a ottobre 2026), un
  programma per Linux con glibc che dà l'audio a PulseAudio (apre da sé `libpulse.so.0`, PipeWire se c'è) e fa da
  solo l'annuncio mDNS per l'abbinamento (niente Avahi). Non si ridistribuisce: lo scarica Music Assistant da
  Spotify (`soloist-builds.spotifycdn.com/soloist_release_{arm64|x86_64}.tar.gz`) dopo il consenso della persona,
  che mette anche una sua chiave API di Soloist; le build scadono dopo 90 giorni e MA le rinnova. Come gira:
  - **proot** (nell'APK, vedi sopra) fa da chroot con ptrace e gestisce il SIGSYS del seccomp di Android; il suo
    caricatore va avviato con execve, quindi deve stare tra le librerie dell'app (i file scaricati non si avviano).
    Su GrapheneOS il ptrace delle app installate è permesso di serie, salvo l'opzione che blocca il "native code
    debugging" per le app nuove: allora va permesso a Xonos.
  - **Il sistema Linux**: `server/package/rootfs.py` prende glibc 2.39, PulseAudio 16.1 (demone, pactl, pacat, moduli
    `native-protocol-unix` e `pipe-sink`) e libpulse dai pacchetti di Ubuntu 24.04 (firme controllate da apt) e
    tiene solo i file chiesti (NEEDED, come le cerca il caricatore): 38 pacchetti, 16,6 MB per arm64, 6,4 MB
    compressi. `make_payload.py` lo mette nel pacchetto come `rootfs.tar` (sempre uguale), con i pacchetti nel
    NOTICE e i loro `copyright` dentro. Ci sono `client.conf` e `daemon.conf` senza shm (Android non ha /dev/shm) e
    senza rtkit/D-Bus.
  - **xonos_server.py** (`_linux_programs`): estrae `rootfs.tar` la prima volta (tutto o niente, tarfile con
    `filter="data"`); i programmi `pulseaudio`, `pactl`, `pacat`, `parec` e quelli dentro la cartella dei dati
    (Soloist sta in `<dati>/soloist/soloist`) passano da `proot --kill-on-exit -r <rootfs> -b /dev -b /proc -b /sys
    -b <dati> -b <cache>` più `/etc/resolv.conf` (il file del DNS che Xonos aggiorna) e `/etc/machine-id`
    (`<dati>/machine-id`). Dati e cache allo stesso percorso, sia `/data/user/0/...` (come li usa MA) sia
    `/data/data/...` (il percorso vero: `/data/user/0` è un collegamento; con uno solo PulseAudio non trovava la sua
    configurazione): socket di PulseAudio, tubo del pipe sink, porta della WebSocket di Soloist restano gli stessi. Toglie dall'ambiente LD_LIBRARY_PATH, PYTHONHOME/PATH e
    SSL_CERT_FILE (i certificati del pacchetto non si vedono dentro). Se XONOS_PROOT o il sistema Linux mancano,
    toglie XONOS_PROOT e Spotify resta con librespot. Durante `soloist --pair` stampa `XONOS_MULTICAST on/off`.
  - **Fermarli** (pacchetto 2.10.8-5, Xonos 0.1.50): proot ignora SIGINT, SIGTERM e SIGHUP (`event_loop` in
    `tracee/event.c`: aspetta il ^C di un terminale, che va a tutto il gruppo di processi) e non usa
    PTRACE_O_EXITKILL: se muore, il programma che seguiva resta acceso, staccato. Music Assistant ferma Soloist e
    PulseAudio con `AsyncProcess.close()`: SIGINT al processo che ha avviato (proot), poi fino a cinque SIGKILL con
    `os.kill(pid, 9)`. Con la 0.1.49 sul telefono dell'utente (1° novembre 2026, Pixel 10 Pro, GrapheneOS, Android
    17): abbinamento riuscito e la musica partita (Soloist, PulseAudio e pipe sink vanno anche su arm64 vero), poi al
    secondo play "The Spotify Soloist daemon could not be stopped", la musica ferma e il telefono lentissimo (il
    lettore di `iter_stdout` tiene la sua serratura finché Soloist non esce: dopo 5 s close() rinuncia). Ora ogni
    proot parte in un gruppo suo (`start_new_session`, il numero del gruppo è quello di proot, in `_guest_groups`) e
    `os.kill` per un proot va a tutto il gruppo (`os.killpg`; l'os.kill vero resta in `os.kill.__wrapped__`): ci
    passano anche `send_signal`, `terminate` e `kill` di Popen e di asyncio. All'avvio `_end_leftovers` toglie proot
    e programmi Linux di un server di prima (riconosciuti dall'argv[0]: il percorso di proot, `/usr/bin/<programma>`,
    la cartella dei dati), alla fine `_end_guests` dà SIGKILL ai gruppi rimasti; tutti e due lo scrivono nel
    registro. Provato in locale con un finto proot in C che ignora gli stessi segnali: com'era SIGINT al solo proot
    lascia acceso il programma; con la correzione SIGINT, terminate e SIGKILL fermano tutto il gruppo, la pulizia
    toglie i rimasti. In CI (Server MA, emulatore x86_64, proot e Soloist veri): `proot-ignora-sigint` (SIGINT al
    solo proot, Soloist resta acceso: il guasto del telefono), `soloist-ferma` (AsyncProcess.close() con il lettore
    di iter_stdout, come in un brano: fermo in 0,0 s, codice 0, nessun processo rimasto), `pulseaudio-ferma`
    (nessuno rimasto dopo release()); `cpu-audio`, 10 s di rumore con pacat letti dal tubo a 1,1 volte il tempo
    reale: PulseAudio 1%, proot 1%, pacat 0% (3,87 MB letti su 3,53 MB del tempo reale).
  - **Il processore nel registro** (dalla 0.1.55 la riga si chiama «Processore negli ultimi 60 s» e conta tutti i
    processi: vedi "Server più leggero" sotto): ogni minuto (`CPU_EVERY_S`), finché gira un programma Linux, una riga
    "Processore dei programmi Linux negli ultimi 60 s: soloist N%, proot N%, pulseaudio N%" (100% = un core, i nomi
    dall'argv[0] di /proc; gli zombie non contano), così dal registro di una persona si vede quanto pesa proot. Sul
    telefono dell'utente (0.1.50, Soloist che suona): soloist 16%, proot 14% (2 processi), pulseaudio 13%. Dal
    pacchetto 2.10.8-6 si guarda ogni 5 s (`CPU_SAMPLE_S`): con un'occhiata al minuto il Soloist di un brano finito
    prima della riga non compariva; "(N processi)" è quanti ne giravano insieme al massimo. Dal 2.10.8-6 ogni proot porta il
    nome del programma che segue (`proot[soloist]`, `proot[pulseaudio]`, dopo `-w <cartella>` nella sua riga di comando). Il proot di Termux
    intercetta anche `sendto`, `recvfrom`, `sendmsg`, `recvmsg`, `close`, `ioctl`, `brk` (`proot_sysnums` in
    `syscall/seccomp.c`): la rete di Soloist e il protocollo di PulseAudio passano tutti da lui, da qui il suo peso.
    In CI la riga non compare (le prove con i programmi Linux durano 21 s, prima del primo minuto): provata in
    locale; `_processes` e `SC_CLK_TCK` sull'emulatore li usa anche `cpu-audio`.
  - **prepare.py** (`_soloist`): `_resolve_architecture` accetta Android quando c'è XONOS_PROOT; il flusso di Spotify
    mostra la scelta del motore solo allora (sennò librespot); `PAVolumeController` (`PULSE_CONTROLLER`) comanda
    PulseAudio senza libpulse (quella del sistema Linux è di glibc, il Python del pacchetto no): fino al 2.10.8-6 con
    `pactl`, dal 2.10.8-7 dal socket a righe di testo di `module-cli-protocol-unix` (sotto), con `pactl` se non risponde.
  - **Tempi di play, salti e ripresa** (pacchetto 2.10.8-7, Xonos 0.1.52; l'utente: "premendo play ci mette un po,
    skip ci mette anche li un po"). In MA 2.10.8 Soloist suona un brano per processo (`--single-track`,
    `_SingleTrackRun`): ogni play e ogni salto fermano il Soloist di prima e ne avviano uno nuovo, che rifà l'accesso a
    Spotify; il lettore Sendspin non ha `PlayerFeature.PAUSE`, quindi la pausa ferma il flusso e la ripresa riparte da
    capo con un seek (`_cold_seek`). Poi MA aspetta 1 s di audio (2 con la normalizzazione dinamica) prima di far
    partire il lettore. Sul telefono ogni processo passa da proot, anche i 5 comandi a PulseAudio di ogni brano
    (`PipeSink.create`, volume, sospendi, riprendi, togli). Ora PulseAudio parte anche con `module-cli-protocol-unix`
    (`<cartella>/cli`, dopo `.nofail`: se manca parte lo stesso) e i comandi vanno lì (`hello` accende il prompt
    `>>> ` che chiude ogni risposta; `load-module` non dice né l'indice né se non si è caricato: lo si cerca in
    `list-modules`). Il modulo e le sue `libcli.so`/`libprotocol-cli.so` sono nel sistema Linux (`rootfs.py`).
    Provato in locale col PulseAudio 16.1 del pacchetto in un chroot (`scratchpad`, non nel repository): 0,8 ms per
    brano invece di 31 ms con `pactl` (senza proot), errori veri riconosciuti, la connessione si riapre. In CI la
    prova `pulse-comandi` dell'autotest fa lo stesso col codice di MA: sull'emulatore 5 ms per brano col socket, 134 ms
    con `pactl` in proot (12 prove su 12). `audio-nel-tubo` ora legge 55 MB in 4 s invece di 0,5 MB: la prova legge
    il tubo senza freni e PulseAudio rende al ritmo di chi legge; in locale socket e pactl danno lo stesso tubo, e
    `cpu-audio` (letto a 1,1 volte il tempo reale, come MA) è uguale a prima. Nel registro,
    a ogni brano: «Soloist: avvio in N s (PulseAudio, processo, collegato e dentro Spotify, il brano suona, posizione e
    tubo)», «primo audio N s dopo l'avvio», «fermato in N s»: dal registro della persona si vede cosa resta lento.
    Non toccati: il buffer di MA (1–2 s, scelto da loro con prove d'ascolto) e `SkipSender` (400 ms per raccogliere i
    salti veloci: con Soloist un salto in più costa un avvio intero).
  - **Soloist resta acceso tra un brano e l'altro** (`_soloist_live` in prepare.py, stesso pacchetto 2.10.8-7 e Xonos
    0.1.52; l'utente: "trova una soluzione per walkaraundare" l'avvio a ogni brano). Quando lo stream di un brano
    finisce prima del brano (salto, pausa, un altro brano), `SoloistBackend._xonos_release` non spegne Soloist:
    `xonos_park` lo mette in pausa (`pause` con conferma), sospende il sink e ferma il lettore del tubo; resta acceso
    `_XONOS_PARK_S` (10 minuti), poi si spegne. Al brano dopo `_acquire_run` lo riusa (`_xonos_reuse` →
    `xonos_switch`): butta quello che il brano prima ha lasciato nel tubo, poi lo stesso brano riprende (`resume`,
    poi `_cold_seek` alla posizione chiesta, o `seek(0)`) e un altro parte con `play(uri)`; aspetta che Soloist dica di
    suonare il brano chiesto (`_started` e `playing`, al massimo `_JUMP_TIMEOUT_S` = 5 s) col sink ancora sospeso, e
    solo allora riapre il tubo. Se non si può (processo uscito, accesso perso, normalizzazione cambiata) o non va,
    si spegne e si riparte da capo come prima; dopo `_XONOS_TRIES` (2) salti o riprese falliti di fila quel tipo non si
    prova più. In pausa e mentre cambia brano le notizie del brano di prima, la pausa chiesta da noi e il "non più
    attivo" non fermano niente (`_observe_item`, `_observe_external_pause`, `_observe_device_active`). Si appoggia a
    cose che MA usa già: una pausa a metà brano non chiude un Soloist `--single-track` (così MA riconosce le pause
    dall'app Spotify), il seek su un Soloist acceso (`_cold_seek`) e `play(uri)` su un Soloist acceso (il suo Spotify
    Connect). Non verificato con Spotify vero: che un Soloist `--single-track` accetti `play(uri)` di un altro brano e
    dica `playing` dopo `resume` col sink sospeso; se no, dopo due tentativi si torna a ripartire da capo. Anche
    `_ENDPOINT_POLL_INTERVAL` di runtime.py da 0,25 a 0,05 s (l'attesa del file con la porta di Soloist a ogni avvio).
    Nel registro: «Soloist: in pausa e acceso…», «salto/ripresa sulla sessione accesa in N s», «…non riuscito (…),
    riparte da capo», «in pausa da N s senza brani, lo spengo». Prova `soloist-sessione` dell'autotest (CI): codice vero
    di MA con `xonos_fake_soloist.py` (finto Soloist avviato con `python3 -m`, perché nel pacchetto il codice di Xonos
    può esserci solo compilato), stesso protocollo (ws.addr/ws.port, eventi, conferme) e un valore fisso per brano
    nel tubo; dopo ogni pausa lascia nel tubo un po' del brano di prima. Sull'emulatore, primo audio: da capo 0,58 s
    (il finto parte in fretta), salto 0,06 s, ripresa a 5 s 0,11 s, salto rifiutato 6,1 s (5 s di attesa più l'avvio);
    audio sempre e solo del brano chiesto, spegnimento dopo la pausa, fine naturale, 13 prove su 13.
  - **Salti più stretti e tempi nel registro** (pacchetto 2.10.8-8, Xonos 0.1.53; l'utente con la 0.1.52: "circa 3/4
    secondi passare da una canzone alla altra anche con skip"). Un'analisi del codice (5 tratti, verifica avversaria)
    dà la catena di un salto: raccolta dei tocchi 0,4 s, play_index e la sorgente di prima fermata (con la pausa di
    Soloist confermata attraverso proot), il cambio sulla sessione accesa (comando, Soloist che carica il brano), il
    primo secondo intero di audio (Music Assistant fa partire il lettore solo con un pezzo da 1 s nel buffer, e
    Soloist lo dà al ritmo a cui lo scarica), un secondo ffmpeg per il formato della sessione, Sendspin (150 ms), il
    telefono (AudioTrack nuovo, primo tempo vero) e il Bluetooth. Il caricamento in Soloist e il primo secondo, i
    pezzi più grossi, nessuno li ha misurati: servono le righe nuove del registro. Fatto: `xonos_park` sospende prima
    il sink e manda la pausa senza aspettarne la conferma (la aspetta `xonos_switch` del brano dopo, prima di svuotare
    il tubo; se è fallita la sessione non si riusa); drain da 20 ms, controllo ogni 10 ms; mentre cambia brano uno
    stato "playing" del brano di prima non conta; la ripresa fa il seek con Soloist ancora in pausa e vale solo una
    posizione arrivata dopo il seek e vicina al punto (`_observe_position`, `_XONOS_SEEK_AHEAD_MS`): Soloist in pausa
    è avanti di quanto letto a 1,1x, e la sua posizione vecchia confermava subito un seek non fatto, così usciva un
    pezzo dal punto sbagliato; se in pausa non dice la posizione, dopo 0,3 s riprende e rifà il seek come prima. Un
    cambio annullato a metà spegne Soloist (prima restava acceso senza timer, o occupato); dopo due cambi falliti
    di fila si riprova passati 15 minuti, e l'attesa raddoppia a ogni nuovo tentativo fallito fino a 16 ore
    (`_XONOS_RETRY_S`, `_xonos_retry_after`; prima mai più); tutto il cambio ha 5 s (`_JUMP_TIMEOUT_S`, così se non va
    resta il tempo di ripartire da capo nei 15 s che Music Assistant dà al buffer), 8 s (`_XONOS_SWITCH_S`) solo se
    Soloist ha già detto il brano chiesto, cioè lo sta caricando; il drain non si ferma se i dati del tubo e il timeout
    arrivano nello stesso giro del loop (restavano 64 KB del brano di prima); `_VERIFY_CACHE_SECONDS` di runtime.py da
    60 s a 6 ore (il `soloist --version` in proot a ogni fine brano), con la scadenza della build guardata lo stesso
    (`_installed_expired`). `_phone_chain`: senza filtri dopo il buffer (normalizzazione spenta o del servizio, come
    Spotify, niente dissolvenza) il buffer di Music Assistant tiene già PCM 16 bit 48 kHz stereo (la sessione Sendspin
    di Xonos e myCar, che annunciano solo 48 kHz), così `AudioBuffer.get_stream` non avvia un secondo ffmpeg a ogni
    brano; con un filtro il buffer resta come prima (un guadagno su audio già a 16 bit lo riquantizzerebbe senza
    dither). Nel registro: «Xonos tempi: play_index N ricevuto», «next (previous) ricevuto, play_index N fra 1 s», «X
    ha aspettato N s un'altra azione sul lettore», «brano pronto in N s», «comando al lettore dato N s dopo play_index
    (non è ancora audio)», «primo audio al lettore N s dopo l'inizio del flusso, da suonare fra N ms»; di Soloist
    «parte da capo (controllo del programma N s)», «in pausa e acceso in N s», «salto sulla sessione accesa in N s
    (pausa di prima, tubo, comando, il brano suona, posizione, sink)», «dal sink ripartito, primo audio in N s e primo
    secondo intero in N s (silenzio tolto)», «la sessione accesa non si riusa (perché)», «brano finito, N s di audio in
    N s dal sink ripartito (rapporto)» (sotto 1,1x Soloist non tiene il passo). Una revisione avversaria (4 angoli, un
    verificatore per problema) ha trovato i guasti corretti qui sopra; nel finto Soloist il resto della pausa ora entra
    davvero nel tubo (lascia posto, `FIONREAD`) e arriva 0,2 s prima della conferma. Scartate dopo la verifica: soglia del buffer sotto 1 s (il pezzo da 1 s è il minimo di Music Assistant),
    `PULSE_LATENCY_MSEC` (taglia la fine dei brani), margine Sendspin più corto (il server butta i pacchetti in
    ritardo), Soloist tenuto acceso a fine brano o la coda di Spotify Connect (con `--single-track` esce comunque;
    in modalità Spotify Connect il motivo non vale più: la coda si usa dalla 0.1.56, sotto).
    Da decidere col registro: mandare subito il primo tocco (−0,4 s, ma un doppio tocco costa un cambio in più),
    avvisare Soloist del salto già al tocco, l'uscita del telefono tenuta calda tra un brano e l'altro.
    Nell'app (0.1.53): tocchi raccolti per 250 ms col server sul telefono (400 con gli altri); avanti e indietro senza
    indice (fine della finestra, finestra ridotta) passano da play_index quando il brano è noto e ripeti è spento,
    invece di next/previous che Music Assistant fa partire dopo 1 s (`SkipPlan`); corretti il ritorno a capo della
    finestra con ripeti tutto (avanti andava al brano current-3, indietro ~50 brani avanti) e il lampo del brano
    vecchio al secondo tocco (il futuro di prima si chiude dopo che c'è quello nuovo). Righe nel logcat (tag Xonos)
    coi ms dal tocco: «Salto: tocco verso N», «mando N», «Music Assistant ha risposto», «Sendspin: stream/start,
    stream/end, primo audio con N ms di anticipo», «Uscita audio aperta in N ms (Bluetooth A2DP...)», «primo tempo
    vero», «Avvio a N ms», «musica fuori N ms dopo il tocco». "Condividi il registro del server sul telefono" ora
    aggiunge in fondo «Registro di Xonos» (`logcat -d -s Xonos:V AndroidRuntime:E`, ultime 64 K). Le modifiche a
    data/, sendspin/, playback/ vanno portate in myCar.
  - **Il registro dell'utente con la 0.1.53** (3 novembre 2026): il salto sulla sessione accesa non riesce MAI con
    Soloist vero: `play(uri)` di un altro brano a un Soloist `--single-track` lo chiude ("websocket connection closed",
    0,09 s dopo). La ripresa (stesso brano) invece va: 0,10 s. Quindi ogni avanti ripartiva da capo: Soloist fermato
    0,2 s, avvio 1,5–2,6 s (dentro Spotify 0,8–1,7 s, il brano suona 0,55–0,83 s), poi «dal sink ripartito, primo audio
    in 1,0 s e primo secondo intero in 1,0 s» (il primo secondo arriva tutto insieme dopo 1 s: un buffer di 1 s in
    Soloist o in PulseAudio, da capire), «brano pronto» 2,8–3,7 s dopo play_index; poi Sendspin 0,16 s di anticipo e
    l'uscita del telefono («primo tempo vero dopo 181 ms», avvio 228 ms in ritardo). In tutto circa 3,5 s dal tocco.
    Nel registro condiviso le righe di Xonos coprivano solo gli ultimi 20 s: il logcat era pieno di XonosServer.
  - **Soloist in modalità Spotify Connect** (`_soloist_connect` in prepare.py, pacchetto 2.10.8-9, Xonos 0.1.54; scelta
    dell'utente, che accetta di vedere il telefono tra i dispositivi Spotify Connect del suo account come "Xonos").
    `--single-track` è fatto per un brano e via ("plays that one item ... and exits", README del servizio Spotify di
    MA); senza, Soloist è un dispositivo Spotify Connect (così lo usa il plugin Spotify Connect di MA, che fa
    `activate` + `play(uri)` e annota che un `play` senza activate suona sul posto senza passare la riproduzione alle app).
    `_xonos_fresh_run`: Soloist parte senza `--single-track` (`_xonos_connect_args`, `--device-name Xonos`), accesso
    entro 8 s (`_XONOS_CONNECT_LOGIN_S`), poi `_xonos_connect_play`: casuale e ripeti spenti e `play(uri)` senza
    activate. I salti sono `play(uri)` sulla sessione accesa (`xonos_switch`); a fine brano Soloist non esce: se passa a
    un altro brano (autoplay) o si ferma alla fine (`_xonos_near_end`: posizione a meno di 3 s dalla fine, o audio letto
    a meno di 5 s) il brano è finito (`_xonos_item_ended`), Soloist va in pausa (`_xonos_hold`) e il brano dopo suona
    sulla stessa sessione. Se in modalità Spotify Connect non parte, quel brano e i prossimi vanno con un processo per
    brano per 30 minuti (raddoppiati a ogni fallimento, fino a 16 ore). Con un processo per brano il salto non si prova
    più (si chiuderebbe): riparte da capo; la ripresa sì. In modalità Spotify Connect il "dispositivo non attivo" non
    ferma niente (`_observe_device_active`): se un'altra app prende l'account, Soloist va in pausa e si ferma la coda
    come prima. Per 15 s dopo un avvio o un cambio le righe di Soloist vanno nel registro a INFO
    (`_XONOS_ENGINE_LOG_S`). Il finto Soloist ora fa le due modalità: con `--single-track` un play di un altro brano lo
    chiude (come il vero); senza, parte senza brano, cambia brano, a fine brano passa all'autoplay
    (`XONOS_FAKE_AUTOPLAY=0`: si ferma alla fine) e non esce; `XONOS_FAKE_CONNECT_FAIL=1` non entra mai; i brani con
    "short" nell'uri durano 2,5 s. Provato in locale il finto (le due modalità) e in CI `soloist-sessione` con le due
    modalità. **Non provato con Spotify vero**: che Soloist senza `--single-track` rientri da solo con l'abbinamento
    salvato, che `play(uri)` senza activate suoni, cosa fa a fine brano, e se il primo secondo arriva prima dopo un
    salto (la sessione PulseAudio resta aperta). Nell'app: le righe INFO e DEBUG di Music Assistant non vanno più nel
    logcat (sono già in musicassistant.log), così «Registro di Xonos» nella condivisione tiene più minuti.
    Dalla revisione avversaria (4 angoli, un verificatore per problema): stop() non aspetta 5 s l'uscita di un Soloist
    Connect a fine brano (non esce mai); la pausa si manda una volta sola e solo se Soloist suona
    (`_xonos_send_pause`): una pausa a un motore già fermo può non avere conferma (il plugin di MA la tollera), e il
    cambio dopo la tollera se Soloist dice di non suonare; il play prima, casuale e ripeti dopo e in disparte (senza
    brano Soloist potrebbe rifiutarli); durante l'accesso un Soloist uscito fa ripiegare subito; il ripiego conta (e
    blocca Connect) solo se poi un processo per brano parte, e un salto non riuscito conta solo se poi il brano parte da
    capo (`_xonos_unconfirmed`): un brano non disponibile o la rete assente non spengono niente; i tempi dei blocchi con
    CLOCK_BOOTTIME (`_xonos_now`: time.monotonic() su Android si ferma in sospensione); audio letto oltre la durata più
    5 s = brano ricominciato (ripeti acceso da fuori) e finito (`_xonos_overrun`). **La rete locale**: in modalità
    Connect Soloist si annuncia con zeroconf e "any Spotify account may claim it from its app" (README del plugin
    Spotify Connect di MA); senza MulticastLock un telefono spesso non riceve le domande mDNS, ma non è sicuro. Se un
    altro account entra (un `settings/Users/<nome>-user` nuovo nella cartella dei dati, `_xonos_foreign_account`) Xonos
    non suona più su quella sessione e chiede di rifare l'abbinamento (LoginFailed, `soloist_pairing_required`).
    L'autotest stampa `soloist --help` (`soloist-opzioni`) per cercare un'opzione che spenga l'annuncio (librespot ha
    `--disable-discovery`); se c'è, va usata. Non fatto (dipende dal Soloist vero): volume riportato a 100 se lo cambia
    un'app, presa dell'account senza pausa (flusso muto), pausa di un'altra app negli ultimi secondi presa per la fine.
  - **PhoneServer**: XONOS_PROOT e XONOS_PROOT_LOADER dalla cartella delle librerie, XONOS_DNS_FILE
    (`<dati>/resolv.conf`: i DNS della rete in uso più 1.1.1.1 e 8.8.8.8, riscritto con un NetworkCallback), il
    MulticastLock del Wi-Fi solo tra `XONOS_MULTICAST on` e `off` (permesso CHANGE_WIFI_MULTICAST_STATE).
  - **Verificato in CI** (emulatore Android 14 x86_64): workflow "Soloist" (`tools/soloist`, ExecCheckActivity della
    build di prova: comandi dentro il processo di Xonos) con proot dal sorgente: glibc, `soloist --version`, PulseAudio
    in 0,1 s, pipe sink, audio nel tubo, Soloist acceso con una chiave finta fino a "waiting for login — connect to
    … from your Spotify app", nessun SIGSYS; la rete da dentro proot (DNS, http verso Spotify). "Server MA" con
    `xonos_selftest.py` (parte se c'è `<dati>/xonos-selftest`, aspetta `xonos-selftest-go`; dal 2.10.8-5 11 prove,
    tutte passate: anche `proot-ignora-sigint`, `soloist-ferma` con AsyncProcess come in un brano, `cpu-audio` con
    10 s di audio a tempo reale e `pulseaudio-ferma`): Music Assistant scarica Soloist e lo prova, PulseAudio e pipe sink col suo codice, audio nel tubo,
    Soloist acceso, e lo si cerca come l'app Spotify: risponde all'mDNS (`_spotify-connect._tcp.local`: PTR, SRV con
    la porta, TXT `CPath=/zc`, A con gli indirizzi del telefono, in multicast al gruppo, non con risposte dirette) e
    la sua pagina getInfo risponde su 127.0.0.1 e sull'indirizzo di rete. `tools/soloist/ifaddrs-test.c`: dentro
    proot, dall'app, glibc vede le interfacce (getifaddrs, netlink anche con bind e RTM_GETLINK, SIOCGIFCONF) su
    Android 14. **Non provato**: l'abbinamento vero dall'app Spotify, la riproduzione con un account e una chiave
    veri, arm64 su un telefono vero (Android 17, GrapheneOS: limiti di rete e ptrace forse diversi), la batteria.
- **Gli account recenti** (registro dell'utente, 29 ottobre 2026, pacchetto 2.10.8-3): accesso a Spotify riuscito,
  poi al primo brano librespot `Unable to load audio item: ... FaultyRequest(INVALID_CREDENTIALS)` e Music
  Assistant scarica il servizio ("Spotify is not loaded" ai play dopo). Music Assistant scrive che librespot non va
  con gli account creati da dicembre 2024; Spotify un giorno preciso non l'ha mai dato (un altro progetto parla
  di "account degli ultimi due anni" da dicembre 2025, non confermato). Per questo, col server sul telefono, il
  flusso di Spotify mostra in cima l'avviso `spotify_old_accounts` (`PhoneModel.onPhoneServer`: l'indirizzo
  salvato è quello del server; con un altro Music Assistant no), e il README lo dice in ogni lingua. Dalla 0.1.49
  l'avviso spiega i due motori e cosa serve a Soloist (chiave API, "Music Assistant Pairing" dall'app Spotify, Wi-Fi).
  Scena `spotify-phone` in `tools/screens`.
- I task Gradle di ffmpeg e librespot **non dichiarano uscite**: alla prima esecuzione Gradle svuota le
  cartelle di uscita dei task, e con la cache di GitHub lo script trovava il suo segno (fuori dalla cartella)
  e non ricompilava, così ffmpeg mancava. Gli script controllano anche che i programmi ci siano.
- **Nell'app** (`PhoneModel`, `SettingsScreen.PhoneServerCard`): finché il pacchetto non c'è, il tasto apre la
  domanda (peso dal HEAD, "qualche decina di MB" se non si sa); "Scarica" chiede anche il permesso per la musica
  del telefono e mostra l'avanzamento con "Annulla"; a download finito Xonos si collega da solo
  (`usePhoneServer`): avvia il server, la prima volta crea l'account `xonos` (amministratore) con una password
  che Xonos tiene in `Settings` (per rientrare se perde il token), poi token e prova della connessione come
  per ogni Music Assistant. Scaricato: "Usa Music Assistant su questo telefono" e "Togli dal telefono" (con
  conferma); in uso: "Usa un altro Music Assistant". In uso ma senza il pacchetto di questa versione (Xonos
  aggiornato, il server non parte) dalla 0.1.51 la scheda dice di aggiornarlo e ha "Aggiorna Music Assistant su
  questo telefono" (fino alla 0.1.50 il tasto compariva solo dopo "Usa un altro Music Assistant", e l'utente non lo
  trovava), e la Home lo dice nel `ConnectionBanner`, con un tasto per le Impostazioni. I dati restano. Dalla 0.1.55 il server lo avvia e lo ferma
  `ServerKeeper` (sotto, "Server più leggero"); `XonosApp` lo riavvia quando la connessione cade solo finché qualcuno
  lo vuole, se l'indirizzo salvato è il suo e il pacchetto c'è. `PhoneServerControl` è l'interfaccia
  senza Android: `PhoneServerCheckKt` (banco JVM) la prova con un download finto contro il server avviato sul
  computer.
- **La musica del telefono**: l'app dichiara `READ_MEDIA_AUDIO` (`READ_EXTERNAL_STORAGE` fino ad Android 12) e
  lo chiede al sì del download (`Host.askMusicFiles`); il servizio dei file sul disco (Filesystem (local
  disk)) propone la cartella Music del profilo (`XONOS_MUSIC_DIR` da Xonos, di solito `/storage/emulated/0/Music`)
  invece di `/media` (`prepare.py`).
- **ABI**: `xonosServerAbis` in `gradle.properties` (arm64-v8a e x86_64, quella dell'emulatore delle prove).
  La release pubblica solo il pacchetto arm64-v8a.
- **Le prove** (workflow "Server MA", `tools/server/emulator.sh`, a ogni cambio all'app su un ramo `claude/`):
  il workflow crea una chiave usa e getta (RSA 2048) che firma le due app e il pacchetto x86_64 con gli stessi
  comandi della release (sul runner la chiave di debug di Android non è in `~/.android`), e un piccolo server
  HTTP sul runner serve il pacchetto (l'emulatore lo vede a `10.0.2.2:8000`). 1. il server da solo:
  `ServerCheckActivity` (solo debug) lo scarica e lo avvia, poi `tools/server/check.py` lo prova da fuori
  (con `--spotify` anche il primo tratto del flusso di Spotify; e che "nothing to play" dica perché), FFmpeg con
  https e `librespot --version`;
  2. la build di prova con `ServerCheckActivity --ez xonos true` (cartella come servizio, primo brano dal
  lettore di Xonos); 3. la release ridotta con R8, da capo come la usa una persona: uiautomator tocca il tasto e
  "Scarica" (i testTag sono resource-id; il dialogo è una finestra a sé e vuole `automationIds()` anche lui) e
  "Consenti" alla domanda di Android (animazioni spente, sennò uiautomator non legge lo schermo), i toni nella
  cartella Music del telefono, indirizzo del pacchetto scritto e token e lettore letti con root
  (l'emulatore google_apis lo permette), poi `check.py --player` suona sul lettore di Xonos e guarda dalla sua
  coda che suoni. Sull'emulatore sotto carico è comparso «Pixel Launcher isn't responding», che copriva tutto:
  ora i dialoghi d'errore sono nascosti (`hide_error_dialogs`) e, se uno compare, lo script tocca «Attendi».
  Lanciato a mano con `arm64`, il workflow costruisce dopo le prove anche il pacchetto per i telefoni, per
  vederne peso, allineamento e NOTICE (`payload-arm64.txt`, `NOTICE-arm64.txt` tra i risultati).
- **Licenze del pacchetto**: dentro ci sono parti con licenze diverse (Music Assistant Apache 2.0, Python PSF,
  FFmpeg LGPL 3, Mbed TLS, OpenSSL, librespot MIT, pacchetti come mutagen GPL 2 e chardet LGPL). Per questo
  `make_payload.py` scrive `NOTICE.txt` (ogni parte, la sua licenza, dove sta il sorgente; i pacchetti Python
  dai loro METADATA) e mette in `licenses/` i testi (`server/package/licenses/`, presi da
  `/usr/share/common-licenses`, da Python e dai repository di Chaquopy, librespot e Mbed TLS, più la licenza di
  Xonos). Se in `lib/` compare una libreria senza voce, lo dice nel log.
- **Pagine da 16 KB**: i telefoni con Android 15 e successivi possono avere pagine di memoria da 16 KB, e lì si
  caricano solo programmi e librerie con i segmenti allineati a 16 KB. `make_payload.py` elenca quelli che non
  lo sono (`ELF: N, allineati a meno di 16 KB: M`); `python3` si compila con `-z max-page-size=16384`. Per arm64
  (0.1.42): su 153 ne resta uno solo, `site-packages/chaquopy/lib/libfreetype.so` (il pacchetto chaquopy-freetype
  di Chaquopy, per Pillow). Music Assistant usa FreeType solo per il testo sulle copertine generate delle
  playlist (Playlist Metadata): `prepare.py` lo fa ripiegare sul carattere a punti di Pillow se FreeType non si
  carica (provato con Pillow 11.0.0 togliendo FreeType). Per x86_64 (solo l'emulatore) quattro librerie di Chaquopy.

## L'app sul telefono

- Lo stato è in `PhoneModel` (valori osservabili di Compose, runtime 1.5 sulla JVM): vive in
  `XonosApp.phone`, così sopravvive a rotazione e cambio di lingua (`recreate()`). Tre schede (Home,
  Cerca, Libreria) con la loro pila di pagine; il lettore a schermo intero sta sopra tutto, e la sua
  vista (copertina, testo, coda) è nel modello.
- Music Assistant risponde a `play_media` solo quando la musica parte (con Soloist circa 7 s sul telefono
  dell'utente): `PhoneModel.starting` accende subito la rotella al posto di play (o `StartingBar` se prima non
  suonava niente) e lo stesso "suona" toccato di nuovo nel frattempo non parte una seconda volta (con Soloist
  rifarebbe tutto da capo). Dalla 0.1.51.
- Si suona con `Library.playMedia` sulla coda del telefono (id del lettore), dopo aver aspettato
  `XonosApp.playerReady`, che il servizio accende quando API e Sendspin sono pronti e Music Assistant ha la
  coda del telefono (`player_queues/get` con `available`, al massimo 10 s): MA registra il lettore un attimo
  dopo il saluto di Sendspin, e col server sul telefono il primo play arrivava prima ("The player is not
  available"). Stato e comandi del
  lettore passano dal MediaController del servizio: `MaPlayer` mette negli extra dei metadati uri, tipo,
  album e artista del brano (`MaPlayer.EXTRA_*`).
- Le copertine sul telefono: indirizzi http dell'imageproxy con Coil (OkHttp dell'app, con timeout);
  quelle del lettore sono i `content://` di `Artwork`. Al cambio di brano la stessa copertina la chiedono
  insieme notifica, mini-lettore (copertina e colore) e auto: fino alla 0.1.37 i download si pestavano
  i piedi e una richiesta su tre restava senza (`ArtCheckKt`); ora c'è `ArtCache`. Il colore di fondo si calcola dai pixel della
  copertina (`backdropColor`). Le icone sono disegnate in `Icons.kt` (la libreria di icone pesa megabyte).
- La Home si aggiorna trascinando in giù, e da sola riaprendo l'app se ha più di dieci minuti. Home e
  prime pagine della Libreria si mostrano subito da `ScreenCache`, poi si aggiornano.
- Gli elenchi lunghi si convertono a pezzi mentre arrivano, fuori dal thread principale
  (`MaClient.items`): la "Playlist grande" di prova (2880 brani) è ~14 MB di JSON, come MaItem ~1 MB.
  I pezzi (500) si mostrano subito (`onPart`): playlist e podcast con la rotella in fondo, l'artista prima
  con la libreria e poi con ogni servizio. La ricerca mostra subito i risultati della sola libreria
  (`library_only`), poi quelli di tutti i servizi. I testi: dopo 8 s "nessun testo", poi se arriva si mostra.
- Playlist: "Aggiungi a una playlist" (brani, album, playlist; anche una nuova), "Togli" nelle playlist
  modificabili della libreria, "Elimina" per quelle di MA. Dopo una modifica i brani si chiedono senza
  cache per 10 minuti. Coda: "Suona dopo" e "Togli dalla coda" dai tre puntini dei brani in arrivo;
  `MaPlayer` le riceve come modifiche di Media3 (`COMMAND_CHANGE_MEDIA_ITEMS`) e mette negli extra del
  brano in corso da dove la coda si può cambiare (`EXTRA_EDITABLE_FROM`).
- Impostazioni: i server trovati in rete, accesso con nome utente e password (o token), primo account.
  In fondo le donazioni in bitcoin (`DONATION_ADDRESS` in `SettingsScreen.kt`, lo stesso indirizzo del
  README e del campo `Bitcoin` della ricetta di F-Droid): "Copia" e "Apri nel portafoglio" (`bitcoin:`;
  senza un portafoglio installato copia). La copia negli appunti è in `Platform.kt` (`rememberCopy`).
  Nel README la sezione è «Pour Binks a sake» (nelle 6 lingue col nome che le dà myCar: «Invita a Binks a un sake»,
  «Offri un liquore a Binks»…) e dal 26 dicembre 2026 ha anche un'offerta Lightning riutilizzabile (BOLT12, 392
  caratteri) e il biglietto coi due QR `docs/pour-binks-a-sake.svg`, fatto da `docs/readme/make_binks.py` di myCar
  (richiesta dell'utente: la stessa parte, con le stesse parole, in Xonos, myCar, myGlass e Plancia). Nell'app Lightning
  arriva con una prossima versione. L'offerta si copia sempre da un file, mai a mano, e si confronta byte per byte;
  dopo ogni modifica al biglietto i due QR si decodificano (es. `zxing-cpp`) e si confrontano con le stringhe.
  I servizi di MA solo per gli admin (Impostazioni, e la Home vuota).
- "Suona su": `PhoneModel.remote` è il lettore di MA comandato dallo schermo (null: il telefono); "suona"
  va lì. In auto non cambia niente: il menu suona sempre sulla coda del telefono. Se il telefono comincia
  a suonare da sé, lo schermo torna al telefono (`phonePlaying`). La scelta non si salva.
- Ciò che sta fuori dallo `Scaffold` (lettore, benvenuto) ha bisogno della `Surface` della radice
  sopra, altrimenti `LocalContentColor` è nero.

## Correzioni della notte (1–2 novembre 2026, ramo `claude/notte`)

Da una caccia ai bug con più agenti (8 aree, un giudice avversario per area) e verificate nel codice:
- `MaPlayer.forgetDrop` + `AudioDeviceCallback` in `PlaybackService`: un'uscita esterna (Bluetooth, cuffie) che si
  stacca a musica già ferma (rete caduta) annulla la ripresa automatica, che durava 10 minuti e sarebbe uscita
  dall'altoparlante.
- Dall'auto una scelta arriva con un play subito dopo: `player_queues/play` su una coda non in pausa per Music
  Assistant è un `resume` che rifà partire il brano (Soloist: altri 7 s). `MaPlayer.choosing`: durante la scelta il
  play si ignora, una pausa si mette appena la musica parte. Sul telefono il tasto play è spento mentre parte.
- Server sul telefono: al cambio di rete niente `repo.reconnect()` (127.0.0.1 non cambia; ricollegarsi fermava la
  coda) e margine Sendspin del Wi-Fi anche in rete mobile (`PlaybackService.onPhoneServer`).
- `SendspinClient.start`: se il ciclo sta solo aspettando il prossimo tentativo (fino a 30 s), riparte subito.
- `MaPlayer.stateItems` si aggiorna subito a ogni "togli"/"sposta": la modifica dopo arriva con le posizioni del
  segnaposto di Media3.
- Wake lock anche mentre la coda deve suonare ma l'audio non esce ancora (al massimo 2 minuti, solo processore):
  in auto a schermo spento la preparazione di Soloist si sarebbe fermata.
- `AudioEngine.decode`: un decoder guasto si sostituisce (al massimo una volta al secondo).
- Token: Music Assistant 2.10 fa durare un anno i token a lunga durata, senza rinnovo (2.7–2.9: dieci anni).
  `TokenInfo` legge il JWT (`exp`, `is_long_lived`, `token_name`); collegato a meno di 30 giorni dalla scadenza
  `MaRepository.renewToken` se ne fa dare uno nuovo con lo stesso nome e lo salva (il vecchio resta valido: revocarlo
  chiuderebbe anche questa connessione). Col server sul telefono, su `BAD_TOKEN` `XonosApp` rientra con
  `phoneServerPassword`. `TokenCheckKt` (contro la 2.10.8 in Docker).
- `MaClient`: per gli elenchi a pezzi il tempo concesso conta dall'ultimo pezzo (`lastPart`), e i pezzi di una
  richiesta già lasciata si buttano. `SlowListCheckKt` con `tools/harness/slow_ma.py` (finto MA a pezzi lenti).
- Fuori casa: con un indirizzo remoto, quello di casa ha 3 s per aprire la connessione (`homeHttp`, prima 8 s);
  `MaPlayer.handlePrepare` si ricollega solo se il collegamento è fallito. `HomeCheckKt`: 3,1 s.
- `AudioEngine`: prima del primo tempo vero dell'uscita (`timed`, al massimo `UNTIMED_GRACE_US` = 5 s) un ritardo
  stimato non fa saltare niente, e quello che il primo tempo vero rivela si tratta come all'avvio (`lateUs`). Un
  Bluetooth sospeso (autoradio dopo una pausa) faceva saltare 240–300 ms subito dopo l'inizio: `StartCheckKt`, caso
  "Bluetooth dell'auto lento a ripartire" (uscita ferma 1,5 s), ora niente saltato con Android 11 e 12.
- Telefono: avvisi sopra il lettore a schermo intero, errori 10 s con la ×; benvenuto nel modello
  (`welcomePage`, regge a rotazione e lingua); "Togli dal telefono" guarda le impostazioni salvate; la notifica apre
  il lettore solo alla prima `onCreate`; `RemoteLink` rilegge la coda della cassa a ogni collegamento; Casuale,
  Ripeti, Testo e Coda sono `IconToggleButton` (TalkBack); "Suona su" non c'è col server sul telefono
  (`canPlayElsewhere`); un server trovato in rete diverso da quello salvato non riceve il token (`choose`).
- Server sul telefono, app: download uno alla volta (`Mutex`), l'estrazione si ferma ad "Annulla", a download finito
  "Controllo e preparo Music Assistant…"; se non parte la Home dice perché (`phoneServerFailure`) con "Riprova", e
  `XonosApp` smette di riavviarlo dopo 3 avvii falliti di fila (`AUTO_STARTS`; prima ogni 20 s per sempre); si ferma
  quando si passa a un altro Music Assistant; dopo l'uscita di Python Xonos chiude il tubo (2 s) e lo stato di un
  processo vecchio non tocca quello nuovo; `stop()` manda un SIGKILL vero con `Os.kill` (il pid da
  `Process.toString()`, "Process[pid=…": su Android `destroyForcibly()` è un altro SIGTERM). Android 10:
  `requestLegacyExternalStorage`.
- Server sul telefono, pacchetto 2.10.8-6: le righe per Xonos con una write sola (`_line`: con `-u`/PYTHONUNBUFFERED
  `print()` scrive testo e a capo in due volte, e una riga del registro finiva in mezzo: in locale 5608 righe
  rovinate su 20000, poi nessuna; Xonos restava 180 s su "Avvio…"); l'uscita dei programmi Linux che nessuno legge va
  a /dev/null (PulseAudio la ereditava e teneva aperto il tubo dopo Python); il flusso di Spotify ripete il passo
  finale con l'errore (`xonos_finish_retry`) invece di chiudersi e cancellare l'abbinamento di Soloist; all'avvio una
  prova di ptrace (`_ptrace_refused`: proot con `pactl --version`, cerca "ptrace" nell'errore, il messaggio di
  `tracee/event.c` è "ptrace(TRACEME)"): se negato `XONOS_PROOT_ERROR=ptrace`, niente Soloist (prima lo scaricava e
  buttava a ogni tentativo), riga nel registro e passo `xonos_soloist_blocked` nel flusso.
- Auto: menu e ricerca aspettano il collegamento (`awaitConnected`, 20 s) e se non arriva, collegati, si chiede
  all'auto di rileggere la radice (`notifyChildrenChanged`); col server sul telefono l'errore dice che parte, va
  aggiornato o perché non è partito (`phoneServerProblem`); gli errori di play e dei comandi vanno alla sessione
  (`MaPlayer.onFailure` → `MediaSession.sendError`, Media3 1.11, `@UnstableApi`).
- Play dopo una pausa (Soloist 7 s): Music Assistant risponde a `player_queues/play` solo quando la musica parte.
  `getPlaceholderState` dà BUFFERING finché un play aspetta (rotella invece di "sta suonando"), i 3 s di attesa
  dell'effetto contano dalla risposta (`COMMAND_CAP_MS` 60 s in ogni caso), un secondo play mentre parte non manda
  niente, una pausa mentre parte manda `stop` (in Music Assistant `_handle_stop` aspetta la fine dell'avvio, `pause`
  no). La ripresa dopo un calo di rete non parte se un'uscita esterna si è staccata dopo l'ultima musica
  (`outputGoneAt`) o se il server è cambiato (`Drop.server`).
- Dalla revisione delle modifiche e dal percorso di chi reinstalla (due giri con verificatori avversari):
  - Ripresa dopo un calo: il server si riconosce dal `server_id` (`ServerInfo.id`, lo stesso da casa e da fuori), non
    dall'indirizzo: uscendo di casa la ripresa sarebbe saltata.
  - Auto: niente attese del menu se il problema non passa da solo (`LASTING`: token, versione, indirizzo...), col
    server sul telefono da aggiornare o fermo, o dopo un'attesa già andata a vuoto; i Generi restano nella radice se
    il conteggio fallisce senza collegamento (spariscono solo se Music Assistant rifiuta il comando); mentre la musica
    deve partire si tiene solo il processore (il Wi-Fi lock si libera).
  - Uscita in uso staccata (`BECOMING_NOISY`): `AudioEngine.silence()`, l'audio già ricevuto resta zitto fino al
    prossimo play (`unsilence` da `onPlayWhenReadyChanged`) o a uno stream nuovo; senza rete il buffer (30 s) usciva
    dall'altoparlante. `SilenceCheckKt`. Decoder guasto due volte in un secondo: si riprova dopo un secondo
    (`decoderBroken`; con Sendspin il flusso è continuo). `DecoderCheckKt`: prima 1,0 s di musica su 6, ora 4,0.
  - Home e Libreria si ricaricano all'evento `music_sync_completed` (Music Assistant ha finito di leggere la libreria:
    67 ms dopo `music/sync` nella 2.10.8, `SyncEventCheckKt`); "Aggiungi un servizio" nella Home vuota apre la scelta.
  - Server sul telefono: schermo acceso (`KeepScreenOn` in Platform.kt) finché la scheda scarica, prepara o controlla;
    l'attesa dell'avvio conta solo il tempo passato davvero (a schermo spento Android congela l'app); la cartella Music
    del profilo (`XONOS_MUSIC_DIR`, in un profilo secondario non è /storage/emulated/0); testo per
    `music_directory_not_found`; myCar che chiede l'account fa ripartire il server (dalla 0.1.55 `keeper.touch(ACCOUNT)`).
  - Flussi sul server del telefono (`_flows` in prepare.py): `IDLE_FLOW_TTL` 3 ore; `config/flows/get` dà ancora
    l'ultimo passo dei 16 flussi finiti più recenti (prima "Unknown (or finished) setup flow" a chi tornava dal
    browser; con gli altri Music Assistant l'app lo dice a parole, `ENDED_AWAY`). Spotify: passo `xonos_finishing`
    ("Avvio di Spotify…") prima di `finish`, e se l'errore dice che il token non vale più (`refresh_token_invalid`,
    `invalid_grant`, `revoked`) il riprova rifà l'accesso nel browser. Descrizioni selezionabili, avanzamento in Markdown.
    Account non scritto nella User Management dell'app Spotify della persona (Development Mode: il proprietario e altri
    4): l'accesso riesce, poi `/v1/me` risponde 403 con "registered" nel testo e Music Assistant saltava il controllo.
    Ora il passo `xonos_user_not_registered` spiega cosa fare e, ad Avanti, ricontrolla con lo stesso token
    (`_xonos_verify_account`). Non provato con Spotify vero (il testo del 403 è quello che riportano gli sviluppatori).
    I testi di Soloist che Music Assistant non traduce in italiano (35) sono in `server/ma/ma-strings.json`: `_texts`
    li unisce solo per voci che Music Assistant ha in inglese (sennò si ferma).
    Indietro o "Annulla" in un flusso andato oltre il primo passo prima chiede conferma (`FlowPage.confirmLeave`,
    `ServicesModel.asksBeforeLeaving`; mentre si chiede indietro chiude solo la domanda, si esce con Interrompi; l'uscita
    da un passo progress non conta, la fa il server): con Spotify buttava Client ID e accessi. Se
    il flusso finisce mentre si chiede, la domanda si chiude e "Interrompi" esce come dalla fine (`close`).
    `ServicesCheckKt`, scena `flow-leave` di `tools/screens`.
  - Correzioni alle correzioni: tornando al server salvato in `choose` tornano token e accesso; avvisi sopra il
    lettore solo se si vede; "Riprova" con `phoneServerRetrying`; `forgetServer` solo se cambia l'indirizzo di casa,
    e tiene la pagina delle Impostazioni in qualsiasi scheda; `MaRepository.release()` mette Connecting (il prossimo
    Connected si vede); Ripeti dice a TalkBack quale modo (tutti i brani / un brano).
- Auto (dal percorso in auto): Media3 taglia a 256 KB l'elenco per i browser legacy come Gearslip
  (`truncateListBySize` in `MediaLibraryServiceLegacyStub`, `TRANSACTION_SIZE_LIMIT_IN_BYTES`): oltre 150 voci
  (`Menu.PART`) un elenco diventa cartelle `part|<k>|<cartella>` ("1–150"...), con voci dagli stessi id dell'elenco
  intero (`LongListCheckKt`: 2880 brani, 20 cartelle). La ricerca chiede sempre di nuovo (`fresh`). La stessa voce
  toccata di nuovo mentre parte non manda un secondo play_media (`lastChoice`: aspetta il primo; per le ricerche a
  voce conta la frase, perché l'id è vuoto; uno stop lo azzera, una pausa no: il play del nuovo tocco la toglie).
  Nel lettore:
  indietro con un salto in corso passa da `skip`; pausa durante un salto → stop dopo il salto (`pauseAfterSkip`);
  `pauseFromSystem`/`resumeFromSystem` come pausa e play della persona; pausa o stop voluti tolgono la ripresa
  automatica; pausa non arrivata per la rete → `onPauseLost` → `engine.silence()` (torna su solo con un play
  USER_REQUEST); uscita esterna staccata mentre la musica parte → silenzio e pausa; i salti falliti vanno a
  `onFailure`.
- Proposte non fatte: il backup di Android porta con sé token e dati di Music Assistant (nessun `allowBackup`): da
  decidere. (PulseAudio con memfd: fatto nella 0.1.55, sotto.)

## Server più leggero (0.1.55, ramo `claude/server-leggero`, pacchetto 2.10.8-10)

Dal registro dell'utente con la 0.1.53 (3 novembre 2026): il server costava il 50-75% di un core mentre suonava
Spotify (circa 370 s di processore in 12 minuti); chiusa l'app dai Recenti restava acceso, il servizio lasciava il
primo piano e alle 05:11 Android uccideva Python per "excessive cpu" (38% in 5 minuti, il limite è 25%); Spotify ha
bloccato il Music Assistant del telefono per un'ora (Retry-After 3555 s, anche Xonos dentro myCar); aiosendspin dice
che il client Sendspin è "non-compliant" (in chiaro, tollerato solo in "transition mode"); il registro di Music
Assistant finiva nel logcat a livello INFO (titoli, id di Spotify, nome utente). Un'analisi (5 aree, un verificatore
per area) e una revisione avversaria; analisi in `scratchpad/analisi-ottimizza` della sessione (non nel repository).
- **Ciclo di vita** (`ServerKeeper`): bisogni SCREEN (un'Activity aperta; 3 min dopo, 15 durante un flusso di
  configurazione, `PhoneModel.inSetupFlow`: accesso a Spotify nel browser, abbinamento di Soloist nell'app Spotify),
  PLAYING (il test di Media3: playWhenReady e READY/BUFFERING; 8 min, dentro i 10 in cui Media3 tiene il servizio in
  primo piano dopo una pausa, così l'arresto non trova il processo congelato), CAR (un controller esterno, non Xonos
  né SystemUI; i browser vecchi come Gearslip non dicono quando se ne vanno: `onUnbind` dell'azione
  MediaBrowserService; 2 min), MYCAR (`MyCarBridge` legato; 1 min), ACCOUNT (2 min). Chiusa dai Recenti: SCREEN a 0
  (`onTaskRemoved`). Il server si ferma quando tutti sono scaduti; start e stop uno alla volta. Niente più avvio a ogni
  creazione del processo (anche per una copertina chiesta da Gearslip). Riavvio quando serve: play, ripresa, salti e
  scelte dall'auto aspettano il server (`MaPlayer.wake`, 60 s; pausa e stop no), il menu dell'auto 45 s, myCar riceve
  NO_ANSWER e riprova. Android (da AOSP, non verificato qui): un'app in background senza servizio in primo piano viene
  congelata dopo circa 10 s; i processi figli (PhantomProcessList) si controllano ogni 5 minuti, limiti 25/25/10/2%
  di un core.
- **Python** (`xonos_server.py`): sullo stderr solo le righe del logger di Xonos (`XONOS_LOG <livello> <testo>`), il
  resto solo in musicassistant.log (un Filter: MA sposta gli handler in un QueueListener che ignora i livelli). 12 s
  dopo SIGTERM esce da solo (`xonos-stop`), e si ferma se l'app non c'è più (getppid cambia). All'avvio una riga coi
  cgroup di Python e dell'app (se uguali, congelando l'app si congela anche il server) e «proot: seccomp lo aiuta /
  NON lo aiuta» (`proot -v 1` nella prova di ptrace: senza seccomp ogni chiamata di sistema si ferma in proot).
- **Processore nel registro**: «Processore negli ultimi 60 s: python N%, soloist N%, proot[soloist] N% (N risvegli/s),
  pulseaudio N%, ffmpeg N%, app N%» ("app" solo nella build di prova: nella release /proc dell'app è nascosto a Python) ogni minuto se gira un programma Linux o il totale è almeno 5%, sennò ogni 15
  minuti (il costo a riposo). Sopra il 20% di Python (al massimo ogni 10 minuti) una riga «Python al N% …»: thread
  (da /proc/self/task, non pthread_getcpuclockid, che su bionic con un thread finito chiude il processo), lavori di
  Music Assistant in corso (solo il tipo, mai i nomi), dove sta il ciclo (occhiate ogni 20 ms per 4 s).
- **PulseAudio con memoria condivisa** (`rootfs.py`: `enable-shm = yes`, `enable-memfd = yes`): con memfd (niente
  /dev/shm) lo srbchannel porta l'audio fra Soloist e PulseAudio senza sendto/recvmsg, che proot intercetta. Provato in
  locale in un chroot (memfd negoziato, srbchannel acceso); sull'emulatore la prova `pulse-memfd` (pacat a 20 ms, con e
  senza memoria condivisa: processore, risvegli di proot, righe dell'accordo). PulseAudio parte a livello debug e le
  righe dell'accordo (tlength/minreq, latenza, SHM, srbchannel) vanno a INFO; oltre 1200 righe in un minuto passa a
  info col socket dei comandi (a ogni "underrun" ne scrive una).
- **Proxy Sendspin senza compressione** (`sendspin_proxy.py`, `compress=False`): OkHttp offre permessage-deflate e
  aiohttp comprimeva ogni pezzo di PCM da 25 ms sul ciclo di Music Assistant (e Xonos lo decomprimeva).
- **Spotify** (`_spotify_limits`): durante un blocco lungo (Retry-After oltre 60 s) anche le chiamate della
  riproduzione (BYPASS_THROTTLER) si fermano subito, e fuori dal blocco prendono un posto nel limite (prima lo
  saltavano: suonare un artista non in cache erano circa 3 richieste per album senza freni); il rinnovo del token
  rifiutato con 429 o 5xx è temporaneo (backport della 2.11: prima diventava LoginFailed e il servizio si scaricava
  per sempre); il blocco si salva in `.xonos-spotify-block-<istanza>` (massimo 3 ore, con l'impronta del Client ID) e
  al riavvio il servizio si carica con l'account salvato senza chiamare /me; un WARNING per blocco con le richieste
  degli ultimi 5 minuti per tipo e per chi (bg, play, user), e una riga INFO se sono più di 100 in 5 minuti; il
  messaggio `xonos_rate_limited` dice quanti minuti mancano (9 lingue); ricerca con limite 10 per tipo (una richiesta
  invece di tre). Il blocco si misura con CLOCK_BOOTTIME (`_xonos_clock`: time.monotonic su Android si ferma col
  telefono in sospensione); un altro Client ID cancella anche il blocco in memoria (`xonos_mark`); l'account salvato è
  provvisorio finché /me non risponde (`_xonos_user_unconfirmed`). Con la riproduzione nel limite il primo play di una
  playlist grande non in cache può durare di più: col server sul telefono `Library.playTimeoutMs` è 180 s.
- **App**: la pagina dell'artista e il menu dell'auto non scaricano più tutti i brani all'apertura (cartella
  «Tutti i brani» caricata quando si apre: `ArtistPage.tracks` null = non ancora); la ricerca in tutti i servizi parte
  dopo 1 s senza scrivere (la libreria sempre dopo 350 ms). Sendspin: `Identity.modernWire` (server sul telefono o
  Music Assistant 2.10.8 o più nuovo) toglie `supported_commands` dal saluto e lo `state` in testa a client/state;
  `server/error` (Music Assistant che accetta solo lettori cifrati) finisce con un motivo chiaro e riprova dopo 5
  minuti; dal motore di myCar la socket chiusa al timeout del saluto e i messaggi di una sessione vecchia ignorati.
- **Sendspin cifrato, non fatto**: Music Assistant 2.10.8 accetta i lettori in chiaro solo con `allow_legacy_clients`
  (nascosta, di serie accesa, "will be removed in a future release"). Un lettore conforme fa client/init con una
  chiave X25519 (che diventa il suo client_id), l'handshake Noise_KKpsk2 (25519_AESGCM_SHA256), la PSK "Sentinel"
  per gli ospiti, frame binari cifrati, intestazione audio di 13 byte. Su Android X25519 c'è solo dall'API 33 (minSdk
  26): Bouncy Castle o una versione propria. Cambia una volta l'id del lettore (coda e impostazioni del telefono da
  capo su ogni Music Assistant) e va fatto anche in myCar. Il server sul telefono non ne ha bisogno (aiosendspin
  10.2.1 fissato). Dettagli in `sendspin.md` dell'analisi; da decidere con l'utente.
- **Dalla revisione avversaria** (4 aree, un verificatore per area): ffmpeg delle copertine (`ffmpeg_image`) ereditava
  lo stderr di Python e un suo errore portava nel logcat l'indirizzo WebDAV con utente e password e il percorso del
  brano: ora i programmi avviati col linker senza stderr vanno in /dev/null, e `ServerLines` maschera gli indirizzi
  (`<url>`); `logging.raiseExceptions = False` e le eccezioni non prese (thread, main, unraisable) solo nel file; il
  campionatore del profilo con intervallo variabile (si agganciava al ciclo e lo vedeva fermo); la riga dei cgroup nella
  release giudica dal gruppo di Python; la guardia dei 12 s anche dopo failed/stopped. App: `MaPlayer.wake` dice se il
  server può partire (sennò errore subito come prima) e l'attesa si ferma se il server finisce in FAILED; nessun errore
  mostrato dopo una pausa o uno stop della persona; `PhoneModel.keepServer` prima degli avvii diretti (download, Riprova);
  attesa del lettore 60 s col server sul telefono; in SendspinClient la sessione si assegna solo se il ciclo è ancora
  attivo (un ciclo vecchio cancellato poteva far ignorare tutti i messaggi di quello nuovo).
- **Da portare in myCar**: `Logged` e i log del motore, `MaPlayer.wake` (no-op), `awaitReady` che dà Boolean, Menu
  dell'artista, SendspinClient (`modernWire`, `server/error`, Outcome.kind). La riga del CLAUDE.md di myCar che dice
  che Soloist «non gira sul telefono» è superata (gira sotto proot nel server di Xonos).
- Verificato in CI (Server MA di 8d3880a, emulatore Android 14 x86_64, 17 prove su 17): `pulse-memfd` con pacat a 20 ms
  senza memoria condivisa proot[pulseaudio] 207 risvegli/s e proot[pacat] 265, con memfd 22 e 0 ("Negotiated SHM type:
  shared memfd", "Client enabled srbchannel"); `spotify-blocco` (429 con Retry-After 3555: "59 minuti", la
  riproduzione non chiama il servizio, un blocco breve non la ferma); `profilo` (il ciclo occupato a scrivere JSON si
  vede); seccomp aiuta proot; Python è nel cgroup dell'app (`0::/uid_…/pid_<app>`): congelando l'app si congela anche
  il server; nel logcat della release solo stati e righe di Xonos (guardia `privacy()` passata). `soloist ctl --help`:
  status, now, queue, trace, play, pause, next, prev, seek, volume, shuffle, repeat, add-to-queue, activate,
  deactivate; nessuna opzione per non annunciarsi in rete. Sul banco JVM con il Music Assistant in Docker: PlayCheck
  (anche con `MODERN=1`: Music Assistant non segnala più supported_commands né lo state in testa, resta solo
  "connected unencrypted"), PhoneCheck, MenuCheck (l'artista ha «All tracks», 28 brani caricati all'apertura),
  LongListCheck, SearchCheck.
- Non provato: tutto sul telefono (arresto e riavvio veri, Gearslip che aspetta il menu, memfd sotto GrapheneOS, il
  peso del processore dopo), Spotify vero (429, rinnovo del token), un Music Assistant con `allow_legacy_clients` spento.

## Precarico e salti (0.1.56, ramo `claude/precarico`, pacchetto 2.10.8-11)

Dal registro dell'utente con la 0.1.55 (3 novembre 2026, Spotify vero, rete mobile con Tailscale): la modalità
Spotify Connect funziona (Soloist "restoring session", "became active device", play(uri) sulla sessione accesa); il
salto si sente 1,64–1,83 s dopo il tocco (la riga «musica fuori» segna la scrittura, non l'udito): 0,25 s raccolta
dei tocchi, circa 1,0 s il server, di cui 0,75–0,93 s Soloist che carica il brano («il brano suona»), 0,17 s di
margine Sendspin, circa 0,2 s l'uscita nuova che dà il primo tempo vero. Il primo secondo intero arriva in 0,02 s
dopo il cambio: la soglia di 1 s di Music Assistant non pesa più. Processore mentre suona: python 17–23%, soloist
17–28%, pulseaudio 9–10%, proot[pulseaudio] 3–4% (circa 280 risvegli/s anche con memfd e srbchannel negoziati),
proot[soloist] 3–6%, ffmpeg 3–4%. Il blocco di un'ora di Spotify (0.1.53) era partito aprendo un artista. Analisi
(4 aree e un critico) in `scratchpad/analisi-ottimizza/dopo-0155-*.md` della sessione.
- **Precarico** (`_soloist_preload` in prepare.py; voluto dall'utente: "quando inizio un brano, Soloist deve subito
  scaricare quello dopo"). Soloist ha `add_to_queue`, `skip_next`, `get_queue` (risposta: evento `queue_changed` con le
  voci context/queue/autoplay); niente comandi per togliere dalla coda né per precaricare. 1 s dopo l'inizio di un
  brano in modalità Connect `_xonos_preload` trova il brano dopo di Music Assistant (`_xonos_next_uri`:
  `player_queues.get_next_item`, niente con ripeti uno, solo brani Spotify di questa istanza) e, se la coda di Soloist
  è vuota, lo mette in coda (una voce alla volta, `_xonos_queued_uri`). `xonos_mode()`: «ripresa» (stesso brano),
  «pronto» (a fine brano Soloist è già passato da solo al brano in coda: seek(0) e resume, niente play), «coda» (il
  brano chiesto è quello in coda ed è il primo: `skip_next` invece di play(uri); se finisce altrove o non si muove in
  2 s, play(uri); dopo `_XONOS_TRIES` fallimenti niente precarico per la sessione), «salto» (play(uri)). Una voce
  rimasta in coda (salto altrove) Soloist la suona alla fine del brano dopo: la fine si riconosce come prima e si passa
  al brano vero; finché c'è, niente nuovo precarico. L'app Spotify mostra il brano in coda sul dispositivo «Xonos».
  `_XONOS_PRELOAD` lo spegne. Righe: «avanti col brano in coda (precaricato) in N s», «brano dopo già pronto in
  Soloist, ripresa in N s», «il brano dopo è nella coda di Soloist», «dentro il salto: +0.07 brano, +0.62 suona …;
  PulseAudio: N ms all'inizio, audio nuovo da +N; proot N risvegli». **Non provato con Spotify vero**: che il brano in
  coda sia davvero scaricato prima (lo dirà la riga «avanti col brano in coda» rispetto a «salto sulla sessione
  accesa»), che `play(uri)` lasci la coda, che `skip_next` vada senza activate.
- Server: `REALTIME_COLD_START_BANK` da 5 a 2 s sul telefono (Music Assistant aspettava 5 s di audio quando al brano
  mancava meno di un minuto: ripresa o salto nell'ultimo minuto e brani corti, circa 3,5 s in più con Soloist a 1,1x);
  play/skip_next a Soloist subito dopo la pausa e lo svuotamento del tubo insieme (col sink sospeso); ffmpeg con
  `-flush_packets 0` per i pezzi da 1 s; «brano finito» con la durata attesa. Il finto Soloist fa coda, skip_next,
  get_queue e non scrive nel tubo col sink sospeso; autotest: casi del precarico in `soloist-sessione`,
  `soloist-brano-dopo` (la scelta del brano dopo col codice vero di Music Assistant), `pulse-livello`.
- App: `AudioEngine` misura il ritardo dell'uscita dopo il buffer al primo tempo vero e, su un'uscita nuova dello stesso
  dispositivo (Android 12+, misura di meno di 10 minuti), non aspetta più il primo tempo vero scrivendo silenzio
  (`prime()`): parte dalla stima e corregge piano in tutte e due le direzioni (`StartCheckKt`: altoparlante da 215 a
  0 ms). Righe: «Avvio a N ms dal momento giusto, si sente fra N ms», «Salto: musica udibile N ms dopo il tocco».
  `SkipPlan`: avanti `Jump(showing+1)` con ogni ripeti, a fine coda ripeti tutto `Jump(0)`, indietro
  `Jump(max(showing-1, 0))` (come Music Assistant; niente più l'attesa di 1 s di next/previous in quei casi).
  Sendspin diretto col server sul telefono (`Identity.direct`, 127.0.0.1:8927 di aiosendspin, senza il proxy
  `/sendspin` che rimandava ogni pezzo da 25 ms attraverso una seconda WebSocket in Python): all'avvio la porta si
  riprova ogni 500 ms per 20 s, poi `/sendspin`; una risposta HTTP sulla porta o la porta chiusa: proxy finché il
  servizio è acceso. In Docker Python dall'8,6 al 6,5% (lì il proxy comprime ancora). myCar resta sul proxy
  (`MyCarBridge` accetta solo la porta di Music Assistant). PlayCheck: `DIRECT=1`, `DIRECT_PORT`, volume e muto.
- proot: `filter_ioctl` in `app/native/proot.sh` (awk, deterministico, si ferma se il sorgente non è quello atteso;
  `proot.sh --correzioni <src>` applica solo le correzioni al sorgente): il filtro seccomp guarda anche il comando di
  ioctl e ferma il programma solo per SIOCGIFINDEX, FICLONE e i comandi del terminale (TCSETS+2, TCGETS2, TCSETS2…);
  tutti gli altri (FIONREAD di PulseAudio) vanno dritti al kernel. Sull'host x86_64: FIONREAD da 2 fermate e 79,5 µs a
  0 e 0,41 µs. CI "Soloist": `tools/soloist/ioctl-test.c` (fermate per ioctl con getrusage), SIOCGIFINDEX in
  ifaddrs-test, `proot -v 1` con l'accelerazione; ora lo script dell'emulatore esce con 1 se un controllo fallisce.
  Le impronte di libproot.so cambiano: dopo la release lanciare "Riproducibile". La frase «il proot di Termux
  intercetta anche … ioctl» vale ora solo per quei comandi.
- Dalla revisione avversaria (4 aree, un verificatore per area; proot pulito): dopo `add_to_queue` l'elenco della coda
  di prima si dimentica (`_xonos_upcoming = None`: un avanti subito dopo faceva play e lasciava il brano in coda); un
  brano che Soloist ricomincia alla sua fine (la copia in coda, stesso uri) è finito, invece di altri 5 s del suo inizio
  fino a `_xonos_overrun`: da un track_changed allo stesso uri vicino alla fine (`_xonos_track_restarted`) o da una
  posizione tornata sotto i 3 s (`_xonos_restarted`: conta la posizione più avanti del brano fuori dai cambi, o l'audio
  letto se le posizioni arrivano di rado e davanti c'erano almeno 15 s, `_XONOS_READ_FLOOR_S`), sempre con almeno metà
  dell'audio del brano letto (non il tempo: Soloist scrive in anticipo e il primo secondo arriva tutto insieme); casi
  pre8 e pre9 dell'autotest (pre9: il finto coi brani "sparse" manda la posizione solo coi cambi di stato e passa alla
  copia senza track_changed); AudioEngine: la riga
  d'avvio una volta per uscita (`startLogged`: con la rete ferma all'avvio 163 righe, ora 4) e un anticipo scoperto al
  primo tempo vero dopo una partenza a stima si tiene e si recupera piano (`lateUs` anche negativo) invece di 449 ms di
  silenzio in mezzo alla musica; Sendspin diretto solo se il pacchetto del server è installato (un altro Music Assistant
  a 127.0.0.1:8095 con un tunnel aspettava 20 s). Da misurare sul telefono: a fine brano col brano dopo in coda si può
  perdere la coda del brano che finisce (il tubo, 0,19 s, o i 2 s di PulseAudio): lo dice «brano finito … (atteso …)».
- Verificato in CI (Server MA, emulatore Android 14 x86_64): 19 prove su 19; col finto Soloist primo audio «Connect
  avanti in coda» 0,29 s contro «Connect salto lento» 0,83 s (play di un brano non in coda, 600 ms di caricamento
  finto), «Connect brano dopo pronto» 0,04–0,06 s; pre8 finito dal track_changed, pre9 dall'audio letto (15,5 s su
  16, «over at its end»); `pulse-livello` circa 1,96–1,99 s nel PulseAudio con pacat. Workflow
  "Soloist": FIONREAD 3,3 µs e 0 fermate in proot, TCGETS2 99,7 µs e 2 fermate, SIOCGIFINDEX ancora tradotto,
  accelerazione seccomp accesa. Una revisione avversaria del controllo del brano ripartito (3 angoli, un verificatore
  per problema) ha confermato solo il caso delle posizioni rare (corretto sopra; nella CI di prima nessun caso passava
  da `_xonos_restarted`); scartati il picco del brano di prima (ora azzerato comunque a ogni cambio), un track_changed
  ripetuto alla riconnessione (lo manda solo il finto) e la soglia di metà audio coi brani corti.
- Da portare in myCar (dopo che il suo motore ha quello della 0.1.53–0.1.55): AudioEngine (misura del ritardo), SkipPlan,
  SkipTrace.heard. Il resto è sul server.
- Da decidere con l'utente (dall'analisi): primo tocco mandato subito (−0,25 s sul tocco singolo, +0,6–0,9 s su più
  tocchi veloci), brano vecchio zitto al tocco, qualità Spotify "molto alta" invece di "senza perdita" (si prova dalle
  impostazioni del servizio, senza aggiornare).

## Avvio paziente (0.1.57, ramo `claude/avvio-paziente`, pacchetto 2.10.8-12)

Dal registro dell'utente con la 0.1.56 (3 novembre 2026, sera; l'utente: "un passo indietro"): l'avvio in modalità
Spotify Connect non riusciva mai, la modalità si spegneva per 30 minuti e ogni avanti ripartiva da capo (7,2-7,9 s dal
tocco, contro 0,7-1,1 s dei salti sulla sessione accesa nella 0.1.55). Il precarico non è mai partito (vive solo in
modalità Spotify Connect). Analisi (3 filoni, un verificatore per proposta) in `scratchpad/log-0156.txt` e nel risultato
del workflow `indagine-0157` della sessione.
- **Perché**: il Soloist vero dice il brano chiesto (track_changed) solo quando ne ha l'audio; un Soloist appena partito ci
  mette 5,2-5,5 s dopo l'accesso (7 avvii su 7, tutti uguali), mentre `_xonos_connect_play` aspettava `_JUMP_TIMEOUT_S`
  (5 s) dal play. Subito dopo il play Soloist manda uno stato "playing" senza il brano e la conferma («dentro l'avvio (non
  riuscito): +0.01 suona, +0.06 posizione 0.0 s, +0.06 conferma; PulseAudio: nessun flusso»). Nella 0.1.55 era andata per
  caso: Soloist riprendeva lo stesso brano dell'ultima volta e lo diceva subito (l'attesa del caricamento finiva nel
  `_cold_seek`, che ha 15 s). Lo stato "playing" arriva a ogni avvio insieme a "became active device": non distingue un
  Soloist che carica da uno bloccato (scartato dal verificatore).
- **Fatto**: `_XONOS_CONNECT_START_S` (8 s dal play) per il primo brano di un Soloist in modalità Spotify Connect; i cambi
  sulla sessione accesa restano a 5 s / 8 s. Se scade con Soloist acceso (`_xonos_slow_start`), la modalità Spotify Connect si
  ferma subito (`_xonos_block_connect`, prima del ripiego): dopo 8 s il ripiego (circa 7 s a freddo) può non entrare nei 15 s
  che Music Assistant dà al buffer (`BUFFER_READY_TIMEOUT`), e Music Assistant lo cancellerebbe prima che il blocco venga
  messo: ogni brano avrebbe riprovato e fallito. Se poi fallisce da sé anche il processo per brano (brano non
  disponibile, niente rete) il blocco si toglie (`undo_block`: non è colpa della modalità Spotify Connect); resta se Music
  Assistant ha cancellato il ripiego. Gli altri fallimenti (accesso, processo uscito) bloccano come prima solo se poi un
  processo per brano parte. Non fatto (raro): una cancellazione di Music Assistant dentro gli 8 s, dopo un salto fallito
  sulla sessione accesa, non mette il blocco. Con il Soloist vero un primo brano che non parte costa 8 s più un avvio da
  capo (oggi 6-7 s): sopra i 15 s di Music Assistant quando un altro servizio può cercare il brano (sennò 30 s).
- **I 5 s a freddo** (nella 0.1.53 "il brano suona" era 0,55-0,83 s): non dimostrato. Con glibc 2.39 e un DNS finto
  (`scratchpad/dnsdrop/run.sh`): se si perde la seconda delle due domande che glibc manda insieme (A e AAAA) la risposta
  arriva dopo 5,11 s, con `options timeout:2 single-request-reopen` in 0,11 s; un primo server muto 5,08 s → 2,07 s con
  `timeout:2`; AAAA mai risposta 15 s → 2 s; con un server sano 0,07 s in tutti i casi. Contro: l'accesso a Spotify di un
  processo nuovo (anche lui con una ricerca DNS) dura sempre 0,8-1,2 s, e durante l'attesa proot conta 336 risvegli/s
  (Soloist lavora). Altra pista: dalla 0.1.54 Soloist trova nei dati una sessione Spotify Connect da ripristinare
  ("restoring session"), che la 0.1.53 non aveva. Fatto: `PhoneServer.writeDns` scrive `options timeout:2 attempts:2
  single-request-reopen` (con single-request-reopen glibc manda A e AAAA uno dopo l'altro: un viaggio in più per ogni nome
  nuovo) e in testa `# xonos: rete Wi-Fi+VPN, via IPv6 predefinita sì, DNS della rete 1 IPv4 e 0 IPv6` (tipi e
  numeri, mai indirizzi; glibc salta la riga; con una VPN le vie sono quelle della VPN), riscritto solo se cambia; Music Assistant la mette nella riga «Soloist: parte
  da capo (controllo del programma N s; rete …, opzioni del DNS …)» (`_xonos_network`). Dal prossimo registro: se «il brano
  suona» a freddo scende sotto 1-2 s era il DNS; se no, la prossima prova è `--verbose` di Soloist nei 15 s dopo l'avvio
  (costo da misurare: le sue righe arrivano a Python per tutta la sessione) o i dati della sessione ripristinata.
- **Avanti dall'ultimo brano della coda** (19:39 nel registro: un brano da solo, 18 tocchi «deciso da Music Assistant»):
  `SkipPlan.next` dà `Stay` quando il brano mostrato è l'ultimo della coda e ripeti non è "tutto": next di Music Assistant lì
  non fa niente (`_get_next_index` con is_skip dà None anche con ripeti uno; l'autoplay riempie la coda solo al cambio di
  brano) e il tocco teneva il lettore fermo 3 s ad aspettare. Next resta per una coda che sembra più corta del brano
  mostrato e per una coda senza brano in corso. Non fatto (proposto): il tasto avanti spento a fine coda (va calcolato anche
  sullo stato segnaposto di Media3 durante un salto, sennò si spegne per 7-10 s), e chiedere all'utente se un brano da solo
  debba continuare (autoplay di Music Assistant). `SkipCheck`: 48 prove (SkipPlan 38).
- **Autotest**: il finto Soloist ha `XONOS_FAKE_COLD_MS` (il primo play di un Soloist in modalità Spotify Connect: subito lo
  stato "playing" senza brano e la conferma, il brano e l'audio dopo tanto) e `XONOS_FAKE_STUCK` (mai). In `soloist-sessione`
  `_cold_cases`, coi tempi veri di Xonos: avvio a freddo di 5,5 s che resta in modalità Spotify Connect, salto subito dopo
  sulla stessa sessione, primo brano che non parte (modalità ferma prima del ripiego, dall'ordine delle righe del
  registro; il ripiego del finto parte subito, quindi il tempo non dice niente dei 15 s), e lo stesso con un processo per
  brano che non entra (`XONOS_FAKE_SINGLE_FAIL`: il blocco si toglie). Le prove di prima
  lasciavano `_XONOS_SWITCH_S`/`_JUMP_TIMEOUT_S` a 2 s anche per il precarico: ora si rimettono dopo la prova del salto
  rifiutato.
- **Riproducibile** per la 0.1.56 (proot col filtro di ioctl): identica, F-Droid può pubblicarla con la nostra firma.
- Verificato in CI (Server MA, emulatore Android 14 x86_64, 19 prove su 19): «Connect da capo a freddo» 5,85 s (resta in
  modalità Spotify Connect), «Connect salto dopo un avvio a freddo» 0,27 s sulla stessa sessione, «Connect che non parte,
  ripiego» 8,69 s; il resto come nella 0.1.56.
- Da portare in myCar: `SkipPlan` (Stay a fine coda), insieme al resto di 0.1.53-0.1.56.

## Home «Per te» (0.1.58, ramo `claude/home-per-te`)

L'utente: "Lavora su grafica app, playlist e home, deve suggerire delle playlist in base alle canzoni ascoltate, ai
generi, e nuove scoperte, e anche un riprendi da dove hai lasciato … pensando in grande". Scelte dell'utente: fonti anche
MusicBrainz/ListenBrainz e Last.fm con la sua chiave gratuita; cronologia degli ascolti di un anno (telefono, auto, myCar);
scoperte sia novità dei suoi artisti sia artisti nuovi simili; aspetto scuro coi colori delle copertine. Il piano intero, in
7 tappe, è in `docs/per-te-piano.md` (difetti trovati dai giudici in fondo). La 0.1.58 è la tappa 1 più il cuore visivo
della 2; è solo app (pacchetto del server invariato, 2.10.8-12).
- **Home**: testata col saluto e la data; «Riprendi» (`hero_resume`): dalla coda del telefono di Music Assistant
  (`player_queues/get`, posizione e brano) o, se il server è fermo o la coda è sparita, dalla copia `last-listen.json`
  scritta da `Listening` solo per una coda sentita suonare in questo processo (Music Assistant all'avvio può ridare una coda
  vecchia); 14 giorni (30 per podcast e audiolibri); Nascondi con annulla. Poi le scelte recenti (`quick_pick`, solo
  contesti: album, playlist, artisti, radio), Per te (i due Mix infiniti di MA, `music/playlists/library_items` con
  provider builtin, e le righe di MA), i tuoi generi (`genreTiles`), In corso (podcast e audiobook: posizioni con
  `item_by_uri` solo per le prime 5, mai per gli episodi di Spotify; «Segna come ascoltato» con `music/mark_played` e
  annulla), Riscopri, Dalla tua libreria (3 righe), Altro (le altre righe di MA, caricate solo se si apre: possono chiamare
  Spotify). Cache della Home v2 (`HomeSnapshot`, legge la v1). La Home si mostra subito dal disco (`showLocal`), poi si
  aggiorna (`refreshHome`).
- **Riprendi, dalla revisione avversaria** (5 aree, un verificatore per area, poi correzioni riviste): se la coda va
  rifatta, la sorgente con `start_item` solo per album, playlist e podcast non dinamici (artista, genere e Infinite Mix
  ignorano `start_item` in MA 2.10.8: si rifà il brano da solo; un brano arrivato con «Suona dopo» non è nella sorgente:
  rifiuto, poi il brano da solo); casuale e ripeti che una coda dinamica rifiuta non fermano la ripresa; il casuale va
  a `play_media` (dalla 2.10, `Library.shufflesOnPlay`). La copia non torna indietro senza suonare (dopo un distacco MA
  ripristina la coda con la posizione di circa 5 s dall'inizio del brano) e si riscrive quando MA segna la fine della
  coda. La coda di `MaPlayer` è legata al server che l'ha mandata (`queueState` null dopo un cambio). «Segna come
  ascoltato» si manda solo finiti i 6 s di «Annulla» (prima «Annulla» rimandava 0 e l'episodio spariva da In corso).
  «Dall'inizio» con `start_from_beginning` (episodi) o `Library.backToStart` (audiolibri). Dopo un cambio di server
  niente eroe finché non ci si collega (`HomePage.otherServer`, `Settings.lastServerId` per una cache svuotata).
  L'eroe cresce col testo di sistema grande (`-Dxonos.fontScale` in tools/screens).
- **Aspetto**: base scura neutra, ambra `#FFC27A` del marchio; `ArtTheme` sovrascrive primary/containers con la palette
  della copertina (animata 600 ms); Manrope per titoli (800) e sottotitoli (600), il resto col carattere di sistema;
  forme 6/10/14/20/28 e per tipo (artista tondo); `Motion`: pagine avanti 260 ms, indietro 180, schede 150, dissolvenze di
  100 ms con le animazioni spente; mini-lettore a pillola con la barra di avanzamento; nel lettore «In riproduzione da»
  (`MaPlayer.EXTRA_SOURCE_*`, tocco = apre album/playlist, non radio e audiolibri) e «Suona su» in basso. Il testo
  del brano si chiede da un `LaunchedEffect` (prima la risposta poteva perdersi).
- **Cronologia**: `Journal` (JSONL, un file al mese per server, potato dopo un anno, fuori dai backup), un ascolto finito
  o saltato dopo 6 s, luogo «auto» finché un'app esterna sfoglia il menu (`PlaybackService.tripsChanged` →
  `Listening.carTrip`, `car-sessions.json`; non basta comandare: cuffie, orologi e KDE Connect arrivano coi tasti;
  a cronologia spenta niente viaggi; un viaggio lasciato aperto da un processo morto si chiude alla nascita del
  successivo). L'ascolto in corso si copia in `pending-listen.json` (ripreso se il processo muore); ripeti uno e
  pause lunghe contati giusti; potatura a ogni avvio. Impostazioni › Per te: interruttore (`Settings.journalEnabled`,
  acceso di serie), conteggi, mesi, Cancella (lascia `last-listen.json`).
  Logcat: solo numeri («Per te: diario, ascolti scritti … N», «Per te: artisti N, con generi N, con MBID N», una volta
  per server e versione, `Settings.perTeDiagnosis`).
  `XonosApp.onCreate` apre `Listening` (nessuna lettura all'avvio).
- **Auto**: le righe di «Per te» nell'ordine della Home, coi nomi di Xonos (`MenuLabels.row`, 16 righe note; le altre col
  nome di MA).
- Verificato: banco JVM con Docker MA 2.10.8 (HomeRowsCheck 73, ResumeCheck 65, JournalCheck, ListeningCheck 36,
  PaletteCheck 34, PhoneCheck 91, MenuCheck, LongListCheck e le altre); 33 scene in it ed en, alcune in tutte le 9 lingue
  (scene nuove `home-resume`, `home-first-run`, `home-starting`, `settings-per-te`, `settings-per-te-clear`,
  `phone-server-outdated`). Non provato: sul telefono (Manrope, colori veri, movimenti, TalkBack, Gearslip coi nomi nuovi),
  il Baseline Profile non rigenerato.
- Da portare in myCar: `MaPlayer.EXTRA_SOURCE_*`, `MenuLabels.row` e `HomeRows` (Menu.kt lo importa).
- Prossime tappe (piano): 2 playlist (pagina, collage, nuova, rinomina); 3 pacchetto 2.10.8-13 (cronologia sul server,
  salvataggi della coda, Spotify protetto, Riprendi in auto); 4 i mix del motore; 5 ListenBrainz novità e scoperte; 6
  Last.fm; 7 riordino e rifiniture. Scelte mie dette all'utente: mix come 6 playlist fisse di MA, Spotify me/top 6
  richieste a settimana, finestra di Riprendi 14/30 giorni.

## Servizi che non si caricano senza rete (0.1.59, pacchetto 2.10.8-13)

Dal registro dell'utente con la 0.1.58 (server sul telefono): il server ripartito con Xonos in secondo piano (cgroup
`background`, forse myCar che chiede l'account) non aveva rete, e Spotify non si caricava (`ClientConnectorDNSError`,
"No address associated with hostname", da `socket.gaierror` 7: Android toglie la rete a un'app in secondo piano senza
servizio in primo piano). Music Assistant 2.10.8 riprova un servizio solo se l'errore è un `MusicAssistantError`, dopo
120 s (`mass.load_provider`): un errore di aiohttp no, e Spotify restava fuori fino al riavvio del server. Poi ogni
play_index "Skipping unplayable item … not available" e "No playable item found to start playback" (anche da myCar), e i
brani della coda segnati non disponibili per sempre (`queue_item.available = False`).
- **Fatto** (`_provider_retry` in prepare.py): un errore di rete (aiohttp tranne le risposte 4xx, timeout, `gaierror`,
  errori di connessione, OSError coi numeri della rete; anche come `__cause__`, anche dentro un LoginFailed) si riprova
  sempre, dopo 10, 20, 40, 60 s e poi ogni 120 (`_XONOS_RETRY_S`: sul telefono la rete manca quasi sempre per poco, e un
  tentativo senza rete costa una ricerca DNS che fallisce subito), coi tentativi per istanza azzerati quando si carica; nel
  registro "(will be retried later)" e una riga di Xonos (logger `xonos.servizi`, solo il dominio) col tentativo e fra
  quanto. Anche un servizio già caricato una volta e ricaricato da fuori (`load_provider_config`: impostazioni,
  `config/providers/reload` che Xonos usa per Soloist occupato) si riprova se fallisce per la rete. Finché un servizio
  aspetta la rete, ogni 5 s si guarda la data del file del DNS (`XONOS_DNS_FILE`, che `PhoneServer.writeDns` riscrive
  solo quando la rete cambia o Android la toglie e la ridà a Xonos): a un cambio si riprova fra 2 s. `load_provider` ora è un involucro che fa vedere il
  caricamento in corso (`_xonos_loads`); il codice di Music Assistant è in `_xonos_load_provider`.
- **Al play** (play_index, quindi anche player_queues/play e la ripresa, e play_media): un brano che non si suona perché
  il suo servizio aspetta di riprovare o si sta caricando (`xonos_waiting`) fa ricaricare subito il servizio
  (`xonos_revive`: uno solo anche con più play insieme, al massimo uno ogni 10 s, attesa al massimo 15 s), poi si riprova
  il brano (`_xonos_load_item` in play_index). In play_media: se non c'è niente da suonare il servizio si cerca anche
  nelle mappature di album, playlist e artisti trovati (il resolver ne toglie prima i brani non disponibili), e per
  playlist di Music Assistant e generi, che non dicono da dove vengono i brani, fra i servizi che aspettano la rete
  (`xonos_offline_waiting`); poi il play si rifà una volta, con fonti, elementi chiesti e album contati rimessi come prima
  (sennò con ADD e NEXT entrano due volte). Se invece qualche brano si suona, il servizio si aspetta al massimo 3 s
  (`_XONOS_REVIVE_SOON_S`: con la rete torna e ci sono tutti, senza si suona quello che c'è). Le due attese non si
  sommano. Costa solo quando qualcosa è già risultato non suonabile. Se non torna: `xonos_service_offline` ("{0} non è
  riuscito a collegarsi a internet … Music Assistant riprova da solo", 9 lingue) o `xonos_service_down`, e il brano non si
  segna come non disponibile (né nel precarico del brano dopo).
- **"Non disponibile" non è per sempre**: Music Assistant lo salva con la coda (`QueueItem.to_cache`) e non lo toglie mai.
  Il brano scelto (il primo di un play_index) si prova davvero se uno dei suoi servizi è caricato, e una coda che torna
  dalla cache dopo un riavvio del server (`on_player_register`) riparte coi brani tutti da provare: così anche la coda
  rovinata nella 0.1.58 torna a suonare dopo l'aggiornamento.
- **Dalle due revisioni avversarie**: il caricamento chiesto da un play e i timer di Xonos partono in un contesto vuoto
  (`_xonos_detached`: col contesto del play la sincronizzazione di Spotify avrebbe avuto BYPASS_THROTTLER acceso e
  sarebbe passata davanti ai limiti); la traccia dell'errore nel registro solo al primo tentativo fallito per la rete (70
  righe di aiohttp ogni 10-120 s riempivano in un quarto d'ora le 96 KB condivise); non sono rete un indirizzo scritto male
  (`InvalidURL`, `NonHttpUrlClientError`, come "192.168.1.10:8096" senza http://) né il limite di Music Assistant a un
  passo del caricamento (`_provider_load_step` lo segna `xonos_step_limit`); un TimeoutError del codice del servizio sì.
  Nell'app `PhoneServer` riscrive il file del DNS anche a `onBlockedStatusChanged` (Android 10+: la rete tolta a Xonos in
  secondo piano e ridata sulla stessa rete, il caso del registro), con "(tolta a Xonos da Android)" nella prima riga:
  Music Assistant riprova entro circa 7 s.
- **Provato** in locale: prepare.py fino in fondo, py_compile e pyflakes dei file toccati (solo l'avviso che c'era già
  in controller.py), la scelta di cosa è rete (`_xonos_network_error`) e il contesto vuoto presi da prepare.py da soli.
  **Da far girare in CI** (Server MA) l'autotest `servizio-senza-rete`: un Music Assistant di prova non avviato col codice
  vero e un servizio finto che alza `ClientConnectorDNSError`; controlla riprova fra 10 s e caricamento al timer vero,
  10/20/40 con la traccia solo la prima volta, LoginFailed con la rete dentro 10 s, SetupFailedError 120 s, ValueError,
  file mancante e indirizzo senza http:// mai, limite di un passo 120 s, timeout di una chiamata 10 s, play che ricarica
  subito, due play un caricamento, brano scelto segnato non disponibile riprovato, senza rete `xonos_service_offline` e
  niente secondo caricamento entro 10 s, cambio di rete, ricaricato da fuori, `_handle_play_media` vero su una coda finta
  (album aggiunto in coda col play rifatto e fonti una volta sola, playlist di Music Assistant, album senza rete, lista col
  servizio che torna e con un caricamento lento di 5 s: 3 s di attesa), caricamento da un play senza BYPASS_THROTTLER,
  niente nome né istanza nelle righe di Xonos. Non coperti dall'autotest: le righe cambiate dentro play_index e il
  precarico (`load_next_queue_item`), il ripristino della coda dalla cache. **Non provato**: sul telefono (la rete tolta e
  ridata a Xonos, `onBlockedStatusChanged`) e con Spotify vero.

## myGlass che cerca (ramo `claude/myglass-ricerca`)

myGlass (`SirioNero/myGlass`), la Home dello stesso autore, cerca in Xonos come un browser di prima: si collega, cerca, si
scollega alla risposta o quando il suo tempo è finito (la 0.8.0 2 s per entrare e 3 per la risposta, dalla 0.8.1 5 e 15; la
0.9.0, se non ha avuto risposta, chiede ancora una volta da sé); il tocco su un risultato è un collegamento nuovo con
`playFromMediaId`. Senza riconoscerla passava per un'auto: server sul telefono acceso finché era collegata, e un viaggio nel
diario.
- **Chi è** (`MyGlass`, `PlaybackService.isMyGlass`): il pacchetto esatto, che sia di chi chiama, col suo certificato. Mai
  `.dev`, e nessuna scorciatoia nella build di prova. In Media3 1.11.1 il nome di un browser di prima è quello che il
  `MediaBrowserService` di Android ha confrontato con l'uid (`connect`: letto nei sorgenti da Android 8 a 17). Quello di un
  MediaController lo dichiara lui, e `MediaSessionRecord` lo passa com'è (letto da Android 13 a 17), anche se Media3 da
  Android 13 lo dà per verificato: per questo la regola parte dall'uid. Xonos non ha `<queries>` ma vede myGlass lo stesso:
  chi si lega a un servizio diventa visibile all'app del servizio (`grantImplicitAccess` in `ActiveServices`).
- **Cosa cambia per lei**: niente viaggio e niente `Need.CAR`. Ogni domanda (`answer`: un elenco, una ricerca) tiene
  `Need.MYGLASS` finché dura e per un minuto, per il tocco su un risultato. Non riceve niente più di un estraneo. Nel
  registro «myGlass collegata: non conta come auto»; con «Comanda da fuori: io.github.sirionero.myglass» non è stata
  riconosciuta. Col server fermo la prima ricerca lo fa partire, e myGlass può non aspettarla: la domanda dopo trova il
  server acceso (il minuto), e i brani di quella già pronti solo se il servizio è ancora vivo (vedi sotto, «Le risposte»).
  Per questo in `onDestroy` il minuto resta (con CAR, lì a 0, il server si fermava mentre partiva e non rispondeva mai).
- **Il minuto di solito non finisce**: scollegata myGlass niente tiene sveglio Xonos, e da Android 14 dopo 10 s viene
  congelato (dopo 10 minuti in 12 e 13; da `CachedAppOptimizer`), col server, che resta in memoria senza usare il processore
  finché qualcosa sveglia Xonos o Android lo chiude. Al risveglio il timer scaduto si muove prima di chi lo ha svegliato:
  fermava il server, e un'auto aspettava l'arresto e un avvio intero. Ora un timer in ritardo (`LATE_MS`) aspetta 3 s
  (`WOKEN_MS`): un'auto, un'altra ricerca, il tocco su un risultato trovano il server acceso; se non serve a nessuno si
  ferma. Solo se l'ultimo bisogno era MYGLASS. SCREEN, MYCAR e ACCOUNT scaduti mentre Xonos era congelato fermano il server
  appena si sveglia, come su `main`, e lì l'auto aspetta ancora: per farlo valere anche per loro si toglie `glassLast` in
  `ServerKeeper.plan`, da decidere con l'utente.
- **Le ricerche da fuori** (`Searches`) restavano nella mappa finché viveva il servizio. Ora una se ne va con la sua ultima
  pagina o quando chi l'ha chiesta si scollega. `onGetSearchResult` le guarda subito, fuori dalla coroutine: di un browser di
  prima Media3 serve insieme le richieste uguali, e la prima toglie la voce. Le ultime 16 di `Menu.searches` restano:
  servono ad aprire le cartelle dei risultati.
- **Le risposte** (`QuickSearches`, `Menu.songs`, `PlaybackService.songsForMyGlass`): myGlass aspetta 2 s per entrare e 3
  per la risposta, poi scrive «Xonos non ha risposto in tempo». `music/search` aspetta ogni servizio fino a 8 s, e per lei
  Xonos rifaceva ogni volta la ricerca in tutti i servizi, come per l'auto: con un servizio lento il primo tocco per parole
  nuove (cioè quasi sempre) finiva così, e il secondo riusciva solo perché Music Assistant tiene le risposte dei servizi.
  In più riceveva il menu dell'auto: album, artisti e la cartella «Brani» li mostrava come canzoni. Ora, solo per lei: a 2 s
  (`WITHIN_MS`) i brani di tutti i servizi se hanno già risposto, se no quelli della sola libreria (`library_only`) se ce ne
  sono; se no la prima che arriva fra tutti i servizi e una libreria che ha qualcosa (una libreria vuota non è una
  risposta: si aspettano i servizi), a chi c'è ancora. Se la libreria e tutti i servizi non ci riescono non si risponde
  (vedi sotto, «Quando nessuno ci riesce»). La ricerca in tutti i servizi va avanti col suo `Need.MYGLASS` anche quando
  myGlass non aspetta più, e i brani restano pronti 5 minuti (`KEEP_MS`; al massimo 4 domande, solo in memoria: la più
  vecchia lascia il posto e, se cerca ancora, si ferma; una ricerca non riuscita non resta), ma **solo finché vive il
  servizio**: lo tengono la musica che suona o in pausa da meno di 10 minuti, un'auto o un'altra app legata, la connessione
  stessa di myGlass (`AGAIN` e poi `ALL`). Con Xonos chiusa e niente che suona, Android chiude il servizio appena myGlass si
  scollega: `onDestroy` (`scope.cancel()`) ferma la ricerca e porta via i brani, e resta solo il minuto del server. La
  domanda dopo allora è una ricerca nuova, veloce perché Music Assistant ricorda le risposte dei servizi. Tenerli da un
  collegamento all'altro vorrebbe `QuickSearches` fuori dal servizio, come `app.keeper`: non ora. La stessa domanda mentre
  si cerca aspetta quella ricerca; sono le stesse parole anche con spazi in fondo o in testa, che `Menu.songs` toglie. Solo
  brani, al massimo 12, ognuno `play|uri` (suona da solo). Nel registro «myGlass: N brani in M ms (già pronti | tutti i
  servizi | la libreria, gli altri servizi cercano ancora | la libreria, gli altri servizi non sono riusciti | nessuno ci è
  riuscito, non si risponde | i servizi si caricavano ancora; come ha chiesto[, segnati MORE])». L'auto non cambia.
  Provato su GitHub coi rami `ci/try-music*` di myGlass (`.github/try_music.py` e `music_server.py` lì): myGlass 0.8.0
  pubblicata con la sua firma, Music Assistant 2.10.8 ufficiale in Docker con 8 brani fatti con ffmpeg e un servizio finto
  che risponde a ogni ricerca dopo 6 s, Android 15 e 17, Xonos collegato dalla sua schermata. Music Assistant: in tutti i
  servizi 6,0 s la prima volta, 1 ms la seconda; la sola libreria 3 ms. Con la 0.1.59 il primo tocco per parole nuove dava
  «Xonos non ha risposto in tempo» in tutti gli stati (mai aperta, appena aperta, congelata da Android dopo 10 minuti, server
  tornato, server che riparte), i brani solo al secondo; col server irraggiungibile, su Android 15, anche «Niente in Xonos
  per …». Con questo ramo i brani al primo tocco: in 2,0 s («la libreria») col servizio lento, in 32-270 ms («tutti i
  servizi») senza, in 1,0-1,1 s da congelata (si ricollega); col server che riparte il primo tocco non fa in tempo, e il
  secondo li ha in 0 ms («già pronti») solo perché in quella prova un brano aveva suonato e il servizio era vivo. Il tocco su
  un brano suona in 0,8-3,3 s (prima 0,9-2,9), con myGlass davanti.
  `MyGlassCheckKt` per `QuickSearches`. **Non provato**: col server sul telefono, con Spotify vero, su un telefono vero.
- **Il patto con myGlass 0.9.0** (`MyGlass.AGAIN`, `ALL`, `MORE`, tre booleani; `QuickSearches.ask` e `reply`): come chiede
  si legge negli extras della domanda (`LibraryParams.extras`: Media3 1.11.1 ci mette quelli di `search(…)` di
  `MediaBrowserCompat`, in `onSearch` e in `onGetSearchResult`, `LegacyConversions.convertToLibraryParams`).
  - Con `AGAIN`: come sopra, a 2 s o la prima che arriva dopo; se sono i soli brani della libreria mentre gli altri servizi
    cercano ancora, ognuno porta `MORE = true` in `MediaMetadata.extras`, che di là è `description.extras`
    (`convertToMediaDescriptionCompat` copia gli extras dei metadati). Non quando la ricerca in tutti i servizi è già
    fallita: non arriverà altro.
  - Con `ALL` (vince su `AGAIN`): la risposta quando hanno risposto tutti i servizi, con la ricerca che è già in corso per
    quelle parole; una seconda solo se quella è già fallita o se n'è andata col servizio; se fallisce, la libreria (senza
    `MORE`); se la libreria ha risposto senza niente, nessun brano; se non ci è riuscita nemmeno lei, nessuna risposta.
  - Senza segni conta la versione installata (`getPackageInfo`, letta solo allora): dalla 0.8.1 (`longVersionCode >= 801`,
    `MyGlass.PATIENT`), che aspetta 15 s, tutti i servizi fino a 9 s (`PATIENT_MS`) prima della sola libreria (poi la prima
    che arriva, come sopra); prima, e se Android non la dice, a 2 s come sopra.
  - Solo per myGlass riconosciuta; un'auto, o chi mette quei segni senza essere myGlass, non cambia niente.
  - `Searches` tiene una voce per browser, parole e modo (`Ask`; null per gli altri). Di un browser di prima Media3 tiene in
    una lista le domande in attesa e, a ogni `notifySearchResultChanged`, toglie e serve tutte quelle con le stesse parole,
    ognuna coi suoi extras (`BrowserLegacyCb.onSearchResultChanged`, sullo stesso thread): `AGAIN` e `ALL` insieme sulla
    stessa connessione hanno ognuna la sua risposta, e senza il modo nella chiave chi chiede tutto avrebbe avuto la sola
    libreria. Dopo l'annuncio non resta niente di quelle parole (`drained`): le ha già servite tutte.
  - Provato: `MyGlassCheckKt` (le regole, senza Android) e su GitHub col ramo `ci/try-music-patto` di myGlass (corsa
    52263766700, risultati in `ci/preview-ci-try-music-patto`). Una sonda del banco (`.github/probe`: `MediaBrowserCompat`
    1.7.1 come myGlass, col nome di myGlass, versionCode 801 e poi 800, una chiave fatta lì) chiede come la 0.9.0, e
    `.github/try_patto.py` scrive cosa torna e dopo quanto. Xonos la prende per myGlass perché il Xonos di quel job è questo
    ramo col certificato della sonda al posto di quello di myGlass: solo nel banco, mai qui. Con un servizio che risponde
    dopo 6 s, Android 15 e 17: con `AGAIN` la libreria in 2,0 s, ogni brano con `MORE` (di là in `description.extras`),
    poi `ALL` sulla stessa connessione dopo altri 4,1-4,5 s, tutti i servizi, senza `MORE`; `AGAIN` e `ALL` insieme: 2,0 s
    la prima con `MORE`, 6,0-6,3 s la seconda senza (non la risposta dell'altra: nel registro due righe «con ALL», quella
    servita da Media3 all'annuncio di `AGAIN` e quella della sua ricerca, una sola risposta); senza segni, 801: tutti i
    servizi in 6,0-6,2 s; 800: la libreria in 2,0 s, senza `MORE`; chi se ne va con `ALL` prima della risposta: la stessa
    domanda dopo ha tutto in 0,2-0,3 s, ma da una ricerca nuova («tutti i servizi»), veloce perché Music Assistant ricorda
    le risposte dei servizi (il servizio di Xonos si era chiuso con la sonda); da congelata come da spenta. Con un servizio
    lento che ha due brani suoi per parola (un OpenSubsonic finto del banco), su Android 17 e 15: `ALL` porta 3 brani dove
    `AGAIN` ne aveva 1, e 6 dove 4. Server veloce: tutto in
    0,1-0,5 s, mai `MORE`. myGlass 0.8.0 pubblicata, con la sua firma, con questo Xonos (Android 15 e 17, server veloce e
    lento): come prima, brani al primo tocco, in 2,0 s col servizio lento («la libreria, gli altri servizi cercano
    ancora; senza segni, prima della 0.8.1»), e il tocco su un brano suona in 0,1-2,0 s. Con la 0.9.0 vera e la 0.8.1
    firmate: sotto, «Con myGlass vera».
  - **Quando nessuno ci riesce** (`Silences`, `PlaybackService.searchForMyGlass` e `closeLater`). Col server che smette di
    rispondere, quando il collegamento con Music Assistant cade (`SocketTimeoutException`, circa 12 s dopo) mentre myGlass
    sta chiedendo, la ricerca falliva e Xonos rispondeva senza brani: myGlass scriveva «Niente in Xonos per …», che è falso,
    invece di «non ha risposto in tempo» (3 volte su 4 nella corsa 52263766700, al secondo tocco; c'era già con la 0.1.59).
    Deciso con l'utente: se la libreria e tutti i servizi sono finiti in errore, senza brani (`From.NOWHERE`), a myGlass non
    si annuncia niente, né elenco vuoto né errore (un errore per lei è «non si lascia cercare»: `onError`, `Ended.Refused`);
    se anche uno solo ha risposto davvero senza brani, l'elenco vuoto («Niente») come prima. La domanda però non resta
    appesa: di un browser di prima Media3 la tiene in `BrowserLegacyCb.searchRequests` finché non si annunciano quelle
    parole, e quel browser non se ne va finché vive il servizio. Si chiude con l'elenco vuoto `Silences.QUIET_MS` (16 s)
    dopo che è arrivata, quando myGlass ha già smesso di aspettarla (15 s da quando chiede, dalla 0.8.1: `ANSWERS` in
    `PlayerLink.kt`), o appena la ricerca si arrende, se è più tardi (col server fermo Xonos aspetta il collegamento 20 s,
    `BROWSE_WAIT_MS`); ogni domanda rimasta trova in `Searches` il suo elenco vuoto, e `onGetSearchResult` non cerca di
    nuovo. Media3 serve insieme tutte le domande dello stesso browser con le stesse parole (esatte, spazi compresi): finché
    una è in corso non si chiude niente, la chiusura conta dall'ultima, e una domanda nuova con quelle parole la annulla
    (ricomincia da capo, e il vuoto della vecchia non la serve). Mentre si tace il server sul telefono non resta acceso per
    quello: `Need.MYGLASS` si lascia alla fine della ricerca, col suo minuto. Nel registro «myGlass: 0 brani in M ms
    (nessuno ci è riuscito, non si risponde; …)» e poi «myGlass: chiusa senza brani una domanda senza risposta, N ms
    dopo l'ultima richiesta». Le regole (quando si tace, fino a quando, cosa lo annulla) sono in `Silences`, senza
    Android, e le prova `MyGlassCheckKt`. Per un'auto non cambia niente: i suoi tempi, e l'elenco vuoto se la ricerca
    fallisce.
    Provato su GitHub (corsa 52289896574 di myGlass, `ci/try-music-patto`, `CASES=quiet` in `try_patto.py`: la sonda come
    myGlass, Android 17, servizio lento 6 s, Xonos chiusa prima di ogni domanda, codice di d3c0b81). Server fermo: con
    `AGAIN` e senza segni (801) niente per 20,0 s, poi l'elenco vuoto (Xonos: «0 brani in 20006 ms (nessuno ci è riuscito,
    non si risponde; …)» e la chiusura), mai un errore; server in pausa (c'è e non risponde) lo stesso, 20,0 s. Server
    ripartito, le stesse parole: i brani (la libreria in 2,0 s con `MORE`, poi `ALL`), non il vuoto di prima. Da chiusa col
    servizio lento: `AGAIN` in 2,0 s con `MORE`, `ALL` dopo altri 4,5 s; le stesse parole 10 s dopo, con Xonos chiusa nel
    frattempo, in 0,46 s da una ricerca nuova («tutti i servizi», non «già pronti»: la cache di Music Assistant). La sonda
    aspetta finché arriva qualcosa; myGlass vera smette prima: sotto.
  - **Con myGlass vera** (banco `ci/try-music-nine` di myGlass, risultati in `ci/preview-ci-try-music-nine`; Xonos di
    19d678d; Music Assistant 2.10.8 in Docker sul runner, veloce o con un servizio finto che dopo 6 s dà due brani suoi per
    parola; il server che tace il banco lo mette in pausa: c'è, e non risponde). Corsa 52297035971: myGlass 0.8.1 firmata
    per la release, Android 17. Corsa 52308231236: la 0.9.0 della Release a mano 52306193226 di myGlass (versionCode 900,
    la chiave vera), Android 15 e 17. Xonos le riconosce tutte e due («myGlass collegata: non conta come auto»).
    - Brani al primo tocco in tutti i casi, e solo brani: Xonos mai aperta, appena aperta, congelata da Android da sola
      (lasciata un minuto senza suonare: `cgroup.freeze` 1, procState 16), server tornato, server che riparte. Con la 0.9.0:
      server veloce, tutto in 28-997 ms («tutti i servizi»); servizio lento, la libreria in 2,0 s con `MORE`, poi `ALL`
      sulla stessa connessione dopo altri 4,0-5,1 s, e gli altri brani sotto, senza che i primi si muovano; server che
      riparte, la libreria in 3,0-14,1 s con `MORE`. Con la 0.8.1 (`PATIENT`) tutti i servizi: 35-155 ms col server
      veloce, 6,0 s col servizio lento, 3,7-7,3 s col server che riparte. Il tocco su un brano suona in 0,9-4,5 s, con
      myGlass davanti.
    - Server in pausa, tre tocchi: mai «Niente», sempre «Xonos non ha risposto in tempo». Con la 0.8.1 a 16,4-17,2 s dal
      tocco. Xonos scrive «0 brani in … ms (nessuno ci è riuscito, non si risponde; …)»: dopo 9,6-15,3 s al primo tocco,
      dopo 20,0 s quando la ricerca aspetta il collegamento, in 0 ms al terzo; e chiude la domanda 16001-16002 ms dopo, o
      20005 ms dopo quando ha aspettato il collegamento. **Con la 0.9.0 a 31,2-33,0 s** (31,5-32,9 con una 0.9.0 costruita
      e firmata nel banco, corsa 52297035971). Perché: Xonos tace; a 15 s la 0.9.0 smette e chiede di nuovo da sé, una
      volta, con un collegamento nuovo (`askAgain` dopo `Heard.Late`, in `search/Players.kt` di myGlass: pensato per un
      Xonos che si sta svegliando e tiene la domanda); Xonos tace ancora (dal secondo tocco sa già di non poter cercare,
      «0 brani in 0-1 ms»; al primo aspetta di nuovo il collegamento, 20 s); altri 15 s e la 0.9.0 dice «non ha risposto
      in tempo» (a schermo un paio di secondi dopo: il banco guarda ogni 2 s). Per Media3 i due collegamenti sono lo stesso
      browser (`BrowserLegacyCb.equals`: stesso pacchetto, pid e uid): la seconda domanda annulla la chiusura della prima,
      e ce n'è una sola, a 31,1-31,2 s dal tocco (16 s dopo la seconda), o a 35,1-35,4 s quando la seconda ricerca aspetta
      il collegamento.
    - Accorciare i 30 s della 0.9.0 Xonos da solo non può. L'elenco vuoto lei lo dice «Niente con queste parole» (falso).
      Un errore, «Xonos: non si lascia cercare» (`onError` → `Refused`), e per le parole dopo la riga di Xonos sparisce
      finché myGlass non riparte (`Manner.Refuses`). Un segno nuovo non lo legge: un elemento non riproducibile lo scarta
      (`songsIn` tiene solo quelli `isPlayable`) e resta l'elenco vuoto, cioè «Niente». Un segno «non raggiungo il server»
      (Xonos lo sa in 0 ms dopo un'attesa del collegamento andata a vuoto) può servire solo a una myGlass dopo la 0.9.0 che
      lo chieda nella domanda, come `AGAIN`; l'altra strada è di myGlass: non chiedere di nuovo quando Xonos l'ha fatta
      entrare e ha taciuto. Da decidere con myGlass; intanto la riga dice «Chiedo a Xonos…».
    - **Con la 0.1.59 pubblicata**, nelle stesse corse, il difetto dell'utente resta. Col server in pausa la 0.9.0 dice
      «Niente con queste parole» a tutti e tre i tocchi (18,3, 22,4 e 2,4 s; col servizio lento 14,2, 22,1 e 2,4 s), anche
      quando l'elenco vuoto della 0.1.59 arriva dopo i suoi 15 s: lo riceve la domanda che rifà da sé. La 0.8.1, che non la
      rifà, dice «Niente in Xonos per “maree”» al primo tocco e al terzo, e al secondo «non ha risposto in tempo». E tra le
      canzoni ci sono l'album, l'artista e la cartella «Tracks · N results», che la 0.1.59 segna riproducibili. La 0.9.0
      non può distinguere un elenco vuoto vero da uno falso: lo toglie solo la 0.1.60, da pubblicare prima della 0.9.0 o
      insieme.
    - Il ▶ in fondo alla riga della 0.9.0 non c'è mai: vedi «Proposto, non fatto» qui sotto.
  - **Non provato**: sul telefono, col server sul telefono che si ferma (sul banco Music Assistant è sul runner, messo in
    pausa o fermato), con Spotify vero.
- **Proposto, non fatto: il ▶ della 0.9.0** (`android.media.action.MEDIA_PLAY_FROM_SEARCH`). In fondo alla riga «Cerca “…” in
  …» la 0.9.0 mette un ▶ («Ascolta subito in …») solo alle app che hanno un'attività con quell'azione (Spotify sì). Xonos
  no: nel manifesto ci sono i due servizi, il ponte di myCar e MAIN. La sessione sa già suonare da una frase (`menu.play`
  con `requestMetadata.searchQuery`, come la ricerca a voce dell'auto): mancherebbe un'attività senza schermata che riceve
  le parole (`SearchManager.QUERY`), le passa alla sessione e si chiude, senza portare Xonos davanti. È una cosa nuova, non
  un difetto: da decidere con l'utente, e da provare sul banco col ▶ della 0.9.0, perché la musica deve partire dopo che
  l'attività si è chiusa (da Android 12 un servizio in primo piano parte da dietro solo in certi casi).
- **I servizi che si caricano ancora** (rami `claude/myglass-servizi` e `claude/myglass-attesa`, sempre nella 0.1.60). Music
  Assistant 2.10.8 apre il server web, e quindi la connessione di Xonos, prima dei servizi (`mass.py`, `start`:
  `_load_providers` li carica otto per volta, e solo quando hanno finito, bene o male, `CoreState.RUNNING`); intanto
  `music/search` cerca solo in quelli già caricati e non dice che ne mancano (`controllers/music/controller.py`, `search`).
  Col server sul telefono spento da qualche minuto, il caso di tutti i giorni, la prima ricerca di myGlass arrivava prima di
  Spotify: i soli brani della libreria, o «Niente», senza `MORE` perché detti «tutti i servizi», e tenuti 5 minuti (corsa
  52308231236 di myGlass, «signed branch others6 on 35», stato `server-starting`: Xonos collegato alle 14:12:20.633, la
  ricerca finita alle 14:12:21.104 con 1 brano, il servizio lento caricato alle 14:12:22.711; su Android 17 lo stesso caso
  ne dava 3).
  - Lo stato: `ServerInfo.status` (dalla 2.8; `starting` solo con "starting": un server che non lo dice, o ne dice uno che non
    si conosce, è pronto). `MaRepository.starting` lo prende dal primo messaggio, poi dall'evento `core_state_updated` (coi
    dati di `info`; Music Assistant lo manda solo a chi ha fatto l'accesso, `websocket_client.py`), e se il primo messaggio
    diceva "starting" chiede `info` subito dopo l'accesso: l'evento passato fra il primo messaggio e l'accesso non arriva a
    nessuno, e senza si resterebbe «starting» per tutta la connessione. Music Assistant tratta i comandi di una connessione uno
    alla volta e si iscrive agli eventi prima di passare al comando dopo l'accesso: quello che cambia prima lo dice `info`.
    Da pronto non si torna indietro (una risposta di `info` partita prima dell'evento non conta: `indietro` in
    `starting_ma.py`, e senza la regola `StartingCheckKt` lo dice). Lo stato è della sua
    connessione (`Core` in `MaRepository`: la connessione e il suo stato insieme): un evento o un `info` di una connessione
    che non è più quella di adesso (una vecchia che si chiude mentre la nuova c'è già) non conta.
  - **La connessione che cade mentre si aspetta** (il server che si chiude e riparte, un cambio di rete col server di casa
    appena riavviato, un accesso nuovo col token) non vuol dire «caricati». Prima sì: la chiusura rimetteva lo stato a falso,
    l'attesa finiva lì, e la ricerca partiva sulla connessione dopo, ancora «starting», come «tutti i servizi», tenuta 5
    minuti (trovato rileggendo, col finto che chiude la prima connessione). Ora `servicesLoaded` guarda la connessione dopo,
    che ricomincia dal suo stato, finché dura il tempo: se dice «running» (o lo dice il suo evento) sono caricati, se allo
    scadere nessuna connessione l'ha detto è `From.LOADING`, non tenuta. Le due righe del registro sull'attesa (sotto, nella
    regola) dicono anche «(con un collegamento nuovo)» o «(senza collegamento)» se intanto il collegamento è cambiato.
    `StartingCheckKt` lo prova col finto (`cade`, `rientra`, `riparte` in `starting_ma.py`: la prima connessione chiusa 0,8 s
    dopo l'accesso, quella dopo «starting», «running», o «starting» e poi l'evento), anche con la `QuickSearches` vera: «i
    servizi si caricavano ancora», e la stessa domanda dopo cerca di nuovo. Le stesse prove fermano il codice di prima (5 su
    20) e la chiusura che non rimette lo stato (1). Resta scoperto solo l'attimo fra «caricati» e l'invio della ricerca, nello
    stesso giro del thread principale. Fra due connessioni `starting` è falso, e chi chiede quando non c'è nessuna
    connessione (l'attesa del collegamento è già andata a vuoto, e la ricerca non riesce comunque) non ha niente da
    aspettare. Un `info` che non c'è lascia aspettare l'evento (nel registro solo «Stato di Music Assistant non letto: REFUSED 12»).
  - La regola (`QuickSearches`: `loaded`, `LOADING_AGAIN_MS`, `LOADING_MS`, `From.LOADING`): solo la ricerca in tutti i
    servizi aspetta, da collegati (il tempo per collegarsi non conta), che Music Assistant li abbia caricati: al più 10 s
    per chi chiede come la 0.9.0 (`AGAIN` e `ALL`), 5 per la 0.8.1 e la 0.8.0. Col server sul telefono appena partito
    Spotify ci può mettere più dei 3,4-4,4 s del banco (lì non è misurato), e con 5 s `ALL` restava senza. Il conto, in
    `Seek` di `search/PlayerLink.kt` di myGlass (`try/v0.9.0-both`): la 0.9.0 aspetta la prima risposta 15 s (`ANSWERS`) e
    `ALL` altri 15 da quella; la prima, con la libreria che ha qualcosa, arriva da collegati (a 2 s se lo era già), quindi
    `ALL` ha almeno 15 s dal collegamento, e 10 più una ricerca normale (1-3 s) ci stanno. Non ci sta una ricerca lenta: 10
    più gli 8 s che Music Assistant dà a un servizio passano i 15, e allora a myGlass restano i brani della libreria, già
    sullo schermo, come quando i 10 s scadono. Con la libreria vuota la prima domanda aspetta questa ricerca nei suoi 15 s;
    se non ci sta, la 0.9.0 chiede di nuovo da sé, una volta, **con un collegamento nuovo** (`seek` in
    `search/MusicApps.kt`, con `askAgain`: un `Seek` nuovo, dopo che il primo si è scollegato; non la stessa connessione), e
    la domanda trova la stessa ricerca (`current`) se il servizio di Xonos è ancora vivo, se no ne fa una sua, che aspetta
    da capo al più 10 s. La 0.8.1 ha una risposta sola in 15 s, e la ricerca ne può prendere fino a 8
    (`SEARCH_PROVIDER_SOFT_TIMEOUT`): per lei 5. Un servizio che non si carica (la rete, un accesso che non va) non deve far
    perdere tutto: con la 0.9.0 gli altri arrivano dopo 10 s invece di 5, con quelli della libreria già sullo schermo. La
    ricerca è una sola per parole, e il tempo lo decide chi la fa partire: chi chiede le stesse parole mentre cerca aspetta
    quella; se è partita col tempo corto la risposta è `From.LOADING`, che non si tiene, e la domanda dopo ne fa una nuova
    col tempo suo. La libreria non aspetta: con `AGAIN` i suoi brani a 2 s segnati `MORE`, poi `ALL` ha anche quelli di
    Spotify, sotto; la 0.8.1 (fino a 9 s) e la 0.8.0 (2 s) come prima, coi loro tempi. Scaduto il tempo si cerca con quelli
    che ci sono, ma la risposta è `From.LOADING`, non «tutti i servizi»: non si tiene (la domanda dopo cerca di nuovo, e
    aspetta di nuovo), con `AGAIN` porta `MORE` (`ALL` è allora una ricerca nuova, che può avere quelli che mancavano), e
    senza brani non si risponde (`Answer.quiet`, poi `Silences`, come `From.NOWHERE`): nessuno può dire «niente». Nel
    registro, solo numeri e parole fisse: «myGlass: Music Assistant ha caricato i servizi, aspettato N ms prima di cercare
    in tutti», «myGlass: Music Assistant caricava ancora i servizi dopo N ms: si cerca in quelli che ci sono» e «myGlass: N
    brani in M ms (i servizi si caricavano ancora; …)».
  - Per un'auto, per myCar e per il telefono non cambia niente, né i tempi né gli elenchi: `starting` lo legge solo la
    ricerca di myGlass, e `info` si chiede solo a un Music Assistant che ha detto "starting". **Da decidere con l'utente**:
    la stessa attesa servirebbe anche alla ricerca dell'auto (`Menu.search` dopo `awaitConnected(Need.CAR)`) e a quella del
    telefono, che col server appena partito hanno lo stesso guasto (i soli servizi caricati, senza dirlo).
  - Provato: `MyGlassCheckKt` (19 prove nuove: lo stato letto, i servizi caricati in tempo, `AGAIN` e poi `ALL`, la 0.8.1 e
    la 0.8.0, l'attesa contata da collegati, i servizi che non si caricano, `From.LOADING` non tenuta e vuota senza
    risposta, la ricerca che fallisce; coi 10 s altre 12, 146 in tutto: i servizi caricati in 7 s, con `AGAIN` la libreria a
    2 s con `MORE` e poi `ALL` con tutti, con la libreria vuota tutti alla prima domanda, la 0.8.1 e la 0.8.0 ancora a 5 s,
    i servizi che non si caricano mai con `AGAIN` e poi `ALL` (dopo 10 s quelli che ci sono, non tenuti), la ricerca fatta
    partire dalla 0.8.1 e chiesta dalla 0.9.0; con 5 s anche per la 0.9.0 ne falliscono 11, con 10 per tutti 4) e
    `StartingCheckKt` col finto `tools/harness/starting_ma.py` (lo stato del primo messaggio, l'evento, l'evento perso letto
    con `info`, nessuno stato, uno sconosciuto, `info` che non c'è, la connessione nuova).
  - Provato su GitHub con myGlass vera (corsa 52322059024 di myGlass, banco `ci/try-music-servizi`, risultati in
    `ci/preview-ci-try-music-servizi`, `STATES="server-starting back"` in `try_music.py`; la 0.9.0 firmata della Release a
    mano 52306193226; Xonos di 37b2bb0, senza 95fab77, che tocca solo `release` e la fine di una connessione vecchia). Server
    appena partito (Xonos congelata, server fermo, il tocco lo fa ripartire), «vento»: con Android 17 la libreria in 2,1 s
    con `MORE`, i servizi caricati 4,4 s dopo il collegamento, poi `ALL` con 3 brani 10,4 s dopo la sua domanda (a schermo a
    15,8 s dal tocco); con Android 15 la libreria in 6,5 s (c'era da collegarsi) con `MORE`, i servizi 3,4 s dopo il
    collegamento, `ALL` con 3 brani in 9,5 s (a schermo a 18,6 s). I primi brani non si muovono, gli altri vengono sotto. Il
    giro dopo, «sabbia», col server pronto, come prima: la libreria in 2,0 s con `MORE`, `ALL` con 3 brani in 4,0 s, senza
    aspettare. Il margine allora: 4,4 s su 5, con Music Assistant sul runner (ora 10, qui sotto).
  - Coi 10 s (ramo `claude/myglass-attesa`), provato su GitHub con myGlass vera: corsa 52337213111 di myGlass, banco
    `ci/try-music-attesa` (risultati in `ci/preview-ci-try-music-attesa`), la stessa 0.9.0 firmata, Xonos di bd4aded,
    Android 15 e 17. Il servizio lento si carica tardi: mentre Music Assistant lo carica (chiede le estensioni solo allora)
    il finto non risponde, e `try_music.py` lo lascia andare 7 s dopo che Xonos ha scritto «Collegato a Music Assistant»
    (`LOADED_AFTER`), oltre i 5 s di prima. Server appena partito, «vento»: con Android 17 la libreria in 2,3 s con `MORE`,
    i servizi caricati 7,4 s dopo il collegamento, `ALL` con 3 brani 13,5 s dopo la sua domanda (a schermo a 18,7 s dal
    tocco); con Android 15 la libreria in 5,1 s (c'era da collegarsi) con `MORE`, i servizi 7,1 s dopo il collegamento,
    `ALL` con 3 brani in 13,0 s (a schermo a 21,6 s). I primi brani non si muovono, gli altri vengono sotto; il tocco su un
    brano suona in 1,9 e 4,2 s. Il margine: `ALL` arriva 1,5-2,0 s prima dei 15 s che la 0.9.0 gli dà, con una ricerca di 6
    s (quella del servizio lento); con una di 1-3 s sarebbero 4-7 s. Con 5 s la ricerca sarebbe partita prima che il
    servizio lento fosse caricato: sul banco non provato, lo dicono le prove di `MyGlassCheckKt`, che con 5 s falliscono. Il
    giro dopo, «sabbia», col server pronto, come prima: la libreria in 2,0 s con `MORE`, `ALL` con 3 brani in 4,0 s.
  - **Non provato**: sul telefono, con Spotify vero, col server sul telefono vero (quanto ci mette Spotify a caricarsi lì
    non è misurato), la 0.8.1 con il server appena partito, e con myGlass vera la libreria vuota e un servizio che non si
    carica mai (solo `MyGlassCheckKt`).
- Da portare in myCar: solo `Searches` (il suo `PlaybackService` ha la stessa mappa; non è esportato, e viaggi e
  `ServerKeeper` lì non ci sono). `QuickSearches`, `Silences` e `Menu.songs` servono solo a myGlass, che myCar non lo fa
  cercare.
- Provato: `MyGlassCheckKt`, `KeeperCheckKt`; e il testo vero delle funzioni toccate, prima e dopo, con Media3, Android e
  tempo finti (fuori dal repository): 3000 giornate a caso di Gearslip, myCar, Android Auto, Bluetooth, un browser di Media3
  e una finta myGlass, identiche, e altre 4000 in cui Android congela Xonos, identiche. Un'auto che sveglia Xonos congelato
  dopo una ricerca di myGlass (server finto: 8 s per partire, 4 per fermarsi) ha il menu dopo 0,9 s: su `main` dopo 8,9,
  senza i 3 s dopo 12,4. Con myGlass firmata davvero e con Xonos congelato da Android da solo: sul banco, «Con myGlass
  vera» qui sopra, ma con Music Assistant fuori dal telefono, quindi senza `ServerKeeper`. **Non provato**: sul telefono,
  con un'auto, col server sul telefono congelato con Xonos; quanto dura un arresto vero non è misurato.

## Lingue

- `Language.kt`: en (predefinita), it, es, de, fr, pt, el, ru, zh-CN. La scelta vale per la schermata
  (attachBaseContext) e per il menu in auto (`ResourceLabels`).
- Testi in `res/values*/strings.xml`: stesse chiavi in ogni lingua, plurali con le forme giuste
  (russo one/few/many/other, cinese solo other). Dopo ogni modifica: `python3 tools/check_strings.py`.

## Come si verifica (senza telefono)

Vedi `tools/README.md`: un Music Assistant vero in Docker (album con copertine e testi, 720 brani, un
podcast RSS e un finto servizio di ricerca podcast) e un banco di prova JVM che compila le parti
dell'app senza Android (data, sendspin, Menu, phone/model) e fa le stesse cose del telefono e di
Gearslip (`PhoneCheckKt` per l'app del telefono). La parte Android si verifica solo compilando su GitHub.

L'aspetto si guarda con `tools/screens`: Compose Desktop disegna in PNG le stesse composable con dati
finti. Compose Desktop dalla 1.6 vuole librerie androidx che stanno solo sul Maven di Google: il workflow
"Schermate" le mette, con le PNG e il log, nel riferimento nascosto `refs/xonos/screens` (non è un ramo).
Copiate in `tools/screens/libs`, si disegna anche qui in una ventina di secondi. Le schermate del README
(`docs/*.jpg`) vengono da lì, in inglese. L'utente giudica comunque sul telefono (caratteri, densità,
gesti e animazioni sono diversi).

Nella sandbox: Docker Hub risponde 429, si usa `mirror.gcr.io` (vedi `tools/README.md`); se il lavoro
si riavvia, il demone Docker si ferma e i container `ma` e `pods` vanno riavviati (`docker start`).
Altre prove del banco: `ServicesCheckKt` (con il servizio finto `tools/ma-test/xonos_test`),
`PlayersCheckKt` (una cassa finta, anche la sua coda), `AccountCheckKt`, `PerfCheckKt`, `PlaylistCheckKt`,
`SearchCheckKt`, `ArtCheckKt`, `StartCheckKt` (l'avvio dell'audio senza server), `SkipCheckKt` (raccolta dei salti, `SkipPlan`, `SkipTrace`).

Le misure sull'emulatore: il workflow "Misure" parte con `[misure]` nel messaggio del commit (con
`[profilo]` genera anche il Baseline Profile) o a mano; costruisce MA in Docker sul runner, l'app
release (R8) e le prove di `baselineprofile/`, e mette tabella, log e tracce in
`refs/xonos/measures/<ramo con - al posto di />`. Sull'emulatore (senza GPU) contano i confronti, non
i valori assoluti; le prove usano gli id dei testTag (`Modifier.automationIds()`).
- Si confrontano solo numeri della stessa esecuzione: tra esecuzioni diverse cambiano la macchina di
  GitHub (l'avvio è variato del 30% con lo stesso codice) e, se si toccano le prove, la lunghezza dei
  gesti. Per un prima/dopo vero servirebbe misurare le due versioni nello stesso job (non c'è ancora).
- Risultati che reggono (ottobre 2026, playlist di 2880 brani): conversione sul thread principale da
  130 ms a 0, heap massimo da 163 a 83 MB, memoria anonima da 256 a 174 MB, lettura del JSON da 2,1 a
  1,5 s. L'APK con R8 parte, si collega e suona Opus, nessun arresto. Avvio, scorrimento e lettore non
  hanno un miglioramento dimostrato sull'emulatore; con e senza Baseline Profile la differenza è nel rumore.
- Mentre Xonos suona, il servizio in primo piano tiene vivo il processo: la prova d'avvio a freddo a
  volte si ferma con "must not be running prior to cold start" (andrebbe fermata la musica prima).

## Richieste dell'utente

Fatte: app sul telefono con grafica moderna (riproduzione, mini-lettore, libreria, ricerca), testi
sincronizzati sul telefono, fluidità (R8, Baseline Profile, elenchi fuori dal thread principale, meno
ricomposizioni, schermate salvate), server trovati in rete e accesso con nome utente e password,
gestione dei servizi di MA per gli admin, donazioni in bitcoin, "Suona su" con passaggio della coda, playlist
modificabili (aggiungi, togli, nuova, elimina) e coda modificabile (suona dopo, togli), Music Assistant sul
telefono stesso scaricato su richiesta ("Fai diventare Xonos il tuo server Music Assistant", da provare sul telefono),
Spotify per tutti gli account Premium su quel server: Soloist dentro proot (0.1.49; sul telefono dell'utente
l'abbinamento riesce e la musica parte, ma Soloist non si fermava: corretto nella 0.1.50, da riprovare sul telefono).
Proposto, non fatto: cercare dal telefono con mDNS/SSDP le casse che MA non vede e suggerire il
servizio da aggiungere. Ancora da fare:

3. Cali di rete: almeno 3 brani coperti (per poter saltare in galleria) e 10 minuti di podcast.
   Per i podcast si può (episodi scaricati dall'indirizzo diretto). Per la musica in streaming il
   limite è il server (30 s): serve una modifica a Music Assistant/aiosendspin, da proporre a monte;
   per la musica dei server propri (Jellyfin, Plex, Subsonic) si può scaricando direttamente da lì.
4. Offline: podcast e librerie proprie; per le playlist di Spotify, scaricare le copie dei brani
   presenti nella libreria propria dell'utente. Niente copie dai servizi in streaming.
5. Coda e playlist: fatto (vedi sopra). Si potrebbe aggiungere il riordino trascinando.
