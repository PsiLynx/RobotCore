package org.firstinspires.ftc.teamcode.controller

import kotlin.math.abs
import kotlin.math.exp

/**
 * 2-state [position, velocity] Kalman filter with dynamics
 *     vel' = -a*vel + b*u + c
 * Set a = b = c = 0 for a plain constant-velocity tracker.
 *
 * @param a  velocity decay rate (1/s)
 * @param b  input gain (vel units per second per input unit)
 * @param c  constant velocity-rate offset
 * @param qAccel process noise: white-acceleration spectral density
 *               ((vel units/s)^2 per second). Main tuning knob.
 */
class PosVelKalman(
    var a: Double = 0.0,
    var b: Double = 0.0,
    var c: Double = 0.0,
    var qAccel: Double = 1.0,
    initialPosVar: Double = 1.0,
    initialVelVar: Double = 1.0,
) {
    var pos = 0.0; private set
    var vel = 0.0; private set

    // symmetric covariance [[p00, p01], [p01, p11]]
    var p00 = initialPosVar; private set
    var p01 = 0.0; private set
    var p11 = initialVelVar; private set

    /** Normalized innovation squared from the last update (should average ~1 when tuned). */
    var lastNis = 0.0; private set

    fun reset(pos: Double, vel: Double = 0.0, posVar: Double = 1.0, velVar: Double = 1.0) {
        this.pos = pos; this.vel = vel
        p00 = posVar; p01 = 0.0; p11 = velVar
    }

    /** Propagate the state forward dt seconds with input u held constant. */
    fun predict(dt: Double, u: Double = 0.0) {
        if (dt <= 0.0) return

        val f: Double       // velocity retention over dt
        val g: Double       // position gain from velocity: (1 - f) / a
        val h: Double       // position gain from forcing: (dt - g) / a
        if (abs(a * dt) < 1e-9) {
            f = 1.0; g = dt; h = 0.5 * dt * dt
        } else {
            f = exp(-a * dt)
            g = (1.0 - f) / a
            h = (dt - g) / a
        }

        // exact discretization, input held constant over dt (zero-order hold)
        val forcing = b * u + c
        pos += g * vel + h * forcing
        vel = f * vel + g * forcing

        // P = F P Fᵀ + Q, with F = [[1, g], [0, f]]
        val t01 = p01 + g * p11
        val n00 = p00 + g * p01 + g * t01
        val n01 = t01 * f
        val n11 = f * f * p11

        // white-acceleration process noise (standard constant-velocity form)
        val dt2 = dt * dt
        p00 = n00 + qAccel * dt2 * dt / 3.0
        p01 = n01 + qAccel * dt2 / 2.0
        p11 = n11 + qAccel * dt
    }

    /**
     * Generic scalar measurement: z = h0*pos + h1*vel + noise(variance r).
     * Returns the innovation.
     */
    fun update(z: Double, h0: Double, h1: Double, r: Double): Double {
        val y = z - (h0 * pos + h1 * vel)

        val ph0 = p00 * h0 + p01 * h1       // (P Hᵀ)
        val ph1 = p01 * h0 + p11 * h1
        val s = h0 * ph0 + h1 * ph1 + r     // innovation variance (scalar)
        if (s <= 0.0) return y

        val k0 = ph0 / s
        val k1 = ph1 / s

        pos += k0 * y
        vel += k1 * y

        // P = P - K (H P)
        p00 -= k0 * ph0
        p01 -= k0 * ph1
        p11 -= k1 * ph1

        // keep it sane against round-off
        if (p00 < 1e-12) p00 = 1e-12
        if (p11 < 1e-12) p11 = 1e-12

        lastNis = y * y / s
        return y
    }

    fun updatePosition(z: Double, r: Double) = update(z, 1.0, 0.0, r)
    fun updateVelocity(z: Double, r: Double) = update(z, 0.0, 1.0, r)
}