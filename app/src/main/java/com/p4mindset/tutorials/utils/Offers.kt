package com.p4mindset.tutorials.utils

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.p4mindset.tutorials.api.OfferApi
import com.p4mindset.tutorials.api.RetrofitClient

/** Offers are an admin master on the server; the phone only lists and links them (cached for offline use). */
object Offers {

    fun discount(listFee: Double, offer: OfferApi?): Double {
        val d = when (offer?.offerType) {
            "percent" -> listFee * offer.value / 100.0
            "flat" -> offer.value
            else -> 0.0   // perk: no money off
        }
        return (Math.round(d.coerceIn(0.0, listFee) * 100) / 100.0)
    }

    fun label(o: OfferApi) = when (o.offerType) {
        "percent" -> "${o.name} (${o.value.toInt()}% off)"
        "flat" -> "${o.name} (\u20B9${o.value.toInt()} off)"
        else -> o.name
    }

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("offers_cache", Context.MODE_PRIVATE)

    fun cached(c: Context): List<OfferApi> = try {
        Gson().fromJson<List<OfferApi>>(prefs(c).getString("json", "[]"), object : TypeToken<List<OfferApi>>() {}.type) ?: emptyList()
    } catch (e: Exception) { emptyList() }

    fun name(c: Context, id: Int?): String? = id?.let { i -> cached(c).firstOrNull { it.id == i }?.name ?: "Offer #$i" }

    /** Fresh list from the server (also refreshes the cache); falls back to the cache when offline. */
    suspend fun load(c: Context): List<OfferApi> = try {
        val r = RetrofitClient.apiService.getOffers()
        val body = r.body()
        if (r.isSuccessful && body != null) {
            prefs(c).edit().putString("json", Gson().toJson(body)).apply()
            body
        } else cached(c)
    } catch (e: Exception) { cached(c) }
}
