package com.example.weatherapp

import com.example.weatherapp.models.GeoResponse
import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Query
import com.example.weatherapp.models.WeatherResponse

interface WeatherServiceApi {

    @GET("data/2.5/weather")
    fun getWeatherDetails(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("appid") appId: String,
        @Query("units") metric: String
    ): Call<WeatherResponse>


    @GET("data/2.5/weather")
    fun getWeatherByCity(
        @Query("q") cityName: String,
        @Query("appid") appId: String,
        @Query("units") units: String
    ): Call<WeatherResponse>

    @GET("geo/1.0/direct")
    fun getCoordinatesFromCity(
        @Query("q") cityName: String,
        @Query("limit") limit: Int,
        @Query("appid") appId: String
    ): Call<List<GeoResponse>>
}