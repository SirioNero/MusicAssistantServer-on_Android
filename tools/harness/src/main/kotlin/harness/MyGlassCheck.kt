package harness

import it.xonos.ma.data.ServerInfo
import it.xonos.ma.playback.MyGlass
import it.xonos.ma.playback.QuickSearches
import it.xonos.ma.playback.QuickSearches.Ask
import it.xonos.ma.playback.QuickSearches.From
import it.xonos.ma.playback.Searches
import it.xonos.ma.playback.Silences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

/** Music Assistant che non finisce mai di caricare i servizi. */
private const val NEVER = Long.MAX_VALUE

/** Le ricerche di tutti tranne myGlass, che non hanno un modo di chiedere: come prima del patto. */
private fun <B, I> Searches<B, Ask?, I>.put(browser: B, query: String, results: List<I>) = put(browser, query, null, results)

private operator fun <B, I> Searches<B, Ask?, I>.get(browser: B, query: String) = get(browser, query, null)

private fun <B, I> Searches<B, Ask?, I>.served(browser: B, query: String, page: Int, pageSize: Int) = served(browser, query, null, page, pageSize)

/**
 * myGlass che cerca in Xonos, senza Android: chi è myGlass ([MyGlass]), la mappa delle ricerche da fuori che si svuota
 * ([Searches]) e le sue risposte che non aspettano ([QuickSearches], con tempi veri ma corti), anche col patto della 0.9.0
 * (AGAIN, ALL, MORE) e per le myGlass di prima secondo la versione: la prima risposta che arriva dopo il tempo, e quando
 * nessuno ci riesce il silenzio e la chiusura dopo ([Silences]). Il server acceso solo per la sua domanda, e per un minuto
 * dopo, lo prova KeeperCheck.
 */
fun main() {
    var failures = 0
    fun check(label: String, ok: Boolean, detail: String = "") {
        if (!ok) failures++
        println("${if (ok) "OK " else "NO "} $label${if (detail.isNotEmpty()) " · $detail" else ""}")
    }

    // ---------- Chi è myGlass ----------

    val name = "io.github.sirionero.myglass"
    val cert = "e477a4794b984927360e9ae4a31e87cb08a26c54e0e27e4334116d1c7cdccc31"
    fun hex(bytes: ByteArray) = bytes.joinToString("") { "%02x".format(it) }

    /** Un telefono finto: i pacchetti di chi chiama (null: Android non lo mostra), e col certificato di chi è firmato ognuno. */
    class Phone(val packages: Array<String>?, val certs: Map<String, String>) {
        var asked = 0

        fun says(pkg: String) = MyGlass.matches(
            pkg,
            packages = { asked++; packages },
            signed = { p, sha256 -> asked++; certs[p] == hex(sha256) },
        )
    }

    check("myGlass, col suo certificato", Phone(arrayOf(name), mapOf(name to cert)).says(name))
    check("Lo stesso nome con un'altra firma: no", !Phone(arrayOf(name), mapOf(name to "00" + cert.drop(2))).says(name))
    check("Lo stesso nome senza una firma nota (Android prima del 9): no", !Phone(arrayOf(name), emptyMap()).says(name))
    // Un MediaController dichiara lui come si chiama: myGlass c'è davvero sul telefono, ma chi chiama è un altro.
    check("Un'altra app che si presenta come myGlass: no", !Phone(arrayOf("com.example.app"), mapOf(name to cert)).says(name))
    check("Un'app che Android non mostra a Xonos: no", !Phone(null, mapOf(name to cert)).says(name))

    val others = listOf(
        "$name.dev", "$name.debug", "${name}2", " $name", "$name ", name.uppercase(), "io.github.sirionero.myGlass",
        "io.github.sirionero", "io.github.sirionero.mycar", "io.github.sirionero.mycar.dev", "it.xonos.ma",
        "com.google.android.projection.gearhead", "com.android.systemui", "com.android.bluetooth",
        "android.media.session.MediaController", "",
    )
    // Tutti firmati col certificato giusto, come myCar: conta il nome esatto, e ad Android non si chiede niente.
    val wrong = others.filter { other -> Phone(arrayOf(other), mapOf(other to cert)).let { it.says(other) || it.asked > 0 } }
    check("Tutti gli altri nomi, anche .dev e myCar col certificato giusto: no, senza chiedere niente ad Android", wrong.isEmpty(), wrong.toString())

    // ---------- Le ricerche da ritirare ----------

    val car = "auto"
    val glass = "myGlass"
    fun songs(n: Int) = List(n) { "brano ${it + 1}" }

    run {
        val searches = Searches<String, Ask?, String>()
        check("Niente di pronto prima di una ricerca", searches[car, "a"] == null && searches.size == 0)
        searches.put(car, "a", songs(7))
        check("Pronta, non se ne va guardandola", searches[car, "a"] == songs(7) && searches[car, "a"] == songs(7) && searches.size == 1)
        // I browser di prima (Gearslip, myCar, myGlass) chiedono tutto insieme.
        searches.served(car, "a", 0, Int.MAX_VALUE)
        check("Servita tutta insieme: non c'è più", searches[car, "a"] == null && searches.size == 0)
        searches.served(car, "a", 0, Int.MAX_VALUE)
        check("Servita di nuovo: niente da togliere", searches.size == 0)
    }

    run {
        val searches = Searches<String, Ask?, String>()
        searches.put(car, "a", songs(5))
        searches.served(car, "a", 0, 2)
        searches.served(car, "a", 1, 2)
        check("A pagine: resta finché manca l'ultima", searches[car, "a"] == songs(5))
        searches.served(car, "a", 2, 2)
        check("... e con l'ultima se ne va", searches.size == 0)
        searches.put(car, "a", songs(4))
        searches.served(car, "a", 1, 2)
        check("L'ultima pagina piena giusta: se ne va", searches.size == 0)
        searches.put(car, "a", emptyList())
        searches.served(car, "a", 0, 20)
        check("Nessun risultato: servita alla prima pagina", searches.size == 0)
        searches.put(car, "a", songs(3))
        searches.served(car, "a", 0, 0)
        check("Senza misura della pagina è tutto", searches.size == 0)
        searches.put(car, "a", songs(3))
        searches.served(car, "a", Int.MAX_VALUE, Int.MAX_VALUE)
        check("Una pagina oltre la fine non la tiene", searches.size == 0)
    }

    run {
        // Due ricerche uguali dello stesso browser: Media3 le serve insieme, quindi si prendono prima di servirle.
        val searches = Searches<String, Ask?, String>()
        searches.put(car, "a", songs(3))
        val first = searches[car, "a"]
        val second = searches[car, "a"]
        searches.served(car, "a", 0, Int.MAX_VALUE)
        searches.served(car, "a", 0, Int.MAX_VALUE)
        check("Due richieste uguali insieme hanno tutte e due i risultati", first == songs(3) && second == songs(3) && searches.size == 0)
    }

    run {
        val searches = Searches<String, Ask?, String>()
        searches.put(car, "a", songs(3))
        searches.put(glass, "a", songs(5))
        check("Le stesse parole di due browser: ognuno le sue", searches[car, "a"] == songs(3) && searches[glass, "a"] == songs(5))
        searches.served(glass, "a", 0, Int.MAX_VALUE)
        check("Servita a uno, all'altro resta", searches[glass, "a"] == null && searches[car, "a"] == songs(3))
        searches.put(glass, "b", songs(1))
        searches.put(glass, "c", songs(1))
        searches.forget { it == glass }
        check("Uno si scollega: se ne vanno le sue, non quelle degli altri", searches.size == 1 && searches[car, "a"] == songs(3))
        searches.forget { true }
        check("Si scollegano tutti: vuota", searches.size == 0)
    }

    run {
        val searches = Searches<String, Ask?, String>()
        var most = 0
        for (i in 1..50) {
            searches.put(if (i % 3 == 0) car else glass, "$i", songs(2))
            most = maxOf(most, searches.size)
        }
        check("50 ricerche mai ritirate: mai più di ${Searches.MAX}", most == 4 && searches.size == 4, "$most")
        check("... e sono le ultime", (47..50).all { searches[if (it % 3 == 0) car else glass, "$it"] != null })
        // La 49 rifatta: non fa posto a nessuna, perché il suo ce l'ha già, e adesso è la più nuova.
        searches.put(glass, "49", songs(9))
        check("Una rifatta prende il posto della sua", searches.size == 4 && searches[glass, "47"] != null && searches[glass, "49"] == songs(9))
        for (i in 51..53) searches.put(glass, "$i", songs(2))
        check("... ed è la più nuova: dopo altre tre c'è ancora", searches[glass, "50"] == null && searches[glass, "49"] == songs(9) && searches.size == 4)
    }

    // ---------- Come chiede myGlass: i segni del patto, se no la versione ----------

    run {
        var reads = 0
        fun version(installed: Long?): () -> Long? = { reads++; installed }
        check("ALL vince su AGAIN", QuickSearches.ask(again = true, all = true, version(800)) == Ask.ALL)
        check("Con AGAIN: subito, e la sola libreria segnata", QuickSearches.ask(again = true, all = false, version(800)) == Ask.AGAIN)
        check("Con ALL: quando hanno risposto tutti", QuickSearches.ask(again = false, all = true, version(801)) == Ask.ALL)
        check("Coi segni la versione non si chiede ad Android", reads == 0, "$reads")
        check("Senza segni la 0.8.1 (801): tutti i servizi fino a 9 s", QuickSearches.ask(false, false, version(801)) == Ask.PATIENT)
        check("... e quelle dopo (900, 10000)", listOf(900L, 10_000L).all { QuickSearches.ask(false, false, version(it)) == Ask.PATIENT })
        check("Senza segni la 0.8.0 (800) e prima: come adesso", listOf(800L, 703L, 1L).all { QuickSearches.ask(false, false, version(it)) == Ask.HASTY })
        check("Una versione che Android non dice: come la 0.8.0", QuickSearches.ask(false, false, version(null)) == Ask.HASTY)
        check("I segni del patto", MyGlass.AGAIN == "io.github.sirionero.myglass.AGAIN" && MyGlass.ALL == "io.github.sirionero.myglass.ALL" && MyGlass.MORE == "io.github.sirionero.myglass.MORE" && MyGlass.PATIENT == 801L)
    }

    run {
        val searches = Searches<String, Ask?, String>()
        searches.put(glass, "a", Ask.AGAIN, songs(3))
        check("Le stesse parole chieste in due modi: la risposta di AGAIN non è di chi chiede ALL", searches[glass, "a", Ask.ALL] == null && searches[glass, "a", Ask.AGAIN] == songs(3))
        searches.put(glass, "a", Ask.ALL, songs(7))
        searches.put(car, "a", songs(2))
        searches.put(glass, "b", Ask.AGAIN, songs(1))
        check("... ognuna la sua", searches[glass, "a", Ask.AGAIN] == songs(3) && searches[glass, "a", Ask.ALL] == songs(7) && searches.size == 4)
        searches.drained(glass, "a")
        check("Servite insieme da Media3: di quelle parole di quel browser non resta niente, il resto sì", searches.size == 2 && searches[car, "a"] == songs(2) && searches[glass, "b", Ask.AGAIN] == songs(1))
    }

    /**
     * Come Media3 1.11.1 serve un browser di prima (`BrowserLegacyCb.onSearchResultChanged` di `MediaLibraryServiceLegacyStub`):
     * le domande aspettano in una lista; quando il servizio ne annuncia una (`notifySearchResultChanged`) toglie tutte quelle
     * dello stesso browser con le stesse parole, comunque chieste, e per ognuna chiede subito i risultati coi suoi extras. Qui
     * ognuna legge la voce del suo modo, come `onGetSearchResult` in PlaybackService (null: la calcola da sé), e dopo
     * l'annuncio si svuota come lì (`drained`). [byKind] falso: una voce sola per tutti i modi, come prima del patto.
     */
    class LegacyBrowser(val byKind: Boolean) {
        val searches = Searches<String, Ask?, String>()
        val waiting = mutableListOf<Ask>()
        val got = mutableMapOf<Ask, List<String>?>()

        fun asks(kind: Ask) {
            waiting += kind
        }

        /** onSearch di [kind] ha finito: mette i risultati e li annuncia. */
        fun found(kind: Ask, results: List<String>) {
            val key = kind.takeIf { byKind }
            searches.put(glass, "faro", key, results)
            val served = waiting.toList()
            waiting.clear()
            for (one in served) got[one] = searches[glass, "faro", one.takeIf { byKind }]
            searches.drained(glass, "faro")
        }
    }

    run {
        val library = songs(3)
        val legacy = LegacyBrowser(byKind = true)
        // AGAIN e ALL insieme sulla stessa connessione: AGAIN risponde per prima (2 s), ALL quando hanno risposto tutti.
        legacy.asks(Ask.AGAIN)
        legacy.asks(Ask.ALL)
        legacy.found(Ask.AGAIN, library)
        check("AGAIN e ALL insieme: ad AGAIN la sua risposta", legacy.got[Ask.AGAIN] == library)
        check("... e chi chiede tutto non riceve la sola libreria: la chiede da sé", Ask.ALL in legacy.got && legacy.got[Ask.ALL] == null)
        check("... e dopo l'annuncio non resta niente", legacy.searches.size == 0)
        legacy.found(Ask.ALL, songs(9))
        check("La risposta di ALL arriva quando nessuno aspetta più: non resta, per nessuno", legacy.searches.size == 0)

        val before = LegacyBrowser(byKind = false)
        before.asks(Ask.AGAIN)
        before.asks(Ask.ALL)
        before.found(Ask.AGAIN, library)
        check("(Senza il modo nella chiave, chi chiede tutto avrebbe avuto la sola libreria)", before.got[Ask.ALL] == library)
    }

    // ---------- Le risposte a myGlass, che non aspetta ----------

    /**
     * Un Music Assistant finto: [connecting] ms prima di poter cercare (Xonos che si collega), poi la libreria in
     * [libraryMs] e tutti i servizi in [everywhereMs], o un errore. Conta le ricerche fatte. L'orologio dei brani tenuti lo
     * muove la prova ([clock]).
     */
    class Server(val scope: CoroutineScope) {
        var connecting = 0L
        var libraryMs = 10L
        var everywhereMs = 30L

        /**
         * Quanto ci mette Music Assistant, da collegati, a finire di caricare i servizi: 0 già caricati (o non lo dice),
         * [NEVER] mai. Con un'attesa la ricerca in tutti i servizi conta [connecting] in [QuickSearches.loaded], non qui.
         */
        var services = 0L

        /** Quanto ha dato QuickSearches all'attesa dei servizi, l'ultima volta. */
        var loadingGiven = -1L
        var libraryHas = listOf("dalla libreria")
        var everywhereHas = listOf("dalla libreria", "da un servizio")
        var fails = false
        var libraryFails = false
        var clock = 0L
        val asked = mutableMapOf<String, Int>()

        /** Le ricerche fermate a metà (libreria o tutti i servizi). */
        var stopped = 0

        private suspend fun waits(ms: Long) = try {
            delay(ms)
        } catch (e: CancellationException) {
            stopped++
            throw e
        }

        val quick = QuickSearches(
            scope,
            { clock },
            library = {
                waits(connecting + libraryMs)
                if (libraryFails) error("finto: la libreria non risponde")
                libraryHas
            },
            everywhere = { query ->
                asked[query] = (asked[query] ?: 0) + 1
                waits((if (services == 0L) connecting else 0L) + everywhereMs)
                if (fails) error("finto: Music Assistant non risponde")
                everywhereHas
            },
            loaded = { ms ->
                loadingGiven = ms
                if (services == 0L) {
                    true
                } else {
                    waits(connecting)
                    withTimeoutOrNull(ms) { waits(services) } != null
                }
            },
            // Come 2 s e 9 s, ma corti; i servizi che si caricano un decimo dei tempi veri (5 s sono 500 ms, 10 s 1000).
            quickMs = 200,
            patientMs = 600,
            loadingMs = QuickSearches.LOADING_MS / 10,
            againLoadingMs = QuickSearches.LOADING_AGAIN_MS / 10,
        )

        suspend fun timed(query: String, within: Long = 200): Triple<QuickSearches.Answer<String>, Long, Int> {
            val begun = System.nanoTime()
            val answer = quick.answer(query, within)
            return Triple(answer, (System.nanoTime() - begun) / 1_000_000, asked[query] ?: 0)
        }

        /** Come [timed], per chi chiede come [ask]. */
        suspend fun asks(query: String, ask: Ask): Triple<QuickSearches.Answer<String>, Long, Int> {
            val begun = System.nanoTime()
            val answer = quick.reply(query, ask)
            return Triple(answer, (System.nanoTime() - begun) / 1_000_000, asked[query] ?: 0)
        }
    }

    fun said(answer: QuickSearches.Answer<String>, ms: Long, searched: Int) =
        "${answer.from}${if (answer.more) " con MORE" else ""} in $ms ms, ricerche $searched"

    fun quickCheck(block: suspend Server.() -> Unit) = runBlocking {
        // Come il MainScope del servizio: un thread solo, e una ricerca che va male non ferma le altre.
        val scope = CoroutineScope(coroutineContext + SupervisorJob(coroutineContext[Job]))
        Server(scope).block()
        scope.cancel()
    }

    quickCheck {
        val (first, ms, searched) = timed("faro")
        check("Tutti i servizi in tempo: la risposta intera", first.from == From.EVERYWHERE && first.items == everywhereHas && searched == 1, "${first.from} in $ms ms")
        val (again, againMs, searchedAgain) = timed("faro")
        check("La stessa domanda rifatta: già pronta, subito, senza cercare di nuovo", again.from == From.KEPT && again.items == everywhereHas && againMs < 50 && searchedAgain == 1, "${again.from} in $againMs ms, ricerche $searchedAgain")
    }

    quickCheck {
        everywhereMs = 800
        val (first, ms, _) = timed("faro")
        check("Un servizio lento: allo scadere la libreria", first.from == From.LIBRARY && first.items == libraryHas && ms in 150..600, "${first.from} in $ms ms")
        delay(800)
        val (later, laterMs, searched) = timed("faro")
        check("... e il resto, pronto alla domanda dopo, senza cercare di nuovo", later.from == From.KEPT && later.items == everywhereHas && laterMs < 50 && searched == 1, "${later.from} in $laterMs ms, ricerche $searched")
    }

    quickCheck {
        everywhereMs = 800
        libraryHas = emptyList()
        val one = scope.async { timed("vento") }
        val other = scope.async { timed("vento") }
        val (a, msA, _) = one.await()
        val (b, msB, searched) = other.await()
        check("Niente in libreria: si aspetta tutto, oltre lo scadere", a.from == From.EVERYWHERE && a.items == everywhereHas && msA >= 700, "${a.from} in $msA ms")
        check("La stessa domanda due volte mentre cerca: una ricerca sola, la stessa risposta a tutte e due", b.items == everywhereHas && msB >= 700 && searched == 1, "ricerche $searched")
    }

    quickCheck {
        // Xonos che si collega (all'avvio, il server sul telefono che riparte): myGlass smette di aspettare prima.
        connecting = 600
        val gaveUp = withTimeoutOrNull(300) { quick.answer("sale", 200) }
        check("Ancora da collegare: niente da dire in tempo, nemmeno «non c'è niente»", gaveUp == null)
        delay(500)
        val (later, laterMs, searched) = timed("sale")
        check("... la prima domanda non si perde: la dopo ha subito i brani", later.from == From.KEPT && later.items == everywhereHas && laterMs < 50 && searched == 1, "${later.from} in $laterMs ms, ricerche $searched")
        clock += QuickSearches.KEEP_MS + 1
        connecting = 0
        val (stale, _, searchedStale) = timed("sale")
        check("Passato il tempo in cui restano: si cerca di nuovo", stale.from == From.EVERYWHERE && searchedStale == 2, "${stale.from}, ricerche $searchedStale")
    }

    quickCheck {
        for (word in listOf("a", "b", "c", "d", "e", "f")) timed(word)
        check("Mai più di ${QuickSearches.MAX} domande tenute", quick.size == QuickSearches.MAX, "${quick.size}")
        val (oldest, _, searched) = timed("a")
        check("... la più vecchia ha lasciato il posto: si cerca di nuovo", oldest.from == From.EVERYWHERE && searched == 2, "${oldest.from}, ricerche $searched")
    }

    quickCheck {
        everywhereMs = 800
        // La quinta domanda mentre la prima cerca ancora in tutti i servizi, e c'è chi la aspetta.
        val waiting = scope.async { asks("a", Ask.ALL) }
        delay(50)
        val others = listOf("b", "c", "d", "e").map { word -> scope.async { asks(word, Ask.AGAIN) } }
        val (left, leftMs, searched) = waiting.await()
        others.awaitAll()
        check("La quinta domanda mentre la prima cerca: la prima lascia il posto e si ferma", stopped == 1 && quick.size == QuickSearches.MAX && searched == 1, "fermate $stopped, tenute ${quick.size}")
        check("... e chi la aspettava ha subito la libreria che c'era, senza MORE", left.from == From.LIBRARY_ALONE && !left.more && left.items == libraryHas && leftMs < 300, said(left, leftMs, searched))
    }

    quickCheck {
        val (first, _, _) = asks("faro", Ask.AGAIN)
        val (spaced, spacedMs, _) = asks("faro ", Ask.AGAIN)
        val (both, bothMs, _) = asks("  faro ", Ask.ALL)
        check(
            "Le stesse parole con uno spazio in fondo o in testa: la stessa domanda, già pronta, senza cercare di nuovo",
            first.from == From.EVERYWHERE && spaced.from == From.KEPT && both.from == From.KEPT && spacedMs < 50 && bothMs < 50 && asked == mapOf("faro" to 1),
            "${spaced.from}, ${both.from}, ricerche $asked",
        )
        everywhereMs = 800
        val one = scope.async { asks("vento ", Ask.AGAIN) }
        val other = scope.async { asks("vento", Ask.ALL) }
        val (a, _, _) = one.await()
        val (b, _, _) = other.await()
        check("... anche mentre cerca: una ricerca sola, per le parole senza spazi", a.from == From.LIBRARY && a.more && b.from == From.EVERYWHERE && asked["vento"] == 1 && "vento " !in asked, "${a.from}, ${b.from}, ricerche $asked")
    }

    quickCheck {
        fails = true
        val (first, _, _) = timed("maree")
        check("Tutti i servizi in errore: la libreria, se ha qualcosa", first.from == From.LIBRARY_ALONE && first.items == libraryHas, "${first.from}")
        fails = false
        val (again, _, searched) = timed("maree")
        check("... e la ricerca non riuscita non resta: rifatta", again.from == From.EVERYWHERE && searched == 2, "${again.from}, ricerche $searched")
        fails = true
        libraryHas = emptyList()
        val (empty, _, _) = timed("carta")
        check("In errore, e la libreria che risponde senza niente: elenco vuoto («Niente»)", empty.from == From.LIBRARY_ALONE && empty.items.isEmpty(), "${empty.from}")
    }

    // ---------- Il patto della 0.9.0: AGAIN, poi ALL ----------

    quickCheck {
        everywhereMs = 800
        val (first, ms, _) = asks("faro", Ask.AGAIN)
        check("Libreria subito: con AGAIN allo scadere la sola libreria, segnata MORE", first.from == From.LIBRARY && first.more && first.items == libraryHas && ms in 150..600, said(first, ms, asked["faro"] ?: 0))
        val (rest, restMs, searched) = asks("faro", Ask.ALL)
        check("... e poi tutto: con ALL quando hanno risposto tutti, senza MORE, con la stessa ricerca", rest.from == From.EVERYWHERE && !rest.more && rest.items == everywhereHas && ms + restMs in 700..1300 && searched == 1, said(rest, restMs, searched))
        val (again, againMs, searchedAgain) = asks("faro", Ask.AGAIN)
        check("... e la stessa domanda dopo ha tutto, senza MORE", again.from == From.KEPT && !again.more && again.items == everywhereHas && againMs < 50 && searchedAgain == 1, said(again, againMs, searchedAgain))
    }

    quickCheck {
        everywhereMs = 30
        val (first, ms, _) = asks("faro", Ask.AGAIN)
        check("Tutto già pronto in tempo: tutti i servizi, niente MORE", first.from == From.EVERYWHERE && !first.more && first.items == everywhereHas, said(first, ms, 1))
        val (kept, keptMs, _) = asks("faro", Ask.AGAIN)
        check("... e la stessa domanda: già pronti, niente MORE", kept.from == From.KEPT && !kept.more && keptMs < 50, said(kept, keptMs, 1))
        val (all, allMs, searched) = asks("faro", Ask.ALL)
        check("... e ALL ha subito i già pronti, senza cercare di nuovo", all.from == From.KEPT && all.items == everywhereHas && allMs < 50 && searched == 1, said(all, allMs, searched))
        libraryHas = emptyList()
        everywhereMs = 800
        val (none, noneMs, _) = asks("vento", Ask.AGAIN)
        check("Niente in libreria, con AGAIN: si aspetta tutto, e niente MORE", none.from == From.EVERYWHERE && !none.more && noneMs >= 700, said(none, noneMs, 1))
    }

    quickCheck {
        everywhereMs = 800
        // La seconda domanda mentre la prima cerca: ALL arriva prima che AGAIN abbia la sua risposta, e un'altra myGlass senza segni.
        val again = scope.async { asks("sale", Ask.AGAIN) }
        val all = scope.async { asks("sale", Ask.ALL) }
        val hasty = scope.async { asks("sale", Ask.HASTY) }
        val (a, msA, _) = again.await()
        val (b, msB, _) = all.await()
        val (c, msC, searched) = hasty.await()
        check("La seconda domanda mentre la prima cerca: AGAIN ha la libreria con MORE", a.from == From.LIBRARY && a.more && msA in 150..600, said(a, msA, searched))
        check("... ALL aspetta la stessa ricerca, e ha tutto", b.from == From.EVERYWHERE && !b.more && b.items == everywhereHas && msB in 700..1300, said(b, msB, searched))
        check("... senza segni (prima della 0.8.1) la libreria, senza MORE: non lo capirebbe", c.from == From.LIBRARY && !c.more && msC in 150..600, said(c, msC, searched))
        check("... e la ricerca è una sola", searched == 1, "$searched")
    }

    quickCheck {
        fails = true
        val (first, ms, _) = asks("maree", Ask.AGAIN)
        check("La ricerca che fallisce subito: la libreria, senza MORE (non arriverà altro)", first.from == From.LIBRARY_ALONE && !first.more && first.items == libraryHas, said(first, ms, asked["maree"] ?: 0))
        everywhereMs = 800
        val (slow, slowMs, _) = asks("carta", Ask.AGAIN)
        check("La ricerca che fallisce tardi: allo scadere la libreria con MORE", slow.from == From.LIBRARY && slow.more, said(slow, slowMs, 1))
        val (rest, restMs, searched) = asks("carta", Ask.ALL)
        check("... ALL aspetta quella, che fallisce: la libreria, senza MORE, e nessuna seconda ricerca", rest.from == From.LIBRARY_ALONE && !rest.more && rest.items == libraryHas && searched == 1, said(rest, restMs, searched))
        fails = false
        val (retry, retryMs, searchedRetry) = asks("carta", Ask.ALL)
        check("... non riuscita non resta: ALL dopo ne fa una nuova, e ha tutto", retry.from == From.EVERYWHERE && retry.items == everywhereHas && searchedRetry == 2, said(retry, retryMs, searchedRetry))
        fails = true
        libraryHas = emptyList()
        val (empty, emptyMs, emptySearched) = asks("zinco", Ask.ALL)
        check("In errore e niente in libreria, con ALL: la libreria ha risposto, elenco vuoto", empty.from == From.LIBRARY_ALONE && empty.items.isEmpty() && !empty.more, said(empty, emptyMs, emptySearched))
    }

    quickCheck {
        everywhereMs = 800
        // Chi se ne va a metà: myGlass che chiude la ricerca mentre aspetta il resto.
        val gaveUp = withTimeoutOrNull(300) { quick.reply("lento", Ask.ALL) }
        check("Chi se ne va a metà, con ALL: nessuna risposta", gaveUp == null)
        delay(700)
        val (later, laterMs, searched) = asks("lento", Ask.AGAIN)
        check("... la ricerca è andata avanti: dopo, la stessa domanda ha tutto subito, senza MORE", later.from == From.KEPT && !later.more && later.items == everywhereHas && laterMs < 50 && searched == 1, said(later, laterMs, searched))
        val left = withTimeoutOrNull(100) { quick.reply("rosso", Ask.AGAIN) }
        check("Chi se ne va prima della risposta, con AGAIN: nessuna risposta", left == null)
        val (rest, restMs, searchedRest) = asks("rosso", Ask.ALL)
        check("... e ALL dopo aspetta la stessa ricerca", rest.from == From.EVERYWHERE && rest.items == everywhereHas && searchedRest == 1 && restMs in 500..1200, said(rest, restMs, searchedRest))
    }

    quickCheck {
        // La 0.8.1 senza segni aspetta 15 s: qui tutti i servizi fino a 600 ms (come 9 s), poi la libreria.
        everywhereMs = 400
        val (patient, ms, _) = asks("blu", Ask.PATIENT)
        check("Senza segni, dalla 0.8.1: un servizio lento entro il tempo lungo, tutti i servizi", patient.from == From.EVERYWHERE && !patient.more && patient.items == everywhereHas && ms in 350..580, said(patient, ms, 1))
        val (hasty, hastyMs, _) = asks("ottone", Ask.HASTY)
        check("... dove prima della 0.8.1 si ha la libreria, come adesso", hasty.from == From.LIBRARY && !hasty.more && hastyMs in 150..380, said(hasty, hastyMs, 1))
        everywhereMs = 900
        val (late, lateMs, _) = asks("isola", Ask.PATIENT)
        check("... e uno più lento del tempo lungo: la libreria, senza MORE", late.from == From.LIBRARY && !late.more && late.items == libraryHas && lateMs in 550..880, said(late, lateMs, 1))
    }

    // ---------- La prima che arriva, dopo il tempo (qui un decimo: 2 s sono 200 ms) ----------

    quickCheck {
        libraryMs = 250
        everywhereMs = 600
        val (again, ms, _) = asks("faro", Ask.AGAIN)
        check("Libreria a 2,5 s e servizi a 6: i brani della libreria a 2,5 s, con MORE per chi dice AGAIN", again.from == From.LIBRARY && again.more && again.items == libraryHas && ms in 230..450, said(again, ms, 1))
        val (hasty, hastyMs, _) = asks("vento", Ask.HASTY)
        check("... lo stesso senza segni, prima della 0.8.1: a 2,5 s, senza MORE", hasty.from == From.LIBRARY && !hasty.more && hasty.items == libraryHas && hastyMs in 230..450, said(hasty, hastyMs, 1))
        val (all, allMs, searched) = asks("faro", Ask.ALL)
        check("... e ALL dopo ha tutto a 6 s, con la stessa ricerca", all.from == From.EVERYWHERE && !all.more && ms + hastyMs + allMs in 560..900 && searched == 1, said(all, ms + hastyMs + allMs, searched))
    }

    quickCheck {
        // La 0.8.1 aspetta tutti i servizi fino a 600 ms (come 9 s): qui la libreria arriva dopo, e i servizi dopo ancora.
        libraryMs = 700
        everywhereMs = 1_100
        val (patient, ms, _) = asks("faro", Ask.PATIENT)
        check("... e per la 0.8.1, passato il tempo lungo: la libreria appena arriva", patient.from == From.LIBRARY && !patient.more && patient.items == libraryHas && ms in 680..1_000, said(patient, ms, 1))
    }

    quickCheck {
        libraryMs = 250
        everywhereMs = 230
        val (again, ms, _) = asks("faro", Ask.AGAIN)
        check("Servizi a 2,3 s e libreria a 2,5: tutto a 2,3 s, senza MORE", again.from == From.EVERYWHERE && !again.more && again.items == everywhereHas && ms in 210..420, said(again, ms, 1))
    }

    quickCheck {
        libraryMs = 250
        everywhereMs = 600
        libraryHas = emptyList()
        val (again, ms, _) = asks("faro", Ask.AGAIN)
        check("Libreria vuota a 2,5 s: non è una risposta, tutto a 6 s", again.from == From.EVERYWHERE && !again.more && again.items == everywhereHas && ms in 580..900, said(again, ms, 1))
    }

    quickCheck {
        libraryMs = 250
        everywhereMs = 600
        libraryFails = true
        val (again, ms, _) = asks("faro", Ask.AGAIN)
        check("La libreria che fallisce: tutti i servizi, quando rispondono", again.from == From.EVERYWHERE && !again.more && again.items == everywhereHas && ms in 580..900, said(again, ms, 1))
    }

    quickCheck {
        libraryMs = 250
        everywhereMs = 230
        fails = true
        val (again, ms, _) = asks("faro", Ask.AGAIN)
        check("I servizi che falliscono prima e la libreria dopo: la libreria, senza MORE", again.from == From.LIBRARY_ALONE && !again.more && again.items == libraryHas && ms in 230..450, said(again, ms, 1))
    }

    // ---------- Music Assistant appena partito, che carica ancora i servizi (qui un decimo: 5 s sono 500 ms, 10 s 1000) ----------

    run {
        fun info(status: String?) = ServerInfo.from(JSONObject().put("server_id", "x").apply { status?.let { put("status", it) } })!!
        check("Lo stato del server: \"starting\" carica ancora i servizi", info("starting").starting && info("starting").status == "starting")
        check("... \"running\", nessuno stato (prima della 2.8), uno che non si conosce: pronto", listOf("running", null, "stopping", "stopped", "STARTING", "").none { info(it).starting })
        check("Quanto si aspettano i servizi con la 0.8.1 e la 0.8.0: 5 s, con 8 per cercare entro i 15 di myGlass", QuickSearches.LOADING_MS == 5_000L)
        check("... e con la 0.9.0 (AGAIN, poi ALL): 10 s, con 15 per ALL dalla prima risposta", QuickSearches.LOADING_AGAIN_MS == 10_000L)
    }

    // I tempi delle prove (un decimo).
    val loadingOld = QuickSearches.LOADING_MS / 10
    val loadingAgain = QuickSearches.LOADING_AGAIN_MS / 10

    quickCheck {
        // Come sul telefono appena partito: i servizi caricati 7 s dopo il collegamento, oltre i 5 s di prima.
        services = 700
        val (again, ms, _) = asks("faro", Ask.AGAIN)
        check("Servizi che si caricano in 7 s, con AGAIN: la libreria a 2 s, segnata MORE", again.from == From.LIBRARY && again.more && again.items == libraryHas && ms in 150..380, said(again, ms, asked["faro"] ?: 0))
        val (all, allMs, searched) = asks("faro", Ask.ALL)
        check(
            "... poi ALL con tutti i servizi, anche quello che si caricava: la stessa ricerca li ha aspettati 10 s, non 5",
            all.from == From.EVERYWHERE && !all.more && all.items == everywhereHas && ms + allMs in 700..1_000 && searched == 1 && loadingGiven == loadingAgain,
            said(all, ms + allMs, searched) + ", attesa data $loadingGiven",
        )
        val (kept, keptMs, searchedKept) = asks("faro", Ask.AGAIN)
        check("... e restano pronti", kept.from == From.KEPT && keptMs < 50 && searchedKept == 1, said(kept, keptMs, searchedKept))
    }

    quickCheck {
        services = 700
        libraryHas = emptyList()
        val (again, ms, searched) = asks("faro", Ask.AGAIN)
        check(
            "Servizi in 7 s e niente in libreria: la prima domanda con AGAIN aspetta e ha già tutti i servizi, senza MORE",
            again.from == From.EVERYWHERE && !again.more && !again.quiet && again.items == everywhereHas && ms in 700..1_000 && searched == 1,
            said(again, ms, searched),
        )
    }

    quickCheck {
        services = 700
        val (old, ms, _) = asks("faro", Ask.PATIENT)
        check(
            "La 0.8.1 coi servizi in 7 s: come prima, si aspettano 5 s, poi quelli che ci sono (non «tutti i servizi»)",
            old.from == From.LOADING && !old.more && old.items == everywhereHas && ms in 500..800 && loadingGiven == loadingOld,
            said(old, ms, 1) + ", attesa data $loadingGiven",
        )
        libraryHas = emptyList()
        val (hasty, hastyMs, _) = asks("vento", Ask.HASTY)
        check(
            "... e la 0.8.0 lo stesso (con la libreria vuota, che aspetta la ricerca): 5 s",
            hasty.from == From.LOADING && !hasty.more && hastyMs in 500..800 && loadingGiven == loadingOld,
            said(hasty, hastyMs, 1) + ", attesa data $loadingGiven",
        )
    }

    quickCheck {
        services = NEVER
        val (again, ms, _) = asks("faro", Ask.AGAIN)
        check("Servizi che non si caricano mai, con AGAIN: la libreria a 2 s, segnata MORE", again.from == From.LIBRARY && again.more && ms in 150..380, said(again, ms, 1))
        val (all, allMs, searched) = asks("faro", Ask.ALL)
        check(
            "... poi ALL dopo 10 s con quelli che ci sono, la stessa ricerca, senza MORE",
            all.from == From.LOADING && !all.more && !all.quiet && all.items == everywhereHas && ms + allMs in 1_000..1_300 && searched == 1,
            said(all, ms + allMs, searched),
        )
        val (next, nextMs, searchedNext) = asks("faro", Ask.ALL)
        check("... non tenuti: la domanda dopo cerca di nuovo", next.from == From.LOADING && searchedNext == 2 && nextMs in 1_000..1_300, said(next, nextMs, searchedNext))
    }

    quickCheck {
        // La ricerca è una sola per parole: la fa partire la 0.8.1 (5 s), poi chiede la 0.9.0 (10 s), mentre cerca.
        services = 700
        val first = scope.async { asks("faro", Ask.PATIENT) }
        delay(50)
        val (again, _, _) = asks("faro", Ask.AGAIN)
        val (all, _, searched) = asks("faro", Ask.ALL)
        first.await()
        check(
            "Chi fa partire la ricerca ne decide il tempo: la 0.9.0 che chiede dopo la 0.8.1 ha i suoi 5 s, quelli che ci sono",
            again.from == From.LIBRARY && again.more && all.from == From.LOADING && !all.more && searched == 1 && loadingGiven == loadingOld,
            "${again.from}, poi ${said(all, 0, searched)}, attesa data $loadingGiven",
        )
        val (next, nextMs, searchedNext) = asks("faro", Ask.ALL)
        check(
            "... non si tiene: la domanda dopo ne fa una nuova, col tempo suo, e ha tutti i servizi",
            next.from == From.EVERYWHERE && searchedNext == 2 && loadingGiven == loadingAgain && nextMs in 700..1_000,
            said(next, nextMs, searchedNext) + ", attesa data $loadingGiven",
        )
    }

    quickCheck {
        services = 300
        val (all, ms, searched) = asks("faro", Ask.ALL)
        check("Servizi che si caricano in tempo: si aspetta, poi tutti i servizi", all.from == From.EVERYWHERE && !all.quiet && all.items == everywhereHas && ms in 300..600 && searched == 1 && loadingGiven == loadingAgain, said(all, ms, searched))
        services = 0
        val (kept, keptMs, searchedKept) = asks("faro", Ask.AGAIN)
        check("... e restano pronti per la domanda dopo", kept.from == From.KEPT && !kept.more && keptMs < 50 && searchedKept == 1, said(kept, keptMs, searchedKept))
    }

    quickCheck {
        services = 400
        val (again, ms, _) = asks("faro", Ask.AGAIN)
        check("Con AGAIN la libreria non aspetta i servizi: allo scadere, segnata MORE", again.from == From.LIBRARY && again.more && again.items == libraryHas && ms in 150..380, said(again, ms, asked["faro"] ?: 0))
        val (all, allMs, searched) = asks("faro", Ask.ALL)
        check("... poi ALL quando i servizi sono caricati e hanno risposto: tutti, senza MORE, con la stessa ricerca", all.from == From.EVERYWHERE && !all.more && all.items == everywhereHas && ms + allMs in 400..700 && searched == 1, said(all, ms + allMs, searched))
        val (hasty, hastyMs, _) = asks("vento", Ask.HASTY)
        check("... e prima della 0.8.1, senza segni: la libreria allo scadere, come sempre", hasty.from == From.LIBRARY && !hasty.more && hastyMs in 150..380, said(hasty, hastyMs, 1))
    }

    quickCheck {
        services = 300
        val (patient, ms, _) = asks("faro", Ask.PATIENT)
        check("La 0.8.1 senza segni, coi servizi che si caricano: tutti i servizi entro il tempo lungo", patient.from == From.EVERYWHERE && patient.items == everywhereHas && ms in 300..580, said(patient, ms, 1))
    }

    quickCheck {
        // Il tempo per collegarsi non conta: i servizi caricati 400 ms dopo il collegamento, che ne ha presi 300.
        connecting = 300
        services = 400
        val (all, ms, searched) = asks("faro", Ask.ALL)
        check("L'attesa dei servizi conta da collegati", all.from == From.EVERYWHERE && all.items == everywhereHas && ms in 700..1_000 && searched == 1, said(all, ms, searched))
    }

    quickCheck {
        services = NEVER
        val (all, ms, searched) = asks("faro", Ask.ALL)
        check("Servizi che non finiscono di caricarsi: passato il loro tempo (10 s con ALL) si cerca con quelli che ci sono, e non è «tutti i servizi»", all.from == From.LOADING && !all.quiet && !all.more && all.items == everywhereHas && ms in 1_000..1_300 && searched == 1, said(all, ms, searched))
        val (again, againMs, searchedAgain) = asks("faro", Ask.ALL)
        check("... non si tiene: la domanda dopo cerca di nuovo, e aspetta di nuovo", again.from == From.LOADING && searchedAgain == 2 && againMs in 1_000..1_300, said(again, againMs, searchedAgain))
        services = 0
        val (ready, readyMs, searchedReady) = asks("faro", Ask.ALL)
        check("... e caricati, la domanda dopo ha tutti i servizi, tenuti", ready.from == From.EVERYWHERE && searchedReady == 3 && readyMs < 300, said(ready, readyMs, searchedReady))
    }

    quickCheck {
        services = NEVER
        libraryHas = emptyList()
        everywhereHas = emptyList()
        val answers = listOf(Ask.ALL, Ask.AGAIN, Ask.PATIENT, Ask.HASTY).map { ask -> asks("maree$ask", ask).first }
        check(
            "Niente mentre i servizi si caricano ancora: non è «Niente», non si risponde, comunque si chieda",
            answers.all { it.from == From.LOADING && it.quiet && it.items.isEmpty() && !it.more },
            answers.map { it.from }.toString(),
        )
        services = 300
        val (empty, _, _) = asks("carta", Ask.ALL)
        check("... e niente coi servizi caricati: «Niente», vero", empty.from == From.EVERYWHERE && !empty.quiet && empty.items.isEmpty(), "${empty.from}")
    }

    quickCheck {
        services = NEVER
        libraryHas = emptyList()
        everywhereHas = listOf("da un servizio caricato")
        val (again, ms, _) = asks("faro", Ask.AGAIN)
        check("Con AGAIN, niente in libreria e i servizi che non si caricano: dopo 10 s quelli che ci sono, segnati MORE", again.from == From.LOADING && again.more && again.items == everywhereHas && ms in 1_000..1_300, said(again, ms, 1))
        services = 300
        everywhereHas = listOf("da un servizio caricato", "da Spotify")
        val (all, allMs, searched) = asks("faro", Ask.ALL)
        check("... e ALL è una ricerca nuova, coi servizi caricati: anche quelli che mancavano, senza MORE", all.from == From.EVERYWHERE && !all.more && all.items == everywhereHas && searched == 2, said(all, allMs, searched))
    }

    quickCheck {
        services = NEVER
        fails = true
        val (failed, ms, _) = asks("faro", Ask.ALL)
        check("Coi servizi che si caricano e la ricerca che fallisce: la libreria, senza MORE", failed.from == From.LIBRARY_ALONE && !failed.quiet && failed.items == libraryHas && ms in 1_000..1_300, said(failed, ms, 1))
        libraryFails = true
        val (none, _, _) = asks("sale", Ask.ALL)
        check("... e fallisce anche la libreria: nessuna risposta", none.from == From.NOWHERE && none.quiet, "${none.from}")
    }

    // ---------- Quando fallisce tutto ----------

    quickCheck {
        fails = true
        libraryFails = true
        val answers = Ask.entries.map { ask -> asks("maree", ask).first }
        check(
            "Tutto fallisce (la libreria e tutti i servizi): nessuna risposta, comunque si chieda",
            answers.all { it.from == From.NOWHERE && it.items.isEmpty() && !it.more },
            answers.map { it.from }.toString(),
        )
        everywhereMs = 800
        val (late, lateMs, _) = asks("sale", Ask.AGAIN)
        check("... anche quando i servizi falliscono dopo lo scadere: si aspettano, poi nessuna risposta", late.from == From.NOWHERE && lateMs in 750..1_100, said(late, lateMs, 1))
        fails = false
        libraryFails = false
        everywhereMs = 30
        val (back, _, searched) = asks("maree", Ask.AGAIN)
        check("... e non resta niente: la stessa domanda dopo cerca di nuovo, e ha tutto", back.from == From.EVERYWHERE && back.items == everywhereHas && searched == Ask.entries.size + 1, said(back, 0, searched))
    }

    quickCheck {
        fails = true
        libraryHas = emptyList()
        val (empty, ms, _) = asks("carta", Ask.AGAIN)
        check("Uno risponde vuoto (la libreria, coi servizi in errore): elenco vuoto, «Niente»", empty.from == From.LIBRARY_ALONE && empty.items.isEmpty() && !empty.more, said(empty, ms, 1))
        fails = false
        libraryFails = true
        everywhereHas = emptyList()
        val (none, noneMs, _) = asks("zinco", Ask.AGAIN)
        check("... o tutti i servizi, con la libreria in errore: elenco vuoto", none.from == From.EVERYWHERE && none.items.isEmpty(), said(none, noneMs, 1))
    }

    // ---------- Quando nessuno ha risposto: si tace, poi si chiude (Silences) ----------

    val other = "un altro browser"

    run {
        val quiet = Silences.QUIET_MS
        check("Si tace più a lungo di quanto myGlass aspetti (15 s da quando chiede), ma non troppo", quiet in 15_001..20_000, "$quiet")
        val silences = Silences<String, Ask>()
        silences.begun(glass, "maree")
        val close = silences.unanswered(glass, "maree", Ask.AGAIN, askedAt = 1_000)
        check("Nessuna risposta: una chiusura, quando myGlass non aspetta più", close != null && close.at == 1_000 + quiet, "${close?.at}")
        check("... e a quell'ora si chiude la domanda com'era stata chiesta, e non resta niente", close != null && silences.due(glass, "maree", close) == setOf(Ask.AGAIN) && silences.size == 0)
        check("... una volta sola", close != null && silences.due(glass, "maree", close) == null)
    }

    run {
        val silences = Silences<String, Ask>()
        silences.begun(glass, "maree")
        val old = silences.unanswered(glass, "maree", Ask.HASTY, askedAt = 0)!!
        silences.begun(glass, "maree")
        check("La stessa domanda torna prima della chiusura: quella vecchia non c'è più, ricomincia da capo", silences.due(glass, "maree", old) == null)
        silences.answered(glass, "maree")
        check("... e ha la sua risposta, che serve anche la vecchia: niente da chiudere", silences.size == 0)
    }

    run {
        val silences = Silences<String, Ask>()
        silences.begun(glass, "maree")
        val old = silences.unanswered(glass, "maree", Ask.HASTY, askedAt = 0)!!
        silences.begun(glass, "maree")
        val new = silences.unanswered(glass, "maree", Ask.AGAIN, askedAt = 5_000)
        check("Torna, e nemmeno lei ha risposta: una chiusura sola, dall'ultima che ha chiesto", new != null && new.at == 5_000 + Silences.QUIET_MS && silences.due(glass, "maree", old) == null, "${new?.at}")
        check("... per tutte e due, ognuna com'era stata chiesta", new != null && silences.due(glass, "maree", new) == setOf(Ask.HASTY, Ask.AGAIN) && silences.size == 0)
    }

    run {
        val silences = Silences<String, Ask>()
        silences.begun(glass, "maree")
        silences.begun(glass, "maree")
        val first = silences.unanswered(glass, "maree", Ask.AGAIN, askedAt = 0)
        check("Due domande uguali in corso, una finisce senza risposta: niente si chiude mentre l'altra cerca", first == null)
        silences.answered(glass, "maree")
        check("... l'altra risponde: le serve tutte e due, niente da chiudere", silences.size == 0)
        silences.begun(glass, "maree")
        silences.begun(glass, "maree")
        silences.answered(glass, "maree")
        val after = silences.unanswered(glass, "maree", Ask.ALL, askedAt = 2_000)
        check("Una risponde, l'altra dopo no: si chiude solo quella", after != null && silences.due(glass, "maree", after) == setOf(Ask.ALL))
    }

    run {
        val silences = Silences<String, Ask>()
        silences.begun(glass, "maree")
        silences.begun(other, "maree")
        silences.begun(glass, "sale")
        val close = silences.unanswered(glass, "maree", Ask.AGAIN, askedAt = 0)!!
        silences.begun(glass, "maree ")
        check("Altre parole, o le stesse con uno spazio (per Media3 sono altre), o un altro browser: non c'entrano", silences.due(glass, "maree", close) == setOf(Ask.AGAIN) && silences.size == 3)
        silences.begun(glass, "vento")
        val gone = silences.unanswered(glass, "vento", Ask.AGAIN, askedAt = 0)!!
        silences.forget { it == glass }
        check("Chi Media3 ha tolto non ha niente da chiudere", silences.due(glass, "vento", gone) == null && silences.size == 1)
    }

    /**
     * Come [LegacyBrowser], con le domande a cui nessuno ha risposto: quello che fa PlaybackService quando ha i brani
     * ([found]), quando nessuno ci è riuscito ([nowhere]) e alla chiusura ([closes]), e come Media3 serve le domande che
     * aspettano quando si annunciano delle parole.
     */
    class QuietBrowser {
        val searches = Searches<String, Ask?, String>()
        val silences = Silences<String, Ask>()
        val waiting = mutableListOf<Pair<String, Ask>>()

        /** Quello che ha avuto ogni domanda servita: null, nessuna voce pronta (la cerca da sé). */
        val got = mutableListOf<Triple<String, Ask, List<String>?>>()

        fun asks(words: String, kind: Ask) {
            waiting += words to kind
            silences.begun(glass, words)
        }

        private fun announce(words: String) {
            val served = waiting.filter { it.first == words }
            waiting.removeAll(served)
            for ((w, kind) in served) got += Triple(w, kind, searches[glass, w, kind])
            searches.drained(glass, words)
        }

        fun found(words: String, kind: Ask, results: List<String>) {
            searches.put(glass, words, kind, results)
            announce(words)
            silences.answered(glass, words)
        }

        fun nowhere(words: String, kind: Ask, askedAt: Long) = silences.unanswered(glass, words, kind, askedAt)

        fun closes(words: String, close: Silences.Close) {
            val kinds = silences.due(glass, words, close) ?: return
            kinds.forEach { searches.put(glass, words, it, emptyList()) }
            announce(words)
        }
    }

    run {
        val legacy = QuietBrowser()
        legacy.asks("maree", Ask.AGAIN)
        val close = legacy.nowhere("maree", Ask.AGAIN, askedAt = 0)!!
        check("Tutto fallisce: a myGlass non arriva niente, né elenco vuoto né errore", legacy.got.isEmpty() && legacy.waiting.size == 1)
        legacy.closes("maree", close)
        check(
            "... e quando non aspetta più si chiude con l'elenco vuoto: Media3 non la tiene più",
            legacy.got == listOf(Triple("maree", Ask.AGAIN, emptyList<String>())) && legacy.waiting.isEmpty() && legacy.searches.size == 0 && legacy.silences.size == 0,
        )
    }

    run {
        val legacy = QuietBrowser()
        legacy.asks("maree", Ask.HASTY)
        val close = legacy.nowhere("maree", Ask.HASTY, askedAt = 0)!!
        legacy.asks("maree", Ask.AGAIN)
        legacy.closes("maree", close)
        check("La stessa domanda rifatta prima della chiusura: il vuoto di quella vecchia non la serve", legacy.got.isEmpty() && legacy.waiting.size == 2)
        legacy.found("maree", Ask.AGAIN, songs(3))
        check(
            "... la sua risposta serve tutte e due (quella chiesta in un altro modo cerca da sé), e non resta niente",
            legacy.got.size == 2 && legacy.got.any { it.second == Ask.AGAIN && it.third == songs(3) } && legacy.got.any { it.second == Ask.HASTY && it.third == null } &&
                legacy.silences.size == 0 && legacy.searches.size == 0,
        )
    }

    run {
        val legacy = QuietBrowser()
        legacy.asks("maree", Ask.HASTY)
        val old = legacy.nowhere("maree", Ask.HASTY, askedAt = 0)!!
        legacy.asks("maree", Ask.AGAIN)
        val new = legacy.nowhere("maree", Ask.AGAIN, askedAt = 5_000)!!
        legacy.closes("maree", old)
        check("Rifatta e senza risposta anche lei: alla prima chiusura niente, myGlass aspetta la seconda", legacy.got.isEmpty())
        legacy.closes("maree", new)
        check(
            "... alla seconda si chiudono tutte e due, ognuna col suo elenco vuoto",
            legacy.got.size == 2 && legacy.got.all { it.third == emptyList<String>() } && legacy.waiting.isEmpty() && legacy.searches.size == 0,
        )
    }

    println(if (failures == 0) "Tutto bene" else "Qualcosa non va: $failures")
    System.exit(if (failures == 0) 0 else 1)
}
