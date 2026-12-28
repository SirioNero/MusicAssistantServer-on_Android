package harness

import it.xonos.ma.playback.MyGlass
import it.xonos.ma.playback.QuickSearches
import it.xonos.ma.playback.QuickSearches.Ask
import it.xonos.ma.playback.QuickSearches.From
import it.xonos.ma.playback.Searches
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

/** Le ricerche di tutti tranne myGlass, che non hanno un modo di chiedere: come prima del patto. */
private fun <B, I> Searches<B, Ask?, I>.put(browser: B, query: String, results: List<I>) = put(browser, query, null, results)

private operator fun <B, I> Searches<B, Ask?, I>.get(browser: B, query: String) = get(browser, query, null)

private fun <B, I> Searches<B, Ask?, I>.served(browser: B, query: String, page: Int, pageSize: Int) = served(browser, query, null, page, pageSize)

/**
 * myGlass che cerca in Xonos, senza Android: chi è myGlass ([MyGlass]), la mappa delle ricerche da fuori che si svuota
 * ([Searches]) e le sue risposte che non aspettano ([QuickSearches], con tempi veri ma corti), anche col patto della 0.9.0
 * (AGAIN, ALL, MORE) e per le myGlass di prima secondo la versione. Il server acceso solo per la sua domanda, e per un minuto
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
        var libraryHas = listOf("dalla libreria")
        var everywhereHas = listOf("dalla libreria", "da un servizio")
        var fails = false
        var clock = 0L
        val asked = mutableMapOf<String, Int>()
        val quick = QuickSearches(
            scope,
            { clock },
            library = { delay(connecting + libraryMs); libraryHas },
            everywhere = { query ->
                asked[query] = (asked[query] ?: 0) + 1
                delay(connecting + everywhereMs)
                if (fails) error("finto: Music Assistant non risponde")
                everywhereHas
            },
            // Come 2 s e 9 s, ma corti.
            quickMs = 200,
            patientMs = 600,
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
        fails = true
        val (first, _, _) = timed("maree")
        check("Tutti i servizi in errore: la libreria, se ha qualcosa", first.from == From.LIBRARY_ALONE && first.items == libraryHas, "${first.from}")
        fails = false
        val (again, _, searched) = timed("maree")
        check("... e la ricerca non riuscita non resta: rifatta", again.from == From.EVERYWHERE && searched == 2, "${again.from}, ricerche $searched")
        fails = true
        libraryHas = emptyList()
        val failed = runCatching { timed("carta") }
        check("In errore e niente in libreria: l'errore a chi chiede (Xonos risponde senza brani, come prima)", failed.isFailure)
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
        val failed = runCatching { asks("zinco", Ask.ALL) }
        check("In errore e niente in libreria, con ALL: l'errore a chi chiede (Xonos risponde senza brani)", failed.isFailure)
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

    println(if (failures == 0) "Tutto bene" else "Qualcosa non va: $failures")
    System.exit(if (failures == 0) 0 else 1)
}
