package org.firstinspires.ftc.teamcode.opmodes.autonomus

import org.firstinspires.ftc.teamcode.command.internal.Command
import org.firstinspires.ftc.teamcode.command.internal.InstantCommand
import org.firstinspires.ftc.teamcode.command.internal.RunCommand
import org.firstinspires.ftc.teamcode.command.internal.StateMachine
import org.firstinspires.ftc.teamcode.util.Globals

/*
fun autoStateMachine(
    shootPreloads: Command,
    intakeGarden: Command,

    driveToFarFlower: Command,

    driveToShootGardenFront: Command,
    shootGardenFront: Command,
    faultAbort_driveToFarFlower: Command,
    fault_driveToFarFlower: Command,

    shootGardenFar: Command,
    scoreFarFlower: Command,

    intakeOffPartner_monitorHive: Command,
    intakeOffPartner: Command,

    scorePartnerInFarHive: Command,
    scorePartnerInCloseHive: Command,

    intakeCloseFlowerFromCloseHive: Command,
    intakeCloseFlowerFromFarHive: Command,
    scoreCloseFlowerInCloseHive: Command,
    scoreCloseFlowerInFarHive: Command,

    parkFromClose: Command,
    parkFromFar: Command,
): StateMachine {
    var failedShots = 0
    val machine = StateMachine("sm")

    val shootPreloads    = machine.addState()
    val intakeGarden     = machine.addState()

    val driveToFarFlower = machine.addState()

    val driveToShootGardenFront = machine.addState()
    val shootGardenFront        = machine.addState()
    val faultAbort_driveToFarFlower  = machine.addState()
    val fault_driveToFarFlower  = machine.addState(
        InstantCommand { failedShots ++ } andThen
    )

    val shootGardenFar = machine.addState()
    val scoreFarFlower = machine.addState()

    val intakeOffPartner_monitorHive = machine.addState()
    val intakeOffPartner             = machine.addState(
        InstantCommand { if(!Globals.HiveState.tipping) { failedShots ++ } }
        andThen
    )

    val scorePartnerInFarHive   = machine.addState()
    val scorePartnerInCloseHive = machine.addState()

    var closeFlowerSeenTip = false
    val intakeCloseFlowerFromCloseHive = machine.addState(
        racesWith (
            RunCommand {
                if(Globals.HiveState.tipping) {closeFlowerSeenTip = true}
            } withEnd {
                if(!closeFlowerSeenTip) { failedShots ++ }
            }
        )
    )
    val intakeCloseFlowerFromFarHive = machine.addState(
        racesWith (
            RunCommand {
                if(Globals.HiveState.tipping) {closeFlowerSeenTip = true}
            } withEnd {
                if(!closeFlowerSeenTip) { failedShots ++ }
            }
        )
    )

    val scoreCloseFlowerInCloseHive = machine.addState()
    val scoreCloseFlowerInFarHive   = machine.addState()

    val parkFromClose = machine.addState()
    val parkFromFar   = machine.addState()


    (shootPreloads switchTo intakeGarden).afterCompleted()

    intakeGarden switchTo driveToFarFlower afterCompletedAnd {
        Globals.HiveState.tipping == true
    }
    intakeGarden switchTo driveToShootGardenFront afterCompletedAnd {
        Globals.HiveState.tipping == false
    }

    driveToShootGardenFront switchTo faultAbort_driveToFarFlower after {
        Globals.HiveState.tipping == true
    }
    (driveToShootGardenFront switchTo shootGardenFront)
        .afterCompleted()
    (shootGardenFront switchTo fault_driveToFarFlower).afterCompleted()

    (driveToFarFlower switchTo shootGardenFar).afterCompleted()

    (fault_driveToFarFlower switchTo scoreFarFlower).afterCompleted()
    (faultAbort_driveToFarFlower switchTo shootGardenFar).afterCompleted()

    (shootGardenFar switchTo scoreFarFlower).afterCompleted()

    (scoreFarFlower switchTo intakeOffPartner_monitorHive).afterCompleted()
    (intakeOffPartner_monitorHive switchTo intakeOffPartner).afterCompleted()



    intakeOffPartner switchTo scorePartnerInCloseHive afterCompletedAnd {
        failedShots == 0
    }
    intakeOffPartner switchTo scorePartnerInFarHive afterCompletedAnd {
        failedShots > 0
    }

    (scorePartnerInFarHive switchTo intakeCloseFlowerFromFarHive)
        .afterCompleted()
    (scorePartnerInCloseHive switchTo intakeCloseFlowerFromCloseHive)
        .afterCompleted()

    (intakeCloseFlowerFromFarHive switchTo scoreCloseFlowerInCloseHive)
        .afterCompletedAnd {
            failedShots < 2
        }
    (intakeCloseFlowerFromCloseHive switchTo scoreCloseFlowerInCloseHive)
        .afterCompleted()

    (intakeCloseFlowerFromFarHive switchTo scoreCloseFlowerInFarHive)
        .afterCompletedAnd {
            failedShots >= 2
        }

    (scoreCloseFlowerInCloseHive switchTo parkFromClose).afterCompleted()
    (scoreCloseFlowerInFarHive switchTo parkFromFar).afterCompleted()







}
*/
