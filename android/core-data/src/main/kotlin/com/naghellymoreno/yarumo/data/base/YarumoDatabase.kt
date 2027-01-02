package com.naghellymoreno.yarumo.data.base

import androidx.room.BuiltInTypeConverters
import androidx.room.BuiltInTypeConverters.State
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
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
import com.naghellymoreno.yarumo.data.entidad.AccesoEntidad
import com.naghellymoreno.yarumo.data.entidad.AjusteEspecialidadEntidad
import com.naghellymoreno.yarumo.data.entidad.AntecedenteEntidad
import com.naghellymoreno.yarumo.data.entidad.CursorSyncEntidad
import com.naghellymoreno.yarumo.data.entidad.DocumentoEntidad
import com.naghellymoreno.yarumo.data.entidad.DocumentoFts
import com.naghellymoreno.yarumo.data.entidad.EspecialidadEntidad
import com.naghellymoreno.yarumo.data.entidad.EventoAuditoriaEntidad
import com.naghellymoreno.yarumo.data.entidad.FiliacionEntidad
import com.naghellymoreno.yarumo.data.entidad.GrupoFamiliarEntidad
import com.naghellymoreno.yarumo.data.entidad.OutboxEntidad
import com.naghellymoreno.yarumo.data.entidad.ParejaEntidad
import com.naghellymoreno.yarumo.data.entidad.PendienteEntidad
import com.naghellymoreno.yarumo.data.entidad.PersonaEntidad
import com.naghellymoreno.yarumo.data.entidad.RecordatorioEntidad
import com.naghellymoreno.yarumo.data.entidad.TipoDocumentoEntidad

/**
 * Base local de la app (RF-12).
 *
 * No declara llaves foráneas: la RLS puede ocultar una fila a la que apunta otra visible, y las
 * tablas bajan por separado (sección 8.2). Las referencias las validan los casos de uso.
 */
@Database(
    version = 4,
    exportSchema = true,
    entities = [
        GrupoFamiliarEntidad::class,
        PersonaEntidad::class,
        FiliacionEntidad::class,
        ParejaEntidad::class,
        AccesoEntidad::class,
        EspecialidadEntidad::class,
        AjusteEspecialidadEntidad::class,
        TipoDocumentoEntidad::class,
        DocumentoEntidad::class,
        DocumentoFts::class,
        PendienteEntidad::class,
        AntecedenteEntidad::class,
        OutboxEntidad::class,
        CursorSyncEntidad::class,
        EventoAuditoriaEntidad::class,
        RecordatorioEntidad::class,
    ],
)
@TypeConverters(
    Convertidores::class,
    // Sin los de Room: guardarían los UUID como binario y los enums sin los valores de 7.1.
    builtInTypeConverters = BuiltInTypeConverters(enums = State.DISABLED, uuid = State.DISABLED),
)
abstract class YarumoDatabase : RoomDatabase() {
    abstract fun grupoFamiliarDao(): GrupoFamiliarDao

    abstract fun personaDao(): PersonaDao

    abstract fun filiacionDao(): FiliacionDao

    abstract fun parejaDao(): ParejaDao

    abstract fun accesoDao(): AccesoDao

    abstract fun especialidadDao(): EspecialidadDao

    abstract fun ajusteEspecialidadDao(): AjusteEspecialidadDao

    abstract fun tipoDocumentoDao(): TipoDocumentoDao

    abstract fun documentoDao(): DocumentoDao

    abstract fun pendienteDao(): PendienteDao

    abstract fun antecedenteDao(): AntecedenteDao

    abstract fun outboxDao(): OutboxDao

    abstract fun cursorSyncDao(): CursorSyncDao

    abstract fun auditoriaDao(): AuditoriaDao

    abstract fun recordatorioDao(): RecordatorioDao

    companion object {
        /**
         * Toda versión nueva agrega aquí su migración. Nunca se edita una ya publicada.
         *
         * No se usa fallbackToDestructiveMigration: si falta una migración o falla, la app se
         * detiene con un error y los datos se conservan (RNF-06).
         */
        val MIGRACIONES: Array<Migration> = arrayOf(MIGRACION_1_2, MIGRACION_2_3, MIGRACION_3_4)
    }
}
