package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.domain.model.AlbumItem
import com.example.domain.model.MemoryItem
import com.example.ui.components.CosmicPillBadge
import com.example.ui.components.CosmicSectionHeader
import com.example.ui.components.GlassCard
import com.example.ui.theme.ColdWhite
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LuminousBlue
import com.example.ui.theme.SoftIceMuted
import kotlinx.coroutines.launch

@Composable
fun MemoriesScreen(
    albums: List<AlbumItem>,
    memories: List<MemoryItem>,
    onToggleFavorite: (MemoryItem) -> Unit
) {
    var selectedAlbumId by remember { mutableStateOf<String?>(null) }
    var lightboxStartIndex by remember { mutableStateOf<Int?>(null) }

    val filteredMemories = remember(memories, selectedAlbumId) {
        if (selectedAlbumId == null) memories else memories.filter { it.albumId == selectedAlbumId }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        CosmicSectionHeader(
            title = "Recuerdos",
            subtitle = "Álbumes e instantes guardados bajo nuestro cielo."
        )

        Spacer(Modifier.height(12.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = selectedAlbumId == null,
                    onClick = { selectedAlbumId = null },
                    label = { Text("Todos (${memories.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlue.copy(alpha = 0.35f),
                        selectedLabelColor = ColdWhite,
                        containerColor = DeepSapphire.copy(alpha = 0.45f),
                        labelColor = SoftIceMuted
                    )
                )
            }
            items(albums, key = { it.id }) { album ->
                FilterChip(
                    selected = selectedAlbumId == album.id,
                    onClick = { selectedAlbumId = album.id },
                    label = { Text(album.title) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlue.copy(alpha = 0.35f),
                        selectedLabelColor = ColdWhite,
                        containerColor = DeepSapphire.copy(alpha = 0.45f),
                        labelColor = SoftIceMuted
                    )
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        if (filteredMemories.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_memory_celestial),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(Modifier.height(14.dp))
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = LuminousBlue)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Aún no hay recuerdos en este álbum.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftIceMuted
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 152.dp),
                contentPadding = PaddingValues(bottom = 104.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(filteredMemories, key = { _, m -> m.id }) { index, memory ->
                    GlassCard(
                        onClick = { lightboxStartIndex = index },
                        contentPadding = PaddingValues(10.dp),
                        modifier = Modifier.testTag("memory_card_${memory.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(14.dp))
                        ) {
                            SubcomposeAsyncImage(
                                model = memory.resolvedImageUrl,
                                contentDescription = memory.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                                error = {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_memory_celestial),
                                        contentDescription = memory.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            )
                            IconButton(
                                onClick = { onToggleFavorite(memory) },
                                modifier = Modifier.align(Alignment.TopEnd)
                            ) {
                                Icon(
                                    imageVector = if (memory.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = "Favorito",
                                    tint = if (memory.isFavorite) LuminousBlue else ColdWhite
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = memory.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = ColdWhite,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = memory.memoryDate.take(10),
                            style = MaterialTheme.typography.labelSmall,
                            color = SoftIceMuted
                        )
                    }
                }
            }
        }
    }

    val startIdx = lightboxStartIndex
    if (startIdx != null && filteredMemories.isNotEmpty()) {
        MemoryLightboxDialog(
            memories = filteredMemories,
            initialIndex = startIdx.coerceIn(0, filteredMemories.lastIndex),
            onToggleFavorite = onToggleFavorite,
            onDismiss = { lightboxStartIndex = null }
        )
    }
}

@Composable
private fun MemoryLightboxDialog(
    memories: List<MemoryItem>,
    initialIndex: Int,
    onToggleFavorite: (MemoryItem) -> Unit,
    onDismiss: () -> Unit
) {
    val pagerState = rememberPagerState(initialPage = initialIndex, pageCount = { memories.size })
    val scope = rememberCoroutineScope()
    val activeMemory = memories[pagerState.currentPage]

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CosmicVoid.copy(alpha = 0.97f))
                .safeDrawingPadding()
                .padding(14.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CosmicPillBadge(
                        text = "${pagerState.currentPage + 1} / ${memories.size} • ${activeMemory.category}"
                    )
                    Row {
                        IconButton(onClick = { onToggleFavorite(activeMemory) }) {
                            Icon(
                                imageVector = if (activeMemory.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Favorito",
                                tint = LuminousBlue
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Cerrar vista ampliada", tint = ColdWhite)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        val item = memories[page]
                        SubcomposeAsyncImage(
                            model = item.resolvedImageUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(18.dp)),
                            error = {
                                Image(
                                    painter = painterResource(id = R.drawable.img_memory_celestial),
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        )
                    }

                    if (pagerState.currentPage > 0) {
                        IconButton(
                            onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Foto anterior",
                                tint = ColdWhite,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    if (pagerState.currentPage < memories.lastIndex) {
                        IconButton(
                            onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Foto siguiente",
                                tint = ColdWhite,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(activeMemory.title, style = MaterialTheme.typography.titleMedium, color = ColdWhite)
                        Text(activeMemory.memoryDate.take(10), style = MaterialTheme.typography.labelMedium, color = LuminousBlue)
                    }
                    if (activeMemory.description.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(activeMemory.description, style = MaterialTheme.typography.bodyMedium, color = SoftIceMuted)
                    }
                }
            }
        }
    }
}
