package org.firstinspires.ftc.teamcode.opmodes.autonomus

import com.qualcomm.robotcore.eventloop.opmode.Autonomous
import org.firstinspires.ftc.teamcode.command.ShootingStateOTM
import org.firstinspires.ftc.teamcode.command.internal.StateMachine
import org.firstinspires.ftc.teamcode.command.internal.WaitCommand
import org.firstinspires.ftc.teamcode.geometry.Pose2D
import org.firstinspires.ftc.teamcode.gvf.HeadingType
import org.firstinspires.ftc.teamcode.gvf.followPath
import org.firstinspires.ftc.teamcode.opmodes.CommandOpMode
import org.firstinspires.ftc.teamcode.subsystem.drivetrain.Drivetrain
import org.firstinspires.ftc.teamcode.subsystem.intake.Intake
import org.firstinspires.ftc.teamcode.subsystem.intake.Io.FlowerPosition
import org.firstinspires.ftc.teamcode.subsystem.robot.Robot
import org.firstinspires.ftc.teamcode.subsystem.shooter.Shooter
import org.firstinspires.ftc.teamcode.subsystem.telemetry.Telemetry
import org.firstinspires.ftc.teamcode.subsystem.transfer.Transfer
import kotlin.math.PI

@Autonomous
class ThreeTip: CommandOpMode() {
    lateinit var machine: StateMachine
    override fun preSelector() {
        println("${System.nanoTime()/1.0e9} started pre selector")
        Intake.io.setFlowerPos(FlowerPosition.UP)
        Drivetrain.io.position = Pose2D(-34, -60.8, -PI/2)
        fun flowerIntake() = (
            Intake.runOnce {
                io.setFlowerPos(FlowerPosition.DOWN)
            }
            andThen WaitCommand(3)
            andThen (Drivetrain.powers(0.5) withTimeout 1.0)
        ) racesWith Robot.intake()

        machine = autoStateMachine(
            shootPreloadsC = (
                WaitCommand(0.01)
                andThen WaitCommand(2)
                andThen Robot.kickBalls()
            ),
            intakeGardenC = (
                followPath {
                    start(-24-7.5, -64)
                    curveTo(
                        0, 15,
                        0, -15,
                        -66, -57,
                        HeadingType.constant(-PI/2)
                    )
                    endVel(0.1)
                }
                andThen (Drivetrain.powers(0.5) withTimeout 1)
                andThen (Drivetrain.powers(-0.4) withTimeout 0.5)
            ) racesWith Robot.intake(),

            driveToFarFlowerC = (
                followPath {
                    start(-64, -64)
                    curveTo(
                        0, 20,
                        0, 40,
                        -36, 12,
                        HeadingType.constant(PI/2)
                    )
                    curveTo(
                        0, 20,
                        0, 15,
                        -24, 52,
                        HeadingType.constant(PI/2)
                    )
                }
            ),

            driveToShootGardenFrontC = followPath {
                start(-64, -64)
                lineTo(
                    -24, -52,
                    HeadingType.linear(3*PI/2, PI)
                )
            },
            shootGardenFrontC = Robot.kickBalls(),
            fault_driveToFarFlowerC = (
                followPath {
                    start(-24, -52)
                    curveTo(
                        -20, 0,
                        0, 20,
                        -40, 0,
                        HeadingType.constant(PI/2)
                    )
                    curveTo(
                        0, 30,
                        0, 20,
                        -24, 52,
                        HeadingType.constant(PI/2)
                    )
                }
            ),

            shootGardenFarC = Robot.kickBalls(),
            scoreFarFlowerC = (
                flowerIntake()
                andThen Robot.kickBalls()
                andThen (Drivetrain.powers(-0.5) withTimeout 0.5)
                andThen Intake.runOnce {
                    io.setFlowerPos(FlowerPosition.UP)
                }
            ),

            intakeCloseFlower_monitorHiveC = followPath {
                start(-24, 60)
                curveTo(
                    -20, 0,
                    0, -20,
                    -36, 24,
                    HeadingType.constant(PI)
                )
            },
            intakeCloseFlowerC = (
                followPath {
                    start(-24, 60)
                    curveTo(
                        -20, 0,
                        -20, 0,
                        -48, -24,
                        HeadingType.constant(PI)
                    )
                }
                andThen (
//                    Intake.run()
//                    racesWith Drivetrain.powers(0.5)
//                    withTimeout 1
                    flowerIntake()
                )
            ),

            /*
            scoreCloseFlowerInFarHiveC = followPath {
                start(-64, 6)
                curveTo(
                    20, -5,
                    20, 0,
                    -24, 52,
                    HeadingType.constant(PI/2)
                )
            } andThen Robot.kickBalls(),

            scorePartnerInCloseHiveC = followPath {
                start(-64, 6)
                curveTo(
                    0, -20,
                    0, -20,
                    -36, -24,
                    HeadingType.constant(PI/2)
                )
                curveTo(
                    0, -20,
                    20, 0,
                    -24, -52,
                    HeadingType.reverseTangent
                )

            },

            intakeCloseFlowerFromCloseHiveC = (
                followPath {
                    start(-24, -52)
                    curveTo(
                        -20, 0,
                        -20, 0,
                        -52, -24,
                        HeadingType.constant(PI)
                    )
                }
                andThen flowerIntake()
            ),
            intakeCloseFlowerFromFarHiveC = (
                followPath {
                    start(-24, 52)
                    curveTo(
                        -20, 0,
                        0, -20,
                        -36, -40,
                        HeadingType.constant(PI / 2)
                    )
                }
                andThen followPath {
                    start(-36, -40)
                    curveTo(
                        0, 10,
                        -10, 0,
                        -54, -24,
                        HeadingType.tangent
                    )
                }
                andThen flowerIntake()
            ),
             */
            scoreCloseFlowerInCloseHiveC = (
                (
                    WaitCommand(0.5)
                    andThen Intake.runOnce {
                        io.setFlowerPos(FlowerPosition.UP)
                    }
                ) parallelTo followPath {
                    start(-62, -24)
                    curveTo(
                        20, 0,
                        20, 0,
                        -24, -52,
                        HeadingType.constant(PI)
                    )
                }
            ),
            scoreCloseFlowerInFarHiveC = (
                (
                    WaitCommand(0.5)
                    andThen Intake.runOnce {
                        io.setFlowerPos(FlowerPosition.UP)
                    }
                ) parallelTo followPath {
                    start(-62, -24)
                    curveTo(
                        20, 0,
                        20, 0,
                        -24, 52,
                        HeadingType.constant(PI)
                    )
                }
            ),

            parkFromCloseC = followPath {
                start(-24, -52)
                curveTo(
                    -30, 0,
                    -40, 0,
                    -62, 52,
                    HeadingType.constant(PI)
                )
            },
            parkFromFarC = followPath {
                start(-24, 52)
                curveTo(
                    -20, 0,
                    -20, 0,
                    -62, 52,
                    HeadingType.constant(PI)
                )

            }
        )
        this.telemetry.addLine("READY!!!!")

        println("${System.nanoTime()/1.0e9} ended pre selector")
    }

    override fun start() {
        ShootingStateOTM().schedule()
        Drivetrain.justUpdate().schedule()
        machine.schedule()
    }
}
