package harness

import it.xonos.ma.data.Connection
import it.xonos.ma.data.MaRepository
import it.xonos.ma.data.Settings
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

/**
 * Music Assistant appena partito, che carica ancora i servizi ([MaRepository.starting]), contro un finto Music Assistant
 * (tools/harness/starting_ma.py, STARTING_URL): lo stato del primo messaggio, l'evento `core_state_updated`, l'evento passato
 * prima dell'accesso che si legge con `info`, un server che non dice lo stato o ne dice uno che non si conosce, `info` che non
 * c'è, una connessione nuova che ricomincia dal suo stato. Quanto aspetta la ricerca di myGlass lo prova MyGlassCheck.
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

    /** Quanto ci mette [repo] a dire che i servizi sono caricati, al più [ms]: null se non lo dice. */
    suspend fun loadedIn(repo: MaRepository, ms: Long): Long? {
        val begun = System.nanoTime()
        val loaded = repo.servicesLoaded(ms)
        return ((System.nanoTime() - begun) / 1_000_000).takeIf { loaded }
    }

    connected("evento").let { repo ->
        val first = repo.starting.value
        val ms = loadedIn(repo, 3_000)
        check("«starting» nel primo messaggio: si aspetta", first)
        check("... e l'evento «running» lo chiude", ms != null && ms in 250..1_000 && !repo.starting.value, "$ms ms")
        repo.release()
    }

    connected("perso").let { repo ->
        val ms = loadedIn(repo, 3_000)
        check("L'evento passato prima dell'accesso: lo dice «info», subito dopo", ms != null && ms < 400 && !repo.starting.value, "$ms ms")
        repo.release()
    }

    connected("fermo").let { repo ->
        val ms = loadedIn(repo, 500)
        check("Sempre «starting»: dopo il tempo dato non è caricato", ms == null && repo.starting.value)
        repo.release()
        check("... e lasciata la connessione non c'è niente da aspettare", !repo.starting.value)
    }

    for (case in listOf("senza", "ignoto")) connected(case).let { repo ->
        val first = repo.starting.value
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
        val between = repo.starting.value
        withTimeout(10_000) { repo.connection.first { it is Connection.Connected } }
        check("... chiusa, senza connessione non si aspetta niente", !between)
        check("... e la connessione nuova ricomincia dal suo stato: «starting»", repo.starting.value)
        delay(300)
        check("... che resta finché lo dice", repo.starting.value)
        repo.release()
    }

    println(if (failures == 0) "Tutto bene" else "Qualcosa non va: $failures")
    kotlin.system.exitProcess(if (failures == 0) 0 else 1)
}
