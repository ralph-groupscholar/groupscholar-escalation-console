package com.groupscholar.escalation

import org.scalatest.funsuite.AnyFunSuite

class CommandSpec extends AnyFunSuite {
  test("parse log command") {
    val args = List(
      "log",
      "--case-id", "GS-1",
      "--owner", "Riley",
      "--reason", "Missing form",
      "--severity", "high",
      "--due-date", "2026-02-15",
      "--notes", "Needs follow-up"
    )

    val result = CommandParser.parse(args)
    assert(result.isRight)
    val cmd = result.toOption.get.asInstanceOf[Command.Log]
    assert(cmd.input.caseId == "GS-1")
    assert(cmd.input.dueDate.exists(_.toString == "2026-02-15"))
  }

  test("parse list with defaults") {
    val result = CommandParser.parse(List("list"))
    assert(result == Right(Command.ListCmd(None, 25)))
  }

  test("fail on missing required option") {
    val result = CommandParser.parse(List("log", "--case-id", "GS-1"))
    assert(result.isLeft)
  }
}
