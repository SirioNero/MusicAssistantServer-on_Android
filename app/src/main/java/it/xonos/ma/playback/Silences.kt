package it.xonos.ma.playback

/**
 * Le domande di myGlass a cui non si risponde. Se la libreria e tutti i servizi non ci sono riusciti (il collegamento con
 * Music Assistant caduto, il server che non risponde: [QuickSearches.From.NOWHERE]) a myGlass non si dice niente finché
 * aspetta: un elenco vuoto lei lo mostra come «Niente in Xonos per …», che è falso (nessuno ha guardato), e un errore per lei
 * vuol dire «non si lascia cercare». Passato il suo tempo dice da sé che Xonos non ha risposto in tempo, che è vero.
 *
 * La domanda però va chiusa. Di un browser di prima Media3 la tiene in una lista finché il servizio non annuncia quelle
 * parole (`BrowserLegacyCb.searchRequests` in `MediaLibraryServiceLegacyStub`), e quel browser non se ne va finché vive il
 * servizio. Si chiude dopo, con l'elenco vuoto, quando myGlass non aspetta più: [QUIET_MS] da quando ha chiesto. E Media3,
 * quando si annunciano delle parole, serve insieme tutte le domande in attesa con quelle parole dello stesso browser. Quindi:
 *
 * - finché una domanda con quelle parole è in corso ([begun]) non si chiude niente: quando finisce, la sua risposta o la sua
 *   chiusura servono anche le altre;
 * - la chiusura aspetta l'ultima che ha chiesto: [QUIET_MS] dalla più recente;
 * - una domanda nuova con quelle parole annulla la chiusura che c'era: ricomincia da capo, e il vuoto di quella vecchia non
 *   la serve;
 * - un annuncio vero ([answered]) le ha servite tutte: non resta niente da chiudere.
 *
 * Le parole sono quelle esatte, come le confronta Media3, spazi compresi. Si chiude a ogni domanda rimasta senza risposta
 * con come era stata chiesta ([Kind]): `onGetSearchResult` cerca la risposta di ognuna così. Mentre si tace niente tiene
 * acceso il server sul telefono: la chiusura è solo un annuncio.
 *
 * Senza Android né Media3: il banco di prova (MyGlassCheck) la prova. Da un thread solo, quello principale.
 */
class Silences<Browser, Kind> {
    /** Una chiusura da fare a [at] (lo stesso orologio di chi ha chiesto), se a quel momento è ancora la stessa ([ticket]). */
    class Close(val at: Long, val ticket: Long)

    private data class Key<Browser>(val browser: Browser, val query: String)

    private class Waiting<Kind> {
        /** Quante domande con queste parole sono in corso. */
        var running = 0

        /** Come sono state chieste quelle rimaste senza risposta. */
        val kinds = LinkedHashSet<Kind>()

        /** Fino a quando aspetta l'ultima rimasta senza risposta. */
        var until = Long.MIN_VALUE

        /** La chiusura in programma; 0: nessuna. */
        var ticket = 0L
    }

    private val waiting = LinkedHashMap<Key<Browser>, Waiting<Kind>>()
    private var tickets = 0L

    /** Quante parole hanno domande in corso o da chiudere. */
    val size: Int get() = waiting.size

    /**
     * [browser] chiede [query]: Media3 l'ha appena messa nella sua lista. Va detto subito, prima di cercare: una chiusura che
     * arriva adesso servirebbe anche lei.
     */
    fun begun(browser: Browser, query: String) {
        val one = waiting.getOrPut(Key(browser, query)) { Waiting() }
        one.running++
        one.ticket = 0
    }

    /** La domanda [query] di [browser] ha avuto la sua risposta, annunciata: Media3 ha servito tutte quelle in attesa. */
    fun answered(browser: Browser, query: String) {
        val key = Key(browser, query)
        val one = waiting[key] ?: return
        one.running = maxOf(one.running - 1, 0)
        one.kinds.clear()
        one.until = Long.MIN_VALUE
        one.ticket = 0
        if (one.running == 0) waiting.remove(key)
    }

    /**
     * La domanda [query] di [browser], chiesta come [kind] ad [askedAt], finisce senza risposta. La chiusura, se tocca a lei
     * (nessun'altra con queste parole è in corso): a [QUIET_MS] dall'ultima che ha chiesto, per tutte quelle rimaste senza.
     */
    fun unanswered(browser: Browser, query: String, kind: Kind, askedAt: Long): Close? {
        val one = waiting.getOrPut(Key(browser, query)) { Waiting() }
        one.running = maxOf(one.running - 1, 0)
        one.kinds += kind
        one.until = maxOf(one.until, askedAt + QUIET_MS)
        if (one.running > 0) return null
        one.ticket = ++tickets
        return Close(one.until, one.ticket)
    }

    /**
     * È l'ora di [close], per [query] di [browser]: come erano state chieste le domande da chiudere con l'elenco vuoto, o null
     * se non c'è più niente da chiudere (una domanda nuova con queste parole, una risposta, o un'altra chiusura dopo).
     */
    fun due(browser: Browser, query: String, close: Close): Set<Kind>? {
        val key = Key(browser, query)
        val one = waiting[key] ?: return null
        if (one.ticket != close.ticket || one.running > 0) return null
        waiting.remove(key)
        return one.kinds.toSet()
    }

    /** Chi Media3 ha tolto ([gone]) non ha più domande in attesa: niente da chiudere. */
    fun forget(gone: (Browser) -> Boolean) {
        waiting.keys.removeAll { gone(it.browser) }
    }

    companion object {
        /**
         * Quanto si tace: myGlass aspetta la risposta 15 s da quando chiede (dalla 0.8.1, `ANSWERS` in `PlayerLink.kt`; la
         * 0.8.0 3 s), e la chiusura deve arrivarle quando ha già smesso. Contati da quando la domanda arriva a Xonos, un
         * attimo dopo; un secondo in più per l'orologio dell'una e dell'altra.
         */
        const val QUIET_MS = 16_000L
    }
}
