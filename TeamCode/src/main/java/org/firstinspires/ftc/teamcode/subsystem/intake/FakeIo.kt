package org.firstinspires.ftc.teamcode.subsystem.intake

import org.firstinspires.ftc.teamcode.util.log

class FakeIo : Io {
    override fun setPower(pow: Double) { }

    override fun setFlowerPos(flowerPosition: Io.FlowerPosition) {
        if (flowerPosition == Io.FlowerPosition.DOWN) {
           Intake.log("flower position") value "down"
        } else if (flowerPosition == Io.FlowerPosition.UP) {
            Intake.log("flower position") value "up"
        }
    }

    override val hasBalls: Boolean
        get() = false

    override fun update(deltaTime: Double) { }

    override fun reset() { }

}