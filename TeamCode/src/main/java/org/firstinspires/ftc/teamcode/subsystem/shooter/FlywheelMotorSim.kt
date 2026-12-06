package org.firstinspires.ftc.teamcode.subsystem.shooter

import com.qualcomm.robotcore.hardware.DcMotor.ZeroPowerBehavior
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign

class FlywheelMotorSim(
    // ---- Mechanical ----
    val flywheelInertia: Double = 1.651e-4,      // kg*m^2, flywheel + hub +
    // anything on the output side
    val rotorInertia: Double = 5.0e-6,         // kg*m^2, armature (motor side)
    val gearRatio: Double = 1.0,               // motor revs per flywheel rev (1.0 = direct / 1:1)
    val transmissionEfficiency: Double = 0.95, // belt/coupling/bearings; 1.0 for pure direct drive
    val coulombFriction: Double = 0.0020,      // N*m, motor side, opposes motion (brushes, bearings)
    val viscousFriction: Double = 3.0e-6,      // N*m per rad/s, motor side
    val dragCoefficient: Double = 2.0e-9,      // N*m per (rad/s)^2, flywheel windage

    // ---- Electrical ----
    val motorConstant: Double = 0.0177,        // Ke = Kt [V*s/rad = N*m/A] at ambient temperature
    val windingResistance: Double = 1.15,      // ohm at ambient temperature
    val wiringResistance: Double = 0.08,       // ohm, connectors + wire + controller, in series
    val brushDrop: Double = 0.6,               // V, opposes current regardless of direction
    val batteryResistance: Double = 0.03,      // ohm internal
    var batteryOpenCircuitVoltage: Double = 12.8,
    var otherCurrentDraw: Double = 0.4,        // A drawn by hub, servos, other motors

    // ---- Thermal (single lumped node) ----
    val ambientTemp: Double = 25.0,            // C
    val copperTempCoeff: Double = 0.00393,     // 1/C, winding resistance
    val magnetTempCoeff: Double = 0.001,       // 1/C, loss of Ke/Kt as magnets heat
    val thermalCapacitance: Double = 40.0,     // J/K
    val thermalResistance: Double = 3.0,       // K/W to ambient

    // ---- Ball interaction ----
    val flywheelRadius: Double = 0.048,        // m
    val ballMass: Double = 0.075,              // kg
    val ballSpinFactor: Double = 0.4,          // extra effective mass fraction from ball spin-up
    val ballTransferRatio: Double = 0.35,      // ball exit speed / flywheel surface speed (<= 0.5 for one wheel + hood)

    // ---- Sensing ----
    val ticksPerRev: Double = 28.0,            // encoder ticks per motor revolution
    val sensorLatency: Double = 0.001,         // s, how stale the hub reading is
    val velocitySamplePeriod: Double = 0.005,  // s, how often a raw velocity sample is taken
    val velocityWindow: Double = 0.020,        // s, rolling-average window over those samples
) {
    // ---- State ----
    var position = 0.0   // rad (flywheel)
    var velocity = 0.0   // rad/s (flywheel)

    // ---- Inputs ----
    var power = 0.0
    var zeroPowerBehavior = ZeroPowerBehavior.BRAKE

    // ---- Read-only telemetry ----
    var current = 0.0;     private set   // A, motor current (signed)
    var busVoltage = 0.0;  private set   // V, battery terminal voltage under load
    var temperature = ambientTemp; private set // C

    // ---- What your code would actually see ----
    var encoderTicks = 0L; private set                    // quantized, delayed
    var measuredVelocityTicksPerSec = 0.0; private set    // quantized, delayed, rolling average
    /** Measured flywheel velocity in rad/s (derived from the quantized tick estimate). */
    val measuredVelocity: Double
        get() = measuredVelocityTicksPerSec / ticksPerRev * TWO_PI / gearRatio

    /** True velocity expressed in encoder ticks/s, same units as [measuredVelocityTicksPerSec]. */
    val groundTruthVelocityTicksPerSec: Double
        get() = velocity * gearRatio / TWO_PI * ticksPerRev

    val totalInertia: Double
        get() = flywheelInertia + rotorInertia * gearRatio * gearRatio

    private class Sample(val t: Double, val pos: Double)
    private val history = ArrayDeque<Sample>()
    private var time = 0.0

    // Rolling-average velocity estimator state
    private val velocitySamples = ArrayDeque<Double>() // raw ticks/s samples, newest last
    private var nextSampleTime = velocitySamplePeriod
    private var lastSampleTicks = 0L

    init {
        busVoltage = batteryOpenCircuitVoltage
        history.addLast(Sample(0.0, position))
        lastSampleTicks = ticksAt(0.0)
    }

    /** Advance the simulation by [dt] seconds. Internally substeps so large loop times stay stable. */
    fun update(dt: Double) {
        if (dt <= 0.0) return
        val n = ceil(dt / MAX_SUBSTEP).toInt().coerceAtLeast(1)
        val h = dt / n
        repeat(n) { step(h) }
        refreshSensors()
    }

    /**
     * Fire one ball through the flywheel as an instantaneous momentum exchange.
     * Angular impulse on the wheel = r * (effective ball momentum), with ball speed = rho * r * w_after.
     * Returns the ball exit speed in m/s. The motor then has to recover on its own via update().
     */
    fun shootBall(): Double {
        val j = totalInertia
        val effMass = ballMass * (1.0 + ballSpinFactor)
        velocity *= j / (j + effMass * ballTransferRatio * flywheelRadius * flywheelRadius)
        return ballTransferRatio * flywheelRadius * abs(velocity)
    }

    private fun step(h: Double) {
        val d = power.coerceIn(-1.0, 1.0)
        val dT = temperature - ambientTemp
        val rWinding = windingResistance * (1.0 + copperTempCoeff * dT)
        val k = motorConstant * (1.0 - magnetTempCoeff * dT)
        val wm = velocity * gearRatio

        // --- Electrical: closed-form motor current including battery sag and brush drop ---
        // Vbus = Voc - Rb*(d*i + Iother),  i = (d*Vbus - k*wm - Vb*sign(i)) / Rt
        //   =>  i = (d*(Voc - Rb*Iother) - k*wm - Vb*sign(i)) / (Rt + Rb*d^2)
        // d = 0 in BRAKE mode falls out naturally as the shorted-winding case (i = -k*wm / Rt).
        val i = if (d == 0.0 && zeroPowerBehavior == ZeroPowerBehavior.FLOAT) {
            0.0
        } else {
            val emf = d * (batteryOpenCircuitVoltage - batteryResistance * otherCurrentDraw) - k * wm
            if (abs(emf) <= brushDrop) 0.0
            else (emf - brushDrop * sign(emf)) /
                    (rWinding + wiringResistance + batteryResistance * d * d)
        }
        current = i
        busVoltage = batteryOpenCircuitVoltage - batteryResistance * (d * i + otherCurrentDraw)

        // --- Mechanical (reflected to the flywheel) ---
        val tauE = k * i
        // Efficiency loses torque when motoring and costs extra torque when back-driving.
        val eta = if (tauE * wm >= 0.0) transmissionEfficiency else 1.0 / transmissionEfficiency
        val drive = gearRatio * eta * tauE -
                viscousFriction * gearRatio * gearRatio * velocity -
                dragCoefficient * velocity * abs(velocity)
        val j = totalInertia
        val vFree = velocity + h * drive / j

        // Coulomb friction as a velocity decrement with proper stick/slip (no chatter at zero).
        val dv = h * gearRatio * coulombFriction / j
        val vOld = velocity
        val vNew = if (vOld == 0.0) {
            if (abs(vFree) <= dv) 0.0 else vFree - sign(vFree) * dv
        } else {
            val s = sign(vOld)
            val v1 = vFree - s * dv
            if (v1 * s <= 0.0) 0.0 else v1 // crossed zero -> stick for this step
        }
        velocity = vNew
        position += 0.5 * (vOld + vNew) * h

        // --- Thermal: winding I^2R + brush drop + friction heat, cooling to ambient ---
        val frictionPower = coulombFriction * abs(wm) + viscousFriction * wm * wm
        val heat = i * i * rWinding + brushDrop * abs(i) + frictionPower
        temperature += h * (heat - (temperature - ambientTemp) / thermalResistance) / thermalCapacitance

        time += h
        history.addLast(Sample(time, position))
    }

    private fun refreshSensors() {
        val maxSamples = (velocityWindow / velocitySamplePeriod).roundToInt().coerceAtLeast(1)

        // Take every raw velocity sample that fell due during this update, on a fixed clock,
        // each from quantized, latency-delayed ticks. Then average the newest maxSamples.
        while (nextSampleTime <= time) {
            val ticks = ticksAt(nextSampleTime - sensorLatency)
            velocitySamples.addLast((ticks - lastSampleTicks) / velocitySamplePeriod)
            lastSampleTicks = ticks
            while (velocitySamples.size > maxSamples) velocitySamples.removeFirst()
            nextSampleTime += velocitySamplePeriod
        }

        encoderTicks = ticksAt(time - sensorLatency)
        measuredVelocityTicksPerSec =
            if (velocitySamples.isEmpty()) 0.0 else velocitySamples.sum() / velocitySamples.size

        // Drop history older than anything the sampler or the position read can still ask for.
        val keepFrom = nextSampleTime - 2.0 * velocitySamplePeriod - sensorLatency
        while (history.size > 2 && history[1].t < keepFrom) history.removeFirst()
    }

    private fun ticksAt(t: Double): Long =
        floor(positionAt(t) * gearRatio / TWO_PI * ticksPerRev).toLong()

    private fun positionAt(t: Double): Double {
        val first = history.first()
        if (t <= first.t) return first.pos
        for (idx in history.size - 1 downTo 1) {
            val a = history[idx - 1]
            if (t >= a.t) {
                val b = history[idx]
                val f = min(1.0, (t - a.t) / (b.t - a.t))
                return a.pos + f * (b.pos - a.pos)
            }
        }
        return history.last().pos
    }

    private companion object {
        const val TWO_PI = 2.0 * Math.PI
        const val MAX_SUBSTEP = 0.0005 // s
    }
}