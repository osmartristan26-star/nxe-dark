package com.nxedark.tv

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin

object SolarCalc {

    data class SunPosition(val altitude: Float, val azimuth: Float)

    fun sunPosition(cal: Calendar, lat: Float, lon: Float): SunPosition {
        val tz = tzOffsetHours(cal)
        val doy = cal.get(Calendar.DAY_OF_YEAR)
        val hoursLocal = cal.get(Calendar.HOUR_OF_DAY) +
                cal.get(Calendar.MINUTE) / 60f +
                cal.get(Calendar.SECOND) / 3600f

        val decl = declination(doy)
        val solarTime = hoursLocal - tz + lon / 15f
        val hourAngle = (solarTime - 12f) * 15f

        val latR = Math.toRadians(lat.toDouble())
        val declR = Math.toRadians(decl.toDouble())
        val haR = Math.toRadians(hourAngle.toDouble())

        val sinAlt = (sin(latR) * sin(declR) + cos(latR) * cos(declR) * cos(haR)).coerceIn(-1.0, 1.0)
        val alt = Math.toDegrees(asin(sinAlt)).toFloat()

        val cosAlt = cos(asin(sinAlt))
        val cosAz = if (cosAlt < 1e-6) 0.0
        else ((sin(declR) - sin(latR) * sinAlt) / (cos(latR) * cosAlt)).coerceIn(-1.0, 1.0)
        var az = Math.toDegrees(acos(cosAz)).toFloat()
        if (hourAngle > 0) az = 360f - az
        return SunPosition(alt, az)
    }

    fun sunriseSunset(cal: Calendar, lat: Float, lon: Float): Pair<Float, Float> {
        val tz = tzOffsetHours(cal)
        val doy = cal.get(Calendar.DAY_OF_YEAR)
        val decl = declination(doy)
        val eqTime = equationOfTime(doy)

        val solarNoonUTC = 12.0 - lon / 15.0 - eqTime / 60.0
        val solarNoonLocal = solarNoonUTC + tz

        val latR = Math.toRadians(lat.toDouble())
        val declR = Math.toRadians(decl.toDouble())
        val cosHa = ((sin(Math.toRadians(-0.833)) - sin(latR) * sin(declR)) /
                (cos(latR) * cos(declR))).coerceIn(-1.0, 1.0)
        val haHours = Math.toDegrees(acos(cosHa)) / 15.0

        return (solarNoonLocal - haHours).toFloat() to (solarNoonLocal + haHours).toFloat()
    }

    private fun declination(doy: Int): Float =
        (-23.44 * cos(2 * PI * (doy + 10) / 365.0)).toFloat()

    private fun equationOfTime(doy: Int): Float {
        val b = 2 * PI * (doy - 81) / 364.0
        return (9.87 * sin(2 * b) - 7.53 * cos(b) - 1.5 * sin(b)).toFloat()
    }

    private fun tzOffsetHours(cal: Calendar): Float =
        TimeZone.getDefault().getOffset(cal.timeInMillis) / 3600000f
}
