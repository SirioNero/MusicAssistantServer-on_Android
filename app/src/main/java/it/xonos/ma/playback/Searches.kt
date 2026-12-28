package it.xonos.ma.playback

/**
 * I risultati delle ricerche da fuori, da quando sono pronti a quando chi li ha chiesti li ritira: Media3 prima fa
 * cercare, poi li chiede, anche a pagine. Quello che uno ha cercato qui non resta: una voce se ne va quando è servita
 * ([served]) o quando chi l'ha chiesta si scollega ([forget]), e non ce ne sono mai più di [MAX] (la più vecchia lascia il
 * posto).
 *
 * Una voce è di un browser, di una ricerca e di come è stata chiesta ([Kind]: per myGlass i segni del patto, vedi
 * [QuickSearches.Ask]; null per tutti gli altri). Di un browser di prima Media3 serve insieme tutte le domande con le stesse
 * parole, ognuna coi suoi extras: chi ha chiesto tutto non deve ricevere la risposta di chi ha chiesto la sola libreria.
 *
 * Senza Android né Media3: il banco di prova (MyGlassCheck) lo prova. Da un thread solo, quello principale.
 */
class Searches<Browser, Kind, Item> {
    private data class Key<Browser, Kind>(val browser: Browser, val query: String, val kind: Kind)

    private val ready = LinkedHashMap<Key<Browser, Kind>, List<Item>>()

    /** Quante ricerche aspettano di essere ritirate. */
    val size: Int get() = ready.size

    /** I risultati di [query], chiesta come [kind], sono pronti per [browser]. */
    fun put(browser: Browser, query: String, kind: Kind, results: List<Item>) {
        val key = Key(browser, query, kind)
        // Tolta prima: una ricerca rifatta è la più nuova, non resta al suo vecchio posto.
        ready.remove(key)
        if (ready.size == MAX) ready.remove(ready.keys.first())
        ready[key] = results
    }

    /** I risultati pronti di [query] chiesta come [kind] per [browser]. null: non ci sono (mai cercata, già servita, o cercata da un altro o in un altro modo). */
    operator fun get(browser: Browser, query: String, kind: Kind): List<Item>? = ready[Key(browser, query, kind)]

    /** [browser] ha avuto la pagina [page] di [query] chiesta come [kind], di [pageSize] voci (0: tutte). Con l'ultima la ricerca è servita. */
    fun served(browser: Browser, query: String, kind: Kind, page: Int, pageSize: Int) {
        val key = Key(browser, query, kind)
        val results = ready[key] ?: return
        if (pageSize <= 0 || (page + 1L) * pageSize >= results.size) ready.remove(key)
    }

    /**
     * Media3 ha appena servito a [browser], un browser di prima, ogni domanda di [query] che aspettava, comunque fosse
     * chiesta: le serve tutte quando se ne annuncia una, e nello stesso momento. Quello che resta di [query] non lo ritira
     * più nessuno: una domanda nuova avrà la sua risposta, non una vecchia rimasta qui.
     */
    fun drained(browser: Browser, query: String) {
        ready.keys.removeAll { it.browser == browser && it.query == query }
    }

    /** Chi si è scollegato ([gone]) non ritira più niente. */
    fun forget(gone: (Browser) -> Boolean) {
        ready.keys.removeAll { gone(it.browser) }
    }

    companion object {
        /** Quante ricerche si tengono, al massimo. */
        const val MAX = 4
    }
}
