package it.xonos.ma.playback

/**
 * I risultati delle ricerche da fuori, da quando sono pronti a quando chi li ha chiesti li ritira: Media3 prima fa
 * cercare, poi li chiede, anche a pagine. Quello che uno ha cercato qui non resta: una voce se ne va quando è servita
 * ([served]) o quando chi l'ha chiesta si scollega ([forget]), e non ce ne sono mai più di [MAX] (la più vecchia lascia il
 * posto).
 *
 * Senza Android né Media3: il banco di prova (MyGlassCheck) lo prova. Da un thread solo, quello principale.
 */
class Searches<Browser, Item> {
    private val ready = LinkedHashMap<Pair<Browser, String>, List<Item>>()

    /** Quante ricerche aspettano di essere ritirate. */
    val size: Int get() = ready.size

    /** I risultati di [query] sono pronti per [browser]. */
    fun put(browser: Browser, query: String, results: List<Item>) {
        // Tolta prima: una ricerca rifatta è la più nuova, non resta al suo vecchio posto.
        ready.remove(browser to query)
        if (ready.size == MAX) ready.remove(ready.keys.first())
        ready[browser to query] = results
    }

    /** I risultati pronti di [query] per [browser]. null: non ci sono (mai cercata, già servita, o cercata da un altro). */
    operator fun get(browser: Browser, query: String): List<Item>? = ready[browser to query]

    /** [browser] ha avuto la pagina [page] di [query], di [pageSize] voci (0: tutte). Con l'ultima la ricerca è servita. */
    fun served(browser: Browser, query: String, page: Int, pageSize: Int) {
        val results = ready[browser to query] ?: return
        if (pageSize <= 0 || (page + 1L) * pageSize >= results.size) ready.remove(browser to query)
    }

    /** Chi si è scollegato ([gone]) non ritira più niente. */
    fun forget(gone: (Browser) -> Boolean) {
        ready.keys.removeAll { (browser, _) -> gone(browser) }
    }

    companion object {
        /** Quante ricerche si tengono, al massimo. */
        const val MAX = 4
    }
}
