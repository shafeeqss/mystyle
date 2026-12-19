package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.FootwearCategory
import com.example.ui.components.AdminLoginDialog
import com.example.ui.components.DeleteConfirmDialog
import com.example.ui.components.ProductCard
import com.example.ui.components.ProductEditorSheet
import com.example.ui.components.ProductPhotoPreviewDialog
import com.example.ui.components.TopHeaderAndSearch

@Composable
fun MyStyleApp(
    viewModel: MyStyleViewModel,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val footerUrl = stringResource(R.string.footer_url)

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopHeaderAndSearch(
                    isAdminMode = uiState.isAdminMode,
                    selectedCategory = uiState.selectedCategory,
                    categoryCounts = uiState.categoryProductCounts,
                    categoryTotalPairs = uiState.categoryTotalPairs,
                    searchQuery = uiState.searchQuery,
                    onSearchQueryChange = viewModel::updateSearchQuery,
                    onSelectCategory = viewModel::selectCategory,
                    onAdminLoginClick = viewModel::openAdminLogin,
                    onLogoutClick = viewModel::logoutAdmin,
                )
            },
            floatingActionButton = {
                AnimatedVisibility(
                    visible = uiState.isAdminMode,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    ExtendedFloatingActionButton(
                        onClick = viewModel::openAddProduct,
                        modifier = Modifier
                            .heightIn(min = 56.dp)
                            .testTag("add_product_fab"),
                        shape = RoundedCornerShape(18.dp),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                            )
                        },
                        text = {
                            Text(
                                text = stringResource(R.string.add_product),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        },
                    )
                }
            },
            bottomBar = {
                FooterBar(
                    onClick = {
                        runCatching {
                            uriHandler.openUri(footerUrl)
                        }.onFailure {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(footerUrl))
                            context.startActivity(intent)
                        }
                    },
                )
            },
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                val isWide = maxWidth >= 680.dp
                val bottomListSpace = if (uiState.isAdminMode) 96.dp else 20.dp

                when {
                    uiState.isLoading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    uiState.filteredProducts.isEmpty() -> {
                        EmptyCatalogState(
                            selectedCategory = uiState.selectedCategory,
                            hasSearchQuery = uiState.searchQuery.isNotBlank(),
                            isAdminMode = uiState.isAdminMode,
                            onAddClick = viewModel::openAddProduct,
                        )
                    }

                    isWide -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("product_grid"),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = bottomListSpace,
                            ),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(
                                items = uiState.filteredProducts,
                                key = { it.id },
                            ) { product ->
                                ProductCard(
                                    product = product,
                                    isAdminMode = uiState.isAdminMode,
                                    onPhotoClick = { viewModel.openPhotoPreview(product) },
                                    onEditClick = { viewModel.openEditProduct(product) },
                                    onDeleteClick = { viewModel.requestDeleteProduct(product) },
                                    onAdjustStock = { size, delta ->
                                        viewModel.adjustStock(product, size, delta)
                                    },
                                )
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("product_list"),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = bottomListSpace,
                            ),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(
                                items = uiState.filteredProducts,
                                key = { it.id },
                            ) { product ->
                                ProductCard(
                                    product = product,
                                    isAdminMode = uiState.isAdminMode,
                                    onPhotoClick = { viewModel.openPhotoPreview(product) },
                                    onEditClick = { viewModel.openEditProduct(product) },
                                    onDeleteClick = { viewModel.requestDeleteProduct(product) },
                                    onAdjustStock = { size, delta ->
                                        viewModel.adjustStock(product, size, delta)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Admin Login Password Dialog
        if (uiState.showLoginDialog) {
            AdminLoginDialog(
                password = uiState.loginPassword,
                isError = uiState.loginError,
                onPasswordChange = viewModel::updateLoginPassword,
                onSubmit = viewModel::submitAdminLogin,
                onDismiss = viewModel::dismissAdminLogin,
            )
        }

        // Delete Confirmation Dialog
        uiState.productPendingDelete?.let { product ->
            DeleteConfirmDialog(
                product = product,
                onConfirm = viewModel::confirmDeleteProduct,
                onDismiss = viewModel::dismissDeleteDialog,
            )
        }

        // Photo Zoom Preview Dialog
        uiState.previewProduct?.let { product ->
            ProductPhotoPreviewDialog(
                product = product,
                onDismiss = viewModel::dismissPhotoPreview,
            )
        }

        // Full-Screen Add / Edit Product Form (Admin Only)
        uiState.editorState?.let { editor ->
            ProductEditorSheet(
                state = editor,
                onDismiss = viewModel::dismissEditor,
                onPhotoPicked = viewModel::onEditorPhotoPicked,
                onPhotoRemoved = viewModel::onEditorPhotoRemoved,
                onCategorySelected = viewModel::onEditorCategorySelected,
                onTypeSelected = viewModel::onEditorTypeSelected,
                onArticleChanged = viewModel::onEditorArticleChanged,
                onBrandChanged = viewModel::onEditorBrandChanged,
                onColourChanged = viewModel::onEditorColourChanged,
                onRateChanged = viewModel::onEditorRateChanged,
                onSizeChanged = viewModel::onEditorSizeChanged,
                onSizeDelta = viewModel::onEditorSizeDelta,
                onSave = viewModel::saveEditorProduct,
            )
        }
    }
}

@Composable
private fun EmptyCatalogState(
    selectedCategory: FootwearCategory,
    hasSearchQuery: Boolean,
    isAdminMode: Boolean,
    onAddClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 400.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (hasSearchQuery) {
                Icon(
                    imageVector = Icons.Filled.SearchOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(64.dp),
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.img_empty_rack_1797500332258),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(20.dp)),
                    contentScale = ContentScale.Crop,
                )
            }

            Text(
                text = if (hasSearchQuery) {
                    stringResource(R.string.empty_search_title)
                } else {
                    stringResource(R.string.empty_category_title, selectedCategory.label)
                },
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )

            Text(
                text = when {
                    hasSearchQuery -> stringResource(R.string.empty_search_hint)
                    isAdminMode -> stringResource(R.string.empty_category_admin_hint)
                    else -> stringResource(R.string.empty_category_user_hint)
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            if (!hasSearchQuery && isAdminMode) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onAddClick,
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .testTag("empty_add_product_button"),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.add_product),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun FooterBar(
    onClick: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("footer_shafeeqss"),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.footer_credit),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = TextDecoration.Underline,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = stringResource(R.string.footer_url),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
