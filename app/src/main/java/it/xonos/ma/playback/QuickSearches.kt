package it.xonos.ma.playback

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Le ricerche di myGlass, che aspetta poco: 2 s perché Xonos la lasci entrare, poi 3 s per la risposta, e dopo scrive
 * «Xonos non ha risposto in tempo». Music Assistant invece cerca in tutti i servizi e aspetta il più lento (fino a 8 s), e
 * mentre Xonos si collega (all'avvio, col server sul telefono che riparte) non si cerca proprio. Qui:
 *
 * - si risponde entro [WITHIN_MS] con quello che c'è: tutti i servizi, se hanno già risposto; se no la sola libreria
 *   ([library], risponde subito), se ha qualcosa; se no si aspetta tutto, e la risposta arriva a chi c'è ancora;
 * - la ricerca in tutti i servizi ([everywhere]) va avanti anche dopo la risposta, e anche se chi ha chiesto se n'è
 *   andato: i suoi brani restano pronti per [KEEP_MS], e la stessa domanda rifatta li ha subito, senza cercare di nuovo;
 * - la stessa domanda mentre la ricerca è in corso aspetta quella, non ne fa partire un'altra.
 *
 * Solo in memoria, mai più di [MAX] domande (la più vecchia lascia il posto); una ricerca non riuscita non resta.
 * Senza Android: il banco di prova (MyGlassCheck) la prova. Da un thread solo, quello principale.
 */
class QuickSearches<Item>(
    private val scope: CoroutineScope,
    private val clock: () -> Long,
    private val library: suspend (String) -> List<Item>,
    private val everywhere: suspend (String) -> List<Item>,
) {
    /** Da dove viene una risposta: con i numeri, è tutto quello che ne va nel log. */
    enum class From(val label: String) {
        KEPT("già pronti"),
        EVERYWHERE("tutti i servizi"),
        LIBRARY("la libreria, il resto alla prossima"),
    }

    class Answer<Item>(val items: List<Item>, val from: From)

    private inner class Asked(val library: Deferred<List<Item>>, val everywhere: Deferred<List<Item>>) {
        /** Quando [everywhere] ha finito bene; null finché cerca (o se non è riuscita). */
        var doneAt: Long? = null
    }

    private val asked = LinkedHashMap<String, Asked>()

    /** Quante domande sono in corso o pronte. */
    val size: Int get() = asked.size

    /** La risposta a [query]: mai oltre [withinMs], se c'è qualcosa da dire; se no quando c'è. */
    suspend fun answer(query: String, withinMs: Long = WITHIN_MS): Answer<Item> {
        val now = clock()
        asked.entries.removeAll { (_, one) -> one.doneAt.let { it != null && now - it > KEEP_MS } }
        val known = asked[query]
        if (known?.doneAt != null) return Answer(known.everywhere.await(), From.KEPT)
        val one = known ?: start(query)
        one.everywhere.within(withinMs)?.getOrNull()?.let { return Answer(it, From.EVERYWHERE) }
        one.library.within(0)?.getOrNull()?.takeIf { it.isNotEmpty() }?.let { return Answer(it, From.LIBRARY) }
        // Niente da dire in tempo: chi ha chiesto forse se ne va, i brani restano per la prossima volta.
        return Answer(one.everywhere.await(), From.EVERYWHERE)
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

        /** Quanto restano pronti i brani di una ricerca finita. */
        const val KEEP_MS = 5 * 60_000L

        /** Quante domande si tengono, al massimo. */
        const val MAX = 4
    }
}
