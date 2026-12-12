package org.firstinspires.ftc.teamcode.geometry

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit
import org.firstinspires.ftc.vision.apriltag.AprilTagPoseFtc
import org.openftc.apriltag.AprilTagPose

typealias SDKPose = org.firstinspires.ftc.robotcore.external.navigation.Pose2D
typealias SDKPose3D = org.firstinspires.ftc.robotcore.external.navigation.Pose3D

fun SDKPose.fromSDKPose() = Pose2D(
    this.getX(DistanceUnit.INCH),
    this.getY(DistanceUnit.INCH),
    this.getHeading(AngleUnit.RADIANS),
)
fun SDKPose3D.fromSDKPose3D() = Pose2D(
    this.position.x,
    this.position.y,
    this.orientation.yaw,
)

fun AprilTagPoseFtc.fromAprilTagPoseFtc() = Pose2D(
    this.x,
    this.y,
    this.yaw,
)
