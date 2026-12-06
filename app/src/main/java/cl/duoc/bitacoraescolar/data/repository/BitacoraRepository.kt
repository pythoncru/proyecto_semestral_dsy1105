package cl.duoc.bitacoraescolar.data.repository

import android.content.Context
import cl.duoc.bitacoraescolar.data.database.AppDatabase
import cl.duoc.bitacoraescolar.data.model.BitacoraEntity
import cl.duoc.bitacoraescolar.data.model.EstadoBitacora
import cl.duoc.bitacoraescolar.data.model.EvidenciaEntity
import cl.duoc.bitacoraescolar.data.model.RecordatorioEntity
import cl.duoc.bitacoraescolar.data.model.RegistroEntity
import cl.duoc.bitacoraescolar.data.model.UsuarioEntity
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import cl.duoc.bitacoraescolar.data.remote.BackendAuth
import cl.duoc.bitacoraescolar.data.model.*
import org.json.JSONObject
import org.json.JSONArray
import android.net.Uri
import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.util.Base64
import java.io.ByteArrayOutputStream

class BitacoraRepository(private val context: Context) {
    private val db = AppDatabase.getDatabase(context)
    private val usuarioDao = db.usuarioDao()
    private val cursoDao = db.cursoDao()
    private val bitacoraDao = db.bitacoraDao()
    private val registroDao = db.registroDao()
    private val recordatorioDao = db.recordatorioDao()

    suspend fun login(email: String, password: String): Result<UsuarioEntity> {
        return try {
            val remote = cl.duoc.bitacoraescolar.data.remote.BackendAuth.login(email, password)
            val id = localId(remote.getString("id"))
            require(id in 1L..4L) { "Usa una de las cuatro cuentas Duoc de prueba" }
            val user = UsuarioEntity(id, remote.getString("correo"), "", remote.getString("nombre"), Rol.valueOf(remote.getString("rol")), if (remote.getString("rol") == "ESTUDIANTE") cursoDao.getAllCursos().first().firstOrNull { it.nombre == remote.optString("cursoAsignado") }?.id else null)
            require(user.rol.name == remote.getString("rol")) { "El rol local no coincide con el servidor" }
            Result.success(user)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            cl.duoc.bitacoraescolar.data.remote.BackendAuth.clear()
            Result.failure(e)
        }
    }

    suspend fun seleccionarCurso(user: UsuarioEntity, nombre: String): UsuarioEntity {
        require(user.rol == Rol.ESTUDIANTE)
        val curso = cursoDao.getAllCursos().first().firstOrNull { it.nombre == nombre } ?: error("Curso inválido")
        val response = JSONObject(BackendAuth.request("curso", "POST", JSONObject().put("curso", nombre)))
        check(response.getString("cursoAsignado") == nombre) { "No se confirmó el curso" }
        return user.copy(cursoId = curso.id)
    }

    suspend fun getUsuarioById(id: Long): UsuarioEntity? {
        return usuarioDao.getUsuarioById(id)
    }

    fun getEstudiantesByCurso(cursoId: Long) = usuarioDao.getEstudiantesByCurso(cursoId)

    fun getCursos() = cursoDao.getAllCursos()
    fun getAsignaturas() = cursoDao.getAllAsignaturas()
    suspend fun obtenerOCrearAsignatura(nombre: String) = cursoDao.obtenerOCrearAsignatura(nombre)
    suspend fun getCursoById(id: Long) = cursoDao.getCursoById(id)
    suspend fun getAsignaturaById(id: Long) = cursoDao.getAsignaturaById(id)

    private fun localId(id: String): Long = when(id) { "19000001-0" -> 1; "19000002-0" -> 2; "19000003-0" -> 3; "19000004-0" -> 4; else -> -1 }
    private fun JSONObject.nullLong(k: String): Long? = if (isNull(k)) null else getLong(k)
    private fun JSONObject.nullText(k: String): String? = if (isNull(k)) null else getString(k)
    private suspend fun <T> list(path: String, parse: suspend (JSONObject) -> T): List<T> {
        val a = JSONArray(BackendAuth.request(path)); return (0 until a.length()).map { parse(a.getJSONObject(it)) }
    }
    companion object { private val changes = MutableStateFlow(0L) }
    private fun changed() { changes.update { it + 1 } }
    private fun <T> poll(load: suspend () -> List<T>): Flow<List<T>> = flow {
        val session = BackendAuth.token
        changes.collect {
            if (session == null || BackendAuth.token != session) return@collect
            try { emit(load()) } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) { android.util.Log.w("BitacoraAPI", "Consulta fallida", e) }
        }
    }.distinctUntilChanged()
    private suspend fun bit(j: JSONObject): BitacoraEntity {
        val curso = cursoDao.getAllCursos().first().firstOrNull { it.nombre == j.getString("curso") } ?: error("Curso desconocido")
        val asig = cursoDao.obtenerOCrearAsignatura(j.nullText("asignatura") ?: "Sin asignatura")
        return BitacoraEntity(j.getLong("id"),j.getString("titulo"),j.nullText("proposito") ?: "",j.getString("instrucciones"),j.nullText("preguntasOrientadoras") ?: "",j.optInt("mes",1),j.optInt("anio",2026),curso.id,asig,localId(j.getString("docente")),EstadoBitacora.valueOf(j.getString("estado")),j.optLong("fechaCreacion",0),j.nullLong("fechaCierre"))
    }
    private fun reg(j: JSONObject) = RegistroEntity(j.getLong("id"),j.getLong("bitacoraId"),localId(j.getString("estudiante")),j.getString("contenido"),EstadoRegistro.valueOf(j.getString("estado")),j.nullText("retroalimentacion"),j.optLong("fechaCreacion",0),j.nullLong("fechaRevision"))
    private suspend fun bits() = list("bitacoras") { bit(it) }
    private suspend fun regs() = list("registros") { reg(it) }
    fun getBitacorasByDocente(docenteId: Long) = poll { bits().filter { it.docenteId == docenteId } }
    fun getBitacorasPublicadasPorCurso(cursoId: Long) = poll { bits().filter { it.cursoId == cursoId && it.estado == EstadoBitacora.PUBLICADA } }
    fun getAllBitacoras() = poll { bits() }
    suspend fun getBitacoraById(id: Long) = bits().firstOrNull { it.id == id }
    private suspend fun saveBit(b: BitacoraEntity): Long {
        val j = JSONObject().put("id",b.id).put("titulo",b.titulo).put("proposito",b.proposito).put("instrucciones",b.instrucciones).put("preguntasOrientadoras",b.preguntasOrientadoras).put("mes",b.mes).put("anio",b.anio).put("curso",cursoDao.getCursoById(b.cursoId)?.nombre ?: error("Curso inválido")).put("asignatura",cursoDao.getAsignaturaById(b.asignaturaId)?.nombre ?: error("Asignatura inválida")).put("estado",b.estado.name)
        return JSONObject(BackendAuth.request("bitacoras","POST",j)).getLong("id").also { changed() }
    }
    suspend fun crearBitacora(bitacora: BitacoraEntity) = saveBit(bitacora)
    suspend fun actualizarBitacora(bitacora: BitacoraEntity) { saveBit(bitacora) }
    suspend fun cambiarEstadoBitacora(bitacoraId: Long, estado: EstadoBitacora, fechaCierre: Long? = null) { saveBit((getBitacoraById(bitacoraId) ?: error("Bitácora inexistente")).copy(estado=estado,fechaCierre=fechaCierre)) }
    fun getRegistrosByBitacora(bitacoraId: Long) = poll { regs().filter { it.bitacoraId == bitacoraId } }
    fun getRegistrosByEstudiante(estudianteId: Long) = poll { regs().filter { it.estudianteId == estudianteId } }
    suspend fun getRegistroById(id: Long) = regs().firstOrNull { it.id == id }
    suspend fun getRegistroByBitacoraYEstudiante(bitacoraId: Long, estudianteId: Long) = regs().firstOrNull { it.bitacoraId == bitacoraId && it.estudianteId == estudianteId }
    suspend fun editarRegistro(id: Long) { BackendAuth.request("registros/$id/editar", "POST", JSONObject()); changed() }
    suspend fun guardarRegistro(registro: RegistroEntity): Long {
        val j = JSONObject().put("id",registro.id).put("bitacoraId",registro.bitacoraId).put("contenido",registro.contenido).put("estado",registro.estado.name).put("retroalimentacion",registro.retroalimentacion ?: "")
        return JSONObject(BackendAuth.request("registros","POST",j)).getLong("id").also { changed() }
    }
    suspend fun agregarEvidencia(evidencia: EvidenciaEntity): Long {
        val encoded = withContext(Dispatchers.IO) {
            val uri = Uri.parse(evidencia.fileUri)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it,null,bounds) }
            var sample = 1
            while (maxOf(bounds.outWidth,bounds.outHeight)/sample > 1600) sample *= 2
            val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply { inSampleSize=sample }) } ?: error("Imagen inválida")
            val out = ByteArrayOutputStream(); bitmap.compress(Bitmap.CompressFormat.JPEG,85,out); bitmap.recycle(); Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP)
        }
        return JSONObject(BackendAuth.request("registros/${evidencia.registroId}/evidencias","POST",JSONObject().put("imagen",encoded).put("nombreArchivo",evidencia.nombreArchivo))).getLong("id").also { changed() }
    }
    suspend fun eliminarEvidencia(id: Long, registroId: Long) = JSONObject(BackendAuth.request("registros/$registroId/evidencias/$id","DELETE")).getInt("deleted").also { changed() }
    fun getEvidenciasByRegistro(registroId: Long) = poll { list("registros/$registroId/evidencias") { EvidenciaEntity(it.getLong("id"),registroId,it.getString("fileUri"),it.getString("nombreArchivo"),"FOTO") } }

    fun getRecordatorios(): Flow<List<RecordatorioEntity>> = recordatorioDao.getAllRecordatorios()
    suspend fun marcarRecordatorioCompletado(id: Long, completado: Boolean) {
        recordatorioDao.setCompletado(id, completado)
    }
}
