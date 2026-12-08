package ua.edu.chnu.estatehub.ui.saved

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ua.edu.chnu.estatehub.domain.model.Listing
import ua.edu.chnu.estatehub.domain.model.RealtorListings
import ua.edu.chnu.estatehub.resources.*
import ua.edu.chnu.estatehub.ui.adaptive.rememberAdaptiveInfo
import ua.edu.chnu.estatehub.ui.common.EmptyState
import ua.edu.chnu.estatehub.ui.details.DetailsIntent
import ua.edu.chnu.estatehub.ui.details.DetailsScreen
import ua.edu.chnu.estatehub.ui.details.DetailsState
import ua.edu.chnu.estatehub.ui.home.ListingCard

/**
 * Сторінка 2: дані з локальної БД Room.
 *  - "Збережені оголошення": запит 1:1 (оголошення + розширений опис);
 *  - "Рієлтори": запит 1:N (рієлтор + його збережені оголошення).
 * Адаптивність як у каталозі: на широкому екрані список і деталі поруч, на вузькому - по черзі.
 */
@Composable
fun SavedRoute(viewModel: SavedViewModel) {
    val saved by viewModel.saved.collectAsState()
    val realtors by viewModel.realtors.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()
    val selected by viewModel.selected.collectAsState()
    val twoPane = rememberAdaptiveInfo().useTwoPane

    val details: @Composable (Listing, Boolean) -> Unit = { listing, showBack ->
        DetailsScreen(
            state = DetailsState(listing = listing, loaded = true, favoriteIds = favoriteIds),
            onIntent = { intent ->
                if (intent is DetailsIntent.ToggleFavorite) viewModel.toggleFavorite(listing)
            },
            onBack = viewModel::clearSelection,
            showBack = showBack,
        )
    }
    val list: @Composable (Modifier) -> Unit = { modifier ->
        SavedList(
            saved = saved,
            realtors = realtors,
            selectedId = selected?.id,
            onOpen = viewModel::select,
            onToggle = viewModel::toggleFavorite,
            modifier = modifier,
        )
    }

    if (twoPane) {
        Row(modifier = Modifier.fillMaxSize()) {
            list(Modifier.weight(0.42f).fillMaxHeight())
            VerticalDivider()
            Box(modifier = Modifier.weight(0.58f).fillMaxHeight()) {
                val listing = selected
                if (listing == null) {
                    EmptyState(
                        icon = Res.drawable.ic_favorite_border,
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
        if (listing == null) list(Modifier.fillMaxSize()) else details(listing, true)
    }
}

@Composable
private fun SavedList(
    saved: List<Listing>?,
    realtors: List<RealtorListings>,
    selectedId: Long?,
    onOpen: (Listing) -> Unit,
    onToggle: (Listing) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "header") {
            Text(
                text = stringResource(Res.string.saved_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        when {
            saved == null -> item(key = "loading") {
                Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            saved.isEmpty() -> item(key = "empty") {
                EmptyState(
                    icon = Res.drawable.ic_favorite_border,
                    title = stringResource(Res.string.saved_empty_title),
                    text = stringResource(Res.string.saved_empty),
                )
            }
            else -> items(saved, key = { "listing-${it.id}" }) { listing ->
                ListingCard(
                    listing = listing,
                    isFavorite = true, // усе, що тут, уже в БД
                    selected = listing.id == selectedId,
                    onToggleFavorite = { onToggle(listing) },
                    onClick = { onOpen(listing) },
                )
            }
        }

        if (realtors.isNotEmpty()) {
            item(key = "realtors-header") {
                Text(
                    text = stringResource(Res.string.saved_realtors_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            items(realtors, key = { "realtor-${it.realtor.phone}" }) { RealtorCard(it) }
        }
    }
}

/** Результат запиту 1:N: рієлтор і адреси його збережених оголошень. */
@Composable
private fun RealtorCard(item: RealtorListings) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = item.realtor.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = item.realtor.phone,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(Res.string.saved_realtor_count, item.listings.size),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary,
            )
            item.listings.forEach { listing ->
                Text(
                    text = "• ${listing.address}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
