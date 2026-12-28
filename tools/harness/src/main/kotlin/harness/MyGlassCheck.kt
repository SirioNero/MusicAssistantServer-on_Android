package harness

import it.xonos.ma.playback.MyGlass
import it.xonos.ma.playback.QuickSearches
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

/**
 * myGlass che cerca in Xonos, senza Android: chi è myGlass ([MyGlass]), la mappa delle ricerche da fuori che si svuota
 * ([Searches]) e le sue risposte che non aspettano ([QuickSearches], con tempi veri ma corti). Il server acceso solo per la
 * sua domanda, e per un minuto dopo, lo prova KeeperCheck.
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
        val searches = Searches<String, String>()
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
        val searches = Searches<String, String>()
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
        val searches = Searches<String, String>()
        searches.put(car, "a", songs(3))
        val first = searches[car, "a"]
        val second = searches[car, "a"]
        searches.served(car, "a", 0, Int.MAX_VALUE)
        searches.served(car, "a", 0, Int.MAX_VALUE)
        check("Due richieste uguali insieme hanno tutte e due i risultati", first == songs(3) && second == songs(3) && searches.size == 0)
    }

    run {
        val searches = Searches<String, String>()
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
        val searches = Searches<String, String>()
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
        )

        suspend fun timed(query: String, within: Long = 200): Triple<QuickSearches.Answer<String>, Long, Int> {
            val begun = System.nanoTime()
            val answer = quick.answer(query, within)
            return Triple(answer, (System.nanoTime() - begun) / 1_000_000, asked[query] ?: 0)
        }
    }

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
        check("Tutti i servizi in errore: la libreria, se ha qualcosa", first.from == From.LIBRARY && first.items == libraryHas, "${first.from}")
        fails = false
        val (again, _, searched) = timed("maree")
        check("... e la ricerca non riuscita non resta: rifatta", again.from == From.EVERYWHERE && searched == 2, "${again.from}, ricerche $searched")
        fails = true
        libraryHas = emptyList()
        val failed = runCatching { timed("carta") }
        check("In errore e niente in libreria: l'errore a chi chiede (Xonos risponde senza brani, come prima)", failed.isFailure)
    }

    println(if (failures == 0) "Tutto bene" else "Qualcosa non va: $failures")
    System.exit(if (failures == 0) 0 else 1)
}
