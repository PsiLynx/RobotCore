package org.firstinspires.ftc.teamcode.opmodes.autonomus

import org.firstinspires.ftc.teamcode.command.internal.Command
import org.firstinspires.ftc.teamcode.command.internal.InstantCommand
import org.firstinspires.ftc.teamcode.command.internal.RunCommand
import org.firstinspires.ftc.teamcode.command.internal.StateMachine
import org.firstinspires.ftc.teamcode.util.Globals

fun autoStateMachine(
    shootPreloadsC: Command,
    intakeGardenC: Command,

    driveToFarFlowerC: Command,

    driveToShootGardenFrontC: Command,
    shootGardenFrontC: Command,
    fault_driveToFarFlowerC: Command,

    shootGardenFarC: Command,
    scoreFarFlowerC: Command,

    intakeOffPartner_monitorHiveC: Command,
    intakeOffPartnerC: Command,

    scorePartnerInFarHiveC: Command,
    scorePartnerInCloseHiveC: Command,

    intakeCloseFlowerFromCloseHiveC: Command,
    intakeCloseFlowerFromFarHiveC: Command,
    scoreCloseFlowerInCloseHiveC: Command,
    scoreCloseFlowerInFarHiveC: Command,

    parkFromCloseC: Command,
    parkFromFarC: Command,
): StateMachine {
    var failedShots = 0
    val machine = StateMachine("sm")

    val shootPreloads    = machine.addState(shootPreloadsC)
    val intakeGarden     = machine.addState(intakeGardenC)

    val driveToFarFlower = machine.addState(driveToFarFlowerC)

    val driveToShootGardenFront = machine.addState(
        driveToShootGardenFrontC
    )
    val shootGardenFront = machine.addState(
        shootGardenFrontC
    )
    val faultAbort_driveToFarFlower = machine.addState(
        fault_driveToFarFlowerC
    )
    val fault_driveToFarFlower  = machine.addState(
        InstantCommand { failedShots ++ } andThen
        fault_driveToFarFlowerC
    )

    val shootGardenFar = machine.addState(shootGardenFarC)
    val scoreFarFlower = machine.addState(scoreFarFlowerC)

    val intakeOffPartner_monitorHive = machine.addState(intakeOffPartner_monitorHiveC)
    val intakeOffPartner             = machine.addState(
        InstantCommand { if(!Globals.HiveState.tipping) { failedShots ++ } }
        andThen intakeOffPartnerC
    )

    val scorePartnerInFarHive   = machine.addState(scorePartnerInFarHiveC)
    val scorePartnerInCloseHive = machine.addState(scorePartnerInCloseHiveC)

    var closeFlowerSeenTip = false
    val intakeCloseFlowerFromCloseHive = machine.addState(
        intakeCloseFlowerFromCloseHiveC racesWith (
            RunCommand {
                if(Globals.HiveState.tipping) {closeFlowerSeenTip = true}
            } withEnd {
                if(!closeFlowerSeenTip) { failedShots ++ }
            }
        )
    )
    val intakeCloseFlowerFromFarHive = machine.addState(
        intakeCloseFlowerFromFarHiveC racesWith (
            RunCommand {
                if(Globals.HiveState.tipping) {closeFlowerSeenTip = true}
            } withEnd {
                if(!closeFlowerSeenTip) { failedShots ++ }
            }
        )
    )

    val scoreCloseFlowerInCloseHive = machine.addState(scoreCloseFlowerInCloseHiveC)
    val scoreCloseFlowerInFarHive   = machine.addState(scoreCloseFlowerInFarHiveC)

    val parkFromClose = machine.addState(parkFromCloseC)
    val parkFromFar   = machine.addState(parkFromFarC)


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

    return machine
}