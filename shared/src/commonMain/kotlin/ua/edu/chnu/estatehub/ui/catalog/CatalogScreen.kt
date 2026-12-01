package ua.edu.chnu.estatehub.ui.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import org.jetbrains.compose.resources.stringResource
import ua.edu.chnu.estatehub.data.remote.ApiException
import ua.edu.chnu.estatehub.domain.model.Listing
import ua.edu.chnu.estatehub.resources.*
import ua.edu.chnu.estatehub.ui.adaptive.rememberAdaptiveInfo
import ua.edu.chnu.estatehub.ui.common.EmptyState
import ua.edu.chnu.estatehub.ui.details.DetailsIntent
import ua.edu.chnu.estatehub.ui.details.DetailsScreen
import ua.edu.chnu.estatehub.ui.details.DetailsState
import ua.edu.chnu.estatehub.ui.home.ListingCard

/**
 * Каталог оголошень із Paging 3 + адаптивний list-detail:
 *  - широкий екран (планшет, desktop, ландшафт): список і деталі поруч;
 *  - вузький екран: або список, або деталі зі стрілкою "Назад".
 */
@Composable
fun CatalogRoute(viewModel: CatalogViewModel) {
    val items = viewModel.listings.collectAsLazyPagingItems()
    val selected by viewModel.selected.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()
    val twoPane = rememberAdaptiveInfo().useTwoPane
    // один стан прокрутки на екран: позиція списку не губиться при перемиканні режимів
    val listState = rememberLazyListState()

    val details: @Composable (Listing, Boolean) -> Unit = { listing, showBack ->
        DetailsScreen(
            state = DetailsState(listing = listing, loaded = true, favoriteIds = favoriteIds),
            onIntent = { intent ->
                if (intent is DetailsIntent.ToggleFavorite) viewModel.toggleFavorite(listing.id)
            },
            onBack = viewModel::clearSelection,
            showBack = showBack,
        )
    }

    if (twoPane) {
        Row(modifier = Modifier.fillMaxSize()) {
            CatalogList(
                items = items,
                selectedId = selected?.id,
                favoriteIds = favoriteIds,
                onOpen = viewModel::select,
                onToggleFavorite = viewModel::toggleFavorite,
                listState = listState,
                modifier = Modifier.weight(0.42f).fillMaxHeight(),
            )
            VerticalDivider()
            Box(modifier = Modifier.weight(0.58f).fillMaxHeight()) {
                val listing = selected
                if (listing == null) {
                    EmptyState(
                        icon = Res.drawable.ic_home,
                        title = stringResource(Res.string.catalog_select_title),
                        text = stringResource(Res.string.catalog_select_hint),
                        modifier = Modifier.align(Alignment.Center),
                    )
                } else {
                    details(listing, false)
                }
            }
        }
    } else {
        val listing = selected
        if (listing == null) {
            CatalogList(
                items = items,
                selectedId = null,
                favoriteIds = favoriteIds,
                onOpen = viewModel::select,
                onToggleFavorite = viewModel::toggleFavorite,
                listState = listState,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            details(listing, true)
        }
    }
}

@Composable
private fun CatalogList(
    items: LazyPagingItems<Listing>,
    selectedId: Long?,
    favoriteIds: Set<Long>,
    onOpen: (Listing) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    listState: LazyListState,
    modifier: Modifier = Modifier,
) {
    val refresh = items.loadState.refresh
    val append = items.loadState.append

    LazyColumn(
        modifier = modifier,
        state = listState,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.catalog_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                // refresh() перезавантажує список з першої сторінки
                TextButton(onClick = { items.refresh() }) {
                    Text(stringResource(Res.string.catalog_refresh))
                }
            }
        }

        // Початкове завантаження / повне оновлення
        if (refresh is LoadState.Loading && items.itemCount == 0) {
            item(key = "refresh-loading") { LoadingItem(Modifier.fillParentMaxSize()) }
        }
        if (refresh is LoadState.Error) {
            item(key = "refresh-error") {
                ErrorItem(error = refresh.error, onRetry = { items.retry() })
            }
        }
        if (refresh is LoadState.NotLoading && items.itemCount == 0) {
            item(key = "empty") {
                EmptyState(
                    icon = Res.drawable.ic_search,
                    title = stringResource(Res.string.catalog_empty_title),
                    text = stringResource(Res.string.catalog_empty),
                )
            }
        }

        // Самі оголошення: стабільний ключ = id, тому Compose не перемальовує зайве й зберігає позицію
        items(
            count = items.itemCount,
            key = items.itemKey { it.id },
        ) { index ->
            val listing = items[index]
            if (listing != null) {
                ListingCard(
                    listing = listing,
                    isFavorite = listing.id in favoriteIds,
                    selected = listing.id == selectedId,
                    onToggleFavorite = { onToggleFavorite(listing.id) },
                    onClick = { onOpen(listing) },
                )
            }
        }

        // Підвантаження наступної сторінки
        if (append is LoadState.Loading) {
            item(key = "append-loading") { LoadingItem(Modifier.fillMaxWidth().padding(vertical = 16.dp)) }
        }
        if (append is LoadState.Error) {
            item(key = "append-error") {
                ErrorItem(error = append.error, onRetry = { items.retry() })
            }
        }
        if (append.endOfPaginationReached && items.itemCount > 0) {
            item(key = "end") {
                Text(
                    text = stringResource(Res.string.catalog_end),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun LoadingItem(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        CircularProgressIndicator(modifier = Modifier.size(32.dp))
    }
}

@Composable
private fun ErrorItem(error: Throwable, onRetry: () -> Unit) {
    val message = if (error is ApiException) {
        stringResource(Res.string.error_server)
    } else {
        stringResource(Res.string.error_network)
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
        )
        // retry() повторює саме ту сторінку, яка не завантажилась
        Button(onClick = onRetry) { Text(stringResource(Res.string.catalog_retry)) }
    }
}
