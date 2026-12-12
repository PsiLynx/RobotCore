package test

import org.firstinspires.ftc.teamcode.command.ShootingStateOTM
import org.firstinspires.ftc.teamcode.command.internal.Command
import org.firstinspires.ftc.teamcode.command.internal.InstantCommand
import org.firstinspires.ftc.teamcode.command.internal.RunCommand
import org.firstinspires.ftc.teamcode.command.internal.WaitCommand
import org.firstinspires.ftc.teamcode.command.internal.controlFlow.Repeat
import org.firstinspires.ftc.teamcode.command.internal.controlFlow.While
import org.firstinspires.ftc.teamcode.geometry.Pose2D
import org.firstinspires.ftc.teamcode.gvf.HeadingType.Companion.reverseTangent
import org.firstinspires.ftc.teamcode.gvf.HeadingType.Companion.tangent
import org.firstinspires.ftc.teamcode.gvf.followPath
import org.firstinspires.ftc.teamcode.opmodes.CommandOpMode
import org.firstinspires.ftc.teamcode.opmodes.DriveForwardAuto
import org.firstinspires.ftc.teamcode.opmodes.OneTipAuto
import org.firstinspires.ftc.teamcode.opmodes.autonomus.ThreeTip
import org.firstinspires.ftc.teamcode.sim.TestClass
import org.firstinspires.ftc.teamcode.subsystem.drivetrain.Drivetrain
import org.firstinspires.ftc.teamcode.subsystem.robot.Robot
import org.firstinspires.ftc.teamcode.subsystem.shooter.Shooter
import org.firstinspires.ftc.teamcode.util.Globals
import org.firstinspires.ftc.teamcode.util.OpModeRunner
import org.firstinspires.ftc.teamcode.util.log
import org.junit.Test
import org.junit.runner.RunWith
import org.psilynx.psikit.ftc.OpModeControls
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.PI

@Config(shadows = [ShadowAppUtil::class])
@RunWith(RobolectricTestRunner::class)
class OpModeTest: TestClass(){

    @Test fun emptyTest(){ }
    @Test fun testThreeTip(){
        OpModeRunner(ThreeTip()).run()
    }
    @Test fun testGlobalTime() {
        OpModeRunner(
            object : CommandOpMode() {
                override fun postSelector() {
                    RunCommand {
                        log("currentTime") value Globals.currentTime
                    }.withInit {log("currentTime") value Globals.currentTime}.schedule()
                    WaitCommand(0.1).schedule()
                }
            }
        ).run()
    }
    @Test fun runDriveForward(){
        OpModeRunner(
            OneTipAuto()
        ).run()
    }
    @Test fun flywheelSweepPower(){
        OpModeRunner(
            object : CommandOpMode() {
                override fun postSelector() {
                    var startTime = 0.0
                    (
                        Shooter.run {
                            if(startTime == 0.0){
                                startTime = Globals.currentTime
                            }
                            io.flywheelSetPower(
                                (Globals.currentTime - startTime)
                                / 5
                            )
                            this@OpModeTest.log("power") value (
                                (Globals.currentTime - startTime) / 5
                            )
                        }
                        racesWith RunCommand { Thread.sleep(10) }
                    ).schedule()
                }
            }
        ).run()
    }
    @Test fun runSOTM(){
        OpModeRunner(
            object : CommandOpMode() {
                override fun postSelector() {
                    Globals.alliance = Globals.Alliance.RED
                    Drivetrain.io.position = Pose2D(-15/2, -72+15/2, PI/2)
                    ShootingStateOTM().schedule()
                    While({true}, Robot.kickBalls()).schedule()
                    /*
                    (
                        WaitCommand(3)
                        andThen (
                            While({true},
                                followPath {
                                    start(10, 30)

                                    lineTo(10, 45, tangent)
                                    endVel(0.3)
                                    lineTo(10, 60, tangent)

                                    stop()

                                    lineTo(10, 45, reverseTangent)
                                    endVel(0.3)
                                    lineTo(10, 30, reverseTangent)
                                    stop()
                                }
                            ) racesWith While({true},
                                Robot.kickBalls()
                            )
                            parallelTo RunCommand {
                                Thread.sleep(10)
                            }
                        )
                    ).schedule()
                     */

                }
            }
        ).run()
    }
    /*
    @Test fun runAutoBack(){
        OpModeRunner(
            AutoBackIronNest()
        ).run()
    }
    @Test fun runCurve(){

        OpModeRunner(
            @Autonomous object : CommandOpMode() {
                override fun preSelector() {
                    Drivetrain.resetLocalizer()
                }
                override fun postSelector() {
                    followPath {
                        start(0, 0)
                        lineTo(0, 10, tangent)
                        arcLeft(PI, 20, tangent)
                    }.schedule()
                }
            }
        ).run()
    }

    */
}
