package com.example.krations.shoppinglist.domain

object RestockRules {
    fun quantity(minQuantity: Double): Double = minQuantity + 1
}
