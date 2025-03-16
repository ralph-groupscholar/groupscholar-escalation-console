package com.groupscholar.escalation

final case class DbConfig(host: String, port: Int, database: String, user: String, password: String) {
  def jdbcUrl: String = s"jdbc:postgresql://$host:$port/$database"
}

object Env {
  def dbConfigFromEnv(): Either[String, DbConfig] = {
    val env = sys.env
    val missing = List("PGHOST", "PGPORT", "PGDATABASE", "PGUSER", "PGPASSWORD").filterNot(env.contains)
    if (missing.nonEmpty) {
      Left(s"Missing required env vars: ${missing.mkString(", ")}")
    } else {
      val port = env("PGPORT").toIntOption.getOrElse(5432)
      Right(DbConfig(env("PGHOST"), port, env("PGDATABASE"), env("PGUSER"), env("PGPASSWORD")))
    }
  }
}
