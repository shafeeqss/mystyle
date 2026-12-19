package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.FootwearCategory
import com.example.data.FootwearProduct
import com.example.data.FootwearType
import com.example.data.PhotoStorageHelper
import com.example.data.ProductRepository
import com.example.ui.MyStyleApp
import com.example.ui.MyStyleViewModel
import com.example.ui.components.ProductCard
import com.example.ui.theme.MyStyleTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MyStyleAppTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var database: AppDatabase
    private lateinit var repository: ProductRepository
    private lateinit var viewModel: MyStyleViewModel

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ProductRepository(
            productDao = database.productDao(),
            photoStorageHelper = PhotoStorageHelper(context),
        )
        viewModel = MyStyleViewModel(repository)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `user mode hides admin controls and admin password 7088 unlocks add search and logout`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("MY STYLE", context.getString(R.string.app_name))

        composeTestRule.setContent {
            MyStyleTheme {
                MyStyleApp(viewModel = viewModel)
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodes(hasText("No footwear in Ladies"))
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Default User Mode checks
        composeTestRule.onNodeWithText("MY STYLE").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_login_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("footer_shafeeqss").assertIsDisplayed()
        composeTestRule.onNodeWithText("Create by SHAFEEQSS").assertIsDisplayed()
        composeTestRule.onNodeWithTag("category_tab_ladies").assertIsDisplayed()
        composeTestRule.onNodeWithTag("category_tab_gents").assertIsDisplayed()
        composeTestRule.onNodeWithTag("category_tab_kids").assertIsDisplayed()
        composeTestRule.onNodeWithTag("add_product_fab").assertDoesNotExist()

        // Open Admin Login, try wrong password first
        composeTestRule.onNodeWithTag("admin_login_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_password_input").performTextInput("1234")
        composeTestRule.onNodeWithTag("admin_login_submit").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Incorrect password. Try again.").assertIsDisplayed()

        // Enter correct password 7088
        viewModel.updateLoginPassword("7088")
        composeTestRule.onNodeWithTag("admin_login_submit").performClick()
        composeTestRule.waitForIdle()

        // Admin Mode active: Logout and Add Product visible
        composeTestRule.onNodeWithTag("admin_logout_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("add_product_fab").assertIsDisplayed()

        // Add Product
        composeTestRule.onNodeWithTag("add_product_fab").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("editor_cat_ladies").performClick()
        composeTestRule.onNodeWithTag("editor_type_chappal").performClick()
        composeTestRule.onNodeWithTag("editor_article_input").performTextInput("MS-101")
        composeTestRule.onNodeWithTag("editor_brand_input").performTextInput("Walkmate")
        composeTestRule.onNodeWithTag("editor_colour_input").performTextInput("Tan")
        composeTestRule.onNodeWithTag("editor_rate_input").performTextInput("499")

        // Set sizes 7/1, 8/2, 9/1, 10/1, 11/2 -> Total Pairs: 7
        composeTestRule.onNodeWithTag("editor_size_plus_7").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("editor_size_plus_8").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("editor_size_plus_8").performClick()
        composeTestRule.onNodeWithTag("editor_size_plus_9").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("editor_size_plus_10").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("editor_size_plus_11").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("editor_size_plus_11").performClick()

        composeTestRule.onNodeWithTag("save_product_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodes(hasTestTag("save_product_button"))
                .fetchSemanticsNodes().isEmpty() &&
                composeTestRule.onAllNodes(hasText("Walkmate"))
                    .fetchSemanticsNodes().isNotEmpty()
        }

        // Verify saved product card displays specs, size stock format, and total pairs
        composeTestRule.onNodeWithText("Walkmate").assertIsDisplayed()
        composeTestRule.onNodeWithText("ART MS-101").assertIsDisplayed()
        composeTestRule.onNodeWithText("7/1 | 8/2 | 9/1 | 10/1 | 11/2").assertExists()
        composeTestRule.onNodeWithText("Total Pairs: 7").assertExists()

        // Test Search by Article No. / Brand
        composeTestRule.onNodeWithTag("search_input").performTextInput("MS-101")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Walkmate").assertIsDisplayed()

        composeTestRule.onNodeWithTag("clear_search_button").performClick()
        composeTestRule.waitForIdle()

        // Logout back to User Mode -> product remains visible, admin buttons disappear
        composeTestRule.onNodeWithTag("admin_logout_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_login_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("add_product_fab").assertDoesNotExist()
        composeTestRule.onNodeWithText("Walkmate").assertIsDisplayed()
    }

    @Test
    fun `admin product card stock plus minus and room persistence update total pairs`() {
        runBlocking {
            val sample = FootwearProduct(
                category = FootwearCategory.GENTS,
                type = FootwearType.SHOE,
                articleNo = "GN-205",
                brandName = "StridePro",
                colour = "Black",
                rate = 1299.0,
                sizeStocks = mapOf(
                    5 to 0,
                    6 to 0,
                    7 to 1,
                    8 to 2,
                    9 to 1,
                    10 to 1,
                    11 to 2,
                    12 to 0,
                ),
            )
            repository.saveProduct(sample)
            val saved = repository.allProducts.first().single()
            assertEquals("7/1 | 8/2 | 9/1 | 10/1 | 11/2", saved.sizeStockSummary())
            assertEquals(7, saved.totalPairs)

            // Adjust stock via repository (+1 on size 7, -1 on size 8)
            repository.adjustSizeStock(saved, size = 7, delta = 1)
            val afterPlus = repository.allProducts.first().single()
            assertEquals("7/2 | 8/2 | 9/1 | 10/1 | 11/2", afterPlus.sizeStockSummary())
            assertEquals(8, afterPlus.totalPairs)

            repository.adjustSizeStock(afterPlus, size = 8, delta = -1)
            val afterMinus = repository.allProducts.first().single()
            assertEquals("7/2 | 8/1 | 9/1 | 10/1 | 11/2", afterMinus.sizeStockSummary())
            assertEquals(7, afterMinus.totalPairs)

            // Render ProductCard in Admin Mode and verify controls
            composeTestRule.setContent {
                MyStyleTheme {
                    ProductCard(
                        product = afterMinus,
                        isAdminMode = true,
                        onPhotoClick = {},
                        onEditClick = {},
                        onDeleteClick = {},
                        onAdjustStock = { _, _ -> },
                    )
                }
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("StridePro").assertIsDisplayed()
            composeTestRule.onNodeWithText("7/2 | 8/1 | 9/1 | 10/1 | 11/2").assertIsDisplayed()
            composeTestRule.onNodeWithText("Total Pairs: 7").assertIsDisplayed()
            composeTestRule.onNodeWithTag("stock_plus_7").assertExists()
            composeTestRule.onNodeWithTag("stock_minus_7").assertExists()
            composeTestRule.onNodeWithTag("edit_product_${afterMinus.id}").assertExists()
            composeTestRule.onNodeWithTag("delete_product_${afterMinus.id}").assertExists()
        }
    }
}
