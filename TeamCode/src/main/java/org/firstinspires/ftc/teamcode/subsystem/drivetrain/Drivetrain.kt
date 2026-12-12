package org.firstinspires.ftc.teamcode.subsystem.drivetrain

import com.acmerobotics.dashboard.config.Config
import org.firstinspires.ftc.teamcode.command.internal.Command
import org.firstinspires.ftc.teamcode.command.internal.DeferredCommand
import org.firstinspires.ftc.teamcode.command.internal.InstantCommand
import org.firstinspires.ftc.teamcode.command.internal.RunCommand
import org.firstinspires.ftc.teamcode.command.internal.WaitCommand
import org.firstinspires.ftc.teamcode.controller.PvState
import org.firstinspires.ftc.teamcode.geometry.ChassisSpeeds
import org.firstinspires.ftc.teamcode.geometry.Pose2D
import org.firstinspires.ftc.teamcode.geometry.Rotation2D
import org.firstinspires.ftc.teamcode.geometry.Vector2D
import org.firstinspires.ftc.teamcode.subsystem.internal.Subsystem
import org.firstinspires.ftc.teamcode.subsystem.drivetrain.DrivetrainConf.HEADING_D
import org.firstinspires.ftc.teamcode.subsystem.drivetrain.DrivetrainConf.HEADING_P
import org.firstinspires.ftc.teamcode.util.log
import kotlin.math.PI

@Config object DrivetrainConf{
    @JvmField var HEADING_P = 0.7
    @JvmField var HEADING_D = 0.2
}
object Drivetrain : Subsystem<Drivetrain, Io>(RealIo(), FakeIo()) {
    const val width = 15.25
    const val depth = 15.25
    const val maxVel = 78.0
    const val maxHeadingVel = 4*PI
    const val maxAccel = 140.0
    const val maxHeadingAccel = 4*PI

    var nextCornerResetHard = false

    val cornerPositions = listOf(
        Pose2D(70.75, 70.75, 0)     - Vector2D(9.5, 7.5),
        Pose2D(70.75, 70.75, PI/2)  - Vector2D(7.5, 9.5),
        Pose2D(70.75, 70.75, PI)    - Vector2D(7.5, 7.5),
        Pose2D(70.75, 70.75, -PI/2) - Vector2D(7.5, 7.5),

        Pose2D(-70.75, 70.75, 0)     - Vector2D(-7.5, 7.5),
        Pose2D(-70.75, 70.75, PI/2)  - Vector2D(-7.5, 9.5),
        Pose2D(-70.75, 70.75, PI)    - Vector2D(-9.5, 7.5),
        Pose2D(-70.75, 70.75, -PI/2) - Vector2D(-7.5, 7.5),

        Pose2D(-70.75, -70.75, 0)     - Vector2D(-7.5, -7.5),
        Pose2D(-70.75, -70.75, PI/2)  - Vector2D(-7.5, -7.5),
        Pose2D(-70.75, -70.75, PI)    - Vector2D(-9.5, -7.5),
        Pose2D(-70.75, -70.75, -PI/2) - Vector2D(-7.5, -9.5),

        Pose2D(70.75, -70.75, 0)     - Vector2D(9.5, -7.5),
        Pose2D(70.75, -70.75, PI/2)  - Vector2D(7.5, -7.5),
        Pose2D(70.75, -70.75, PI)    - Vector2D(7.5, -7.5),
        Pose2D(70.75, -70.75, -PI/2) - Vector2D(7.5, -9.5),

    )

    override fun update(deltaTime: Double) {
        log("position") value io.position
        log("velocity") value io.velocity
        log("robotCentricVel") value io.robotCentricVelocity
        log("acceration") value io.acceleration
        log("powers/x") value io.powers.vx
        log("powers/y") value io.powers.vy
        log("powers/theta") value io.powers.vTheta
    }

    fun powers(
        drive: Double = 0.0,
        strafe: Double = 0.0,
        turn: Double = 0.0
    ) = run {
        io.drivePowers(ChassisSpeeds(strafe, drive, turn))
    } withEnd { io.drivePowers(ChassisSpeeds())}

    fun headingLock(theta: Double) = run {
        io.drivePowers(ChassisSpeeds(
            vTheta = PvState(
                Rotation2D(theta) - io.position.heading,
                io.velocity.heading
            ).applyPD(HEADING_P, HEADING_D).toDouble()
        ))
    } withEnd { io.drivePowers(ChassisSpeeds()) }

    fun resetInCorner(next: Command) = DeferredCommand {
        if(nextCornerResetHard)(
            InstantCommand {
                nextCornerResetHard = false
                io.resetLocalizer()
                io.position = Pose2D(-63.25, -63.25, PI/2)
                io.position = Pose2D(-63.25, -63.25, PI/2)
            }
            andThen WaitCommand(1) withEnd { next.schedule() }

        )
        else {
            InstantCommand {
                var sorted = cornerPositions.sortedBy {
                    (it.heading - io.position.heading).mag
                }
                io.position = sorted.slice(0..4).minBy {
                    (it - io.position).mag
                }

                sorted = cornerPositions.sortedBy {
                    (it.heading - io.position.heading).mag
                }
                io.position = sorted.slice(0..4).minBy {
                    (it - io.position).mag
                }
                println("reset to ${io.position}")
            }
        }
    }
}