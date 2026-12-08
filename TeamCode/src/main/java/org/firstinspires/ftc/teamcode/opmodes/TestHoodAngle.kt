package org.firstinspires.ftc.teamcode.opmodes

import com.acmerobotics.dashboard.config.Config
import com.qualcomm.robotcore.eventloop.opmode.TeleOp
import org.firstinspires.ftc.teamcode.geometry.Rotation2D
import org.firstinspires.ftc.teamcode.opmodes.TestHoodAngleC.angle
import org.firstinspires.ftc.teamcode.subsystem.shooter.Shooter
import org.firstinspires.ftc.teamcode.util.degrees

@Config object TestHoodAngleC {
    @JvmField var angle = 30.0
}
@TeleOp
class TestHoodAngle: CommandOpMode() {
    override fun postSelector() {
        Shooter.run {
            io.hoodTargetAngle = Rotation2D(degrees(angle))
        }.schedule()
    }
}