package org.firstinspires.ftc.teamcode.command

import org.firstinspires.ftc.teamcode.gvf.Path
import org.firstinspires.ftc.teamcode.command.internal.Command
import org.firstinspires.ftc.teamcode.geometry.ChassisSpeeds
import org.firstinspires.ftc.teamcode.subsystem.internal.Subsystem
import org.firstinspires.ftc.teamcode.geometry.Pose2D
import org.firstinspires.ftc.teamcode.geometry.Rotation2D
import org.firstinspires.ftc.teamcode.subsystem.drivetrain.Drivetrain
import org.firstinspires.ftc.teamcode.util.log
import kotlin.math.PI

class GvfCommand(
    val path: Path,
    val posConstraint: Double = 4.0,
    val velConstraint: Double = 2.0,
    val headConstraint: Double = 0.3
): Command() {
    init { println(path) }

    override val requirements = mutableSetOf<Subsystem<*,*>>(Drivetrain)

    var power = Pose2D()
        private set

    override fun initialize() {
        path.reset()
        power = Pose2D()

    }
    override fun execute() {
        val powers = path.gvfPowers(
            Drivetrain.io.position,
            Drivetrain.io.velocity
        )
        log("powers") value powers.toTypedArray()
        var chasissSpeeds = ChassisSpeeds()
        for(power in powers){
            val robotCentricDriveVel = (
                power.vector rotatedBy (
                    - Drivetrain.io.position.heading
                    + Rotation2D(PI/2)
                )
            )
            chasissSpeeds += ChassisSpeeds(
                vx = robotCentricDriveVel.x,
                vy = robotCentricDriveVel.y,
                vTheta = power.heading.toDouble()
            )
        }
        Drivetrain.io.drivePowers(chasissSpeeds)
        path.log()

    }
    override fun isFinished() = (
        path.index >= path.numSegments - 1
        && (Drivetrain.io.position.vector - path[-1].end).mag < posConstraint
        /*&& abs(
                Drivetrain.io.position.heading.toDouble()
                - path[-1].targetHeading(1.0).toDouble(),
        ) < headConstraint*/
        && Drivetrain.io.velocity.mag < velConstraint
    )

    override fun end(interrupted: Boolean) =
        Drivetrain.io.drivePowers()

    fun withConstraints(
        posConstraint: Double = 4.0,
        velConstraint: Double = 2.0,
        headConstraint: Double = 0.3
    ) = GvfCommand(
        path, posConstraint, velConstraint, headConstraint
    )


    override var name = { "GvfCommand" }
    override var description = { path.toString() }
}
