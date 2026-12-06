package org.firstinspires.ftc.teamcode.command

import org.firstinspires.ftc.teamcode.gvf.Path
import org.firstinspires.ftc.teamcode.command.internal.Command
import org.firstinspires.ftc.teamcode.controller.RamseteFollower
import org.firstinspires.ftc.teamcode.geometry.ChassisSpeeds
import org.firstinspires.ftc.teamcode.geometry.Pose2D
import org.firstinspires.ftc.teamcode.subsystem.internal.Subsystem
import org.firstinspires.ftc.teamcode.gvf.RamseteConstants
import org.firstinspires.ftc.teamcode.subsystem.drivetrain.Drivetrain
import org.firstinspires.ftc.teamcode.util.log
import kotlin.collections.flatten
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sign

class RamseteCommand(
    val path: Path,
    val constants: RamseteConstants = RamseteConstants,
    val posConstraint: Double = 8.0,
    val velConstraint: Double = 1.0,
): Command() {
    init { println(path) }

    override val requirements = mutableSetOf<Subsystem<*,*>>(Drivetrain)

    val follower = RamseteFollower(constants)

    override fun initialize() {
        path.reset()
        path.initMP(
            constants.MAX_VELO,
            constants.A_MAX,
            constants.D_MAX,
        )
    }

    override fun execute() {
        Drivetrain.io.drivePowers(
            follower.targetVel(
                path,
                Drivetrain.io.position,
                Drivetrain.io.velocity,
                Drivetrain.io.acceleration
            )
        )
        log("path") value (
            Array(path.numSegments) { it }.map { i ->
                Array(11) {
                    (
                        path[i].point(it / 10.0)
                        + path[i].targetHeading(it / 10.0)
                    )
                }.toList()
            }.flatten<Pose2D>().toTypedArray()
        )
        Array(path.numSegments) { it }.map { i ->
            log("path/segment $i") value (
                Array(11) {
                    (
                        path[i].point(it / 10.0)
                        + path[i].targetHeading(it / 10.0)
                    )
                }.toList()
            ).toTypedArray()
        }
    }

    override fun isFinished() = pathFinished(path.numSegments - 1)

    override fun end(interrupted: Boolean) =
        Drivetrain.io.drivePowers()

    fun pathFinished(num: Int) = (
        path.index >= num
        && (Drivetrain.io.position.vector - path[num].end).mag < posConstraint
        && (
           Drivetrain.io.position.heading - path[num].targetHeading(1.0)
       ).absoluteMag() < 0.4
        && (
            abs(
                Drivetrain.io.velocity.vector.mag
                - path[num].v_f * Drivetrain.maxVel
            ) < velConstraint
            || path[num].v_f > 0.2
        )
    )


    fun withConstraints(
        posConstraint: Double = 8.0,
        velConstraint: Double = 1.0,
    ) = RamseteCommand(
        path, constants, posConstraint, velConstraint
    )


    override var name = { "RamseteCommand" }
    override var description = { path.toString() }
}
