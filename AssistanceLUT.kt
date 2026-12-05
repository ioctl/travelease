package ch.unifr.fuzzy.travelease

/**
 * presentation layouts matching the specification boundaries.
 */
enum class AssistanceLayout {
    LOW,        // [0.00, 0.35): single hint
    MODERATE,   // [0.35, 0.65]: sequential checklist
    HIGH        // (0.65, 1.00]: interactive walkthrough
}

/**
 * bilinear interpolated look-up table (LUT) for Assistance inference
 * precomputes the non-linear fuzzy function f: U_D x U_T -> U_A.
 */
object  AssistanceLUT {

    const val GRID_SIZE = 11
    private const val STEP = 0.1f

    // 11x11 precomputed float values exported from scikit-fuzzy (Row-Major: D x T)  
    private val LUT_DATA = floatArrayOf(
    0.1705f, 0.1705f, 0.1705f, 0.1900f, 0.1900f, 0.1705f, 0.1900f, 0.1900f, 0.1705f, 0.1705f, 0.1705f, // D = 0.0
    0.1705f, 0.1705f, 0.1705f, 0.1900f, 0.1900f, 0.1705f, 0.1900f, 0.1900f, 0.1705f, 0.1705f, 0.1705f, // D = 0.1
    0.1705f, 0.1705f, 0.1705f, 0.1900f, 0.1900f, 0.1705f, 0.1900f, 0.1900f, 0.1705f, 0.1705f, 0.1705f, // D = 0.2
    0.2711f, 0.2711f, 0.2711f, 0.2711f, 0.2711f, 0.2711f, 0.2711f, 0.2711f, 0.1900f, 0.1900f, 0.1900f, // D = 0.3
    0.4248f, 0.4248f, 0.4248f, 0.4248f, 0.4248f, 0.4248f, 0.4248f, 0.2711f, 0.1900f, 0.1900f, 0.1900f, // D = 0.4
    0.5000f, 0.5000f, 0.5000f, 0.5000f, 0.5000f, 0.5000f, 0.4248f, 0.2711f, 0.1705f, 0.1705f, 0.1705f, // D = 0.5
    0.5752f, 0.5752f, 0.5752f, 0.5752f, 0.5752f, 0.5752f, 0.5000f, 0.3667f, 0.2711f, 0.2711f, 0.2711f, // D = 0.6
    0.7289f, 0.7289f, 0.7289f, 0.7289f, 0.7289f, 0.7289f, 0.6333f, 0.5000f, 0.4248f, 0.4248f, 0.4248f, // D = 0.7
    0.8295f, 0.8295f, 0.8295f, 0.8100f, 0.8100f, 0.8295f, 0.7289f, 0.5752f, 0.5000f, 0.5000f, 0.5000f, // D = 0.8
    0.8295f, 0.8295f, 0.8295f, 0.8100f, 0.8100f, 0.8295f, 0.7289f, 0.5752f, 0.5000f, 0.5000f, 0.5000f, // D = 0.9
    0.8295f, 0.8295f, 0.8295f, 0.8100f, 0.8100f, 0.8295f, 0.7289f, 0.5752f, 0.5000f, 0.5000f, 0.5000f, // D = 1.0
)

    /**
     * computes continuous inputs D and T in [0.0, 1.0] using 2D bilinear interpolation
     */
    fun evaluate(difficulty: Float, timePressure: Float): Float {
        val dClamped = difficulty.coerceIn(0.0f, 1.0f)
        val tClamped = timePressure.coerceIn(0.0f, 1.0f)

        // grid coordinates
        val gx = dClamped / STEP
        val gy = tClamped / STEP

        val i0 = gx.toInt().coerceAtMost(GRID_SIZE - 2)
        val j0 = gy.toInt().coerceAtMost(GRID_SIZE - 2)
        val i1 = i0 + 1
        val j1 = j0 + 1

        val dx = gx - i0
        val dy = gy - j0

        // fetch 4 bounding grid points
        val q00 = LUT_DATA[i0 * GRID_SIZE + j0]
        val q01 = LUT_DATA[i0 * GRID_SIZE + j1]
        val q10 = LUT_DATA[i1 * GRID_SIZE + j0]
        val q11 = LUT_DATA[i1 * GRID_SIZE + j1]

        // bilinear interpolation
        val top = q00 * (1.0f - dy) + q01 * dy
        val bottom = q10 * (1.0f - dy) + q11 * dy

        return top * (1.0f - dx) + bottom * dx
    }

    /**
     *  query method for sliders [0, 10]
     */
    fun queryFromIntegerScale(difficulty: Int, timePressure: Int): AssistanceLayout {
        val dNorm = difficulty.coerceIn(0, 10) / 10.0f
        val tNorm = timePressure.coerceIn(0, 10) / 10.0f
        val assistance = evaluate(dNorm, tNorm)
        return resolveLayout(assistance)
    }

    /**
     * mapping assistance to assistaneLayout
     */
    fun resolveLayout(assistance: Float): AssistanceLayout = when {
        assistance < 0.35f -> AssistanceLayout.LOW
        assistance <= 0.65f -> AssistanceLayout.MODERATE
        else -> AssistanceLayout.HIGH
    }
}
