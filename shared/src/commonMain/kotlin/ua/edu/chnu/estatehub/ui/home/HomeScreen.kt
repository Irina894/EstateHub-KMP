package ua.edu.chnu.estatehub.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ua.edu.chnu.estatehub.domain.model.Listing
import ua.edu.chnu.estatehub.domain.model.ListingCategory
import ua.edu.chnu.estatehub.navigation.Route
import ua.edu.chnu.estatehub.resources.*
import ua.edu.chnu.estatehub.ui.adaptive.rememberAdaptiveInfo
import ua.edu.chnu.estatehub.ui.catalog.CatalogRoute
import ua.edu.chnu.estatehub.ui.catalog.CatalogViewModel
import ua.edu.chnu.estatehub.ui.common.EmptyState
import ua.edu.chnu.estatehub.ui.common.OverlayIconButton
import ua.edu.chnu.estatehub.ui.settings.SettingsRoute
import ua.edu.chnu.estatehub.ui.settings.SettingsViewModel

/** Головний екран: нижня навігація (Пошук / Обрані / Налаштування). Вкладка зберігається у ViewModel. */
@Composable
fun HomeRoute(
    homeViewModel: HomeViewModel,
    catalogViewModel: CatalogViewModel,
    settingsViewModel: SettingsViewModel,
    onNavigate: (Route) -> Unit,
    onOpenDetails: (Long) -> Unit,
) {
    val state by homeViewModel.state.collectAsState()
    val twoPane = rememberAdaptiveInfo().useTwoPane
    val tabs = listOf(
        TabSpec(HomeTab.FEED, stringResource(Res.string.tab_catalog), Res.drawable.ic_home, Res.drawable.ic_home),
        TabSpec(HomeTab.SEARCH, stringResource(Res.string.tab_search), Res.drawable.ic_search, Res.drawable.ic_search),
        TabSpec(HomeTab.FAVORITES, stringResource(Res.string.tab_favorites), Res.drawable.ic_favorite_border, Res.drawable.ic_favorite),
        TabSpec(HomeTab.SETTINGS, stringResource(Res.string.tab_settings), Res.drawable.ic_tune, Res.drawable.ic_tune),
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        // вузький екран: нижня панель; широкий екран: бічна NavigationRail (див. нижче)
        bottomBar = {
            if (!twoPane) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    tabs.forEach { spec ->
                        TabItem(
                            selected = state.tab == spec.tab,
                            label = spec.label,
                            icon = spec.icon,
                            selectedIcon = spec.selectedIcon,
                            onClick = { homeViewModel.onIntent(HomeIntent.SelectTab(spec.tab)) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Row(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (twoPane) {
                NavigationRail(
                    modifier = Modifier.width(112.dp), // 80 dp за замовчуванням обрізає "Налаштування"
                    containerColor = MaterialTheme.colorScheme.surface,
                ) {
                    Spacer(Modifier.weight(1f))
                    tabs.forEach { spec ->
                        val selected = state.tab == spec.tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { homeViewModel.onIntent(HomeIntent.SelectTab(spec.tab)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.secondary,
                                selectedTextColor = MaterialTheme.colorScheme.secondary,
                                indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            icon = {
                                Icon(
                                    painter = painterResource(if (selected) spec.selectedIcon else spec.icon),
                                    contentDescription = null,
                                )
                            },
                            label = { Text(spec.label) },
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
            }
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                when (state.tab) {
                    HomeTab.FEED -> CatalogRoute(viewModel = catalogViewModel)
                    HomeTab.SEARCH -> SearchTab(state = state, onIntent = homeViewModel::onIntent, onOpen = onOpenDetails)
                    HomeTab.FAVORITES -> FavoritesTab(state = state, onIntent = homeViewModel::onIntent, onOpen = onOpenDetails)
                    HomeTab.SETTINGS -> SettingsRoute(viewModel = settingsViewModel, onNavigate = onNavigate)
                }
            }
        }
    }
}

private data class TabSpec(
    val tab: HomeTab,
    val label: String,
    val icon: DrawableResource,
    val selectedIcon: DrawableResource,
)

@Composable
private fun androidx.compose.foundation.layout.RowScope.TabItem(
    selected: Boolean,
    label: String,
    icon: DrawableResource,
    selectedIcon: DrawableResource,
    onClick: () -> Unit,
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.secondary,
            selectedTextColor = MaterialTheme.colorScheme.secondary,
            indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        icon = {
            Icon(
                painter = painterResource(if (selected) selectedIcon else icon),
                contentDescription = null,
            )
        },
        label = { Text(label) },
    )
}

@Composable
private fun SearchTab(state: HomeState, onIntent: (HomeIntent) -> Unit, onOpen: (Long) -> Unit) {
    val keyboard = LocalSoftwareKeyboardController.current

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 300.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = stringResource(Res.string.home_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                OutlinedTextField(
                    value = state.query,
                    onValueChange = { onIntent(HomeIntent.QueryChanged(it)) },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(stringResource(Res.string.home_search_hint)) },
                    leadingIcon = { Icon(painterResource(Res.drawable.ic_search), contentDescription = null) },
                    singleLine = true,
                    shape = CircleShape,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                )
                CategoryChips(selected = state.category, onSelect = { onIntent(HomeIntent.CategorySelected(it)) })
            }
        }

        if (state.listings.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyState(
                    icon = Res.drawable.ic_search,
                    title = stringResource(Res.string.home_empty_title),
                    text = stringResource(Res.string.home_empty),
                )
            }
        }

        items(state.listings, key = { it.id }) { listing ->
            ListingCard(
                listing = listing,
                isFavorite = listing.id in state.favoriteIds,
                onToggleFavorite = { onIntent(HomeIntent.ToggleFavorite(listing.id)) },
                onClick = { onOpen(listing.id) },
            )
        }
    }
}

@Composable
private fun FavoritesTab(state: HomeState, onIntent: (HomeIntent) -> Unit, onOpen: (Long) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 300.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                text = stringResource(Res.string.tab_favorites),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        if (state.favorites.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyState(
                    icon = Res.drawable.ic_favorite_border,
                    title = stringResource(Res.string.favorites_empty_title),
                    text = stringResource(Res.string.favorites_empty),
                )
            }
        }
        items(state.favorites, key = { it.id }) { listing ->
            ListingCard(
                listing = listing,
                isFavorite = true,
                onToggleFavorite = { onIntent(HomeIntent.ToggleFavorite(listing.id)) },
                onClick = { onOpen(listing.id) },
            )
        }
    }
}

@Composable
private fun CategoryChips(selected: ListingCategory?, onSelect: (ListingCategory?) -> Unit) {
    val entries = listOf<Pair<ListingCategory?, String>>(
        null to stringResource(Res.string.category_all),
        ListingCategory.APARTMENT to stringResource(Res.string.category_apartments),
        ListingCategory.HOUSE to stringResource(Res.string.category_houses),
        ListingCategory.LAND to stringResource(Res.string.category_land),
        ListingCategory.OFFICE to stringResource(Res.string.category_offices),
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(entries) { (category, label) ->
            FilterChip(
                selected = selected == category,
                onClick = { onSelect(category) },
                label = { Text(label) },
            )
        }
    }
}

@Composable
internal fun ListingCard(
    listing: Listing,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    selected: Boolean = false,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(184.dp)) {
            ListingImage(listing)
            OverlayIconButton(
                icon = if (isFavorite) Res.drawable.ic_favorite else Res.drawable.ic_favorite_border,
                contentDescription = stringResource(Res.string.tab_favorites),
                onClick = onToggleFavorite,
                modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                tint = if (isFavorite) MaterialTheme.colorScheme.secondary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = "$" + formatThousands(listing.priceUsd),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(Res.string.listing_per_sqm, "$" + formatThousands(listing.pricePerSqm)),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                )
            }
            Text(
                text = listing.address,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = listingMeta(listing),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun listingMeta(listing: Listing): String {
    val parts = mutableListOf<String>()
    listing.rooms?.let { parts += stringResource(Res.string.listing_rooms, it) }
    parts += stringResource(Res.string.listing_area, listing.areaM2)
    val floor = listing.floor
    val totalFloors = listing.totalFloors
    if (floor != null) {
        parts += stringResource(Res.string.listing_floor, floor)
    } else if (totalFloors != null) {
        parts += stringResource(Res.string.listing_floors, totalFloors)
    }
    listing.landAres?.let { parts += stringResource(Res.string.listing_land, it) }
    return parts.joinToString(" · ")
}

/** 85000 -> "85 000" (нерозривний пробіл). */
internal fun formatThousands(value: Int): String {
    val digits = value.toString()
    return buildString {
        digits.forEachIndexed { index, ch ->
            if (index > 0 && (digits.length - index) % 3 == 0) append(' ')
            append(ch)
        }
    }
}
