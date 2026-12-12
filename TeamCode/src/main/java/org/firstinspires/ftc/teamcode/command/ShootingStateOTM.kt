package org.firstinspires.ftc.teamcode.command

import com.acmerobotics.dashboard.config.Config
import org.firstinspires.ftc.teamcode.command.internal.Command
import org.firstinspires.ftc.teamcode.controller.PvState
import org.firstinspires.ftc.teamcode.controller.VaState
import org.firstinspires.ftc.teamcode.geometry.Pose2D
import org.firstinspires.ftc.teamcode.geometry.Rotation2D
import org.firstinspires.ftc.teamcode.geometry.Vector2D
import org.firstinspires.ftc.teamcode.geometry.Vector3D
import org.firstinspires.ftc.teamcode.subsystem.drivetrain.Drivetrain
import org.firstinspires.ftc.teamcode.subsystem.internal.Subsystem
import org.firstinspires.ftc.teamcode.subsystem.shooter.Shooter
import org.firstinspires.ftc.teamcode.util.CacheValue
import org.firstinspires.ftc.teamcode.util.Globals
import org.firstinspires.ftc.teamcode.util.degrees
import org.firstinspires.ftc.teamcode.util.log
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

@Config object ShootingConf {
    @JvmField var targetDepth = 0.0
    @JvmField var targetHeight = 9.0
    @JvmField var targetSlope = 0.5
}

class ShootingStateOTM(
    var fromPos: () -> Pose2D = { Drivetrain.io.position },
    var botVel: () -> Pose2D = { Drivetrain.io.velocity },
    var futureDT: Double = 0.1,
    // var futurePos: () -> Pose2D = { Drivetrain.futurePos(futureDT) },
) : Command() {

    override val requirements = mutableSetOf<Subsystem<*, *>>(Shooter)

    var shotTime = CacheValue(0.0, -1e10)

    override var priority = -1.0


    override fun initialize() {
        /** Using feedback sets the PID controller active. */
        Shooter.io.flywheelUsingFeedback = true
        Shooter.io.turretUsingFeedback = true
    }

    override fun execute() {
        var reps = 1
        var time = 0.0

        if (shotTime.age() > 0.5) {
            reps *= 10
            time = 0.0
        } else {
            time = shotTime.value
        }

        repeat(reps) {
            time = getShotTime(
                Drivetrain.io.position.vector,
                Drivetrain.io.velocity.vector,
                ShootingConf.targetSlope,
                time
            )!!
        }
        shotTime = CacheValue(time)

        val solution = solveShot(
            Drivetrain.io.position.vector,
            Drivetrain.io.velocity.vector,
            ShootingConf.targetSlope,
            time
        )!!
        val solutionDerivative = solveShotRates(
            Drivetrain.io.position.vector,
            Drivetrain.io.velocity.vector,
            Drivetrain.io.acceleration.vector,
            ShootingConf.targetSlope,
            solution,
        )
        Shooter.io.flywheelTargetState = VaState(
            solution.speed, solutionDerivative.speed
        )
        Shooter.io.hoodTargetAngle = Rotation2D(solution.phi)
        Shooter.io.turretTargetState = PvState(
            (
                Rotation2D(solution.theta)
                - Drivetrain.io.position.heading
            ).normalized(),
            Rotation2D(solutionDerivative.theta)
        )


        log("target theta") value solution.theta
        log("targetVelocity") value solution.speed
        log("launchAngle") value solution.phi
        log("turret 2d pos") value (
            Drivetrain.io.position
            + Shooter.io.turretTargetState.position
        )

    }

    override fun end(interrupted: Boolean) {
        /**
         * Command flywheels to stop using feedback control.
         * Set flywheel power to 0 and hood angle to 0.
         */
        Shooter.io.flywheelUsingFeedback = false
        Shooter.io.turretUsingFeedback = false

        Shooter.io.flywheelSetPower(0.0)
    }

    override var name = { "ShootingState" }

    /**
     * @param angle CCW around Z axis. I.e +30deg means that audience side is
     * DOWN and -30deg means that audience side is UP.
     */
    fun getGoalPos(
        alliance: Globals.Alliance,
        angle: Rotation2D,
        side: Globals.Side,
        robotPos: Vector2D
    ): Vector3D {
        val sideMul = if (side == Globals.Side.FAR_SIDE) 1 else -1
        val pivot = Vector3D(
            12.758 * if (alliance == Globals.Alliance.BLUE) 1 else -1,
            0,
            43.95
        )
        val pivotArm = Vector2D(21.45 * sideMul, -1.71) rotatedBy angle

        val fractionalDist = abs(
            robotPos.y
            - abs(pivotArm.x)

        ) / ( 72 - Drivetrain.depth / 2 - abs(pivotArm.x) )

        val faceVector = Vector2D(
            -ShootingConf.targetDepth * sideMul,
            ShootingConf.targetHeight
        ) rotatedBy ( angle * fractionalDist )

        // cell target is in the yz plane
        val cellTarget = pivotArm + faceVector
        val cellTarget3D = Vector3D(0, cellTarget.x, cellTarget.y)

        log("target pos") value pivot + cellTarget3D
        return pivot + cellTarget3D

    }

    data class ShotSolution(
        val time: Double,    // t, seconds
        val speed: Double,   // v, ball launch speed (m/s, or in/s if you switch units)
        val phi: Double,     // radians, measured from VERTICAL
        val theta: Double    // radians, field-frame heading from shooter to goal
    )

    fun solveShot(
        pos: Vector2D,
        vel: Vector2D,
        targetSlope: Double,
        shotTime: Double
    ): ShotSolution {
        val hiveAngle = (
            if (pos.y < 0) Rotation2D(degrees(-30))
            else Rotation2D(degrees(30))
        )
        val r = - (2.8 / 2 + Shooter.flywheelRadius / 2)

        val goal = getGoalPos(
            Globals.alliance,
            hiveAngle,
            if (pos.y < 0) Globals.Side.AUDIENCE_SIDE
            else Globals.Side.FAR_SIDE,
            Drivetrain.io.position.vector
        ) //- (vel * shotTime).threeD

        val dist = goal.groundPlane - pos
        val K = dist.mag + r * sin(Shooter.flywheelEntrancePhi)

        val deltaZ = goal.z - Shooter.turretOffset.z

        val lambda = hypot(K, 2 * deltaZ + targetSlope * K) / hypot(K, deltaZ)

        // ell = v * t, the gravity-free path length to the aim point
        val R = hypot(K, deltaZ)
        val ell = lambda * R

        val b = K / (ell + r)                 // sin(phi)
        if (abs(b) >= 1.0) { // cannot happen for lambda > 1
            println("ShootingStateOTM: cannot create shot for given parameters")
            return ShotSolution(0.0,0.0,0.0,0.0)

        }
        val a = sqrt(1.0 - b * b)             // cos(phi), upward-launch branch

        val tSquared = (ell * a + r * b - deltaZ) / (386.09 / 2)
        if (tSquared <= 0.0) {      // cannot happen for lambda > 1
            println("ShootingStateOTM: cannot create shot for given parameters")
            return ShotSolution(0.0, 0.0, 0.0, 0.0)
        }

        val t = sqrt(tSquared)
        val v = ell / t                               // v = ell / t
        val phi = atan2(b, a)                         // phi = atan2(sin, cos)
        val theta = atan2(dist.y, dist.x)             // direction of D

        return ShotSolution(t, v, phi, theta)
    }

    fun solveShotRates(
        pos: Vector2D,
        vel: Vector2D,
        acc: Vector2D,            // field-frame acceleration of the shooter pivot (in/s²)
        targetSlope: Double,
        sol: ShotSolution         // converged result of solveShot
    ): ShotSolution {             // reused as (tDot, vDot, phiDot, thetaDot)
        val g = 386.09
        val m = targetSlope
        val t = sol.time
        val v = sol.speed

        // same geometry as solveShot, with the converged t as the lead time
        val hiveAngle = (
            if (pos.y < 0) Rotation2D(degrees(-30))
            else Rotation2D(degrees(30))
        )
        val r = - ( 2.8 / 2 + Shooter.flywheelRadius / 2 )
        val goal = getGoalPos(
            Globals.alliance,
            hiveAngle,
            if (pos.y < 0) Globals.Side.AUDIENCE_SIDE
            else Globals.Side.FAR_SIDE,
            Drivetrain.io.position.vector
        ) - (vel * t).threeD

        val dist = goal.groundPlane - pos
        val mag = dist.mag
        val K = mag + r * sin(Shooter.flywheelEntrancePhi)
        val deltaZ = goal.z - Shooter.turretOffset.z
        val ell = hypot(K, 2 * deltaZ + m * K)
        val b = sin(sol.phi)
        val a = cos(sol.phi)

        // d/dK of everything
        val ellK = (K + m * (2 * deltaZ + m * K)) / ell
        val bK   = (1.0 - b * ellK) / (ell + r)
        val aK   = -b * bK / a
        val tK   = (ellK * a + ell * aK + r * bK) / (g * t)
        val vK   = (ellK - v * tK) / t
        val phiK = bK / a

        // Kdot, including the dependence of the lead point on t itself
        val ux = dist.x / mag
        val uy = dist.y / mag
        val uVel = ux * vel.x + uy * vel.y
        val uAcc = ux * acc.x + uy * acc.y
        val kDot = ( -t * uAcc - uVel) / (1.0 + tK * uVel)

        val tDot = tK * kDot
        val ddx = - acc.x * t - vel.x * tDot - vel.x
        val ddy = - acc.y * t - vel.y * tDot - vel.y
        val thetaDot = (dist.x * ddy - dist.y * ddx) / (mag * mag)

        return ShotSolution(tDot, vK * kDot, phiK * kDot, thetaDot)
    }

    fun getShotTime(
        pos: Vector2D,
        vel: Vector2D,
        targetSlope: Double,
        shotTime: Double
    ): Double = solveShot(pos, vel, targetSlope, shotTime).time
}