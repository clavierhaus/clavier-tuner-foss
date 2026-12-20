package at.clavierhaus.claviertuner.picture

/**
 * Where each band's segments stand, carried forward frame by frame.
 *
 * A band's phase says nothing on its own. Only the speed at which it changes is
 * the measurement, because that speed is the beat — the partial as read against
 * the partial as asked. So the phase is **accumulated**: every frame adds
 * rate × dt to where the pattern already stood, and the phase is never computed
 * from an absolute clock.
 *
 * Why it must be accumulated, measured rather than argued: until 6 October 2026
 * the view drew `phase = rate × t` with `t` the frame clock's own time, which is
 * hours old. That ties the whole elapsed session to every whisper in the live
 * reading — with the clock an hour old a rate moving by a thousandth of a hertz
 * moves the pattern three and a half periods between two frames. Mistral's bench
 * read of the 93 frames of a screen recording of 6 Oct 2026 (since removed with the
 * recordings it showed) measured segment phases of 248, 332, 186, 0, 370, 349, 66,
 * 180 px in the window where the target stood at the string's own measured pitch and the pattern should not have moved at
 * all. The arrival is read by motion's absence, and motion's absence could not be
 * drawn.
 *
 * There is no guard on a gap. A long gap simply advances the phase by whatever
 * the rate asks and wraps; the phase has no meaning to protect.
 *
 * The drawn speed has one limit, [MAX_DRAWN_RATE], since 9 November 2026. A band
 * redrawn sixty times a second cannot show a beat near sixty hertz: one whole
 * period per frame looks like no motion at all, and between thirty and sixty it
 * looks backwards. At the top of the piano one cent is 1.5 to 2.5 Hz, so a string
 * a few tens of cents off lies there: the 225's E7 stood 60.6 Hz below its target
 * in the recording session_20261109-190529, where a band is at rest. How it came to
 * stand there the recording cannot show. The limit is on the picture only; the
 * reading it comes from is not touched.
 */
class BandPhase {
    private var lastMs: Long? = null
    private val phase = mutableMapOf<Int, Double>()

    /**
     * Advances every band to [nowMs] and returns where each stands, in [0,1) of
     * one segment. [rates] is the pattern rate of each band in periods per
     * second; a band absent from it is forgotten, so a band that leaves the set
     * does not come back holding a stale position.
     */
    fun advance(nowMs: Long, rates: Map<Int, Double>): Map<Int, Double> {
        val dt = lastMs?.let { (nowMs - it) / 1000.0 }?.coerceAtLeast(0.0) ?: 0.0
        lastMs = nowMs
        phase.keys.retainAll(rates.keys)
        for ((k, rate) in rates) {
            val was = phase[k] ?: 0.0
            phase[k] = wrap(was + rate.coerceIn(-MAX_DRAWN_RATE, MAX_DRAWN_RATE) * dt)
        }
        return rates.keys.associateWith { phase[it] ?: 0.0 }
    }

    companion object {
        /**
         * How fast band [k]'s bars pass, in bars a second, with [highest] the highest band on screen: the band
         * **travels** at its partial's own beat, as read against the place asked, in hertz, and nothing done to it but
         * one scale for the whole strobe and [pace]. The scale is that the highest band passes one bar for one beat of
         * its partial; a band travels (beat / highest) band heights a second, and since band k's bars stand 1/k of the
         * band apart, k of them pass for each band height. So on a string uniformly off band k travels k times as fast
         * as band 1, as its partial beats k times as fast, and every band stands still on its place. Down is flat.
         *
         * An experiment of 20 Dec 2026 (Peter: "Die Beats werden schneller, pro Oberton. Das stellen wir nicht da";
         * "Je weiter man die Skala nach rechts beobachtet, desto schneller müssten sich die Balken nach oben oder nach
         * unten bewegen"; "Build it this way as an experiment, nothing fixed yet"). From 6 Oct 2026 the rate was the
         * beat divided by the partial number: the same bars a second in every band, the higher bands travelling
         * slower. On 19 Dec the beat times the partial number, with no scale: one cent flat on A4 passed 6.4 bars a
         * second at C#7 (partial 5), measured from Peter's screen recording of 20:06, and was taken back. At 17:45
         * on 20 Dec a bar a beat in every band: every band then travelled at one speed, and beyond the limit of ten
         * bars a second, which each band met alone, band k travelled 10/k band heights a second, the higher the
         * slower (his recording of 17:58, measured frame by frame: 6.8, 5.0, 3.3, 2.5 and 2.0 band heights a second
         * from A4 to C#7 (partial 5)). Peter, 18:14: "you have already shown the right poportions in speed, they are
         * simply assigned to the wrong partials ... Ze number is pretty irrelevant, make it 8 or 20, it doesn't matter."
         */
        fun rate(k: Int, highest: Int, readHz: Double, placeHz: Double, pace: Double = 1.0): Double =
            -(readHz - placeHz) * k / highest.coerceAtLeast(1) * pace

        /**
         * The rates as they are drawn: where the fastest band would pass more than [MAX_DRAWN_RATE] bars a second,
         * every band is slowed by the one factor that holds it there, so the bands keep their proportions however
         * far off the string is and the higher band is never the slower one (20 Dec 2026). Until then each band met
         * the limit alone. The limit is on the picture only; the readings it comes from are not touched.
         */
        fun limited(rates: Map<Int, Double>): Map<Int, Double> {
            val fastest = rates.values.maxOfOrNull { kotlin.math.abs(it) } ?: return rates
            if (!(fastest > MAX_DRAWN_RATE)) return rates
            val f = MAX_DRAWN_RATE / fastest
            return rates.mapValues { it.value * f }
        }

        /**
         * How tall a bar is, as a share of the band's height: the same in every band on screen, so that a bar is one
         * thing wherever it stands and the bands differ only in how close their bars are (Peter, 20 Dec 2026:
         * "Wouldn't it make sense to keep the size of the bars identical but reduce the distance [the] higher [the]
         * partial is that we are looking at?"). Band k holds k bars, 1/k of its height apart; the bar is [BAR_SHARE]
         * of the spacing in the [highest] band on screen, which is how a band's bars stood to their spacing in every
         * band until that day, so a band alone looks as it did.
         */
        fun barShare(highest: Int): Double = BAR_SHARE / highest.coerceAtLeast(1)

        /** A bar's share of the spacing in the highest band on screen: the bars' share of every band's spacing since 6 Oct 2026. */
        const val BAR_SHARE = 0.46

        /**
         * The fastest a band is drawn, in periods per second: a sixth of a period per frame at sixty frames a second,
         * six frames to the period, where the way it moves can still be seen. A string further off runs at this speed
         * the way it lies, and the band slows only as the string comes within it.
         */
        const val MAX_DRAWN_RATE = 10.0
    }

    private fun wrap(x: Double): Double {
        val m = x % 1.0
        return if (m < 0.0) m + 1.0 else m
    }
}
