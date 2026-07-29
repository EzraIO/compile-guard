package demo;

import org.springframework.transaction.annotation.Transactional;

@Transactional(value = "ordersTx", transactionManager = "billingTx")
final class TransactionalAliasConflict {
}
