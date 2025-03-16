package com.groupscholar.escalation

object Main {
  def main(args: Array[String]): Unit = {
    CommandParser.parse(args.toList) match {
      case Left(err) =>
        Console.err.println(err)
        println(CommandParser.usage)

      case Right(Command.Help) =>
        println(CommandParser.usage)

      case Right(cmd) =>
        EscalationRepository.fromEnv() match {
          case Left(envErr) =>
            Console.err.println(envErr)
            println(CommandParser.usage)
          case Right(repo) =>
            handle(cmd, repo)
        }
    }
  }

  private def handle(cmd: Command, repo: EscalationRepository): Unit = {
    cmd match {
      case Command.Init =>
        repo.init()
        println("Escalation schema ready.")

      case Command.Seed =>
        repo.init()
        val inserted = repo.seedIfEmpty()
        println(s"Seeded $inserted escalation records.")

      case Command.Log(input) =>
        repo.init()
        val id = repo.insertEscalation(input)
        println(s"Logged escalation #$id for case ${input.caseId}.")

      case Command.ListCmd(status, limit) =>
        val rows = repo.list(status, limit)
        if (rows.isEmpty) {
          println("No escalations found.")
        } else {
          rows.foreach { row =>
            val due = row.dueDate.map(_.toString).getOrElse("-")
            val closed = row.closedAt.map(_.toString).getOrElse("-")
            val notes = row.notes.getOrElse("-")
            println(s"#${row.id} | ${row.caseId} | ${row.severity} | ${row.status} | owner=${row.owner} | due=$due | closed=$closed | $notes")
          }
        }

      case Command.Close(id) =>
        repo.init()
        val updated = repo.close(id)
        if (updated == 0) println(s"No escalation found for id $id.")
        else println(s"Closed escalation #$id.")

      case Command.Summary =>
        val rows = repo.summary()
        if (rows.isEmpty) println("No escalations found.")
        else rows.foreach { row =>
          println(s"${row.status} | ${row.severity} | ${row.total}")
        }

      case Command.Help =>
        println(CommandParser.usage)
    }
  }
}
