package org.firstinspires.ftc.teamcode.subsystem.intake

class FakeIo : Io {
    override fun setPower(pow: Double) { }

    override fun setFlowerPos(flowerPosition: Io.FlowerPosition) { }

    override val hasBalls: Boolean
        get() = false

    override fun update(deltaTime: Double) { }

    override fun reset() { }

}