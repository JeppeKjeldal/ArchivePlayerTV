package com.archiveplayer.tv.features.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.Button
import androidx.tv.material3.Card
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.archiveplayer.tv.data.local.LibrarySection
import com.archiveplayer.tv.data.local.MediaItemEntity
import com.archiveplayer.tv.data.local.RecentlyWatchedItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LibraryScreen(
    libraryViewModel: LibraryViewModel = viewModel(),
    onNavigateToAddSource: () -> Unit,
    onNavigateToDirectAdd: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onItemClicked: (String) -> Unit
) {
    val profile by libraryViewModel.userProfile.collectAsState(initial = null)
    val sections by libraryViewModel.sections.collectAsState(initial = emptyList())
    val recentlyWatched by libraryViewModel.recentlyWatched.collectAsState(initial = emptyList())
    val searchQuery by libraryViewModel.searchQuery.collectAsState()
    val isSearching by libraryViewModel.isSearching.collectAsState()

    var contextMenuItem by remember { mutableStateOf<MediaItemEntity?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .padding(horizontal = 48.dp, vertical = 32.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isSearching) {
                    SearchBar(
                        query = searchQuery,
                        onQueryChange = { libraryViewModel.updateSearchQuery(it) }
                    )
                } else {
                    Column {
                        Text(
                            text = "Welcome back, ${profile?.profileName ?: "Guest"}",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Continue watching or browse your library",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF9CA3AF)
                        )
                    }
                }

                Row {
                    Button(
                        onClick = { libraryViewModel.toggleSearch() },
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(if (isSearching) "Cancel" else "Library Search")
                    }
                    Button(
                        onClick = onNavigateToDirectAdd,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text("Direct URL")
                    }
                    Button(
                        onClick = onNavigateToAddSource,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text("Archive Search")
                    }
                    Button(
                        onClick = onNavigateToSettings
                    ) {
                        Text("API Settings")
                    }
                }
            }

            Spacer(modifier = Modifier.height(48.dp))

            if (sections.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (searchQuery.isNotBlank()) {
                            Text(
                                text = "No matches found for \"$searchQuery\"",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Try a different search term",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color(0xFF9CA3AF)
                            )
                        } else {
                            Text(
                                text = "Your library is empty",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Start by adding some content from Archive.org",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color(0xFF9CA3AF)
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            Button(onClick = onNavigateToAddSource) {
                                Text("Add Content")
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(32.dp)
                ) {
                    if (recentlyWatched.isNotEmpty() && searchQuery.isBlank()) {
                        item {
                            RecentlyWatchedSection(
                                items = recentlyWatched,
                                onItemClicked = onItemClicked,
                                onItemLongClicked = { contextMenuItem = it }
                            )
                        }
                    }

                    items(
                        items = sections.filter { it.categoryName != "Recently Watched" },
                        key = { it.categoryName }
                    ) { section ->
                        CategorySection(
                            section = section,
                            onItemClicked = onItemClicked,
                            onItemLongClicked = { contextMenuItem = it }
                        )
                    }
                }
            }
        }

        contextMenuItem?.let { item ->
            LongPressTestOverlay(
                item = item,
                onDismiss = { contextMenuItem = null }
            )
        }
    }
}

@Composable
private fun LongPressTestOverlay(
    item: MediaItemEntity,
    onDismiss: () -> Unit
) {
    val closeFocusRequester = remember { FocusRequester() }

    LaunchedEffect(item.id) {
        closeFocusRequester.requestFocus()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .clickable(enabled = false, onClick = {}),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 360.dp, max = 560.dp)
                .background(Color(0xFF1F2937))
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Hold-nede virker!",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFFD1D5DB),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(28.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier.focusRequester(closeFocusRequester)
            ) {
                Text("Luk")
            }
        }
    }
}

@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(Color(0xFF1F2937))
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = "🔍",
            fontSize = 20.sp,
            modifier = Modifier.padding(end = 12.dp)
        )

        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = TextStyle(
                color = Color.White,
                fontSize = 18.sp
            ),
            cursorBrush = SolidColor(Color(0xFFE50914)),
            modifier = Modifier
                .width(400.dp)
                .background(Color.Transparent)
        )

        if (query.isNotEmpty()) {
            Text(
                text = "✕",
                color = Color(0xFF9CA3AF),
                fontSize = 20.sp,
                modifier = Modifier
                    .padding(start = 12.dp)
                    .clickable { onQueryChange("") }
                    .focusable()
            )
        }
    }
}

@Composable
private fun RecentlyWatchedSection(
    items: List<RecentlyWatchedItem>,
    onItemClicked: (String) -> Unit,
    onItemLongClicked: (MediaItemEntity) -> Unit
) {
    Column {
        Text(
            text = "RECENTLY WATCHED",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(items, key = { it.mediaItem.id }) { item ->
                RecentlyWatchedCard(
                    item = item,
                    onClick = { onItemClicked(item.mediaItem.archiveIdentifier) },
                    onLongClick = { onItemLongClicked(item.mediaItem) }
                )
            }
        }
    }
}

@Composable
private fun RecentlyWatchedCard(
    item: RecentlyWatchedItem,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val longPressModifier = Modifier.remoteLongPress(onLongClick = onLongClick)
    var consumedLongPress by remember { mutableStateOf(false) }

    Card(
        onClick = {
            if (consumedLongPress) {
                consumedLongPress = false
            } else {
                onClick()
            }
        },
        modifier = Modifier
            .width(160.dp)
            .then(longPressModifier)
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp &&
                    (event.key == Key.DirectionCenter || event.key == Key.Enter) &&
                    event.nativeKeyEvent.isLongPress
                ) {
                    consumedLongPress = true
                }
                false
            }
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
            ) {
                AsyncImage(
                    model = item.mediaItem.thumbnailUrl,
                    contentDescription = item.mediaItem.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF111827))
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .align(Alignment.BottomCenter)
                        .background(Color(0xFF000000))
                )

                if (item.mediaItem.durationSeconds > 0) {
                    val progress = (item.mediaItem.watchProgressSeconds.toFloat() / item.mediaItem.durationSeconds.toFloat())
                        .coerceIn(0f, 1f)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(6.dp)
                            .align(Alignment.BottomStart)
                            .background(Color(0xFFE50914))
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E3A8A))
                    .padding(12.dp)
            ) {
                Text(
                    text = item.mediaItem.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (item.seasonNumber != null && item.episodeNumber != null) {
                    Text(
                        text = "S${item.seasonNumber.toString().padStart(2, '0')}E${item.episodeNumber.toString().padStart(2, '0')}",
                        fontSize = 12.sp,
                        color = Color(0xFF9CA3AF),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                if (item.timeRemainingSeconds > 0) {
                    val minutes = (item.timeRemainingSeconds / 60).coerceAtLeast(1)

                    Text(
                        text = "${minutes}m left",
                        fontSize = 12.sp,
                        color = Color(0xFF9CA3AF),
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CategorySection(
    section: LibrarySection,
    onItemClicked: (String) -> Unit,
    onItemLongClicked: (MediaItemEntity) -> Unit
) {
    Column {
        Text(
            text = section.categoryName.uppercase(),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(end = 48.dp)
        ) {
            items(section.items, key = { it.id }) { item ->
                MediaCard(
                    item = item,
                    onClick = { onItemClicked(item.archiveIdentifier) },
                    onLongClick = { onItemLongClicked(item) }
                )
            }
        }
    }
}

@Composable
private fun MediaCard(
    item: MediaItemEntity,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var longPressJob by remember { mutableStateOf<Job?>(null) }
    var triggeredLongPress by remember { mutableStateOf(false) }

    Card(
        onClick = {
            if (triggeredLongPress) {
                triggeredLongPress = false
            } else {
                onClick()
            }
        },
        modifier = Modifier
            .width(160.dp)
            .onPreviewKeyEvent { event ->
                val isSelect = event.key == Key.DirectionCenter || event.key == Key.Enter
                if (!isSelect) return@onPreviewKeyEvent false

                when (event.type) {
                    KeyEventType.KeyDown -> {
                        if (event.nativeKeyEvent.repeatCount == 0 && longPressJob == null) {
                            triggeredLongPress = false
                            longPressJob = scope.launch {
                                delay(550L)
                                triggeredLongPress = true
                                onLongClick()
                            }
                        }
                        false
                    }
                    KeyEventType.KeyUp -> {
                        longPressJob?.cancel()
                        longPressJob = null
                        val wasTriggered = triggeredLongPress
                        if (wasTriggered) {
                            scope.launch {
                                delay(60L)
                                triggeredLongPress = false
                            }
                        }
                        wasTriggered
                    }
                    else -> false
                }
            }
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
            ) {
                AsyncImage(
                    model = item.thumbnailUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .background(Color(0xFF111827))
                )

                if (item.watchProgressSeconds > 0 && item.durationSeconds > 0) {
                    val progress = (item.watchProgressSeconds.toFloat() / item.durationSeconds.toFloat())
                        .coerceIn(0f, 1f)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(6.dp)
                            .align(Alignment.BottomStart)
                            .background(Color(0xFFE50914))
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E3A8A))
                    .padding(12.dp)
            ) {
                Text(
                    text = item.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun Modifier.remoteLongPress(onLongClick: () -> Unit): Modifier {
    val scope = rememberCoroutineScope()
    var longPressJob by remember { mutableStateOf<Job?>(null) }
    var triggeredLongPress by remember { mutableStateOf(false) }

    return this.onPreviewKeyEvent { event ->
        val isSelect = event.key == Key.DirectionCenter || event.key == Key.Enter
        if (!isSelect) return@onPreviewKeyEvent false

        when (event.type) {
            KeyEventType.KeyDown -> {
                if (event.nativeKeyEvent.repeatCount == 0 && longPressJob == null) {
                    triggeredLongPress = false
                    longPressJob = scope.launch {
                        delay(550L)
                        triggeredLongPress = true
                        onLongClick()
                    }
                }
                false
            }
            KeyEventType.KeyUp -> {
                longPressJob?.cancel()
                longPressJob = null
                val wasTriggered = triggeredLongPress
                if (wasTriggered) {
                    scope.launch {
                        delay(60L)
                        triggeredLongPress = false
                    }
                }
                wasTriggered
            }
            else -> false
        }
    }
}