ThisBuild / scalaVersion := "2.13.12"
ThisBuild / organization := "com.groupscholar"
ThisBuild / version := "0.1.0"

lazy val root = (project in file("."))
  .settings(
    name := "groupscholar-escalation-console",
    libraryDependencies ++= Seq(
      "com.typesafe.slick" %% "slick" % "3.5.2",
      "org.postgresql" % "postgresql" % "42.7.3",
      "org.scalatest" %% "scalatest" % "3.2.18" % Test
    )
  )
