package com.example.krations.shoppinglist.domain

object RestockRules {
    /**
     * returns the quantity to buy for a product that needs restocking
     * @param minQuantity the quantity below which the product counts as low
     * @return minQuantity plus one, so what is bought ends up above the minimum
     */
    fun quantity(minQuantity: Double): Double = minQuantity + 1
}
