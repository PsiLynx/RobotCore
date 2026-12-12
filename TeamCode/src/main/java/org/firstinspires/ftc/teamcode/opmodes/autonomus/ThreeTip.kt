package org.firstinspires.ftc.teamcode.opmodes.autonomus

import com.qualcomm.robotcore.eventloop.opmode.Autonomous
import org.firstinspires.ftc.teamcode.command.internal.RunCommand
import org.firstinspires.ftc.teamcode.command.internal.WaitCommand
import org.firstinspires.ftc.teamcode.geometry.Pose2D
import org.firstinspires.ftc.teamcode.gvf.HeadingType
import org.firstinspires.ftc.teamcode.gvf.followPath
import org.firstinspires.ftc.teamcode.opmodes.CommandOpMode
import org.firstinspires.ftc.teamcode.subsystem.drivetrain.Drivetrain
import org.firstinspires.ftc.teamcode.subsystem.intake.Intake
import org.firstinspires.ftc.teamcode.subsystem.intake.Io
import org.firstinspires.ftc.teamcode.subsystem.robot.Robot
import org.firstinspires.ftc.teamcode.subsystem.telemetry.Telemetry
import org.firstinspires.ftc.teamcode.subsystem.transfer.Transfer
import kotlin.math.PI

@Autonomous
class ThreeTip: CommandOpMode() {
    override fun postSelector() {
        Drivetrain.io.position = Pose2D(-64, -64, -PI/2)
        RunCommand {
            Thread.sleep(10)
            Telemetry.write("REMOVE SLEEP")
        }.schedule()
        fun flowerIntake() = (
            Intake.runOnce {
                io.setFlowerPos(Io.FlowerPosition.DOWN)
            }
            andThen WaitCommand(1)
            andThen (Drivetrain.powers(0.5) withTimeout 0.5)
            andThen WaitCommand(1)
            andThen (Drivetrain.powers(-0.2) withTimeout 0.5)
            andThen (Drivetrain.powers(0.3) withTimeout 0.5)
            andThen Intake.runOnce {
                io.setFlowerPos(Io.FlowerPosition.UP)
            }
        ) racesWith Robot.intake()

        val machine = autoStateMachine(
            shootPreloadsC = (
                    WaitCommand(1)
                    andThen Robot.kickBalls()
            ),
            intakeGardenC = (
                (Drivetrain.powers(0.5) withTimeout 0.7)
                andThen WaitCommand(0.3)
                andThen (Drivetrain.powers(-0.5) withTimeout 0.3)
                andThen (Drivetrain.powers(0.5) withTimeout 0.7)
            ) racesWith Robot.intake(),

            driveToFarFlowerC = (
                followPath {
                    start(-64, -64)
                    curveTo(
                        0, -20,
                        0, 20,
                        -12, 36,
                        HeadingType.constant(-PI/2)
                    )
                }
                andThen (
                    Drivetrain.headingLock(PI/2) withTimeout 3
                )
            ),

            driveToShootGardenFrontC = followPath {
                start(-64, -64)
                lineTo(-24, -52, HeadingType.constant(-PI/2))
            },
            shootGardenFrontC = Robot.kickBalls(),
            fault_driveToFarFlowerC = (
                followPath {
                    start(-24, -52)
                    curveTo(
                        -10, 0,
                        0, 20,
                        -36, 0,
                        HeadingType.constant(-PI/2)
                    )
                    curveTo(
                        0, 20,
                        10, 0,
                        -24, 52,
                        HeadingType.reverseTangent
                    )
                }
                andThen (
                    Drivetrain.headingLock(PI/2) withTimeout 3
                )
            ),

            shootGardenFarC = Robot.kickBalls(),
            scoreFarFlowerC = (
                flowerIntake() andThen Robot.kickBalls()
            ),

            intakeOffPartner_monitorHiveC = followPath {
                start(-24, 60)
                curveTo(
                     0, -20,
                    0, -20,
                    -36, 36,
                    HeadingType.constant(PI/2)
                )
            },
            intakeOffPartnerC = (
                followPath {
                    start(-24, 60)
                    curveTo(
                        0, -20,
                        0, -20,
                        -36, 30,
                        HeadingType.constant(PI/2)
                    )
                    curveTo(
                        0, -20,
                        -20, 0,
                        -64, -15,
                        HeadingType.constant(PI/2)
                    )
                }
                andThen (
                    Intake.run()
                    racesWith Drivetrain.powers(0.5)
                    withTimeout 1
                )
            ),

            scorePartnerInFarHiveC = followPath {
                start(-64, 0)
                curveTo(
                    20, -5,
                    20, 0,
                    -24, 52,
                    HeadingType.constant(PI/2)
                )
            } andThen Robot.kickBalls(),
            scorePartnerInCloseHiveC = followPath {
                start(-64, 20)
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
                    start(-24, 52)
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
            scoreCloseFlowerInCloseHiveC = (
                (
                    WaitCommand(0.5)
                    andThen Intake.runOnce {
                        io.setFlowerPos(Io.FlowerPosition.UP)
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
                        io.setFlowerPos(Io.FlowerPosition.UP)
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
                    -20, 0,
                    -20, 0,
                    -62, -52,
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
        machine.schedule()

    }
}