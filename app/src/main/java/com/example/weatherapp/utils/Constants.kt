package com.example.weatherapp.utils

import android.content.Context
import android.net.ConnectivityManager
import android.os.Build

object Constants {
    //     https://api.openweathermap.org/data/2.5/weather?q={Delhi}&appid=4f107285b5f8c9d69532f99276fb4c5e
    const val APP_ID = "4f107285b5f8c9d69532f99276fb4c5e"
    const val BASE_URL = "https://api.openweathermap.org/"
    const val METRIC_UNIT = "metric"

     // define a function called isNetworkAvailable that takes a context parameter and returns a Boolean value
    fun isNetworkAvailable(context: Context): Boolean {
        // get an instance of ConnectivityManager using the context parameter
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        // check if the device API is level 24 or higher
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            // get the currently active network and return false if there is none
            val network = connectivityManager.activeNetwork ?: return false

            // get the capabilities of the active network and return false if there is none
            val activeNetwork = connectivityManager.getNetworkCapabilities(network) ?: return false

            // check the type of the active network and return true if it is either WIFI, CELLULAR or ETHERNET

            return when{
                activeNetwork.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) -> true
                activeNetwork.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR) -> true
                activeNetwork.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET) -> true
                else -> false
            }

        } else {
            // for API levels below 24, use deprecated methods
            val networkInfo = connectivityManager.activeNetworkInfo
            return networkInfo != null && networkInfo.isConnectedOrConnecting
        }
     }
}