package harness

import it.xonos.ma.playback.MyGlass

/**
 * myGlass che cerca in Xonos, senza Android: chi è myGlass ([MyGlass]). Il server acceso solo per la sua domanda lo prova
 * KeeperCheck.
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

    println(if (failures == 0) "Tutto bene" else "Qualcosa non va: $failures")
    System.exit(if (failures == 0) 0 else 1)
}
