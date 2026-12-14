package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.media.AudioPlayerState
import com.example.domain.model.PlaylistItem
import com.example.domain.model.TrackItem
import com.example.ui.components.CosmicPillBadge
import com.example.ui.components.CosmicSectionHeader
import com.example.ui.components.GlassCard
import com.example.ui.theme.ColdWhite
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.CrimsonNebula
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LuminousBlue
import com.example.ui.theme.SoftIceMuted

@Composable
fun MusicScreen(
    playlists: List<PlaylistItem>,
    tracks: List<TrackItem>,
    audioState: AudioPlayerState,
    onPlayTrack: (TrackItem) -> Unit
) {
    var selectedPlaylistId by remember { mutableStateOf<String?>(null) }
    val filteredTracks = remember(tracks, selectedPlaylistId) {
        if (selectedPlaylistId == null) tracks else tracks.filter { it.playlistId == selectedPlaylistId }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 118.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CosmicSectionHeader(
                title = "Música",
                subtitle = "Melodías seleccionadas para acompañarte en cualquier sección."
            )
        }

        if (playlists.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedPlaylistId == null,
                            onClick = { selectedPlaylistId = null },
                            label = { Text("Todas (${tracks.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricBlue.copy(alpha = 0.35f),
                                selectedLabelColor = ColdWhite,
                                containerColor = DeepSapphire.copy(alpha = 0.45f),
                                labelColor = SoftIceMuted
                            )
                        )
                    }
                    items(playlists, key = { it.id }) { pl ->
                        FilterChip(
                            selected = selectedPlaylistId == pl.id,
                            onClick = { selectedPlaylistId = pl.id },
                            label = { Text(pl.title) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricBlue.copy(alpha = 0.35f),
                                selectedLabelColor = ColdWhite,
                                containerColor = DeepSapphire.copy(alpha = 0.45f),
                                labelColor = SoftIceMuted
                            )
                        )
                    }
                }
            }
        }

        if (filteredTracks.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_album_cosmic),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(120.dp)
                                .clip(RoundedCornerShape(18.dp))
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Aún no hay pistas disponibles en esta lista.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftIceMuted
                        )
                    }
                }
            }
        } else {
            items(filteredTracks, key = { it.id }) { track ->
                val isCurrent = audioState.currentTrack?.id == track.id
                GlassCard(
                    onClick = { onPlayTrack(track) },
                    glowHighlighted = isCurrent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("track_card_${track.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TrackArtworkBox(coverUrl = track.resolvedCoverUrl, sizeDp = 52)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ColdWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (track.isFeatured) {
                                    Spacer(Modifier.width(6.dp))
                                    CosmicPillBadge(text = "Principal")
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SoftIceMuted,
                                maxLines = 1
                            )
                        }
                        Icon(
                            imageVector = if (isCurrent && audioState.isPlaying) Icons.Default.GraphicEq else Icons.Default.PlayArrow,
                            contentDescription = "Reproducir ${track.title}",
                            tint = LuminousBlue
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MiniAudioPlayerBar(
    audioState: AudioPlayerState,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = audioState.currentTrack ?: return
    val progress = if (audioState.durationMs > 0) {
        (audioState.positionMs.toFloat() / audioState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    GlassCard(
        glowHighlighted = audioState.isPlaying,
        onClick = onExpand,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("mini_audio_player")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrackArtworkBox(coverUrl = track.resolvedCoverUrl, sizeDp = 42)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = ColdWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftIceMuted,
                    maxLines = 1
                )
            }
            IconButton(
                onClick = onTogglePlayPause,
                modifier = Modifier.testTag("mini_player_play_pause")
            ) {
                Icon(
                    imageVector = if (audioState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = stringResource(R.string.cd_play_pause),
                    tint = ColdWhite
                )
            }
            IconButton(
                onClick = onNext,
                modifier = Modifier.testTag("mini_player_next")
            ) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = stringResource(R.string.cd_next_track),
                    tint = LuminousBlue
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { progress },
            color = LuminousBlue,
            trackColor = DeepSapphire,
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .clip(CircleShape)
        )
    }
}

@Composable
fun FullMusicPlayerDialog(
    audioState: AudioPlayerState,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Int) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleRepeat: () -> Unit,
    onDismiss: () -> Unit
) {
    val track = audioState.currentTrack ?: return
    val duration = audioState.durationMs.coerceAtLeast(1)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CosmicVoid.copy(alpha = 0.96f))
                .safeDrawingPadding()
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CosmicPillBadge(text = "Reproduciendo")
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Minimizar reproductor", tint = ColdWhite)
                    }
                }

                Spacer(Modifier.height(24.dp))

                TrackArtworkBox(coverUrl = track.resolvedCoverUrl, sizeDp = 240, cornerDp = 26)

                Spacer(Modifier.height(24.dp))

                Text(
                    text = track.title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = ColdWhite,
                    maxLines = 1
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodyLarge,
                    color = LuminousBlue
                )

                if (!audioState.errorMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(audioState.errorMessage, style = MaterialTheme.typography.bodyMedium, color = CrimsonNebula)
                }

                Spacer(Modifier.height(24.dp))

                Slider(
                    value = audioState.positionMs.coerceIn(0, duration).toFloat(),
                    onValueChange = { onSeek(it.toInt()) },
                    valueRange = 0f..duration.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = LuminousBlue,
                        activeTrackColor = ElectricBlue,
                        inactiveTrackColor = DeepSapphire
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(formatMillis(audioState.positionMs), style = MaterialTheme.typography.labelMedium, color = SoftIceMuted)
                    Text(formatMillis(audioState.durationMs), style = MaterialTheme.typography.labelMedium, color = SoftIceMuted)
                }

                Spacer(Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onToggleRepeat) {
                        Icon(
                            imageVector = if (audioState.repeatCurrent) Icons.Default.RepeatOne else Icons.Default.Repeat,
                            contentDescription = "Repetir",
                            tint = if (audioState.repeatCurrent) LuminousBlue else SoftIceMuted
                        )
                    }
                    IconButton(onClick = onPrevious, modifier = Modifier.size(52.dp)) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = stringResource(R.string.cd_prev_track), tint = ColdWhite, modifier = Modifier.size(34.dp))
                    }
                    GlassCard(
                        glowHighlighted = true,
                        onClick = onTogglePlayPause,
                        shape = CircleShape,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Icon(
                            imageVector = if (audioState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_pause),
                            tint = ColdWhite,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(52.dp)) {
                        Icon(Icons.Default.SkipNext, contentDescription = stringResource(R.string.cd_next_track), tint = ColdWhite, modifier = Modifier.size(34.dp))
                    }
                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = SoftIceMuted.copy(alpha = 0.5f))
                }

                Spacer(Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Volumen", tint = LuminousBlue)
                    Spacer(Modifier.width(10.dp))
                    Slider(
                        value = audioState.volume,
                        onValueChange = onVolumeChange,
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = ColdWhite,
                            activeTrackColor = LuminousBlue,
                            inactiveTrackColor = DeepSapphire
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackArtworkBox(coverUrl: String?, sizeDp: Int, cornerDp: Int = 14) {
    SubcomposeAsyncImage(
        model = coverUrl,
        contentDescription = "Portada del álbum",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(cornerDp.dp)),
        error = {
            Image(
                painter = painterResource(id = R.drawable.img_album_cosmic),
                contentDescription = "Portada cósmica",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    )
}

private fun formatMillis(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return "%02d:%02d".format(min, sec)
}
