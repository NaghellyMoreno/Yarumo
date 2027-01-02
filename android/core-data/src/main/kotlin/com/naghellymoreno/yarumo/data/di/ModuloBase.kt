package com.naghellymoreno.yarumo.data.di

import android.content.Context
import androidx.room.Room
import com.naghellymoreno.yarumo.data.base.SemillaCatalogos
import com.naghellymoreno.yarumo.data.base.YarumoDatabase
import com.naghellymoreno.yarumo.data.cifrado.AlmacenClaveBase
import com.naghellymoreno.yarumo.data.cifrado.CifradorKeystore
import com.naghellymoreno.yarumo.data.cifrado.FabricaBaseCifrada
import com.naghellymoreno.yarumo.data.dao.AccesoDao
import com.naghellymoreno.yarumo.data.dao.AjusteEspecialidadDao
import com.naghellymoreno.yarumo.data.dao.AntecedenteDao
import com.naghellymoreno.yarumo.data.dao.AuditoriaDao
import com.naghellymoreno.yarumo.data.dao.CursorSyncDao
import com.naghellymoreno.yarumo.data.dao.DocumentoDao
import com.naghellymoreno.yarumo.data.dao.EspecialidadDao
import com.naghellymoreno.yarumo.data.dao.FiliacionDao
import com.naghellymoreno.yarumo.data.dao.GrupoFamiliarDao
import com.naghellymoreno.yarumo.data.dao.OutboxDao
import com.naghellymoreno.yarumo.data.dao.ParejaDao
import com.naghellymoreno.yarumo.data.dao.PendienteDao
import com.naghellymoreno.yarumo.data.dao.PersonaDao
import com.naghellymoreno.yarumo.data.dao.RecordatorioDao
import com.naghellymoreno.yarumo.data.dao.TipoDocumentoDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object ModuloBase {
    /**
     * La base y su clave van en `noBackupFilesDir`: la llave del Keystore no sale del celular, así
     * que una copia en otro equipo sería ilegible.
     */
    @Provides
    @Singleton
    fun base(@ApplicationContext contexto: Context): YarumoDatabase {
        val archivoBase = File(contexto.noBackupFilesDir, "yarumo.db")
        val almacen = AlmacenClaveBase(
            archivoClave = File(contexto.noBackupFilesDir, "yarumo.clave"),
            archivoBase = archivoBase,
            cifrador = CifradorKeystore("yarumo_base_local"),
        )
        return Room.databaseBuilder(contexto, YarumoDatabase::class.java, archivoBase.path)
            .openHelperFactory(FabricaBaseCifrada(almacen::obtener))
            .addCallback(SemillaCatalogos)
            .addMigrations(*YarumoDatabase.MIGRACIONES)
            .build()
    }

    @Provides
    fun grupoFamiliarDao(base: YarumoDatabase): GrupoFamiliarDao = base.grupoFamiliarDao()

    @Provides
    fun personaDao(base: YarumoDatabase): PersonaDao = base.personaDao()

    @Provides
    fun filiacionDao(base: YarumoDatabase): FiliacionDao = base.filiacionDao()

    @Provides
    fun parejaDao(base: YarumoDatabase): ParejaDao = base.parejaDao()

    @Provides
    fun accesoDao(base: YarumoDatabase): AccesoDao = base.accesoDao()

    @Provides
    fun especialidadDao(base: YarumoDatabase): EspecialidadDao = base.especialidadDao()

    @Provides
    fun ajusteEspecialidadDao(base: YarumoDatabase): AjusteEspecialidadDao = base.ajusteEspecialidadDao()

    @Provides
    fun tipoDocumentoDao(base: YarumoDatabase): TipoDocumentoDao = base.tipoDocumentoDao()

    @Provides
    fun documentoDao(base: YarumoDatabase): DocumentoDao = base.documentoDao()

    @Provides
    fun pendienteDao(base: YarumoDatabase): PendienteDao = base.pendienteDao()

    @Provides
    fun antecedenteDao(base: YarumoDatabase): AntecedenteDao = base.antecedenteDao()

    @Provides
    fun outboxDao(base: YarumoDatabase): OutboxDao = base.outboxDao()

    @Provides
    fun cursorSyncDao(base: YarumoDatabase): CursorSyncDao = base.cursorSyncDao()

    @Provides
    fun auditoriaDao(base: YarumoDatabase): AuditoriaDao = base.auditoriaDao()

    @Provides
    fun recordatorioDao(base: YarumoDatabase): RecordatorioDao = base.recordatorioDao()
}
