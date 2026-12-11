package com.custom.ioslauncher

import android.Manifest
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.CalendarContract
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var viewPager: ViewPager2
    private lateinit var dotsContainer: LinearLayout
    private lateinit var dockContainer: LinearLayout
    private lateinit var editTopBar: View
    private lateinit var txtCity: TextView
    private lateinit var txtTemp: TextView
    private lateinit var txtWeatherIcon: TextView
    private lateinit var txtWeatherDesc: TextView
    private lateinit var txtWeatherHiLo: TextView
    private lateinit var txtCalDay: TextView
    private lateinit var txtCalNum: TextView
    private lateinit var txtCalEvent: TextView
    private lateinit var searchOverlay: LinearLayout
    private lateinit var edtSearch: EditText
    private lateinit var rvSearchResults: RecyclerView

    private var allApps: List<AppInfo> = emptyList()
    private var pageAdapter: PageAdapter? = null
    private lateinit var searchAdapter: AppGridAdapter
    private var isEditMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        viewPager = findViewById(R.id.viewPager)
        dotsContainer = findViewById(R.id.dotsContainer)
        dockContainer = findViewById(R.id.dockContainer)
        editTopBar = findViewById(R.id.editTopBar)
        txtCity = findViewById(R.id.txtCity)
        txtTemp = findViewById(R.id.txtTemp)
        txtWeatherIcon = findViewById(R.id.txtWeatherIcon)
        txtWeatherDesc = findViewById(R.id.txtWeatherDesc)
        txtWeatherHiLo = findViewById(R.id.txtWeatherHiLo)
        txtCalDay = findViewById(R.id.txtCalDay)
        txtCalNum = findViewById(R.id.txtCalNum)
        txtCalEvent = findViewById(R.id.txtCalEvent)
        searchOverlay = findViewById(R.id.searchOverlay)
        edtSearch = findViewById(R.id.edtSearch)
        rvSearchResults = findViewById(R.id.rvSearchResults)

        findViewById<View>(R.id.btnEditDone).setOnClickListener { setEditMode(false) }
        findViewById<View>(R.id.btnLockPreview).setOnClickListener {
            setEditMode(false)
            startActivity(Intent(this, LockScreenActivity::class.java))
        }

        findViewById<View>(R.id.widgetWeather).setOnClickListener { showCityPicker() }
        findViewById<View>(R.id.widgetCalendar).setOnClickListener {
            try {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    data = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build()
                }
                startActivity(intent)
            } catch (_: Exception) { }
        }

        findViewById<View>(R.id.btnSearchPill).setOnClickListener { openSearch() }
        findViewById<View>(R.id.btnCloseSearch).setOnClickListener { closeSearch() }

        searchAdapter = AppGridAdapter(
            emptyList(),
            isEditMode = false,
            onAppClick = { launchApp(it); closeSearch() },
            onAppLongClick = { setEditMode(true); closeSearch() },
            onAppRemoveClick = { uninstallApp(it) }
        )
        rvSearchResults.layoutManager = GridLayoutManager(this, 4)
        rvSearchResults.adapter = searchAdapter

        edtSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s?.toString()?.trim()?.lowercase() ?: ""
                val filtered = if (q.isEmpty()) allApps else allApps.filter {
                    it.label.lowercase().contains(q)
                }
                searchAdapter.updateData(filtered)
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.READ_CALENDAR), 101)
        }

        loadApps()
        fetchWeather()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    searchOverlay.visibility == View.VISIBLE -> closeSearch()
                    isEditMode -> setEditMode(false)
                    viewPager.currentItem != 0 -> viewPager.setCurrentItem(0, true)
                }
            }
        })
    }

    override fun onResume() {
        super.onResume()
        updateCalendarWidget()
        fetchWeather()
    }

    private fun setEditMode(enabled: Boolean) {
        isEditMode = enabled
        editTopBar.visibility = if (enabled) View.VISIBLE else View.GONE
        pageAdapter?.setEditMode(enabled)
    }

    private fun updateCalendarWidget() {
        val now = Date()
        txtCalDay.text = SimpleDateFormat("EEEE", Locale.ENGLISH).format(now).uppercase()
        txtCalNum.text = SimpleDateFormat("d", Locale.ENGLISH).format(now)
        txtCalEvent.text = readNextEvent() ?: "No Events Today"
    }

    private fun readNextEvent(): String? {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR)
            != PackageManager.PERMISSION_GRANTED
        ) return null

        return try {
            val cal = Calendar.getInstance()
            val startMillis = cal.timeInMillis
            cal.set(Calendar.HOUR_OF_DAY, 23)
            cal.set(Calendar.MINUTE, 59)
            val endMillis = cal.timeInMillis

            val cursor = contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                arrayOf(CalendarContract.Events.TITLE),
                "${CalendarContract.Events.DTSTART} >= ? AND ${CalendarContract.Events.DTSTART} <= ?",
                arrayOf(startMillis.toString(), endMillis.toString()),
                "${CalendarContract.Events.DTSTART} ASC"
            )
            cursor?.use {
                if (it.moveToFirst()) it.getString(0) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchWeather() {
        val prefs = getSharedPreferences("weather_prefs", Context.MODE_PRIVATE)
        val city = prefs.getString("city", "Ouled Djellal") ?: "Ouled Djellal"
        val lat = prefs.getFloat("lat", 34.42f)
        val lon = prefs.getFloat("lon", 5.06f)
        txtCity.text = "$city ➤"

        Thread {
            try {
                val url = URL("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min&timezone=auto")
                val conn = url.openConnection() as HttpURLConnection
                conn.connectTimeout = 7000
                conn.readTimeout = 7000
                val body = conn.inputStream.bufferedReader().readText()
                val json = JSONObject(body)
                val current = json.getJSONObject("current")
                val temp = Math.round(current.getDouble("temperature_2m"))
                val code = current.getInt("weather_code")
                val daily = json.getJSONObject("daily")
                val hi = Math.round(daily.getJSONArray("temperature_2m_max").getDouble(0))
                val lo = Math.round(daily.getJSONArray("temperature_2m_min").getDouble(0))
                val (icon, desc) = weatherCodeToInfo(code)

                runOnUiThread {
                    txtTemp.text = "$temp°"
                    txtWeatherIcon.text = icon
                    txtWeatherDesc.text = desc
                    txtWeatherHiLo.text = "H:$hi°  L:$lo°"
                }
            } catch (_: Exception) { }
        }.start()
    }

    private fun weatherCodeToInfo(code: Int): Pair<String, String> = when (code) {
        0 -> "☀️" to "Sunny"
        1, 2 -> "⛅" to "Partly Cloudy"
        3 -> "☁️" to "Cloudy"
        45, 48 -> "🌫️" to "Foggy"
        51, 53, 55, 61, 63, 65 -> "🌧️" to "Rain"
        71, 73, 75 -> "❄️" to "Snow"
        95, 96, 99 -> "⛈️" to "Thunderstorm"
        else -> "🌤️" to "Clear"
    }

    private fun showCityPicker() {
        val input = EditText(this).apply { hint = "Enter city name (e.g. Algiers)" }
        AlertDialog.Builder(this)
            .setTitle("Weather City")
            .setView(input)
            .setPositiveButton("Update") { _, _ ->
                val cityQuery = input.text.toString().trim()
                if (cityQuery.isNotEmpty()) searchAndSaveCity(cityQuery)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun searchAndSaveCity(cityName: String) {
        Thread {
            try {
                val encoded = URLEncoder.encode(cityName, "UTF-8")
                val url = URL("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1")
                val body = (url.openConnection() as HttpURLConnection).inputStream.bufferedReader().readText()
                val results = JSONObject(body).optJSONArray("results")
                if (results != null && results.length() > 0) {
                    val item = results.getJSONObject(0)
                    val name = item.getString("name")
                    val lat = item.getDouble("latitude").toFloat()
                    val lon = item.getDouble("longitude").toFloat()
                    getSharedPreferences("weather_prefs", Context.MODE_PRIVATE).edit()
                        .putString("city", name)
                        .putFloat("lat", lat)
                        .putFloat("lon", lon)
                        .apply()
                    runOnUiThread { fetchWeather() }
                } else {
                    runOnUiThread {
                        Toast.makeText(this, "City not found", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (_: Exception) { }
        }.start()
    }

    private fun loadApps() {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = pm.queryIntentActivities(intent, 0)
        allApps = resolved
            .filter { it.activityInfo.packageName != packageName }
            .map { info ->
                val label = info.loadLabel(pm).toString()
                val rawIcon = info.loadIcon(pm)
                val iosIcon = IosIconHelper.buildIconForApp(info.activityInfo.packageName, label, rawIcon)
                AppInfo(label, info.activityInfo.packageName, iosIcon)
            }
            .sortedBy { it.label.lowercase() }

        setupDock()
        setupPages()
    }

    private fun setupDock() {
        dockContainer.removeAllViews()
        val priorityKeywords = listOf("dialer", "phone", "chrome", "browser", "mms", "message", "music", "audio")
        val picks = mutableListOf<AppInfo>()
        for (kw in priorityKeywords) {
            val match = allApps.find {
                it.packageName.lowercase().contains(kw) && !picks.contains(it)
            }
            if (match != null && picks.size < 4) picks.add(match)
        }
        for (app in allApps) {
            if (picks.size >= 4) break
            if (!picks.contains(app)) picks.add(app)
        }

        for (app in picks.take(4)) {
            val iconView = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, 156, 1f).apply {
                    setMargins(10, 10, 10, 10)
                }
                scaleType = ImageView.ScaleType.FIT_CENTER
                setImageBitmap(app.icon)
                setOnClickListener { launchApp(app) }
                setOnLongClickListener { setEditMode(true); true }
            }
            dockContainer.addView(iconView)
        }
    }

    private fun setupPages() {
        val perPage = 16
        val pages = allApps.chunked(perPage).ifEmpty { listOf(emptyList()) }
        pageAdapter = PageAdapter(
            pages,
            isEditMode = false,
            onAppClick = { launchApp(it) },
            onAppLongClick = { setEditMode(true) },
            onAppRemoveClick = { uninstallApp(it) }
        )
        viewPager.adapter = pageAdapter
        setupDots(pages.size)
        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                updateDots(position)
            }
        })
    }

    private fun setupDots(count: Int) {
        dotsContainer.removeAllViews()
        for (i in 0 until count) {
            val dot = TextView(this).apply {
                text = "●"
                textSize = 9f
                setPadding(7, 0, 7, 0)
                setTextColor(if (i == 0) 0xFFFFFFFF.toInt() else 0x55FFFFFF)
            }
            dotsContainer.addView(dot)
        }
    }

    private fun updateDots(active: Int) {
        for (i in 0 until dotsContainer.childCount) {
            val dot = dotsContainer.getChildAt(i) as TextView
            dot.setTextColor(if (i == active) 0xFFFFFFFF.toInt() else 0x55FFFFFF)
        }
    }

    private fun launchApp(app: AppInfo) {
        val launchIntent = packageManager.getLaunchIntentForPackage(app.packageName)
        if (launchIntent != null) {
            startActivity(launchIntent)
        } else {
            Toast.makeText(this, "Cannot open ${app.label}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun uninstallApp(app: AppInfo) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:${app.packageName}")
        }
        startActivity(intent)
    }

    private fun openSearch() {
        searchOverlay.visibility = View.VISIBLE
        edtSearch.setText("")
        searchAdapter.updateData(allApps)
        edtSearch.requestFocus()
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showSoftInput(edtSearch, InputMethodManager.SHOW_IMPLICIT)
    }

    private fun closeSearch() {
        searchOverlay.visibility = View.GONE
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(edtSearch.windowToken, 0)
    }
}
