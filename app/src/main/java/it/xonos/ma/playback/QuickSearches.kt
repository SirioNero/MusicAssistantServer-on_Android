package it.xonos.ma.playback

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Le ricerche di myGlass, che aspetta poco. Music Assistant invece cerca in tutti i servizi e aspetta il più lento (fino a
 * 8 s), e mentre Xonos si collega (all'avvio, col server sul telefono che riparte) non si cerca proprio. Qui:
 *
 * - si risponde con quello che c'è entro un tempo che dipende da chi chiede ([Ask], vedi [ask]): tutti i servizi, se hanno
 *   già risposto; se no la sola libreria ([library], risponde subito), se ha qualcosa; se no la prima che arriva fra tutti i
 *   servizi e una libreria che ha qualcosa (vedi [first]), e la risposta va a chi c'è ancora;
 * - la ricerca in tutti i servizi aspetta che Music Assistant li abbia caricati ([loaded]): appena partito risponde già, ma
 *   cerca solo in quelli caricati e non dice che ne mancano (Spotify, il caso di tutti i giorni col server sul telefono). Al
 *   massimo [LOADING_AGAIN_MS] per chi chiede come la 0.9.0 ([Ask.AGAIN] e [Ask.ALL]), [LOADING_MS] per la 0.8.1 e la 0.8.0:
 *   la ricerca è una sola per parole, e il tempo lo decide chi la fa partire. Scaduto il tempo si cerca con quelli che ci
 *   sono, ma non è «tutti i servizi» ([From.LOADING]): non si tiene (la domanda dopo ne fa una nuova, col suo tempo), e vuota
 *   non è «niente». La libreria non aspetta;
 * - se la libreria e tutti i servizi non ci sono riusciti non c'è niente da dire ([From.NOWHERE]): nemmeno «niente», che
 *   sarebbe falso (vedi [Silences]);
 * - la ricerca in tutti i servizi ([everywhere]) va avanti dopo la risposta, e i suoi brani restano pronti per [KEEP_MS]: la
 *   stessa domanda rifatta li ha subito, senza cercare di nuovo. Solo finché vive il servizio: lo tengono la musica che suona
 *   (o in pausa da poco), un'auto o un'altra app legata, la connessione di myGlass che chiede `AGAIN` e poi `ALL`. Con Xonos
 *   chiusa il servizio se ne va quando myGlass si scollega, e con lui la ricerca e i brani: la domanda dopo è veloce solo se
 *   Music Assistant ricorda le risposte dei servizi;
 * - la stessa domanda mentre la ricerca è in corso aspetta quella, non ne fa partire un'altra: anche quella che chiede tutto
 *   ([Ask.ALL]) dopo aver avuto la sola libreria. Sono le stesse parole senza gli spazi in fondo e in testa, che non cambiano
 *   la ricerca (vedi [Menu.songs]).
 *
 * Solo in memoria, mai più di [MAX] domande: la più vecchia lascia il posto, e se cerca ancora si ferma. Una ricerca non
 * riuscita non resta. Senza Android: il banco di prova (MyGlassCheck) la prova. Da un thread solo, quello principale.
 * [quickMs], [patientMs], [loadingMs] e [againLoadingMs] cambiano solo nelle prove.
 */
class QuickSearches<Item>(
    private val scope: CoroutineScope,
    private val clock: () -> Long,
    private val library: suspend (String) -> List<Item>,
    private val everywhere: suspend (String) -> List<Item>,
    /**
     * Music Assistant ha finito di caricare i servizi? Si chiama subito prima di cercare in tutti i servizi e aspetta da
     * collegati (il tempo per collegarsi non conta), al più i ms che gli si danno: true se li ha caricati, se non dice come
     * sta o se non è collegato; false se li stava ancora caricando, o se intanto il collegamento è caduto e quello dopo non
     * ha detto in tempo di averli caricati (una caduta non vuol dire «caricati»).
     */
    private val loaded: suspend (Long) -> Boolean = { true },
    private val quickMs: Long = WITHIN_MS,
    private val patientMs: Long = PATIENT_MS,
    private val loadingMs: Long = LOADING_MS,
    private val againLoadingMs: Long = LOADING_AGAIN_MS,
) {
    /** Da dove viene una risposta: con i numeri, è tutto quello che ne va nel log. */
    enum class From(val label: String) {
        KEPT("già pronti"),
        EVERYWHERE("tutti i servizi"),
        LIBRARY("la libreria, gli altri servizi cercano ancora"),
        LIBRARY_ALONE("la libreria, gli altri servizi non sono riusciti"),

        /**
         * La libreria e tutti i servizi non ci sono riusciti (il collegamento con Music Assistant caduto, il server che non
         * risponde): nessuno ha guardato, e non c'è niente da dire, nemmeno «niente». Senza brani.
         */
        NOWHERE("nessuno ci è riuscito, non si risponde"),

        /**
         * Cercato quando Music Assistant caricava ancora i servizi, passato il tempo di chi ha fatto partire la ricerca
         * ([LOADING_AGAIN_MS] o [LOADING_MS]): i brani di quelli che c'erano, non di tutti. Non si tiene per la domanda dopo;
         * senza brani non si risponde, come [NOWHERE]: nessuno può dire «niente».
         */
        LOADING("i servizi si caricavano ancora"),
    }

    /** Come chiede myGlass, e quindi quanto aspetta (vedi [ask]). */
    enum class Ask(val label: String) {
        /**
         * Dalla 0.9.0, con `AGAIN`: entro [WITHIN_MS] quello che c'è; se è la sola libreria, coi brani segnati `MORE`. I
         * servizi che si caricano si aspettano fino a [LOADING_AGAIN_MS].
         */
        AGAIN("con AGAIN"),

        /**
         * Dalla 0.9.0, con `ALL`: quando hanno risposto tutti i servizi, con la ricerca che è già in corso. I servizi che si
         * caricano si aspettano fino a [LOADING_AGAIN_MS].
         */
        ALL("con ALL"),

        /**
         * La 0.8.1 e quelle dopo senza segni, che aspettano 15 s: tutti i servizi fino a [PATIENT_MS], poi la libreria. I
         * servizi che si caricano fino a [LOADING_MS].
         */
        PATIENT("senza segni, dalla 0.8.1"),

        /** Prima della 0.8.1, che aspetta 3 s: entro [WITHIN_MS], come prima; i servizi che si caricano fino a [LOADING_MS]. */
        HASTY("senza segni, prima della 0.8.1"),
    }

    /**
     * I brani ([items]), da dove vengono ([from]). [more]: sono i soli brani della libreria mentre gli altri servizi cercano
     * ancora, e chi ha chiesto sa chiedere il resto ([Ask.AGAIN]): i brani vanno segnati `MORE`.
     */
    class Answer<Item>(val items: List<Item>, val from: From, val more: Boolean = false) {
        /** Non c'è niente da dire, nemmeno «niente»: nessuno ci è riuscito, o i servizi si caricavano ancora (vedi [Silences]). */
        val quiet: Boolean get() = from == From.NOWHERE || (from == From.LOADING && items.isEmpty())
    }

    /** I brani di tutti i servizi; [all] falso: Music Assistant ne caricava ancora qualcuno, sono quelli che c'erano. */
    private class Found<Item>(val items: List<Item>, val all: Boolean)

    private inner class Asked(val library: Deferred<List<Item>>, val everywhere: Deferred<Found<Item>>) {
        /** Quando [everywhere] ha finito bene; null finché cerca (o se non è riuscita). */
        var doneAt: Long? = null

        /** Non serve più (ha lasciato il posto a una più nuova): quello che cerca ancora si ferma. */
        fun stop() {
            library.cancel()
            everywhere.cancel()
        }
    }

    private val asked = LinkedHashMap<String, Asked>()

    /** Quante domande sono in corso o pronte. */
    val size: Int get() = asked.size

    /** La risposta a [query] per chi chiede come [ask]. */
    suspend fun reply(query: String, ask: Ask): Answer<Item> = when (ask) {
        Ask.ALL -> all(query)
        Ask.PATIENT -> answer(query, patientMs)
        Ask.HASTY -> answer(query, quickMs)
        // Coi servizi che si caricavano ancora, la stessa domanda con ALL è una ricerca nuova: può avere quelli che mancavano.
        Ask.AGAIN -> answer(query, quickMs, againLoadingMs).let {
            if ((it.from == From.LIBRARY || it.from == From.LOADING) && it.items.isNotEmpty()) Answer(it.items, it.from, more = true) else it
        }
    }

    /**
     * La risposta a [query]: tutti i servizi, se rispondono entro [withinMs]; se no, allo scadere, la libreria se ha qualcosa;
     * se no la prima che arriva fra le due ([first]). Una ricerca nuova aspetta i servizi che si caricano al più [servicesMs].
     */
    suspend fun answer(query: String, withinMs: Long = quickMs, servicesMs: Long = loadingMs): Answer<Item> {
        val one = current(words(query), servicesMs)
        if (one.doneAt != null) return Answer(one.everywhere.await().items, From.KEPT)
        one.everywhere.within(withinMs)?.getOrNull()?.takeIf { it.all }?.let { return Answer(it.items, From.EVERYWHERE) }
        return first(one)
    }

    /**
     * Tutti i servizi per [query], quando hanno risposto: quelli già pronti, o la ricerca in corso; una nuova solo se non ce
     * n'è nessuna (mai cercata, scaduta, o non riuscita), che aspetta i servizi che si caricano fino a [againLoadingMs]. Se
     * non riesce, la libreria come in [first]: chi chiede ne ha già i brani, e non cambia niente.
     */
    suspend fun all(query: String): Answer<Item> {
        val one = current(words(query), againLoadingMs)
        if (one.doneAt != null) return Answer(one.everywhere.await().items, From.KEPT)
        one.everywhere.join()
        return first(one)
    }

    /**
     * La prima risposta di [one] che arriva: tutti i servizi, o la libreria se ha qualcosa (una libreria vuota non è una
     * risposta finché i servizi cercano). Se tutti i servizi non ci riescono, la libreria: con i suoi brani, o senza (ha
     * risposto davvero: è «niente»). Se non ci riesce nemmeno lei, nessuno ha guardato: [From.NOWHERE]. Se i servizi si
     * caricavano ancora, quello che c'è ([From.LOADING]), anche nessun brano: allora non si risponde.
     */
    private suspend fun first(one: Asked): Answer<Item> {
        while (true) {
            val everywhere = one.everywhere.within(0)
            val found = everywhere?.getOrNull()
            if (found != null && (found.all || found.items.isNotEmpty())) {
                return Answer(found.items, if (found.all) From.EVERYWHERE else From.LOADING)
            }
            val library = one.library.within(0)
            library?.getOrNull()?.takeIf { it.isNotEmpty() }?.let {
                return Answer(it, if (everywhere == null) From.LIBRARY else if (found != null) From.LOADING else From.LIBRARY_ALONE)
            }
            if (everywhere != null && library != null) {
                val from = if (found != null) From.LOADING else if (library.isSuccess) From.LIBRARY_ALONE else From.NOWHERE
                return Answer(emptyList(), from)
            }
            // Si aspetta quella che manca, o la prima delle due.
            select<Unit> {
                if (everywhere == null) one.everywhere.onJoin {}
                if (library == null) one.library.onJoin {}
            }
        }
    }

    /** Le parole di [query] che contano: senza gli spazi in fondo e in testa, come le cerca [Menu.songs]. */
    private fun words(query: String) = query.trim()

    /**
     * La domanda [words] com'è adesso: quella in corso o pronta, se no una nuova, che aspetta i servizi che si caricano al
     * più [servicesMs]. Le pronte scadute se ne vanno prima.
     */
    private fun current(words: String, servicesMs: Long): Asked {
        val now = clock()
        asked.entries.removeAll { (_, one) -> one.doneAt.let { it != null && now - it > KEEP_MS } }
        return asked[words] ?: start(words, servicesMs)
    }

    /**
     * Una ricerca nuova per [words]. Il tempo per i servizi che si caricano ([servicesMs]) è di chi la fa partire: chi chiede
     * le stesse parole mentre cerca aspetta questa ricerca così com'è. Basta così: se è il tempo corto e i servizi non ci
     * stanno, la risposta è [From.LOADING], che non si tiene, e la domanda dopo ne fa una nuova col tempo suo.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun start(words: String, servicesMs: Long): Asked {
        if (asked.size >= MAX) asked.remove(asked.keys.first())?.stop()
        val everywhere = scope.async {
            val all = loaded(servicesMs)
            Found(everywhere(words), all)
        }
        val one = Asked(scope.async { library(words) }, everywhere)
        asked[words] = one
        // Resta pronta solo una ricerca riuscita in tutti i servizi: una coi servizi che si caricavano ancora si rifà.
        one.everywhere.invokeOnCompletion { failed ->
            if (failed == null && one.everywhere.getCompleted().all) {
                one.doneAt = clock()
            } else if (asked[words] === one) {
                asked.remove(words)
            }
        }
        return one
    }

    /**
     * Com'è andata, se finisce entro [ms]; null se no. Una ricerca fermata ([Asked.stop]) non è riuscita: l'eccezione è la
     * sua, non di chi aspetta (await di una ricerca già finita non guarda se chi chiede è stato cancellato).
     */
    private suspend fun <T> Deferred<T>.within(ms: Long): Result<T>? {
        if (ms > 0) withTimeoutOrNull(ms) { join() }
        if (!isCompleted) return null
        return try {
            Result.success(await())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        /** Quanto si aspetta tutti i servizi prima di rispondere con la libreria: myGlass ne dà 3 dopo averci lasciato entrare. */
        const val WITHIN_MS = 2_000L

        /** Lo stesso per la 0.8.1, che aspetta la risposta 15 s: Music Assistant aspetta ogni servizio fino a circa 8. */
        const val PATIENT_MS = 9_000L

        /**
         * Quanto si aspetta, da collegati, che Music Assistant finisca di caricare i servizi prima di cercare in tutti, per la
         * 0.8.1 e la 0.8.0 (senza segni): la 0.8.1 aspetta la sua sola risposta 15 s (`ANSWERS`), e la ricerca ne può prendere
         * fino a 8 (`SEARCH_PROVIDER_SOFT_TIMEOUT` di Music Assistant 2.10.8): 5 + 8 lascia 2 s per il collegamento e il
         * viaggio della risposta. Un servizio che non si carica (la rete che manca, un accesso che non va) non fa perdere
         * tutto: dopo si cerca con quelli che ci sono.
         */
        const val LOADING_MS = 5_000L

        /**
         * Lo stesso per chi chiede come la 0.9.0 ([Ask.AGAIN], poi [Ask.ALL]), che ha più tempo: col server sul telefono appena
         * partito Spotify può metterci più dei 3,4-4,4 s misurati sul banco, e scaduto il tempo `ALL` resta senza. La 0.9.0
         * aspetta `ALL` altri 15 s dalla prima risposta (`Seek` in `PlayerLink.kt` di myGlass), e la prima, la libreria, arriva
         * da collegati: `ALL` ha almeno 15 s dal collegamento, e 10 + una ricerca normale (1-3 s) ci stanno. Non ci sta una
         * ricerca lenta: 10 + gli 8 s che Music Assistant dà a un servizio (`SEARCH_PROVIDER_SOFT_TIMEOUT`) passano i 15, e
         * allora a myGlass restano i brani della libreria, già sullo schermo, come quando i 10 s scadono. Con la libreria vuota
         * la prima risposta aspetta questa ricerca, nei suoi 15 s; se non ci sta, la 0.9.0 chiede di nuovo da sé (con un
         * collegamento nuovo) e la domanda trova la stessa ricerca, se il servizio è ancora vivo, o ne fa una sua. Un servizio
         * che non si carica mai fa arrivare gli altri dopo 10 s.
         */
        const val LOADING_AGAIN_MS = 10_000L

        /** Quanto restano pronti i brani di una ricerca finita (finché vive il servizio). */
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
