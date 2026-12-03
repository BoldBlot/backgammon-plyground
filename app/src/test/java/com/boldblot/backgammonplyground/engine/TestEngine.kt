package com.boldblot.backgammonplyground.engine

import java.io.File

/** The real engine (PureTD) for JVM tests, from a host build of the JNI library (scripts/host-tests.sh). */
object TestEngine {
    private val lib: String? by lazy { System.getProperty("bg.hostlib")?.also { EngineFiles.load(it) } }

    /** The app's assets folder (bg.datadir is its puretd folder). */
    private val assets: File get() = requireNotNull(File(requireNotNull(System.getProperty("bg.datadir"))).parentFile)

    val engine: PureTdEngine? by lazy {
        lib ?: return@lazy null
        val dir = File(assets, "puretd")
        val handle = PureTdNative.nativeOpen(
            "$dir/prob5_wide.ptw", "$dir/cubeful_wide.ptw",
            File(System.getProperty("java.io.tmpdir"), "puretd-bearoff-test.bin").path, Runtime.getRuntime().availableProcessors(),
        )
        check(handle != 0L) { "could not load the PureTD networks from $dir" }
        PureTdEngine(handle)
    }

    /** The compact 4L net pair ([com.boldblot.backgammonplyground.core.PureTdNet.COMPACT]). */
    val compact: PureTdEngine? by lazy {
        lib ?: return@lazy null
        val dir = File(assets, "puretd")
        val handle = PureTdNative.nativeOpen(
            "$dir/prob5_compact.ptw", "$dir/cubeful_compact.ptw",
            File(System.getProperty("java.io.tmpdir"), "puretd-bearoff-test.bin").path, Runtime.getRuntime().availableProcessors(),
        )
        check(handle != 0L) { "could not load the compact PureTD networks from $dir" }
        PureTdEngine(handle, netName = com.boldblot.backgammonplyground.core.PureTdNet.COMPACT.engineName)
    }
}
