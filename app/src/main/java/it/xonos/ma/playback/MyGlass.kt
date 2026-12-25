package it.xonos.ma.playback

/**
 * myGlass, la Home dello stesso autore, cerca in Xonos collegandosi come fa un'auto, ma non lo è: niente viaggio nel
 * diario, e il server sul telefono acceso solo per la sua domanda e per un minuto dopo (vedi [PlaybackService]).
 * Riconoscerla non le dà niente che non abbia un estraneo.
 *
 * Senza Android: il banco di prova (MyGlassCheck) prova la regola.
 */
object MyGlass {
    /** Solo questo: la sua build di prova (.dev) è firmata con una chiave che hanno tutti. */
    const val PACKAGE = "io.github.sirionero.myglass"

    /** Il certificato di firma di myGlass (SHA-256), lo stesso di myCar. */
    const val CERT_SHA256 = "e477a4794b984927360e9ae4a31e87cb08a26c54e0e27e4334116d1c7cdccc31"

    /**
     * Chi si presenta come [pkg] è myGlass. Il nome da solo non basta: quello di un MediaController lo dichiara chi chiama.
     * Il pacchetto dev'essere tra quelli del suo uid ([packages], li dice Android) e avere il certificato di myGlass
     * ([signed]). Per tutti gli altri nomi ad Android non si chiede niente.
     */
    fun matches(pkg: String, packages: () -> Array<out String>?, signed: (pkg: String, sha256: ByteArray) -> Boolean): Boolean =
        pkg == PACKAGE && packages()?.contains(PACKAGE) == true && signed(PACKAGE, bytes(CERT_SHA256))

    private fun bytes(hex: String): ByteArray = ByteArray(hex.length / 2) { i -> hex.substring(i * 2, i * 2 + 2).toInt(16).toByte() }
}
