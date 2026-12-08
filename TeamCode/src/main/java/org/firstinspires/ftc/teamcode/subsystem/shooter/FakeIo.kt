package org.firstinspires.ftc.teamcode.subsystem.shooter

import org.firstinspires.ftc.teamcode.component.Component
import org.firstinspires.ftc.teamcode.controller.PvState
import org.firstinspires.ftc.teamcode.controller.State
import org.firstinspires.ftc.teamcode.controller.VaState
import org.firstinspires.ftc.teamcode.geometry.Pose2D
import org.firstinspires.ftc.teamcode.geometry.Rotation2D
import org.firstinspires.ftc.teamcode.geometry.Vector2D
import org.firstinspires.ftc.teamcode.geometry.Vector3D
import org.firstinspires.ftc.teamcode.sim.SimulatedPollen
import org.firstinspires.ftc.teamcode.subsystem.drivetrain.Drivetrain
import org.firstinspires.ftc.teamcode.subsystem.transfer.Transfer
import org.firstinspires.ftc.teamcode.util.CacheValue
import org.firstinspires.ftc.teamcode.util.Globals
import org.firstinspires.ftc.teamcode.util.log
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
typealias TransferFakeIo = org.firstinspires.ftc.teamcode.subsystem.transfer.FakeIo

object FakeFlywheelConfig {
    val P = 10.0
    val D = 0.0
    val Ka = 0.75
}
class FakeIo: Io {
    val SHOT_COOLDOWN = 0.2
    override var hoodTargetAngle = Rotation2D()
        set(value){
            field = (
                if(value > Shooter.hoodMaxAngle) Shooter.hoodMaxAngle
                else if(value < Shooter.hoodMinAngle) Shooter.hoodMinAngle
                else value
            )
        }
    override var flywheelTargetState = VaState(0.0, 0.0)
    override var positionEstimate = CacheValue<Pose2D>(Pose2D(), -1e10)

    var flywheelMotorSim = FlywheelMotorSim()

    private var lastShotTakenTime = -1e10
    private var _acceleration = 0.0
    private var _last_vel = 0.0


    override val flywheelCurrentState: VaState<State.DoubleState>
        get() = VaState(

            Shooter.rotationalVelToLinearVel(flywheelFractionalSpeed),
            _acceleration
        )
    override val flywheelFractionalSpeed
        get() = (
            flywheelMotorSim.groundTruthVelocityTicksPerSec
            / 2800.0 * flywheelMotorSim.transmissionEfficiency
        )

    override fun flywheelSetPower(power: Double) {
        flywheelMotorSim.power = power
    }

    override var flywheelUsingFeedback = false
    override var turretTargetState = PvState<Rotation2D>(
        Rotation2D(),
        Rotation2D()
    )
    override var turretUsingFeedback = false
    override fun update(deltaTime: Double) {
        Shooter.log("flywheel/last fractional speed") value _last_vel
        _last_vel = flywheelFractionalSpeed
        Shooter.log("flywheel/fractional speed") value _last_vel


        if(flywheelUsingFeedback){
            var power = (
                (
                    flywheelTargetState.velocity.toDouble()
                    - flywheelCurrentState.velocity.toDouble()
                ) / FlywheelConfig.MAX_VEL * FakeFlywheelConfig.P
                + (
                    Shooter.linearVelToRotationalVel(
                        flywheelTargetState.velocity.toDouble()
                    )
                )
                + (
                    flywheelTargetState.acceleration
                    / FlywheelConfig.MAX_VEL
                    * FakeFlywheelConfig.Ka
                ).toDouble()
            )
            if(
                abs(
                    flywheelTargetState.velocity.toDouble()
                    - flywheelCurrentState.velocity.toDouble()
                ) < 0.05 * FlywheelConfig.MAX_VEL
            ) {

                power += (
                    flywheelTargetState.acceleration.toDouble()
                    - flywheelCurrentState.acceleration.toDouble()
                ) / FlywheelConfig.MAX_VEL * FakeFlywheelConfig.D

            }
            flywheelMotorSim.power = power

            Shooter.log("flywheel/power") value power
            Shooter.log("flywheel/power saturated") value ( abs(power) > 1 )
            Shooter.log("flywheel/d pow") value (
                flywheelTargetState.acceleration.toDouble()
                - flywheelCurrentState.acceleration.toDouble()
            ) / FlywheelConfig.MAX_VEL * FakeFlywheelConfig.D
        }

        if(
            Globals.currentTime - lastShotTakenTime > SHOT_COOLDOWN
            && (
                Transfer.io is TransferFakeIo
                && Transfer.io._power > 0
                && Transfer.io._blockerPos == Component.Opening.OPEN
            )
        ){
            lastShotTakenTime = Globals.currentTime

            val vel = Vector3D.fromSpherical(
                flywheelCurrentState.velocity,
                turretTargetState.position + Drivetrain.io.position.heading,
                hoodTargetAngle
            ) + Drivetrain.io.velocity.vector.threeD
            val pos = (
                Drivetrain.io.position.vector
                + (
                    (
                        (
                            Vector2D(
                                Shooter.flywheelRadius * sin(
                                    hoodTargetAngle.toDouble()
                                    - Shooter.flywheelEntrancePhi
                                ),
                                0
                            ) rotatedBy turretTargetState.position
                        )
                        + Shooter.turretOffset.groundPlane
                    )
                    rotatedBy Drivetrain.io.position.heading
                )
            )

            SimulatedPollen.newRecordedArtifact(
                Vector3D(
                    pos.x,
                    pos.y,
                    Shooter.turretOffset.z
                    + Shooter.flywheelRadius * (
                        cos(hoodTargetAngle.toDouble())
                        - cos(Shooter.flywheelEntrancePhi)
                    )
                ),
                vel
            )
        }
        flywheelMotorSim.update(deltaTime)

        _acceleration = (
            flywheelFractionalSpeed - _last_vel
        ) / deltaTime * FlywheelConfig.MAX_VEL

    }

    override fun reset() { }
}