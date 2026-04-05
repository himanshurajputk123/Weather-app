package com.example.weatherapp

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast

// AndroidX
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresPermission
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.app.ActivityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.weatherapp.fragments.ForecastFragment
import com.example.weatherapp.fragments.RadarFragment
import com.example.weatherapp.models.GeoResponse

// Google Location Services
import com.google.android.gms.location.*

// Retrofit
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

// Your project files
import com.example.weatherapp.models.WeatherResponse
import com.example.weatherapp.utils.Constants
import com.example.weatherapp.utils.RetrofitInstance
import com.google.android.material.bottomnavigation.BottomNavigationView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private val requestLocationCode = 1
    private lateinit var toolbar: Toolbar
    private lateinit var etSearchCity: EditText
    private lateinit var imgSearch: ImageView
    private lateinit var tvCityCountry: TextView
    private lateinit var tvUpdatedAt: TextView
    private lateinit var tvWeatherComment: TextView
    private lateinit var temp: TextView
    private lateinit var tvTempFeel: TextView
    private lateinit var minTemp: TextView
    private lateinit var maxTemp: TextView
    private lateinit var sunrise: TextView
    private lateinit var sunset: TextView
    private lateinit var windSpeed: TextView
    private lateinit var pressure: TextView
    private lateinit var humidity: TextView
    private lateinit var precipitation: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var contentLayout: LinearLayout
    private lateinit var relativeLayout: RelativeLayout
    private lateinit var tvLoading: TextView
    private lateinit var bottomNavigationView: BottomNavigationView
    private lateinit var mFusedLocationClient: FusedLocationProviderClient
    private val forecastFragment = ForecastFragment()
    private val radarFragment = RadarFragment()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        progressBar = findViewById(R.id.progress_bar)
        contentLayout = findViewById(R.id.contentLayout)
        relativeLayout = findViewById(R.id.main)
        tvLoading = findViewById(R.id.tv_loading)
        bottomNavigationView = findViewById(R.id.bottom_nav)


        toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)
        toolbar.setTitleTextColor(getColor(R.color.white))
        supportActionBar?.title = "Weather Forecast"

        etSearchCity = findViewById(R.id.et_search_city)
        imgSearch = findViewById(R.id.img_search)
        tvCityCountry = findViewById(R.id.tv_city_country)
        tvUpdatedAt = findViewById(R.id.tv_updated_at)

        tvWeatherComment = findViewById(R.id.tv_weather_comment)
        temp = findViewById(R.id.temp)
        tvTempFeel = findViewById(R.id.tv_temp_feel)
        minTemp = findViewById(R.id.min_temp)
        maxTemp = findViewById(R.id.max_temp)
        sunrise = findViewById(R.id.sunrise)
        sunset = findViewById(R.id.sunset)
        windSpeed = findViewById(R.id.wind)
        pressure = findViewById(R.id.pressure)
        humidity = findViewById(R.id.humidity)
        precipitation = findViewById(R.id.precipitation)


        mFusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        if (!isLocationEnabled()) {
            Toast.makeText(this, "Please enable location", Toast.LENGTH_SHORT).show()
            val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
            startActivity(intent)
        } else {
            requestPermissions()
        }

        showLoading()


        bottomNavigationView.setOnItemSelectedListener { item ->
            when (item.itemId) {

                R.id.todayFragment -> {
                    contentLayout.visibility = View.VISIBLE
                    findViewById<View>(R.id.nav_host).visibility = View.GONE
                    true
                }

                R.id.forecastFragment -> {
                    contentLayout.visibility = View.GONE
                    findViewById<View>(R.id.nav_host).visibility = View.VISIBLE

                    supportFragmentManager.beginTransaction()
                        .replace(R.id.nav_host, forecastFragment)
                        .commit()

                    true
                }

                R.id.radarFragment -> {
                    contentLayout.visibility = View.GONE
                    findViewById<View>(R.id.nav_host).visibility = View.VISIBLE

                    supportFragmentManager.beginTransaction()
                        .replace(R.id.nav_host, radarFragment)
                        .commit()

                    true
                }

                else -> false
            }
        }

        imgSearch.setOnClickListener {

            val searchedCity = etSearchCity.text.toString().trim()

            if (searchedCity.isNotEmpty()) {
                getCoordinatesAndFetchWeather(searchedCity)
                showLoading()
            } else Toast.makeText(this@MainActivity, "Please enter a city name", Toast.LENGTH_SHORT)
                .show()

        }

    }

    @RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == requestLocationCode && grantResults.isNotEmpty() && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED)
        {
            Toast.makeText(this, "Permission Granted", Toast.LENGTH_SHORT).show()
            requestLocationData()
        } else {
            Toast.makeText(this, "Permission Denied", Toast.LENGTH_SHORT).show()
            showContent()
        }
    }

    @RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    private fun requestLocationData() {
        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY, 1000
        ).build()

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions()
            return // Stop execution if we don't have permission yet
        }

        mFusedLocationClient.requestLocationUpdates(locationRequest, object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                super.onLocationResult(locationResult)

                // calling this function after creating other location function and constants
                val location = locationResult.lastLocation

                if (location != null) {
                    getLocationWeatherDetails(location.latitude, location.longitude)
                } else {
                    Toast.makeText(this@MainActivity, "Location not found", Toast.LENGTH_SHORT)
                        .show()
                    showContent()
                }
                mFusedLocationClient.removeLocationUpdates(this)
            }
        }, Looper.myLooper())
    }

    private fun isLocationEnabled(): Boolean {
        val locationManager = getSystemService(LOCATION_SERVICE) as LocationManager
        return locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) || locationManager.isProviderEnabled(
            LocationManager.NETWORK_PROVIDER
        )
    }

    //    private fun requestPermissions() {
//        if (ActivityCompat.shouldShowRequestPermissionRationale(
//                this,
//                Manifest.permission.ACCESS_FINE_LOCATION
//            )
//        ) {
//            showRequestDialog()
//        } else if (ActivityCompat.shouldShowRequestPermissionRationale(
//                this,
//                Manifest.permission.ACCESS_COARSE_LOCATION
//            )
//        ) {
//            requestPermission()
//        } else {
//            ActivityCompat.requestPermissions(
//                this,
//                arrayOf(
//                    Manifest.permission.ACCESS_FINE_LOCATION,
//                    Manifest.permission.ACCESS_COARSE_LOCATION
//                ),
//                requestLocationCode
//            )
//        }
//    }
    private fun requestPermissions() {
        val permissions = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION
        )

        if (ActivityCompat.shouldShowRequestPermissionRationale(
                this, Manifest.permission.ACCESS_FINE_LOCATION
            ) || ActivityCompat.shouldShowRequestPermissionRationale(
                this, Manifest.permission.ACCESS_COARSE_LOCATION
            )
        ) {
            showRequestDialog()
        } else {
            ActivityCompat.requestPermissions(this, permissions, requestLocationCode)
        }
    }

    private fun showRequestDialog() {
        AlertDialog.Builder(this).setPositiveButton("GO TO SETTINGS") { _, _ ->
                try {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    val uri = Uri.fromParts("package", packageName, null)
                    intent.data = uri
                    startActivity(intent)
                } catch (e: ActivityNotFoundException) {
                    e.printStackTrace()
                }

            }.setNegativeButton("Cancel") { dialog, _ ->
                dialog.dismiss()
            }.setTitle("Location Permission Needed")
            .setMessage("This app needs the Location permission, please accept to use location functionality")
            .show()
    }

    private fun getLocationWeatherDetails(lat: Double, lon: Double) {
        if (Constants.isNetworkAvailable(this)) {

            val serviceApi = RetrofitInstance.api

            val call = serviceApi.getWeatherDetails(
                lat, lon, Constants.APP_ID, Constants.METRIC_UNIT
            )

            call.enqueue(object : Callback<WeatherResponse> {
                override fun onResponse(
                    call: Call<WeatherResponse?>, response: Response<WeatherResponse?>
                ) {
                    if (response.isSuccessful) {
                        val data = response.body()

                        tvCityCountry.text = "${data?.name}, ${data?.sys?.country}"
                        val updatedTimeDate =
                            SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                        val formattedDate = updatedTimeDate.format(Date())
                        tvUpdatedAt.text = "Updated at: $formattedDate"

                        tvWeatherComment.text = data?.weather?.getOrNull(0)?.description ?: "No description"
                        temp.text = "${data?.main?.temp?.toInt()}°C"
                        tvTempFeel.text = "Feels like " + data?.main?.feels_like.toString() + "°C"
                        minTemp.text = "Min Temp: " + data?.main?.temp_min.toString() + "°C"
                        maxTemp.text = "Max Temp: " + data?.main?.temp_max.toString() + "°C"

                        val timezoneOffset = data?.timezone ?: 0
                        sunrise.text = formatTime(data?.sys?.sunrise ?: 0, timezoneOffset)
                        sunset.text = formatTime(data?.sys?.sunset ?: 0, timezoneOffset)

                        windSpeed.text = data?.wind?.speed.toString() + " Km/h"
                        pressure.text = data?.main?.pressure.toString() + " hPa"
                        humidity.text = data?.main?.humidity.toString() + "%"
                        precipitation.text = data?.clouds?.all.toString() + "%"


                        val isDay = isDayTime(
                            System.currentTimeMillis() / 1000,
                            data?.sys?.sunrise ?: 0,
                            data?.sys?.sunset ?: 0
                        )
                        val bgRes = setWeatherBackground(
                            data?.weather?.get(0)?.main ?: "", isDay
                        )
                        relativeLayout.setBackgroundResource(bgRes)

                        showContent()

                        Log.d("Weather", data.toString())
                    } else {
                        showContent()
                        Log.e("API_ERROR", response.errorBody()?.string().toString())
                    }
                }

                override fun onFailure(
                    call: Call<WeatherResponse?>, t: Throwable
                ) {
                    Toast.makeText(this@MainActivity, "Error", Toast.LENGTH_SHORT).show()
                    showContent()
                }

            })
        } else {
            Toast.makeText(this, "Network is not available", Toast.LENGTH_SHORT).show()
        }
    }

    private fun getCoordinatesAndFetchWeather(cityName: String) {

        if (!Constants.isNetworkAvailable(this)) {
            Toast.makeText(this, "No Internet", Toast.LENGTH_SHORT).show()
            return
        }

        val serviceApi = RetrofitInstance.api

        val call = serviceApi.getCoordinatesFromCity(
            cityName, 1, Constants.APP_ID
        )

        call.enqueue(object : Callback<List<GeoResponse>> {
            override fun onResponse(
                call: Call<List<GeoResponse>>, response: Response<List<GeoResponse>>
            ) {
                if (response.isSuccessful && !response.body().isNullOrEmpty()) {

                    val location = response.body()!![0]

                    getLocationWeatherDetails(location.lat, location.lon)

                    Log.d("GEO_RESPONSE", response.body().toString())
                } else {
                    Toast.makeText(this@MainActivity, "City not found", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<List<GeoResponse>>, t: Throwable) {
                Toast.makeText(this@MainActivity, "Error", Toast.LENGTH_SHORT).show()
                showContent()
            }
        })
    }

    fun formatTime(timestamp: Long, offset: Int): String {
        val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())

        val tz = java.util.TimeZone.getTimeZone("UTC")
        tz.rawOffset = offset * 1000
        sdf.timeZone = tz

        return sdf.format(Date(timestamp * 1000L))
    }

    fun setWeatherBackground(condition: String, isDay: Boolean): Int {
        return when {
            condition.contains("Clear", true) && isDay -> R.drawable.bg_gradient_day_sky_afternoon
            condition.contains("Clear", true) && !isDay -> R.drawable.bg_gradient_night
            condition.contains("cloud", true) -> R.drawable.bg_gradient_cloudy
            condition.contains("rain", true) -> R.drawable.bg_gradient_rainy
            !isDay -> R.drawable.bg_gradient_night
            else -> R.drawable.bg_gradient_day_sky_afternoon
        }
    }

    fun isDayTime(currentTime: Long, sunriseTime: Long, sunsetTime: Long): Boolean {
        return currentTime in sunriseTime..sunsetTime
    }

    fun showLoading() {
        progressBar.visibility = View.VISIBLE
        tvLoading.visibility = View.VISIBLE
        contentLayout.visibility = View.GONE
    }

    fun showContent() {
        progressBar.visibility = View.GONE
        tvLoading.visibility = View.GONE
        contentLayout.visibility = View.VISIBLE
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.toolbar_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.menu_toolBar_moreInfo -> {
                Toast.makeText(this, "You clicked More Info", Toast.LENGTH_SHORT).show()
                return true
            }

            R.id.menu_toolBar_MoreDetails -> {
                Toast.makeText(this, "Wanna see more Detailed weather of your city?", Toast.LENGTH_SHORT).show()
                return true
            }

            R.id.menu_toolBar_help -> {
                Toast.makeText(this, "Want Help?", Toast.LENGTH_SHORT).show()
                return true
            }
        }
        return super.onOptionsItemSelected(item)
    }


}