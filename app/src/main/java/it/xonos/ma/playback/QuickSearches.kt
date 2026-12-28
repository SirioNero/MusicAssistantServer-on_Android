package it.xonos.ma.playback

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Le ricerche di myGlass, che aspetta poco. Music Assistant invece cerca in tutti i servizi e aspetta il più lento (fino a
 * 8 s), e mentre Xonos si collega (all'avvio, col server sul telefono che riparte) non si cerca proprio. Qui:
 *
 * - si risponde con quello che c'è entro un tempo che dipende da chi chiede ([Ask], vedi [ask]): tutti i servizi, se hanno
 *   già risposto; se no la sola libreria ([library], risponde subito), se ha qualcosa; se no si aspetta tutto, e la risposta
 *   arriva a chi c'è ancora;
 * - la ricerca in tutti i servizi ([everywhere]) va avanti anche dopo la risposta, e anche se chi ha chiesto se n'è
 *   andato: i suoi brani restano pronti per [KEEP_MS], e la stessa domanda rifatta li ha subito, senza cercare di nuovo;
 * - la stessa domanda mentre la ricerca è in corso aspetta quella, non ne fa partire un'altra: anche quella che chiede tutto
 *   ([Ask.ALL]) dopo aver avuto la sola libreria.
 *
 * Solo in memoria, mai più di [MAX] domande (la più vecchia lascia il posto); una ricerca non riuscita non resta.
 * Senza Android: il banco di prova (MyGlassCheck) la prova. Da un thread solo, quello principale. [quickMs] e [patientMs]
 * cambiano solo nelle prove.
 */
class QuickSearches<Item>(
    private val scope: CoroutineScope,
    private val clock: () -> Long,
    private val library: suspend (String) -> List<Item>,
    private val everywhere: suspend (String) -> List<Item>,
    private val quickMs: Long = WITHIN_MS,
    private val patientMs: Long = PATIENT_MS,
) {
    /** Da dove viene una risposta: con i numeri, è tutto quello che ne va nel log. */
    enum class From(val label: String) {
        KEPT("già pronti"),
        EVERYWHERE("tutti i servizi"),
        LIBRARY("la libreria, gli altri servizi cercano ancora"),
        LIBRARY_ALONE("la libreria, gli altri servizi non sono riusciti"),
    }

    /** Come chiede myGlass, e quindi quanto aspetta (vedi [ask]). */
    enum class Ask(val label: String) {
        /** Dalla 0.9.0, con `AGAIN`: entro [WITHIN_MS] quello che c'è; se è la sola libreria, coi brani segnati `MORE`. */
        AGAIN("con AGAIN"),

        /** Dalla 0.9.0, con `ALL`: quando hanno risposto tutti i servizi, con la ricerca che è già in corso. */
        ALL("con ALL"),

        /** La 0.8.1 e quelle dopo senza segni, che aspettano 15 s: tutti i servizi fino a [PATIENT_MS], poi la libreria. */
        PATIENT("senza segni, dalla 0.8.1"),

        /** Prima della 0.8.1, che aspetta 3 s: entro [WITHIN_MS], come prima. */
        HASTY("senza segni, prima della 0.8.1"),
    }

    /**
     * I brani ([items]), da dove vengono ([from]). [more]: sono i soli brani della libreria mentre gli altri servizi cercano
     * ancora, e chi ha chiesto sa chiedere il resto ([Ask.AGAIN]): i brani vanno segnati `MORE`.
     */
    class Answer<Item>(val items: List<Item>, val from: From, val more: Boolean = false)

    private inner class Asked(val library: Deferred<List<Item>>, val everywhere: Deferred<List<Item>>) {
        /** Quando [everywhere] ha finito bene; null finché cerca (o se non è riuscita). */
        var doneAt: Long? = null
    }

    private val asked = LinkedHashMap<String, Asked>()

    /** Quante domande sono in corso o pronte. */
    val size: Int get() = asked.size

    /** La risposta a [query] per chi chiede come [ask]. */
    suspend fun reply(query: String, ask: Ask): Answer<Item> = when (ask) {
        Ask.ALL -> all(query)
        Ask.PATIENT -> answer(query, patientMs)
        Ask.HASTY -> answer(query, quickMs)
        Ask.AGAIN -> answer(query, quickMs).let { if (it.from == From.LIBRARY) Answer(it.items, it.from, more = true) else it }
    }

    /** La risposta a [query]: mai oltre [withinMs], se c'è qualcosa da dire; se no quando c'è. */
    suspend fun answer(query: String, withinMs: Long = quickMs): Answer<Item> {
        val one = current(query)
        if (one.doneAt != null) return Answer(one.everywhere.await(), From.KEPT)
        val done = one.everywhere.within(withinMs)
        done?.getOrNull()?.let { return Answer(it, From.EVERYWHERE) }
        // Tutti i servizi non hanno risposto in tempo (done è null), o non ci sono riusciti: la libreria, se ha qualcosa.
        one.library.within(0)?.getOrNull()?.takeIf { it.isNotEmpty() }?.let {
            return Answer(it, if (done == null) From.LIBRARY else From.LIBRARY_ALONE)
        }
        // Niente da dire in tempo: chi ha chiesto forse se ne va, i brani restano per la prossima volta.
        return Answer(one.everywhere.await(), From.EVERYWHERE)
    }

    /**
     * Tutti i servizi per [query], quando hanno risposto: quelli già pronti, o la ricerca in corso; una nuova solo se non ce
     * n'è nessuna (mai cercata, scaduta, o non riuscita). Se non riesce, la libreria se ha qualcosa: chi chiede ne ha già i
     * brani, e non cambia niente.
     */
    suspend fun all(query: String): Answer<Item> {
        val one = current(query)
        if (one.doneAt != null) return Answer(one.everywhere.await(), From.KEPT)
        val failed = try {
            return Answer(one.everywhere.await(), From.EVERYWHERE)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            e
        }
        one.library.within(0)?.getOrNull()?.takeIf { it.isNotEmpty() }?.let { return Answer(it, From.LIBRARY_ALONE) }
        throw failed
    }

    /** La domanda [query] com'è adesso: quella in corso o pronta, se no una nuova. Le pronte scadute se ne vanno prima. */
    private fun current(query: String): Asked {
        val now = clock()
        asked.entries.removeAll { (_, one) -> one.doneAt.let { it != null && now - it > KEEP_MS } }
        return asked[query] ?: start(query)
    }

    private fun start(query: String): Asked {
        if (asked.size >= MAX) asked.remove(asked.keys.first())
        val one = Asked(scope.async { library(query) }, scope.async { everywhere(query) })
        asked[query] = one
        one.everywhere.invokeOnCompletion { failed ->
            if (failed == null) one.doneAt = clock() else if (asked[query] === one) asked.remove(query)
        }
        return one
    }

    /** Com'è andata, se finisce entro [ms]; null se no. */
    private suspend fun Deferred<List<Item>>.within(ms: Long): Result<List<Item>>? {
        if (ms > 0) withTimeoutOrNull(ms) { join() }
        return if (isCompleted) runCatching { await() } else null
    }

    companion object {
        /** Quanto si aspetta tutti i servizi prima di rispondere con la libreria: myGlass ne dà 3 dopo averci lasciato entrare. */
        const val WITHIN_MS = 2_000L

        /** Lo stesso per la 0.8.1, che aspetta la risposta 15 s: Music Assistant aspetta ogni servizio fino a circa 8. */
        const val PATIENT_MS = 9_000L

        /** Quanto restano pronti i brani di una ricerca finita. */
        const val KEEP_MS = 5 * 60_000L

        /** Quante domande si tengono, al massimo. */
        const val MAX = 4

        /**
         * Come chiede myGlass. Dalla 0.9.0 lo dice coi segni della domanda: [all] (vince) o [again] (vedi [MyGlass.AGAIN]).
         * Senza segni conta la versione installata, che si chiede solo allora ([version], null se Android non la dice):
         * dalla 0.8.1 ([MyGlass.PATIENT]) aspetta 15 s, prima 3.
         */
        fun ask(again: Boolean, all: Boolean, version: () -> Long?): Ask = when {
            all -> Ask.ALL
            again -> Ask.AGAIN
            (version() ?: 0L) >= MyGlass.PATIENT -> Ask.PATIENT
            else -> Ask.HASTY
        }
    }
}
