package it.xonos.ma.data

import android.util.Log
import java.net.URLEncoder
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import org.json.JSONObject

/**
 * Tiene viva una connessione all'API di Music Assistant mentre l'app serve: dice quale indirizzo
 * risponde (casa o remoto), inoltra gli eventi del server e i comandi dell'app.
 */
class MaRepository(private val settings: Settings) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Uno solo per tutta l'app: API, audio e copertine. */
    val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()

    /**
     * Per l'indirizzo di casa quando c'è anche quello remoto. Fuori casa un indirizzo come 192.168.1.10 di solito
     * non risponde affatto (i pacchetti si perdono) e si aspettavano 8 s a ogni collegamento prima di provare il
     * remoto; un server nella stessa rete risponde in millisecondi. Stessa coda e stesse connessioni di [http].
     */
    private val homeHttp: OkHttpClient = http.newBuilder().connectTimeout(HOME_CONNECT_S, TimeUnit.SECONDS).build()

    private val _connection = MutableStateFlow<Connection>(Connection.Connecting(""))
    val connection: StateFlow<Connection> = _connection.asStateFlow()

    private val listeners = CopyOnWriteArrayList<(String, String?, Any?) -> Unit>()

    /**
     * Come sta il Music Assistant della connessione [of] (null: nessuna connessione): [starting], carica ancora i servizi.
     * Insieme perché uno stato vale solo per la sua connessione: quello di una che è caduta non dice niente della prossima.
     */
    private class Core(val of: MaClient?, val starting: Boolean)

    private val core = MutableStateFlow(Core(null, false))

    /**
     * Il Music Assistant collegato sta ancora caricando i servizi ([ServerInfo.starting]): risponde già, ma cerca solo in
     * quelli caricati. Lo dicono il primo messaggio, l'evento `core_state_updated` quando cambia e il comando `info` subito
     * dopo l'accesso (l'evento che passa fra il primo messaggio e l'accesso non arriva a nessuno). Ogni connessione nuova
     * ricomincia dal suo stato; una volta pronto resta pronto finché dura. Senza connessione è falso. Lo legge solo la
     * ricerca di myGlass (vedi `QuickSearches`).
     */
    val starting: Boolean get() = core.value.starting

    @Volatile private var client: MaClient? = null

    /** L'ora in millisecondi; il banco di prova la sposta avanti per vedere il rinnovo del token. */
    @Volatile internal var clock: () -> Long = System::currentTimeMillis
    private var loop: Job? = null
    private var users = 0

    fun newClient() = MaClient(http, settings.language.maLocale)

    /** Riceve tutti gli eventi del server (nome, object_id, dati), sul thread di OkHttp. */
    fun addEventListener(listener: (String, String?, Any?) -> Unit) {
        listeners += listener
    }

    fun removeEventListener(listener: (String, String?, Any?) -> Unit) {
        listeners -= listener
    }

    /** Chiamato quando parte il servizio di riproduzione. */
    @Synchronized
    fun acquire() {
        users++
        if (loop?.isActive != true) loop = scope.launch { connectLoop() }
    }

    /** Chiamato quando il servizio si ferma: chiude la connessione. */
    @Synchronized
    fun release() {
        users = (users - 1).coerceAtLeast(0)
        if (users == 0) {
            loop?.cancel()
            loop = null
            client?.close()
            client = null
            core.value = Core(null, false)
            // Non più "collegato": chi segue la connessione (la cassa di "Suona su") deve vedere il prossimo
            // collegamento come nuovo. Con lo stesso Connected di prima lo StateFlow non direbbe niente.
            _connection.value = Connection.Connecting("")
        }
    }

    /** Riparte da capo, per esempio dopo aver cambiato indirizzo o token, o rete. */
    @Synchronized
    fun reconnect() {
        if (users == 0) return
        loop?.cancel()
        client?.close()
        loop = scope.launch { connectLoop() }
    }

    /** Cambiata la lingua: i testi che Music Assistant traduce da sé (i moduli dei servizi) arrivano nella nuova. */
    fun languageChanged() {
        val c = client ?: return
        scope.launch { runCatching { c.command("translations/set_locale", 10_000) { put("locale", settings.language.maLocale) } } }
    }

    /** L'indirizzo che sta rispondendo: lo usano anche l'audio e le copertine. */
    val baseUrl: String? get() = (connection.value as? Connection.Connected)?.url

    /**
     * Aspetta al più [ms] che il Music Assistant collegato finisca di caricare i servizi ([starting]). true: una connessione
     * aperta dice di averli caricati, o non dice come sta; o quando si chiede non c'è nessuna connessione (non c'è niente da
     * aspettare). false: allo scadere li caricava ancora, o non c'era una connessione a dire il contrario. Una connessione che
     * cade mentre si aspetta non conta come «caricati»: si guarda quella dopo, che ricomincia dal suo stato, finché c'è tempo.
     */
    suspend fun servicesLoaded(ms: Long): Boolean {
        if (core.value.of == null) return true
        return withTimeoutOrNull(ms) { core.first { it.of != null && !it.starting } } != null
    }

    /** Un comando all'API; fallisce subito se Music Assistant non è collegato. */
    suspend fun command(name: String, timeoutMs: Long = 30_000, fill: JSONObject.() -> Unit = {}): Any? {
        val c = client ?: throw MaException("Music Assistant non è collegato", problem = Problem.NOT_CONNECTED)
        return c.command(name, timeoutMs, fill)
    }

    /** Un comando che risponde con un elenco, trasformato elemento per elemento mentre arriva (vedi [MaClient.items]). */
    suspend fun <T : Any> items(
        name: String,
        timeoutMs: Long = 30_000,
        transform: (JSONObject) -> T?,
        fill: JSONObject.() -> Unit = {},
        onPart: ((List<T>) -> Unit)? = null,
    ): List<T> {
        val c = client ?: throw MaException("Music Assistant non è collegato", problem = Problem.NOT_CONNECTED)
        return c.items(name, timeoutMs, transform, fill, onPart)
    }

    private suspend fun connectLoop() {
        var failures = 0
        while (true) {
            val config = settings.load()
            if (!config.isComplete) {
                _connection.value = Connection.NotConfigured
                delay(4_000)
                continue
            }

            var session: MaClient? = null
            var server: ServerInfo? = null
            var usedUrl = ""
            var lastError = MaException("Music Assistant non raggiungibile", problem = Problem.NETWORK)
            for (url in config.urls) {
                _connection.value = Connection.Connecting(url)
                val quick = url == config.homeUrl && config.urls.size > 1
                val candidate = MaClient(if (quick) homeHttp else http, settings.language.maLocale)
                try {
                    server = candidate.connect(url, config.token)
                    session = candidate
                    usedUrl = url
                    break
                } catch (e: CancellationException) {
                    candidate.close()
                    throw e
                } catch (e: Exception) {
                    candidate.close()
                    lastError = e as? MaException ?: MaException(e.message ?: lastError.message.orEmpty(), problem = Problem.NETWORK, detail = e.message)
                }
            }

            if (session == null || server == null) {
                _connection.value = Connection.Failed(lastError.message.orEmpty(), lastError.problem, lastError.detail)
                failures++
                delay((2_000L * failures).coerceAtMost(20_000L))
                continue
            }

            failures = 0
            val active: MaClient = session
            // Lo stato del primo messaggio prima di ascoltare gli eventi: un evento arrivato subito dopo vale di più.
            core.value = Core(active, server.starting)
            active.onEvent = { event, objectId, data ->
                if (event == CORE_STATE_UPDATED) stateUpdated(active, data)
                listeners.forEach { it(event, objectId, data) }
            }
            client = active
            try {
                // Nelle build vere senza nome e indirizzo del server: solo da dove (casa, fuori, il telefono stesso).
                val where = when {
                    usedUrl != config.homeUrl -> "da fuori casa"
                    usedUrl.startsWith(LOCAL_PREFIX) -> "sul telefono"
                    else -> "di casa"
                }
                Log.i(TAG, "Collegato a Music Assistant ${server.version} ($where)" + Logged.text(" ${server.name} su $usedUrl", ""))
                _connection.value = Connection.Connected(usedUrl, server)
                if (server.starting) scope.launch { askState(active) }
                scope.launch { renewToken(active, config.token) }
                val reason = active.closed.await()
                _connection.value = Connection.Failed("Connessione persa ($reason), riprovo", Problem.LOST, reason)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _connection.value = Connection.Failed(
                    e.message ?: "Errore di connessione",
                    (e as? MaException)?.problem ?: Problem.NETWORK,
                    (e as? MaException)?.detail ?: e.message,
                )
            } finally {
                if (client === active) client = null
                // Lo stato è di questa connessione: se intanto ce n'è un'altra (reconnect) è suo, dopo release non c'è più.
                core.update { if (it.of === active) Core(null, false) else it }
                active.onEvent = null
                active.close()
            }
            delay(1_000)
        }
    }

    /**
     * Il Music Assistant di [active] dice com'è adesso (`core_state_updated`, coi dati di `info`): da pronto non si torna
     * indietro, e vale solo se [active] è ancora la connessione di adesso (una vecchia può dire qualcosa mentre si chiude).
     */
    private fun stateUpdated(active: MaClient, data: Any?) {
        val info = (data as? JSONObject)?.let(ServerInfo::from) ?: return
        if (!info.starting) core.update { if (it.of === active && it.starting) Core(active, false) else it }
    }

    /**
     * Lo stato chiesto dopo l'accesso (`info`), per [active] che nel primo messaggio diceva "starting": Music Assistant manda
     * `core_state_updated` solo a chi ha già fatto l'accesso, e quello passato prima non arriva più. Senza, si resterebbe
     * «starting» per tutta la connessione. Una risposta che non arriva, o un comando che non c'è, lasciano com'è.
     */
    private suspend fun askState(active: MaClient) {
        val info = try {
            active.command("info", 10_000) as? JSONObject
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Stato di Music Assistant non letto: ${Logged.error(e)}")
            null
        } ?: return
        stateUpdated(active, info)
    }

    /**
     * Dalla 2.10 i token a lunga durata di Music Assistant scadono dopo un anno e non si rinnovano da soli (prima
     * duravano dieci anni): scaduto quello di Xonos, niente musica finché non si rientra a mano. Così, quando
     * mancano meno di [RENEW_BEFORE_S], Xonos se ne fa dare uno nuovo con lo stesso nome e lo salva al posto del
     * vecchio. Il vecchio vale fino alla sua scadenza: revocarlo chiuderebbe anche questa connessione (e quella di
     * myCar, che lo usa finché non chiede di nuovo l'account).
     */
    private suspend fun renewToken(active: MaClient, token: String) {
        val info = TokenInfo.read(token) ?: return
        val left = info.expiresAt - clock() / 1000
        if (!info.longLived || left > RENEW_BEFORE_S) return
        try {
            val fresh = active.command("auth/token/create") { put("name", info.name ?: "Xonos") } as? String ?: return
            synchronized(settings) {
                val now = settings.load()
                // Intanto si è cambiato server o token: quello nuovo non serve.
                if (now.token != token) return
                settings.save(now.copy(token = fresh))
            }
            Log.i(TAG, "Token rinnovato: quello di prima scadeva tra ${left / 86_400} giorni")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Token non rinnovato: ${Logged.error(e)}")
        }
    }

    companion object {
        private const val TAG = "Xonos"

        /** L'evento di Music Assistant quando cambia il suo stato (`EventType.CORE_STATE_UPDATED`), coi dati di `info`. */
        const val CORE_STATE_UPDATED = "core_state_updated"

        /** L'indirizzo di un Music Assistant sul telefono stesso (quello scaricato da Xonos). */
        private const val LOCAL_PREFIX = "http://127.0.0.1"

        /** Il tempo per aprire la connessione all'indirizzo di casa, quando dopo c'è quello remoto. */
        const val HOME_CONNECT_S = 3L

        /** Quanto prima della scadenza si chiede un token nuovo: Xonos deve collegarsi almeno una volta in quel tempo. */
        const val RENEW_BEFORE_S = 30L * 86_400

        /**
         * L'indirizzo di un'immagine: dal proxy di Music Assistant, che la rimpicciolisce, oppure
         * quello pubblico originale. Le versioni recenti accettano solo alcune misure.
         */
        fun imageUrl(baseUrl: String, image: MaImage, size: Int): String {
            val base = baseUrl.trimEnd('/')
            if (image.proxyId != null) return "$base/imageproxy/${image.proxyId}?size=$size&fmt=jpg"
            if (image.remote && (image.path.startsWith("https://") || image.path.startsWith("http://"))) return image.path
            return "$base/imageproxy?path=${encode(image.path)}&provider=${encode(image.provider)}&size=$size"
        }

        private fun encode(value: String) = URLEncoder.encode(value, "UTF-8")
    }
}
