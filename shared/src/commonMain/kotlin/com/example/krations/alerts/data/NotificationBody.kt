package com.example.krations.alerts.data

private const val MAX_LISTED_ITEMS = 4

/**
 * builds the body of the notification, one name per line
 * @return the first MAX_LISTED_ITEMS names and the count of the remaining ones
 */
fun List<String>.toNotificationBody(): String {
    val listedItems = take(MAX_LISTED_ITEMS)
    val listedItemsString = listedItems.joinToString(separator = "\n") { "- $it" }
    val remainingCount = size - listedItems.size
    val remainingItemsString = if (remainingCount > 0) "\n...and $remainingCount more" else ""
    return "$listedItemsString$remainingItemsString"
}