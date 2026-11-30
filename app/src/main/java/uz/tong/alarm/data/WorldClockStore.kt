package uz.tong.alarm.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class City(val zoneId: String, val name: String)

object WorldClockStore {
    private lateinit var sp: SharedPreferences
    val cities = MutableStateFlow<List<City>>(emptyList())

    fun init(context: Context) {
        if (::sp.isInitialized) return
        sp = context.applicationContext.getSharedPreferences("worldclock", Context.MODE_PRIVATE)
        cities.value = try {
            val arr = JSONArray(sp.getString("cities", null) ?: DEFAULT)
            List(arr.length()) { i -> arr.getJSONObject(i).let { City(it.getString("z"), it.getString("n")) } }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun add(city: City) {
        if (cities.value.any { it.zoneId == city.zoneId && it.name == city.name }) return
        cities.value = cities.value + city
        persist()
    }

    fun remove(city: City) {
        cities.value = cities.value.filterNot { it.zoneId == city.zoneId && it.name == city.name }
        persist()
    }

    private fun persist() {
        val arr = JSONArray()
        cities.value.forEach { arr.put(JSONObject().put("z", it.zoneId).put("n", it.name)) }
        sp.edit().putString("cities", arr.toString()).apply()
    }

    private const val DEFAULT =
        """[{"z":"Europe/London","n":"London"},{"z":"Asia/Dubai","n":"Dubai"},{"z":"America/New_York","n":"New York"}]"""
}

/** A curated list of cities for the world clock picker. */
object Cities {
    val all: List<City> = listOf(
        City("Asia/Tashkent", "Tashkent"), City("Asia/Samarkand", "Samarkand"), City("Asia/Almaty", "Almaty"),
        City("Asia/Bishkek", "Bishkek"), City("Asia/Dushanbe", "Dushanbe"), City("Asia/Ashgabat", "Ashgabat"),
        City("Asia/Baku", "Baku"), City("Asia/Tbilisi", "Tbilisi"), City("Asia/Yerevan", "Yerevan"),
        City("Europe/Moscow", "Moscow"), City("Asia/Yekaterinburg", "Yekaterinburg"), City("Asia/Novosibirsk", "Novosibirsk"),
        City("Asia/Vladivostok", "Vladivostok"), City("Europe/Kiev", "Kyiv"), City("Europe/Minsk", "Minsk"),
        City("Europe/Istanbul", "Istanbul"), City("Asia/Dubai", "Dubai"), City("Asia/Riyadh", "Riyadh"),
        City("Asia/Doha", "Doha"), City("Asia/Kuwait", "Kuwait City"), City("Asia/Muscat", "Muscat"),
        City("Asia/Tehran", "Tehran"), City("Asia/Kabul", "Kabul"), City("Asia/Karachi", "Karachi"),
        City("Asia/Kolkata", "New Delhi"), City("Asia/Kolkata", "Mumbai"), City("Asia/Colombo", "Colombo"),
        City("Asia/Dhaka", "Dhaka"), City("Asia/Kathmandu", "Kathmandu"), City("Asia/Yangon", "Yangon"),
        City("Asia/Bangkok", "Bangkok"), City("Asia/Jakarta", "Jakarta"), City("Asia/Kuala_Lumpur", "Kuala Lumpur"),
        City("Asia/Singapore", "Singapore"), City("Asia/Ho_Chi_Minh", "Ho Chi Minh City"), City("Asia/Manila", "Manila"),
        City("Asia/Hong_Kong", "Hong Kong"), City("Asia/Shanghai", "Beijing"), City("Asia/Shanghai", "Shanghai"),
        City("Asia/Taipei", "Taipei"), City("Asia/Seoul", "Seoul"), City("Asia/Tokyo", "Tokyo"),
        City("Asia/Ulaanbaatar", "Ulaanbaatar"), City("Australia/Perth", "Perth"), City("Australia/Melbourne", "Melbourne"),
        City("Australia/Sydney", "Sydney"), City("Pacific/Auckland", "Auckland"), City("Europe/London", "London"),
        City("Europe/Dublin", "Dublin"), City("Europe/Lisbon", "Lisbon"), City("Europe/Madrid", "Madrid"),
        City("Europe/Paris", "Paris"), City("Europe/Brussels", "Brussels"), City("Europe/Amsterdam", "Amsterdam"),
        City("Europe/Berlin", "Berlin"), City("Europe/Zurich", "Zurich"), City("Europe/Rome", "Rome"),
        City("Europe/Vienna", "Vienna"), City("Europe/Prague", "Prague"), City("Europe/Warsaw", "Warsaw"),
        City("Europe/Budapest", "Budapest"), City("Europe/Bucharest", "Bucharest"), City("Europe/Athens", "Athens"),
        City("Europe/Stockholm", "Stockholm"), City("Europe/Oslo", "Oslo"), City("Europe/Copenhagen", "Copenhagen"),
        City("Europe/Helsinki", "Helsinki"), City("Africa/Cairo", "Cairo"), City("Asia/Jerusalem", "Jerusalem"),
        City("Africa/Casablanca", "Casablanca"), City("Africa/Lagos", "Lagos"), City("Africa/Nairobi", "Nairobi"),
        City("Africa/Johannesburg", "Johannesburg"), City("America/New_York", "New York"), City("America/Toronto", "Toronto"),
        City("America/Chicago", "Chicago"), City("America/Denver", "Denver"), City("America/Los_Angeles", "Los Angeles"),
        City("America/Vancouver", "Vancouver"), City("America/Anchorage", "Anchorage"), City("Pacific/Honolulu", "Honolulu"),
        City("America/Mexico_City", "Mexico City"), City("America/Bogota", "Bogotá"), City("America/Lima", "Lima"),
        City("America/Santiago", "Santiago"), City("America/Sao_Paulo", "São Paulo"),
        City("America/Argentina/Buenos_Aires", "Buenos Aires"),
    )
}
