package org.firstinspires.ftc.teamcode.opmodes

import com.qualcomm.robotcore.eventloop.opmode.TeleOp
import org.firstinspires.ftc.teamcode.command.ShootingStateOTM
import org.firstinspires.ftc.teamcode.command.TeleopDrivePowers
import org.firstinspires.ftc.teamcode.command.internal.CommandScheduler
import org.firstinspires.ftc.teamcode.command.internal.CyclicalCommand
import org.firstinspires.ftc.teamcode.command.internal.DeferredCommand
import org.firstinspires.ftc.teamcode.command.internal.InstantCommand
import org.firstinspires.ftc.teamcode.command.internal.RunCommand
import org.firstinspires.ftc.teamcode.command.internal.controlFlow.If
import org.firstinspires.ftc.teamcode.component.Component
import org.firstinspires.ftc.teamcode.geometry.Pose2D
import org.firstinspires.ftc.teamcode.component.Component.Opening.CLOSED
import org.firstinspires.ftc.teamcode.component.Component.Opening.OPEN
import org.firstinspires.ftc.teamcode.component.Motor
import org.firstinspires.ftc.teamcode.controller.VaState
import org.firstinspires.ftc.teamcode.geometry.Rotation2D
import org.firstinspires.ftc.teamcode.subsystem.intake.Intake
import org.firstinspires.ftc.teamcode.subsystem.telemetry.Telemetry
import org.firstinspires.ftc.teamcode.util.Globals
import org.firstinspires.ftc.teamcode.subsystem.robot.Robot
import org.firstinspires.ftc.teamcode.subsystem.drivetrain.Drivetrain
import org.firstinspires.ftc.teamcode.subsystem.intake.Io.FlowerPosition
import org.firstinspires.ftc.teamcode.subsystem.shooter.FlywheelConfig
import org.firstinspires.ftc.teamcode.subsystem.shooter.Shooter
import org.firstinspires.ftc.teamcode.subsystem.transfer.Transfer
import org.firstinspires.ftc.teamcode.subsystem.transfer.TransferConf
import org.firstinspires.ftc.teamcode.util.log
import kotlin.math.PI

@TeleOp(name = "ROBOT CENTRIC")
class Teleop: CommandOpMode() {

    override fun preSelector() {
        Globals.alliance = Globals.Alliance.RED
        Shooter
    }

    override fun start() {

        // Set position
        //Drivetrain.io.position = Pose2D(-72 + 7.75 + 8, 72 - 22.5 - 7, -PI/2)

        // Cameras.justUpdate().schedule()
        val dtControl = TeleopDrivePowers(driver, operator)
        dtControl.schedule()

        //Robot.RightTriggerManager(driver.rightTrigger).schedule()

        Drivetrain.io.setZeroPower(Motor.ZeroPower.BRAKE)

        val flywheelCycle = CyclicalCommand(
            Shooter.run { io.flywheelSetPower(0.0) },

            ShootingStateOTM()
        )
        val flowerCycle = CyclicalCommand(
            InstantCommand { Intake.io.setFlowerPos(FlowerPosition.DOWN) },
            InstantCommand { Intake.io.setFlowerPos(FlowerPosition.UP) },
        )
        Shooter.justUpdate().schedule()
        Transfer.runOnce {
            io.setBlockerPos(CLOSED)
        }.schedule()
        driver.apply {

            leftBumper.whileTrue(Robot.intake())

            rightBumper.onTrue(flywheelCycle.nextCommand())
            rightTrigger.whileTrue(Robot.kickBalls())

            x.whileTrue(
                Intake.run(motorPow = -1.0)
                parallelTo Transfer.run(motorPow = -1.0)
            )
            y.onTrue(
                CyclicalCommand(
                    InstantCommand {
                        Intake.io.setFlowerPos(FlowerPosition.DOWN)
                    },
                    InstantCommand {
                        Intake.io.setFlowerPos(FlowerPosition.UP)
                    },
                ).nextCommand()
            )
            b.onTrue(
                Drivetrain.resetInCorner(dtControl)
            )
            rightStick.onTrue(
                InstantCommand {
                    Drivetrain.nextCornerResetHard = true
                }
            )


        }
        operator.apply {
            x.onTrue(InstantCommand {
                Drivetrain.io.resetLocalizer()
                Drivetrain.io.position = Pose2D(0, 0, PI / 2)
            })
            a.onTrue(
                InstantCommand {
                    Drivetrain.nextCornerResetHard = true
                }
            )

            dpadUp.onTrue(InstantCommand { FlywheelConfig.MAX_VEL -= 10})
            dpadDown.onTrue(InstantCommand { FlywheelConfig.MAX_VEL += 10})
        }

        RunCommand {
            log("alliance") value Globals.alliance.toString()
        }


        Telemetry.addAll {
            "pos" ids Drivetrain.io::position
            "alliance" ids Globals::alliance
            "max vel" ids FlywheelConfig::MAX_VEL
            "" ids CommandScheduler::status

        }
    }
}
