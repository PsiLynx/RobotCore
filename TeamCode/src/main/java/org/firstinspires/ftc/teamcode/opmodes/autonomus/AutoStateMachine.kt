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

    intakeCloseFlower_monitorHiveC: Command,
    intakeCloseFlowerC: Command,

    scoreCloseFlowerInFarHiveC: Command,
    scoreCloseFlowerInCloseHiveC: Command,

    /*
    intakeCloseFlowerFromCloseHiveC: Command,
    intakeCloseFlowerFromFarHiveC: Command,
    scoreCloseFlowerInCloseHiveC: Command,
    scoreCloseFlowerInFarHiveC: Command,
     */

    parkFromCloseC: Command,
    parkFromFarC: Command,
): StateMachine {
    println("${System.nanoTime()/1.0e9} started state maching making")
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

    var closeFlowerSeenTip = false

    val intakeCloseFlower = machine.addState(
        intakeCloseFlowerC
    )

    val scoreCloseFlowerInFarHive   = machine.addState(
        scoreCloseFlowerInFarHiveC
    )
    val scoreCloseFlowerInCloseHive = machine.addState(
        scoreCloseFlowerInCloseHiveC
    )

    /*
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
    */

    val parkFromClose = machine.addState(parkFromCloseC)
    val parkFromFar   = machine.addState(parkFromFarC)

    println("${System.nanoTime()/1.0e9} started state machine transition making")

    (shootPreloads switchTo intakeGarden).afterCompleted()

    //(intakeGarden switchTo driveToFarFlower).afterCompleted()
    /*afterCompletedAnd {
        Globals.HiveState.tipping == true
    }
    */
    (intakeGarden switchTo driveToShootGardenFront).afterCompleted() /* afterCompletedAnd {
        Globals.HiveState.tipping == false
    }*/

    /*
    (driveToShootGardenFront switchTo faultAbort_driveToFarFlower) after {
        Globals.HiveState.tipping == true
    }
    */
    (driveToShootGardenFront switchTo shootGardenFront)
        .afterCompleted()
    (shootGardenFront switchTo parkFromClose).afterCompleted()

    /*
    (shootGardenFront switchTo fault_driveToFarFlower).afterCompleted()
     */
    /*
    (driveToFarFlower switchTo shootGardenFar).afterCompleted()

    (fault_driveToFarFlower switchTo scoreFarFlower).afterCompleted()
    (faultAbort_driveToFarFlower switchTo shootGardenFar).afterCompleted()

    (shootGardenFar switchTo scoreFarFlower).afterCompleted()

    (scoreFarFlower switchTo intakeCloseFlower).afterCompleted()

     */
    //(intakeCloseFlower_monitorHive switchTo intakeCloseFlower)
    // .afterCompleted()



    /*
    (intakeCloseFlower switchTo scoreCloseFlowerInCloseHive) afterCompletedAnd {
        failedShots == 0
    }

     */
    (intakeCloseFlower switchTo scoreCloseFlowerInFarHive).afterCompleted()
        /*afterCompletedAnd {
        failedShots > 0
    }*/

    (scoreCloseFlowerInFarHive switchTo parkFromFar).afterCompleted()
    (scoreCloseFlowerInCloseHive switchTo parkFromClose).afterCompleted()

    /*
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

     */

    println("${System.nanoTime()/1.0e9} ended state machine making")
    return machine
}