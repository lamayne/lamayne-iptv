package com.lamayne.iptv.tv.ui

import com.lamayne.iptv.tv.data.Channel
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lamayne.iptv.tv.MainViewModel
import com.lamayne.iptv.tv.R
import com.lamayne.iptv.tv.Tab
import com.lamayne.iptv.tv.data.MediaKind

@Composable
fun LiveTab(viewModel: MainViewModel) {
    val hidden by viewModel.hiddenLive.collectAsStateWithLifecycle()
    val epgMap by viewModel.epgMap.collectAsStateWithLifecycle()
    val favorites by viewModel.favChannels.collectAsStateWithLifecycle()
    val recent by viewModel.recentChannels.collectAsStateWithLifecycle()
    val results by viewModel.searchChannels.collectAsStateWithLifecycle()
    val favoriteIds = remember(favorites) { favorites.map { it.id }.toSet() }
    val epgVersion by viewModel.epgVersion.collectAsStateWithLifecycle()

    BrowsePage(
        viewModel = viewModel,
        kind = MediaKind.LIVE,
        controller = viewModel.live,
        hidden = hidden,
        favorites = favorites,
        recent = recent,
        searchResults = results,
        idOf = { it.id },
        categoryIdOf = { it.categoryId },
        panelTitle = R.string.live_categories,
        countFormat = R.string.live_count,
        searchHint = R.string.search_hint_live,
        onSelectCategory = { viewModel.selectLiveCategory(it) },
        onRetry = { viewModel.retry(Tab.LIVE) },
    ) { list, ctx ->
        val listState = rememberLazyListState(initialFirstVisibleItemIndex = ctx.startIndex)
        val grabbedIndex = ctx.grabbedId?.let { id -> list.indexOfFirst { it.id == id } } ?: -1

        // The channel that was moved stays on screen.
        LaunchedEffect(grabbedIndex) { if (grabbedIndex >= 0) listState.keepVisible(grabbedIndex) }

        val keyOf: (Int, Channel) -> Any = { _, channel -> channel.id }
        val itemKey = if (ctx.keyed) keyOf else null

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(list, key = itemKey) { index, channel ->
                // Each visible line asks for its own programme (3 at a time).
                LaunchedEffect(channel.id, epgVersion) { viewModel.requestEpg(channel) }

                val row: @Composable () -> Unit = {
                    ChannelRow(
                        channel = channel,
                        epg = epgMap[channel.id],
                        favorite = favoriteIds.contains(channel.id),
                        focusRequester = if (index == ctx.startIndex) ctx.firstFocus else null,
                        category = if (ctx.searching) ctx.categoryOf(channel) else null,
                        onLongClick = { viewModel.toggleFavorite(channel) },
                        onClick = { viewModel.playLive(channel, list) },
                    )
                }

                if (ctx.keyed) {
                    ReorderFrame(
                        corner = 14.dp,
                        reorder = ctx.reorder,
                        grabbed = ctx.grabbedId == channel.id,
                        anyGrabbed = ctx.grabbedId != null,
                        grid = false,
                        onGrab = { ctx.onGrab(channel.id) },
                        onDrop = ctx.onDrop,
                        onMove = { _, dy ->
                            // The list keeps its place and the row moves inside it. (Without this the list
                            // follows the row, and it is the others that seem to move.)
                            listState.requestScrollToItem(
                                listState.firstVisibleItemIndex,
                                listState.firstVisibleItemScrollOffset,
                            )
                            ctx.onMove(channel.id, dy)
                        },
                        modifier = Modifier.fillMaxWidth().animateItem(),
                    ) { row() }
                } else {
                    row()
                }
            }
        }
    }
}
