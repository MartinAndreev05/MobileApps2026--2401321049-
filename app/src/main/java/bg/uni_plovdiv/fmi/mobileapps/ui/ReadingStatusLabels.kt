package bg.uni_plovdiv.fmi.mobileapps.ui

import androidx.annotation.StringRes
import bg.uni_plovdiv.fmi.mobileapps.R
import bg.uni_plovdiv.fmi.mobileapps.data.local.ReadingStatus

/** The text shown to the user for each reading status. */
@StringRes
fun ReadingStatus.labelRes(): Int = when (this) {
    ReadingStatus.WANT_TO_READ -> R.string.status_want_to_read
    ReadingStatus.READING -> R.string.status_reading
    ReadingStatus.READ -> R.string.status_read
}

/** A rating as five stars, e.g. 3 -> "★★★☆☆". */
fun ratingStars(rating: Int): String {
    val filled = rating.coerceIn(0, MAX_RATING)
    return "★".repeat(filled) + "☆".repeat(MAX_RATING - filled)
}

const val MAX_RATING = 5
