package com.splitease.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Turns net balances into the fewest simple payments.
 *
 *  1. Put creditors (balance > 0) in one max-heap and debtors (balance < 0) in another.
 *  2. Take the biggest debtor and the biggest creditor. The debtor pays min(what they owe, what they're owed).
 *  3. Whoever still has something left goes back into their heap. Repeat until the heaps are empty.
 *
 * Every round fully settles at least one person, so n people need at most n-1 payments.
 * Each round costs O(log n), so the whole thing is O(n log n).
 */
public final class DebtSimplifier {
    public record Transfer(Long fromUserId, Long toUserId, BigDecimal amount) {}

    private record Party(Long userId, BigDecimal amount) {}

    private static final Comparator<Party> LARGEST_FIRST = Comparator.comparing(Party::amount).reversed().thenComparing(Party::userId);

    private DebtSimplifier() {
    }

    public static List<Transfer> simplify(Map<Long, BigDecimal> balances) {
        PriorityQueue<Party> creditors = new PriorityQueue<>(LARGEST_FIRST);
        PriorityQueue<Party> debtors = new PriorityQueue<>(LARGEST_FIRST);

        for (Map.Entry<Long, BigDecimal> entry : balances.entrySet()) {
            Long userId = entry.getKey();
            int sign = entry.getValue().signum(); // 1, 0, -1
            if (sign > 0) {
                creditors.add(new Party(entry.getKey(), entry.getValue()));
            } else if (sign < 0) {
                debtors.add(new Party(entry.getKey(), entry.getValue().negate()));
            }
            //debtor 0 is already settled, so we don't need to add them to either queue
        }

        List<Transfer> transfers = new ArrayList<>();
        while (!creditors.isEmpty() && !debtors.isEmpty()) {
            Party creditor = creditors.poll(); //biggest creditor from max heap
            Party debtor = debtors.poll(); //biggest debtor from max heap

            BigDecimal paid = creditor.amount().min(debtor.amount());
            transfers.add(new Transfer(debtor.userId(), creditor.userId(), paid));

            BigDecimal creditorLeft = creditor.amount().subtract(paid);
            BigDecimal debtorLeft = debtor.amount().subtract(paid);
            if (creditorLeft.signum() > 0) {
                creditors.add(new Party(creditor.userId(), creditorLeft));
            }
            if (debtorLeft.signum() > 0) {
                debtors.add(new Party(debtor.userId(), debtorLeft));
            }
        }

        return transfers;
    }
}
