package com.example.weatherapp.models

data class GeoResponse(
    val name: String,
    val lat: Double,
    val lon: Double,
    val country: String
)