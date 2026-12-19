package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.data.CartItem
import com.example.data.MaterialOrder
import com.example.data.OrderStatus
import com.example.data.PlatformSettings
import com.example.data.ProductCategory
import com.example.ui.screens.CartOrdersScreen
import com.example.ui.theme.BatiExpressTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class CartOrdersScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `checkout shows confirmation then view orders displays order number total status and district`() {
        var cartItems by mutableStateOf(
            listOf(
                CartItem(
                    id = "prod_cimtogo_cpj45",
                    productId = "prod_cimtogo_cpj45",
                    productName = "Ciment CIMTOGO CPJ 45",
                    category = ProductCategory.CIMENT.code,
                    sellerId = "seller_cimtogo_depot",
                    sellerName = "Dépôt Bâtisseur Tokoin",
                    unit = "Sac de 50 kg",
                    unitPriceFcfa = 4200L,
                    quantity = 2L,
                    imageKey = "ciment"
                )
            )
        )
        var orders by mutableStateOf<List<MaterialOrder>>(emptyList())
        var returnedHome = false

        composeRule.setContent {
            BatiExpressTheme {
                CartOrdersScreen(
                    cartItems = cartItems,
                    orders = orders,
                    serviceRequests = emptyList(),
                    userProfile = null,
                    fallbackName = "",
                    settings = PlatformSettings(baseDeliveryFeeFcfa = 3500L),
                    isBusy = false,
                    isGuestMode = true,
                    onUpdateQty = { _, _ -> },
                    onRemoveCartItem = {},
                    onCheckout = { name, phone, district, address, method, _, onSuccess ->
                        orders = listOf(
                            MaterialOrder(
                                id = "BX-829331",
                                customerName = name,
                                customerPhone = phone,
                                sellerName = "Dépôt Bâtisseur Tokoin",
                                itemSummary = "2× Ciment CIMTOGO CPJ 45",
                                itemCount = 2L,
                                subtotalFcfa = 8400L,
                                deliveryFeeFcfa = 3500L,
                                totalFcfa = 11900L,
                                deliveryDistrict = district,
                                deliveryAddress = address,
                                paymentMethod = method.code,
                                status = OrderStatus.EN_PREPARATION.code
                            )
                        )
                        cartItems = emptyList()
                        onSuccess("BX-829331")
                    },
                    onCancelOrder = {},
                    onAcceptQuote = {},
                    onCancelServiceRequest = {},
                    onGoToShop = { returnedHome = true }
                )
            }
        }

        composeRule.waitForIdle()

        // 1. Open checkout screen
        composeRule.onNodeWithTag("checkout_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("checkout_screen").assertIsDisplayed()

        // 2. Submitting without name shows validation error
        composeRule.onNodeWithTag("confirm_order_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("checkout_validation_error").assertIsDisplayed()
        assertTrue(cartItems.isNotEmpty())

        // 3. Fill name, phone, pick Flooz, confirm
        composeRule.onNodeWithTag("checkout_name_input").performTextInput("Kossi Mensah")
        composeRule.onNodeWithTag("checkout_phone_input").performTextClearance()
        composeRule.onNodeWithTag("checkout_phone_input").performTextInput("+228 90 12 34 56")
        composeRule.onNodeWithTag("payment_method_flooz").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("confirm_order_button").performClick()
        composeRule.waitForIdle()

        // 4. Confirmation screen visible with order details
        assertEquals(1, orders.size)
        assertTrue(cartItems.isEmpty())
        composeRule.onNodeWithTag("order_confirmation_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Commande confirmée !").assertIsDisplayed()
        composeRule.onNodeWithTag("confirmed_order_number").assertTextEquals("BX-829331")
        composeRule.onNodeWithTag("confirmed_order_total").assertTextEquals("11 900 FCFA")
        composeRule.onNodeWithTag("confirmed_order_district").assertTextEquals("Tokoin, Lomé")
        composeRule.onNodeWithTag("confirmed_order_payment").assertTextEquals("Flooz")

        // 5. Tap "Voir mes commandes" -> jumps to Commandes tab displaying the order
        composeRule.onNodeWithTag("view_orders_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("order_confirmation_screen").assertDoesNotExist()
        composeRule.onNodeWithTag("order_card_BX-829331").assertIsDisplayed()
        composeRule.onNodeWithText("N° BX-829331").assertIsDisplayed()
        composeRule.onNodeWithText("11 900 FCFA").assertIsDisplayed()
        composeRule.onNodeWithText("En préparation").assertIsDisplayed()
        composeRule.onNodeWithText("Tokoin · Tokoin, Lomé").assertIsDisplayed()

        // 6. Verify Return Home also works from confirmation screen
        composeRule.onNodeWithText("Panier (0)").performClick()
        composeRule.waitForIdle()
        assertTrue(!returnedHome)
    }
}
