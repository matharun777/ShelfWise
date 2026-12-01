package com.shelfwise.service;

import com.shelfwise.model.Loan;
import com.shelfwise.model.Member;

import java.time.LocalDate;

/**
 * Strategy pattern: how a fine is calculated can be swapped without touching Library.
 * It's a functional interface, so a lambda also works:
 *     FinePolicy noFines = (loan, member, today) -> 0;
 */
@FunctionalInterface
public interface FinePolicy {
    double fineFor(Loan loan, Member member, LocalDate today);

    /** Default rule: member's daily rate x days late, capped at Rs.200. */
    static FinePolicy standard() {
        return (loan, member, today) -> Math.min(200.0, loan.daysOverdue(today) * member.finePerDay());
    }
}
