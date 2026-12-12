package org.firstinspires.ftc.teamcode.subsystem.shooter

import com.acmerobotics.dashboard.config.Config
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit
import org.firstinspires.ftc.robotcore.external.navigation.YawPitchRollAngles
import org.firstinspires.ftc.teamcode.component.Component.Direction.FORWARD
import org.firstinspires.ftc.teamcode.component.Component.Direction.REVERSE
import org.firstinspires.ftc.teamcode.component.Servo
import org.firstinspires.ftc.teamcode.controller.PvState
import org.firstinspires.ftc.teamcode.controller.State
import org.firstinspires.ftc.teamcode.controller.VaState
import org.firstinspires.ftc.teamcode.geometry.Pose2D
import org.firstinspires.ftc.teamcode.geometry.Range
import org.firstinspires.ftc.teamcode.geometry.Rotation2D
import org.firstinspires.ftc.teamcode.geometry.Vector2D
import org.firstinspires.ftc.teamcode.geometry.Vector3D
import org.firstinspires.ftc.teamcode.geometry.fromAprilTagPoseFtc
import org.firstinspires.ftc.teamcode.geometry.fromSDKPose3D
import org.firstinspires.ftc.teamcode.geometry.valMap
import org.firstinspires.ftc.teamcode.hardware.HardwareMap
import org.firstinspires.ftc.teamcode.subsystem.drivetrain.Drivetrain
import org.firstinspires.ftc.teamcode.subsystem.internal.RealSubsystemIo
import org.firstinspires.ftc.teamcode.util.CacheValue
import org.firstinspires.ftc.teamcode.util.Globals
import org.firstinspires.ftc.teamcode.util.log
import org.firstinspires.ftc.teamcode.geometry.fromSDKPose3D
import org.firstinspires.ftc.vision.apriltag.AprilTagClusterDetection
import org.firstinspires.ftc.vision.apriltag.AprilTagDetection
import org.firstinspires.ftc.vision.apriltag.AprilTagSingleDetection
import kotlin.math.PI

@Config
object FlywheelConfig {
    @JvmField var P = 6.0
    @JvmField var D = 0.0
    @JvmField var Ka = 0.0
    @JvmField var MAX_VEL = 350.0
    @JvmField var IN_PER_S_PER_RAD = -20
}

@Config
object TurretConfig {
    @JvmField var P = 2.0
    @JvmField var D = 0.04
    @JvmField var F = 0.07
    @JvmField var A = 0.02
    @JvmField var V = 0.1
    @JvmField var servo1Offset = 0.0
    @JvmField var servo2Offset = 0.0
}

class RealIo: Io, RealSubsystemIo() {

    val cameraPitch = 37.5
    // camera
    /*
    val turretCamera = HardwareMap.turretCamera(
        Vector2D(1280, 720),
        Vector3D(0, 0, 0),
        YawPitchRollAngles(
            AngleUnit.DEGREES,
            0.0, cameraPitch, 90.0, 0L
        ),
        arrayOf(
            907.1245535, 909.8575333, 635.9724113, 368.9964039
        )

    )

     */
    override var positionEstimate = CacheValue<Pose2D>(Pose2D(), -1e10)

    override fun update(deltaTime: Double) {
        super.update(deltaTime)

        // hood
        hoodServo.position = (
            0.25 + (
                ( hoodTargetAngle - Shooter.hoodMinAngle ).toDouble()
                * (0.51 - 0.25)
                / (Shooter.hoodMaxAngle - Shooter.hoodMinAngle).toDouble()
            )
        )

        // flywheel
        Shooter.log("flywheel speed ticks") value (
            flywheelLeft.encoder!!.velSupplier(0.0)
        )
        if (flywheelUsingFeedback) {
            listOf(flywheelLeft, flywheelRight).forEach {
                val power = (
                    VaState(
                        (
                            flywheelTargetState.velocity.toDouble()
                            - flywheelCurrentState.velocity.toDouble()
                        ) / FlywheelConfig.MAX_VEL,
                        0.0 // TODO: fix
                    ).applyPD(FlywheelConfig.P, FlywheelConfig.D).toDouble()
                    + (
                        Shooter.linearVelToRotationalVel(
                            flywheelTargetState.velocity.toDouble()
                        )
                    )
                    + (flywheelTargetState.acceleration * FlywheelConfig.Ka).toDouble()
                )
                it.compPower(power)
                Shooter.log("flywheel/power") value power
                Shooter.log("flywheel/feedforward") value (
                    Shooter.linearVelToRotationalVel(
                        flywheelTargetState.velocity.toDouble()
                    )
                )
            }
        }

        // turret
        Shooter.log("turret using feedback") value turretUsingFeedback
        if (turretUsingFeedback) {
            setTurretAngle(turretTargetState.position)
        }

        val detections = ArrayList<AprilTagClusterDetection>()

        /*
        Shooter.log("num detections") value (
            turretCamera.detections?.size ?: -1
        )

        turretCamera.detections?.withIndex()?.forEach { (i, tag) ->
            if (tag !is AprilTagClusterDetection) return@forEach
            print("saw tag ${tag.metadata.name}")
            if (tag.robotPose == null) return@forEach
            if (
                (
                    Globals.alliance == Globals.Alliance.RED
                    && tag.metadata.name[0] == 'B'
                )
                || (
                    Globals.alliance == Globals.Alliance.BLUE
                    && tag.metadata.name[0] == 'R'
                )

            ) return@forEach

            detections.add(tag)
            Shooter.log("detections/$i/name") value tag.metadata.name
            Shooter.log("detections/$i/short name") value tag.metadata.shortName
//            Shooter.log("detections/$i/pitch") value tag.ftcPose.pitch
//            Shooter.log("detections/$i/yaw") value tag.ftcPose.yaw
//            Shooter.log("detections/$i/range") value tag.ftcPose.range
//            Shooter.log("detections/$i/roll") value tag.ftcPose.roll
            Shooter.log("detections/$i/pitch") value tag.robotPose.orientation.pitch
            Shooter.log("detections/$i/yaw") value tag.robotPose.orientation.yaw
            Shooter.log("detections/$i/roll") value tag.robotPose.orientation.roll
            Shooter.log("detections/$i/pose") value (
                tag.robotPose?.fromSDKPose3D()?.toString() ?: "null"
            )

        }

        if (detections.isNotEmpty()) {
//            val closest = detections.minBy { it.ftcPose.range }
            val closest = if (Drivetrain.io.position.y > 0) {
                detections.firstOrNull { it.metadata.name.contains("AUDIENCE") }
            } else {
                detections.firstOrNull { it.metadata.name.contains("SCORING") }
            }
            if (closest != null) {
                positionEstimate = CacheValue(
                    closest.robotPose.fromSDKPose3D()
                        - (
                        Vector2D(4.03, 2.25)
                            rotatedBy (
                            turretTargetState.position
                                + Drivetrain.io.position.heading
                            )
                        )
                        - (
                        Shooter.turretOffset.groundPlane
                            rotatedBy Drivetrain.io.position.heading
                        )
                        - turretTargetState.position
                )
                Shooter.log("closest/robotPose") value closest.robotPose.fromSDKPose3D()
                Shooter.log("closest/ftcPose") value closest.ftcPose.fromAprilTagPoseFtc()
                Shooter.log("pitch") value closest.robotPose.orientation.pitch
//                positionEstimate = CacheValue(closest.robotPose.fromSDKPose3D())

                if (closest.robotPose.orientation.pitch < -67 && closest.robotPose.orientation.pitch > -80) {
                    Globals.HiveState.tipping = true
                } else {
                    Globals.HiveState.tipping = false
                }
            }
        }

         */

    }

    // hood
    private val hoodServo = HardwareMap.hood(range = Servo.Range.Default)
    override var hoodTargetAngle = Rotation2D()
        set(value){
            field = (
                if(value > Shooter.hoodMaxAngle) Shooter.hoodMaxAngle
                else if(value < Shooter.hoodMinAngle) Shooter.hoodMinAngle
                else value
            )
        }

    //flywheel
    private val flywheelLeft = HardwareMap.shooterLeft(
        FORWARD,
        lowPassDampening = 0.5
    )
    private val flywheelRight = HardwareMap.shooterRight(
        REVERSE,
        lowPassDampening = 0.5
    )
    init {
        flywheelLeft.encoder = HardwareMap.shooterEncoder(FORWARD, 1.0)
        flywheelLeft.encoder!!.inPerTick = 1.0 / -2320
        /*
        turretCamera.build()
        turretCamera.enable()

         */
    }
    override fun reset() {
        super.reset()
        flywheelLeft.encoder = HardwareMap.shooterEncoder(FORWARD, 1.0)
        flywheelLeft.encoder!!.inPerTick = 1.0 / -2320
        /*
        turretCamera.build()
        turretCamera.enable()
         */
    }

    override var flywheelTargetState: VaState<State.DoubleState>
            = VaState(0.0, 0.0)
    override val flywheelCurrentState: VaState<State.DoubleState>
        get() = VaState(
            Shooter.rotationalVelToLinearVel(flywheelLeft.velocity),
            Shooter.rotationalVelToLinearVel(flywheelLeft.acceleration)
        )
    override val flywheelFractionalSpeed get() = flywheelLeft.velocity


    override fun flywheelSetPower(power: Double) {
        flywheelLeft.compPower(power)
        flywheelRight.compPower(power)
        flywheelUsingFeedback = false
    }

    override var flywheelUsingFeedback = false


    //turret
    private val turretServo1 = HardwareMap.turret1()
    private val turretServo2 = HardwareMap.turret2()
    private var turretCanReachTarget = false
    override var turretTargetState: PvState<Rotation2D> = PvState(Rotation2D(PI), Rotation2D())
        set(value) {
            Shooter.log("actual target theta") value value.position
            var theta = Rotation2D( (
                value.position.normalized().toDouble()
                + 2 * PI
            ) % ( 2 * PI ) )
            if (theta > Shooter.turretUpperBound) {
                theta = Shooter.turretUpperBound
                turretCanReachTarget = false
            }
            else if(theta < Shooter.turretLowerBound) {
                theta = Shooter.turretLowerBound
                turretCanReachTarget = false
            }
            else {
                turretCanReachTarget = true
            }
            field = PvState(theta, value.velocity)
        }
    override var turretUsingFeedback = false
    fun setTurretAngle(angle: Rotation2D){
        val turretLeftServoPos = 0.24
        val turretRightServoPos = 0.76
        val position = valMap(
            (
                angle.normalized().toDouble()
                + 2 * PI
            ) % ( 2 * PI ),
            Range(Shooter.turretLowerBound.toDouble(), Shooter.turretUpperBound.toDouble()),
            Range(turretLeftServoPos, turretRightServoPos)
        ).coerceIn(turretLeftServoPos, turretRightServoPos)

        turretServo1.position = position + TurretConfig.servo1Offset
        turretServo2.position = position + TurretConfig.servo2Offset

        Shooter.log("turret servo angle") value position
        // turretUsingFeedback = false
    }

    override val components = listOf(
        flywheelRight,
        flywheelLeft,
        turretServo1,
        turretServo2,
        hoodServo
    )
}