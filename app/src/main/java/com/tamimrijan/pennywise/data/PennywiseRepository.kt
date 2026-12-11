package com.tamimrijan.pennywise.data

import com.tamimrijan.pennywise.domain.DebtRecord
import com.tamimrijan.pennywise.domain.DebtRepayment
import com.tamimrijan.pennywise.domain.FinanceSnapshot
import com.tamimrijan.pennywise.domain.Person
import com.tamimrijan.pennywise.domain.RecurringEngine
import com.tamimrijan.pennywise.domain.RecurringRule
import com.tamimrijan.pennywise.domain.Transaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.time.LocalDate

class PennywiseRepository(
    private val db: PennywiseDbHelper
) {
    private val _snapshot = MutableStateFlow(db.readSnapshot())
    val snapshot: StateFlow<FinanceSnapshot> = _snapshot.asStateFlow()

    suspend fun reload() = withContext(Dispatchers.IO) {
        synchronized(this@PennywiseRepository) {
            _snapshot.value = db.readSnapshot()
        }
    }

    suspend fun saveTransaction(tx: Transaction): Long = withContext(Dispatchers.IO) {
        synchronized(this@PennywiseRepository) {
            val id = db.upsertTransaction(tx)
            _snapshot.value = db.readSnapshot()
            id
        }
    }

    suspend fun deleteTransaction(id: Long) = withContext(Dispatchers.IO) {
        synchronized(this@PennywiseRepository) {
            db.deleteTransaction(id)
            _snapshot.value = db.readSnapshot()
        }
    }

    suspend fun savePerson(person: Person): Long = withContext(Dispatchers.IO) {
        synchronized(this@PennywiseRepository) {
            val id = db.upsertPerson(person)
            _snapshot.value = db.readSnapshot()
            id
        }
    }

    suspend fun deletePerson(id: Long) = withContext(Dispatchers.IO) {
        synchronized(this@PennywiseRepository) {
            db.deletePerson(id)
            _snapshot.value = db.readSnapshot()
        }
    }

    suspend fun saveDebt(debt: DebtRecord): Long = withContext(Dispatchers.IO) {
        synchronized(this@PennywiseRepository) {
            val id = db.upsertDebt(debt)
            _snapshot.value = db.readSnapshot()
            id
        }
    }

    suspend fun deleteDebt(id: Long) = withContext(Dispatchers.IO) {
        synchronized(this@PennywiseRepository) {
            db.deleteDebt(id)
            _snapshot.value = db.readSnapshot()
        }
    }

    suspend fun addRepayment(repayment: DebtRepayment): Long = withContext(Dispatchers.IO) {
        synchronized(this@PennywiseRepository) {
            val id = db.insertRepayment(repayment)
            _snapshot.value = db.readSnapshot()
            id
        }
    }

    suspend fun deleteRepayment(id: Long) = withContext(Dispatchers.IO) {
        synchronized(this@PennywiseRepository) {
            db.deleteRepayment(id)
            _snapshot.value = db.readSnapshot()
        }
    }

    suspend fun saveRecurringRule(
        rule: RecurringRule,
        todayEpochDay: Long = LocalDate.now().toEpochDay()
    ): Pair<Long, List<Transaction>> = withContext(Dispatchers.IO) {
        synchronized(this@PennywiseRepository) {
            val id = db.upsertRecurringRule(rule)
            val savedRule = rule.copy(id = id)
            val inserted = if (savedRule.active && savedRule.autoRecord && savedRule.nextDueEpochDay <= todayEpochDay) {
                val snap = db.readSnapshot()
                val res = RecurringEngine.materializeDueRules(
                    rules = listOf(savedRule),
                    todayEpochDay = todayEpochDay,
                    existingTransactions = snap.transactions
                )
                db.applyMaterializedRecurring(res.generatedTransactions, res.updatedRules)
            } else {
                emptyList()
            }
            _snapshot.value = db.readSnapshot()
            id to inserted
        }
    }

    suspend fun deleteRecurringRule(id: Long) = withContext(Dispatchers.IO) {
        synchronized(this@PennywiseRepository) {
            db.deleteRecurringRule(id)
            _snapshot.value = db.readSnapshot()
        }
    }

    suspend fun materializeDueRecurring(todayEpochDay: Long = LocalDate.now().toEpochDay()): List<Transaction> =
        withContext(Dispatchers.IO) {
            synchronized(this@PennywiseRepository) {
                val current = db.readSnapshot()
                val res = RecurringEngine.materializeDueRules(
                    rules = current.recurringRules,
                    todayEpochDay = todayEpochDay,
                    existingTransactions = current.transactions
                )
                val inserted = if (res.generatedTransactions.isNotEmpty() || res.updatedRules.isNotEmpty()) {
                    db.applyMaterializedRecurring(res.generatedTransactions, res.updatedRules)
                } else {
                    emptyList()
                }
                if (inserted.isNotEmpty() || res.updatedRules.isNotEmpty()) {
                    _snapshot.value = db.readSnapshot()
                }
                inserted
            }
        }

    suspend fun confirmRecurringOccurrence(ruleId: Long): Transaction? = withContext(Dispatchers.IO) {
        synchronized(this@PennywiseRepository) {
            val current = db.readSnapshot()
            val rule = current.recurringRules.firstOrNull { it.id == ruleId } ?: return@withContext null
            val res = RecurringEngine.confirmSingleOccurrence(
                rule = rule,
                existingTransactions = current.transactions
            )
            val inserted = db.applyMaterializedRecurring(res.generatedTransactions, res.updatedRules)
            _snapshot.value = db.readSnapshot()
            inserted.firstOrNull()
        }
    }

    suspend fun skipNextRecurringOccurrence(ruleId: Long): RecurringRule? = withContext(Dispatchers.IO) {
        synchronized(this@PennywiseRepository) {
            val current = db.readSnapshot()
            val rule = current.recurringRules.firstOrNull { it.id == ruleId } ?: return@withContext null
            val skipped = RecurringEngine.skipNextOccurrence(rule)
            db.upsertRecurringRule(skipped)
            _snapshot.value = db.readSnapshot()
            skipped
        }
    }

    suspend fun setRecurringRuleActive(ruleId: Long, active: Boolean) = withContext(Dispatchers.IO) {
        synchronized(this@PennywiseRepository) {
            val current = db.readSnapshot()
            val rule = current.recurringRules.firstOrNull { it.id == ruleId } ?: return@withContext
            db.upsertRecurringRule(rule.copy(active = active))
            _snapshot.value = db.readSnapshot()
        }
    }

    suspend fun saveBudget(categoryKey: String?, limitMinor: Long) = withContext(Dispatchers.IO) {
        synchronized(this@PennywiseRepository) {
            db.upsertBudget(categoryKey, limitMinor)
            _snapshot.value = db.readSnapshot()
        }
    }

    suspend fun deleteBudget(id: Long) = withContext(Dispatchers.IO) {
        synchronized(this@PennywiseRepository) {
            db.deleteBudget(id)
            _snapshot.value = db.readSnapshot()
        }
    }

    suspend fun addCustomPaymentMethod(name: String): Long = withContext(Dispatchers.IO) {
        synchronized(this@PennywiseRepository) {
            val id = db.insertCustomPaymentMethod(name)
            _snapshot.value = db.readSnapshot()
            id
        }
    }

    suspend fun deleteCustomPaymentMethod(id: Long) = withContext(Dispatchers.IO) {
        synchronized(this@PennywiseRepository) {
            db.deleteCustomPaymentMethod(id)
            _snapshot.value = db.readSnapshot()
        }
    }

    suspend fun replaceAll(snapshot: FinanceSnapshot) = withContext(Dispatchers.IO) {
        synchronized(this@PennywiseRepository) {
            db.replaceAll(snapshot)
            _snapshot.value = db.readSnapshot()
        }
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        synchronized(this@PennywiseRepository) {
            db.clearAll()
            _snapshot.value = db.readSnapshot()
        }
    }
}
