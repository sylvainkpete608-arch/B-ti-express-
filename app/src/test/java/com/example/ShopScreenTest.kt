package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import com.example.data.CatalogSeedData
import com.example.ui.screens.ShopScreen
import com.example.ui.theme.BatiExpressTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class ShopScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `product detail screen qty stepper and add to cart return to shop and update badge`() {
        var cartCount by mutableIntStateOf(0)
        var openedCartClicks = 0

        composeRule.setContent {
            BatiExpressTheme {
                ShopScreen(
                    products = CatalogSeedData.showcaseProducts,
                    sellers = CatalogSeedData.showcaseSellers,
                    userDistrict = "Tokoin",
                    cartCount = cartCount,
                    onAddToCart = { _, qty -> cartCount += qty.toInt() },
                    onOpenCart = { openedCartClicks++ },
                    onOpenServices = {}
                )
            }
        }

        composeRule.waitForIdle()

        // 1. Header cart badge starts at 0 and shows official phone number
        composeRule.onNodeWithTag("header_cart_badge", useUnmergedTree = true)
            .assertTextEquals("0")
        composeRule.onNodeWithTag("header_phone_button", useUnmergedTree = true)
            .assertIsDisplayed()

        // 2. Scroll outer LazyColumn to Ciment CIMTOGO CPJ 45 card and tap its name
        composeRule.onAllNodes(hasScrollToNodeAction())[0]
            .performScrollToNode(hasTestTag("product_card_prod_cimtogo_cpj45"))
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Ciment CIMTOGO CPJ 45")
            .performClick()
        composeRule.waitForIdle()

        // 3. Detail screen opens with FCFA price, description, and Lomé seller + official phone
        composeRule.onNodeWithTag("product_detail_sheet").assertIsDisplayed()
        val inSheet = hasAnyAncestor(hasTestTag("product_detail_sheet"))
        composeRule.onNode(inSheet and hasText("4 200 FCFA  /  Sac de 50 kg")).assertIsDisplayed()
        composeRule.onNode(inSheet and hasText("Dépôt Bâtisseur Tokoin", substring = true)).assertIsDisplayed()
        composeRule.onNode(inSheet and hasText("Prix selon qualité, confirmez sur WhatsApp 71 01 54 59", substring = true)).assertIsDisplayed()
        composeRule.onNodeWithTag("seller_card_phone").assertTextEquals("+228 71 01 54 59")
        composeRule.onNodeWithTag("call_seller_button").assertIsDisplayed()

        // 4. Test + and - quantity stepper and live total price
        composeRule.onNodeWithTag("detail_qty_value").assertTextEquals("1")
        composeRule.onNodeWithTag("detail_total_price").assertTextEquals("4 200 FCFA")

        composeRule.onNodeWithTag("detail_qty_plus").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("detail_qty_value").assertTextEquals("2")
        composeRule.onNodeWithTag("detail_total_price").assertTextEquals("8 400 FCFA")

        composeRule.onNodeWithTag("detail_qty_minus").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("detail_qty_value").assertTextEquals("1")
        composeRule.onNodeWithTag("detail_total_price").assertTextEquals("4 200 FCFA")

        // 5. Tap "Ajouter au panier" -> returns to shop & cartCount becomes 1
        composeRule.onNodeWithTag("sheet_add_to_cart_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1, cartCount)
        composeRule.onNodeWithTag("product_detail_sheet").assertDoesNotExist()

        // 6. Tap "Ajouter" button directly on WACEM card -> cartCount becomes 2
        composeRule.onNodeWithTag("add_cart_prod_wacem_cpj35").performClick()
        composeRule.waitForIdle()
        assertEquals(2, cartCount)

        // 7. Re-open CIMTOGO, increment to 3, add -> cartCount becomes 5
        composeRule.onNodeWithText("Ciment CIMTOGO CPJ 45").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("detail_qty_plus").performClick()
        composeRule.onNodeWithTag("detail_qty_plus").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("detail_qty_value").assertTextEquals("3")
        composeRule.onNodeWithTag("sheet_add_to_cart_button").performClick()
        composeRule.waitForIdle()
        assertEquals(5, cartCount)

        // 8. Scroll back to header -> badge reads 5 and cart button opens cart
        composeRule.onAllNodes(hasScrollToNodeAction())[0]
            .performScrollToIndex(0)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("header_cart_badge", useUnmergedTree = true)
            .assertTextEquals("5")
        composeRule.onNodeWithTag("header_cart_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1, openedCartClicks)
    }
}
