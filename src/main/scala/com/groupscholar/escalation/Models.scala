package com.groupscholar.escalation

import java.time.{Instant, LocalDate}

final case class Escalation(
    id: Long,
    caseId: String,
    owner: String,
    reason: String,
    severity: String,
    status: String,
    dueDate: Option[LocalDate],
    notes: Option[String],
    createdAt: Instant,
    closedAt: Option[Instant]
)

final case class EscalationInput(
    caseId: String,
    owner: String,
    reason: String,
    severity: String,
    dueDate: Option[LocalDate],
    notes: Option[String]
)

final case class SummaryRow(status: String, severity: String, total: Int)
