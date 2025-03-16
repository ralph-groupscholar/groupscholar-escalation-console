package com.groupscholar.escalation

import slick.jdbc.PostgresProfile.api._
import java.time.{Instant, LocalDate}
import java.sql.Timestamp
import scala.concurrent.{Await, ExecutionContext}
import scala.concurrent.duration._

final class EscalationTable(tag: Tag) extends Table[Escalation](tag, Some("escalation_console"), "escalations") {
  implicit val instantMapper: BaseColumnType[Instant] =
    MappedColumnType.base[Instant, Timestamp](Timestamp.from, _.toInstant)

  def id = column[Long]("id", O.PrimaryKey, O.AutoInc)
  def caseId = column[String]("case_id")
  def owner = column[String]("owner")
  def reason = column[String]("reason")
  def severity = column[String]("severity")
  def status = column[String]("status")
  def dueDate = column[Option[LocalDate]]("due_date")
  def notes = column[Option[String]]("notes")
  def createdAt = column[Instant]("created_at")
  def closedAt = column[Option[Instant]]("closed_at")

  def * = (id, caseId, owner, reason, severity, status, dueDate, notes, createdAt, closedAt) <> (Escalation.tupled, Escalation.unapply)
}

final class EscalationRepository(db: Database)(implicit ec: ExecutionContext) {
  private val escalations = TableQuery[EscalationTable]

  def init(): Unit = {
    val setup = DBIO.seq(
      sqlu"create schema if not exists escalation_console",
      sqlu"""create table if not exists escalation_console.escalations (
           id bigserial primary key,
           case_id text not null,
           owner text not null,
           reason text not null,
           severity text not null,
           status text not null,
           due_date date,
           notes text,
           created_at timestamp not null,
           closed_at timestamp
         )""",
      sqlu"create index if not exists escalation_status_idx on escalation_console.escalations(status)"
    )
    await(db.run(setup))
  }

  def insertEscalation(input: EscalationInput): Long = {
    val now = Instant.now()
    val row = Escalation(0L, input.caseId, input.owner, input.reason, input.severity, "open", input.dueDate, input.notes, now, None)
    val insert = (escalations returning escalations.map(_.id)) += row
    await(db.run(insert))
  }

  def list(status: Option[String], limit: Int): Seq[Escalation] = {
    val base = status match {
      case Some(value) => escalations.filter(_.status === value)
      case None => escalations
    }
    await(db.run(base.sortBy(_.createdAt.desc).take(limit).result))
  }

  def close(id: Long): Int = {
    val now = Instant.now()
    val query = escalations.filter(_.id === id).map(e => (e.status, e.closedAt)).update(("closed", Some(now)))
    await(db.run(query))
  }

  def summary(): Seq[SummaryRow] = {
    val query = escalations
      .groupBy(e => (e.status, e.severity))
      .map { case ((status, severity), group) => (status, severity, group.length) }
      .sortBy { case (status, severity, _) => (status.asc, severity.asc) }

    val rows = await(db.run(query.result))
    rows.map { case (status, severity, total) => SummaryRow(status, severity, total) }
  }

  def seedIfEmpty(): Int = {
    val count = await(db.run(escalations.length.result))
    if (count > 0) 0
    else {
      val now = Instant.now()
      val rows = Seq(
        Escalation(0L, "GS-ESC-1021", "Liam Ortiz", "Mentor match conflict", "high", "open", Some(LocalDate.now().plusDays(3)), Some("Escalated after 2 reschedules."), now.minusSeconds(86400), None),
        Escalation(0L, "GS-ESC-1022", "Ava Park", "Scholar documentation missing", "medium", "open", Some(LocalDate.now().plusDays(7)), Some("Need residency proof before award release."), now.minusSeconds(43200), None),
        Escalation(0L, "GS-ESC-1017", "Noah Chen", "Award disbursement delay", "critical", "closed", Some(LocalDate.now().minusDays(1)), Some("Resolved with finance."), now.minusSeconds(259200), Some(now.minusSeconds(3600)))
      )
      await(db.run(escalations ++= rows)).getOrElse(0)
    }
  }

  private def await[T](action: scala.concurrent.Future[T]): T =
    Await.result(action, 15.seconds)
}

object EscalationRepository {
  def fromEnv(): Either[String, EscalationRepository] = {
    Env.dbConfigFromEnv().map { cfg =>
      val db = Database.forURL(cfg.jdbcUrl, user = cfg.user, password = cfg.password, driver = "org.postgresql.Driver")
      new EscalationRepository(db)(ExecutionContext.global)
    }
  }
}
