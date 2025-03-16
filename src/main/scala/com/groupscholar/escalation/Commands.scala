package com.groupscholar.escalation

import java.time.LocalDate

sealed trait Command
object Command {
  case object Help extends Command
  case object Init extends Command
  case object Summary extends Command
  case object Seed extends Command
  final case class Log(input: EscalationInput) extends Command
  final case class ListCmd(status: Option[String], limit: Int) extends Command
  final case class Close(id: Long) extends Command
}

object CommandParser {
  private val defaultLimit = 25

  def parse(args: List[String]): Either[String, Command] = {
    val cleaned = args.dropWhile(_ == "--")
    if (cleaned.isEmpty) return Right(Command.Help)

    cleaned.head match {
      case "help" => Right(Command.Help)
      case "init" => noExtraArgs("init", cleaned.tail).map(_ => Command.Init)
      case "summary" => noExtraArgs("summary", cleaned.tail).map(_ => Command.Summary)
      case "seed" => noExtraArgs("seed", cleaned.tail).map(_ => Command.Seed)
      case "list" => parseList(cleaned.tail)
      case "close" => parseClose(cleaned.tail)
      case "log" => parseLog(cleaned.tail)
      case other => Left(s"Unknown command: $other")
    }
  }

  private def parseList(rest: List[String]): Either[String, Command] = {
    val opts = parseOptions(rest)
    opts.flatMap { map =>
      val status = map.get("status")
      val limit = map.get("limit").flatMap(_.toIntOption).getOrElse(defaultLimit)
      Right(Command.ListCmd(status, limit))
    }
  }

  private def parseClose(rest: List[String]): Either[String, Command] = {
    val opts = parseOptions(rest)
    opts.flatMap { map =>
      map.get("id") match {
        case Some(value) =>
          value.toLongOption match {
            case Some(id) => Right(Command.Close(id))
            case None => Left("--id must be a number")
          }
        case None => Left("Missing required option --id")
      }
    }
  }

  private def parseLog(rest: List[String]): Either[String, Command] = {
    val opts = parseOptions(rest)
    opts.flatMap { map =>
      for {
        caseId <- required(map, "case-id")
        owner <- required(map, "owner")
        reason <- required(map, "reason")
        severity <- required(map, "severity")
        dueDate <- parseDate(map.get("due-date"))
      } yield {
        val input = EscalationInput(
          caseId = caseId,
          owner = owner,
          reason = reason,
          severity = severity,
          dueDate = dueDate,
          notes = map.get("notes")
        )
        Command.Log(input)
      }
    }
  }

  private def parseDate(value: Option[String]): Either[String, Option[LocalDate]] = {
    value match {
      case None => Right(None)
      case Some(raw) =>
        try Right(Some(LocalDate.parse(raw)))
        catch {
          case _: Exception => Left("--due-date must be in YYYY-MM-DD format")
        }
    }
  }

  private def required(map: Map[String, String], key: String): Either[String, String] =
    map.get(key).toRight(s"Missing required option --$key")

  private def noExtraArgs(cmd: String, rest: List[String]): Either[String, Unit] =
    if (rest.nonEmpty) Left(s"$cmd does not accept extra arguments") else Right(())

  private def parseOptions(rest: List[String]): Either[String, Map[String, String]] = {
    def loop(remaining: List[String], acc: Map[String, String]): Either[String, Map[String, String]] = {
      remaining match {
        case Nil => Right(acc)
        case flag :: value :: tail if flag.startsWith("--") =>
          val key = flag.drop(2)
          if (value.startsWith("--")) Left(s"Missing value for $flag")
          else loop(tail, acc + (key -> value))
        case flag :: Nil if flag.startsWith("--") => Left(s"Missing value for $flag")
        case other :: _ => Left(s"Unexpected argument: $other")
      }
    }
    loop(rest, Map.empty)
  }

  def usage: String =
    """Group Scholar Escalation Console
      |Usage:
      |  escalation-console help
      |  escalation-console init
      |  escalation-console seed
      |  escalation-console log --case-id CASE --owner OWNER --reason REASON --severity LEVEL [--due-date YYYY-MM-DD] [--notes TEXT]
      |  escalation-console list [--status open|closed] [--limit N]
      |  escalation-console close --id ID
      |  escalation-console summary
      |
      |Environment:
      |  PGHOST, PGPORT, PGDATABASE, PGUSER, PGPASSWORD
      |""".stripMargin
}
