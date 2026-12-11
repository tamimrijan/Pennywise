package com.tamimrijan.pennywise.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.graphics.shapes.RoundedPolygon
import com.tamimrijan.pennywise.domain.ExpenseCategory
import com.tamimrijan.pennywise.domain.IncomeCategory
import com.tamimrijan.pennywise.domain.PaymentMethod
import com.tamimrijan.pennywise.domain.TransactionType

object PennywiseIcons {
    fun categoryIcon(type: TransactionType, key: String): ImageVector = when (type) {
        TransactionType.EXPENSE -> when (ExpenseCategory.fromKey(key)) {
            ExpenseCategory.FOOD -> Icons.Rounded.Restaurant
            ExpenseCategory.TRANSPORTATION -> Icons.Rounded.DirectionsBus
            ExpenseCategory.SHOPPING -> Icons.Rounded.ShoppingBag
            ExpenseCategory.BILLS -> Icons.AutoMirrored.Rounded.ReceiptLong
            ExpenseCategory.MOBILE_RECHARGE -> Icons.Rounded.PhoneAndroid
            ExpenseCategory.EDUCATION -> Icons.Rounded.School
            ExpenseCategory.HEALTHCARE -> Icons.Rounded.MedicalServices
            ExpenseCategory.ENTERTAINMENT -> Icons.Rounded.Movie
            ExpenseCategory.GROCERIES -> Icons.Rounded.LocalGroceryStore
            ExpenseCategory.OTHERS -> Icons.Rounded.Category
        }
        TransactionType.INCOME -> when (IncomeCategory.fromKey(key)) {
            IncomeCategory.SALARY -> Icons.Rounded.Work
            IncomeCategory.BONUS -> Icons.AutoMirrored.Rounded.TrendingUp
            IncomeCategory.FREELANCE -> Icons.Rounded.Workspaces
            IncomeCategory.BUSINESS -> Icons.Rounded.Storefront
            IncomeCategory.INVESTMENT -> Icons.Rounded.AccountBalance
            IncomeCategory.GIFT -> Icons.Rounded.CardGiftcard
            IncomeCategory.OTHERS -> Icons.Rounded.Payments
        }
    }

    fun paymentMethodIcon(method: PaymentMethod?): ImageVector = when (method) {
        PaymentMethod.CASH -> Icons.Rounded.Payments
        PaymentMethod.BKASH -> Icons.Rounded.AccountBalanceWallet
        PaymentMethod.NAGAD -> Icons.Rounded.AccountBalanceWallet
        PaymentMethod.ROCKET -> Icons.Rounded.AccountBalanceWallet
        PaymentMethod.BANK_ACCOUNT -> Icons.Rounded.AccountBalance
        PaymentMethod.CARD -> Icons.Rounded.CreditCard
        PaymentMethod.MOBILE_RECHARGE -> Icons.Rounded.PhoneAndroid
        null -> Icons.Rounded.AccountBalanceWallet
    }

    fun personPolygon(id: Long): RoundedPolygon {
        val shapes = listOf(
            MaterialShapes.Cookie9Sided,
            MaterialShapes.Cookie6Sided,
            MaterialShapes.Sunny,
            MaterialShapes.Clover4Leaf,
            MaterialShapes.SoftBurst
        )
        return shapes[(kotlin.math.abs(id) % shapes.size).toInt()]
    }

    fun categoryPolygon(key: String): RoundedPolygon {
        val shapes = listOf(
            MaterialShapes.Cookie6Sided,
            MaterialShapes.Cookie4Sided,
            MaterialShapes.Clover4Leaf,
            MaterialShapes.Circle,
            MaterialShapes.Oval
        )
        return shapes[kotlin.math.abs(key.hashCode()) % shapes.size]
    }
}
