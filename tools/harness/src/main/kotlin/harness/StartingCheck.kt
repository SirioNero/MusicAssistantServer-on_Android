package harness

import it.xonos.ma.data.Connection
import it.xonos.ma.data.MaRepository
import it.xonos.ma.data.Settings
import it.xonos.ma.playback.QuickSearches
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Music Assistant appena partito, che carica ancora i servizi ([MaRepository.starting]), contro un finto Music Assistant
 * (tools/harness/starting_ma.py, STARTING_URL): lo stato del primo messaggio, l'evento `core_state_updated`, l'evento passato
 * prima dell'accesso che si legge con `info`, da pronto non si torna indietro, un server che non dice lo stato o ne dice uno
 * che non si conosce, `info` che non c'è, una connessione nuova che ricomincia dal suo stato, e quella che cade mentre si
 * aspetta: non vuol dire «caricati», si guarda la connessione dopo (anche con la ricerca di myGlass vera, `QuickSearches`). Le
 * regole della ricerca le prova MyGlassCheck.
 */
fun main(): Unit = runBlocking {
    val base = System.getenv("STARTING_URL") ?: "http://127.0.0.1:18096"
    var failures = 0
    fun check(name: String, ok: Boolean, detail: String = "") {
        println((if (ok) "OK  " else "NO  ") + name + if (detail.isNotEmpty()) " · $detail" else "")
        if (!ok) failures++
    }

    suspend fun connected(case: String): MaRepository {
        val settings = Settings().also { it.save(Settings.Config("$base/$case", "", "finto")) }
        val repo = MaRepository(settings)
        repo.acquire()
        withTimeout(10_000) { repo.connection.first { it is Connection.Connected } }
        return repo
    }

    /** Se [repo] dice che i servizi sono caricati, aspettando al più [ms], e dopo quanti ms risponde. */
    suspend fun loadedAfter(repo: MaRepository, ms: Long): Pair<Boolean, Long> {
        val begun = System.nanoTime()
        val loaded = repo.servicesLoaded(ms)
        return loaded to (System.nanoTime() - begun) / 1_000_000
    }

    /** Quanto ci mette [repo] a dire che i servizi sono caricati, al più [ms]: null se non lo dice. */
    suspend fun loadedIn(repo: MaRepository, ms: Long): Long? = loadedAfter(repo, ms).let { (loaded, ms) -> ms.takeIf { loaded } }

    connected("evento").let { repo ->
        val first = repo.starting
        val ms = loadedIn(repo, 3_000)
        check("«starting» nel primo messaggio: si aspetta", first)
        check("... e l'evento «running» lo chiude", ms != null && ms in 250..1_000 && !repo.starting, "$ms ms")
        repo.release()
    }

    connected("perso").let { repo ->
        val ms = loadedIn(repo, 3_000)
        check("L'evento passato prima dell'accesso: lo dice «info», subito dopo", ms != null && ms < 400 && !repo.starting, "$ms ms")
        repo.release()
    }

    connected("indietro").let { repo ->
        val ms = loadedIn(repo, 3_000)
        delay(600) // la risposta di «info» con "starting" arriva 0,3 s dopo l'evento
        check("Da pronto non si torna indietro: «info» partito prima dell'evento non conta", ms != null && ms < 300 && !repo.starting, "$ms ms")
        repo.release()
    }

    connected("fermo").let { repo ->
        val ms = loadedIn(repo, 500)
        check("Sempre «starting»: dopo il tempo dato non è caricato", ms == null && repo.starting)
        repo.release()
        check("... e lasciata la connessione non c'è niente da aspettare", !repo.starting)
    }

    for (case in listOf("senza", "ignoto")) connected(case).let { repo ->
        val first = repo.starting
        val ms = loadedIn(repo, 1_000)
        check(
            if (case == "senza") "Un server che non dice lo stato (prima della 2.8): pronto" else "Uno stato che non si conosce: pronto",
            !first && ms != null && ms < 50,
            "$ms ms",
        )
        repo.release()
    }

    connected("noinfo").let { repo ->
        val ms = loadedIn(repo, 3_000)
        check("«info» che non c'è: si aspetta l'evento", ms != null && ms in 450..1_200, "$ms ms")
        repo.release()
    }

    connected("nuova-${System.nanoTime()}").let { repo ->
        val ms = loadedIn(repo, 3_000)
        check("Una connessione: «running» con l'evento", ms != null && ms < 1_000, "$ms ms")
        withTimeout(5_000) { repo.connection.first { it is Connection.Failed } }
        val between = repo.starting
        withTimeout(10_000) { repo.connection.first { it is Connection.Connected } }
        check("... chiusa, senza connessione non si aspetta niente", !between)
        check("... e la connessione nuova ricomincia dal suo stato: «starting»", repo.starting)
        delay(300)
        check("... che resta finché lo dice", repo.starting)
        repo.release()
    }

    // La connessione che cade mentre si aspetta (il server che si chiude e riparte, un cambio di rete col server appena
    // riavviato, un accesso nuovo col token): non vuol dire «caricati». La prima connessione si chiude 0,8 s dopo l'accesso
    // dicendo ancora "starting"; Xonos si ricollega un secondo dopo.
    connected("cade-${System.nanoTime()}").let { repo ->
        val first = repo.starting
        val gap = async {
            withTimeout(5_000) { repo.connection.first { it is Connection.Failed } }
            delay(200) // fra la caduta e il collegamento nuovo (un secondo dopo)
            repo.starting
        }
        val (loaded, ms) = loadedAfter(repo, 3_000)
        check("Caduta mentre si aspetta: non vuol dire «caricati»", first && !loaded && ms >= 2_900, "$ms ms")
        check("... fra le due connessioni non si aspetta niente", !gap.await())
        withTimeout(10_000) { repo.connection.first { it is Connection.Connected } }
        check("... e quella dopo ricomincia dal suo stato: «starting»", repo.starting)
        repo.release()
    }

    connected("rientra-${System.nanoTime()}").let { repo ->
        val (loaded, ms) = loadedAfter(repo, 5_000)
        check("Caduta, e la connessione dopo dice «running»: caricati, ma da lei", loaded && ms in 1_500..4_000 && !repo.starting, "$ms ms")
        repo.release()
    }

    connected("riparte-${System.nanoTime()}").let { repo ->
        val (loaded, ms) = loadedAfter(repo, 5_000)
        check("Caduta, e la connessione dopo dice «starting» e poi «running»: caricati col suo evento", loaded && ms in 1_900..4_500, "$ms ms")
        repo.release()
    }

    // Lo stesso con la ricerca di myGlass vera: come in PlaybackService, da collegati si aspettano i servizi, poi si cerca.
    connected("cade-${System.nanoTime()}").let { repo ->
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        suspend fun linked() = withTimeoutOrNull(20_000) { repo.connection.first { it is Connection.Connected } }
        var startingAtSearch: Boolean? = null
        val quick = QuickSearches<String>(
            scope,
            { System.nanoTime() / 1_000_000 },
            library = { linked(); listOf("dalla libreria") },
            everywhere = {
                linked()
                startingAtSearch = repo.starting
                listOf("dalla libreria", "dai servizi caricati")
            },
            loaded = { ms -> linked(); !repo.starting || repo.servicesLoaded(ms) },
            loadingMs = 3_000,
            againLoadingMs = 3_000,
        )
        val all = quick.reply("faro", QuickSearches.Ask.ALL)
        check(
            "Caduta mentre myGlass aspetta: la risposta è «i servizi si caricavano ancora»",
            all.from == QuickSearches.From.LOADING && all.items.size == 2 && startingAtSearch == true,
            "${all.from}, cercato con «starting» $startingAtSearch",
        )
        val again = quick.reply("faro", QuickSearches.Ask.ALL)
        check("... non si tiene: la stessa domanda dopo cerca di nuovo", again.from == QuickSearches.From.LOADING, "${again.from}")
        scope.cancel()
        repo.release()
    }

    println(if (failures == 0) "Tutto bene" else "Qualcosa non va: $failures")
    kotlin.system.exitProcess(if (failures == 0) 0 else 1)
}
