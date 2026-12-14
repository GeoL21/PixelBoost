package co.geol.pixelboost.tweaks

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Antes de cada cambio se guarda el estado anterior. "Deshacer" lo restaura.
 * Tipos de elemento: setting (valor previo o null), app (estaba habilitada), fondo (modo appops previo).
 */
data class ElementoRespaldo(val tipo: String, val objetivo: String, val previo: String?) {
    fun json() = JSONObject().put("tipo", tipo).put("objetivo", objetivo).put("previo", previo ?: JSONObject.NULL)
}

data class EntradaRespaldo(
    val id: Long,
    val etiqueta: String,
    val origen: String, // id del tweak, "debloat" o "bateria"
    val elementos: List<ElementoRespaldo>,
)

class Respaldo(ctx: Context) {
    private val prefs = ctx.getSharedPreferences("respaldo", Context.MODE_PRIVATE)

    fun lista(): List<EntradaRespaldo> {
        val arr = JSONArray(prefs.getString("entradas", "[]"))
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val els = o.getJSONArray("elementos")
            EntradaRespaldo(
                o.getLong("id"), o.getString("etiqueta"), o.getString("origen"),
                (0 until els.length()).map { j ->
                    val e = els.getJSONObject(j)
                    ElementoRespaldo(e.getString("tipo"), e.getString("objetivo"),
                        if (e.isNull("previo")) null else e.getString("previo"))
                }
            )
        }.sortedByDescending { it.id }
    }

    fun agregar(e: EntradaRespaldo) = guardar(lista() + e)

    fun quitar(id: Long) = guardar(lista().filterNot { it.id == id })

    private fun guardar(l: List<EntradaRespaldo>) {
        val arr = JSONArray()
        l.sortedBy { it.id }.takeLast(50).forEach { e ->
            arr.put(JSONObject().put("id", e.id).put("etiqueta", e.etiqueta).put("origen", e.origen)
                .put("elementos", JSONArray().apply { e.elementos.forEach { put(it.json()) } }))
        }
        prefs.edit().putString("entradas", arr.toString()).apply()
    }
}
