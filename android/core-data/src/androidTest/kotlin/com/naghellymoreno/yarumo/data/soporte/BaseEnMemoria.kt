package com.naghellymoreno.yarumo.data.soporte

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.naghellymoreno.yarumo.data.base.SemillaCatalogos
import com.naghellymoreno.yarumo.data.base.YarumoDatabase
import org.junit.rules.ExternalResource

/** Base nueva y con semilla para cada prueba. No toca ningún archivo del celular. */
class BaseEnMemoria : ExternalResource() {
    lateinit var base: YarumoDatabase
        private set

    override fun before() {
        base = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            YarumoDatabase::class.java,
        ).addCallback(SemillaCatalogos).build()
    }

    override fun after() = base.close()
}
