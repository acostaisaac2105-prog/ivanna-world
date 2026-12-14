package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.media.AudioPlayerState
import com.example.domain.security.DomainSecurityGuards
import com.example.ui.components.BioluminescentFlowerArtwork
import com.example.ui.components.CosmicPillBadge
import com.example.ui.components.CosmicUniverseBackground
import com.example.ui.components.FlowerSpecies
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.FullMusicPlayerDialog
import com.example.ui.screens.GardenScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LettersScreen
import com.example.ui.screens.MemoriesScreen
import com.example.ui.screens.MiniAudioPlayerBar
import com.example.ui.screens.MusicScreen
import com.example.ui.screens.MySpaceScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SurprisesScreen
import com.example.ui.screens.admin.AdminPanelScreen
import com.example.ui.theme.AmberStarlight
import com.example.ui.theme.ColdWhite
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorderDim
import com.example.ui.theme.LuminousBlue
import com.example.ui.theme.NocturnalBlue
import com.example.ui.theme.SoftIceMuted
import com.example.ui.viewmodel.AppDestination
import com.example.ui.viewmodel.IvannaViewModel
import com.example.ui.viewmodel.UniverseUiState
import kotlinx.coroutines.launch

private data class DrawerNavItem(
    val destination: AppDestination,
    val label: String,
    val icon: ImageVector
)

@Composable
fun IvannaAppShell(
    uiState: UniverseUiState,
    audioState: AudioPlayerState,
    viewModel: IvannaViewModel
) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var expandFullPlayer by remember { mutableStateOf(false) }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppDestination.HOME.route

    val canShowAdmin = DomainSecurityGuards.canAccessAdminPanel(
        role = uiState.session?.role ?: com.example.domain.model.UserRole.USER,
        isOfflineMode = uiState.isOfflineFallback
    )

    val navItems = remember(uiState.appSettings.modulesVisibility, canShowAdmin) {
        val mods = uiState.appSettings.modulesVisibility
        buildList {
            add(DrawerNavItem(AppDestination.HOME, "Inicio", Icons.Default.Home))
            if (mods.letters || canShowAdmin) add(DrawerNavItem(AppDestination.LETTERS, "Cartas", Icons.Default.MailOutline))
            if (mods.memories || canShowAdmin) add(DrawerNavItem(AppDestination.MEMORIES, "Recuerdos", Icons.Default.PhotoLibrary))
            if (mods.garden || canShowAdmin) add(DrawerNavItem(AppDestination.GARDEN, "Jardín virtual", Icons.Default.LocalFlorist))
            if (mods.surprises || canShowAdmin) add(DrawerNavItem(AppDestination.SURPRISES, "Sorpresas", Icons.Default.CardGiftcard))
            if (mods.music || canShowAdmin) add(DrawerNavItem(AppDestination.MUSIC, "Música", Icons.Default.MusicNote))
            if (mods.calendar || canShowAdmin) add(DrawerNavItem(AppDestination.CALENDAR, "Calendario especial", Icons.Default.CalendarMonth))
            add(DrawerNavItem(AppDestination.MY_SPACE, "Mi espacio", Icons.Default.Favorite))
            add(DrawerNavItem(AppDestination.SETTINGS, "Configuración", Icons.Default.Settings))
            if (canShowAdmin) {
                add(DrawerNavItem(AppDestination.ADMIN, "Panel de Isaac", Icons.Default.AdminPanelSettings))
            }
        }
    }

    val navigateTo: (AppDestination) -> Unit = { dest ->
        scope.launch { drawerState.close() }
        if (currentRoute != dest.route) {
            navController.navigate(dest.route) {
                popUpTo(AppDestination.HOME.route) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    LaunchedEffect(uiState.statusBanner) {
        val msg = uiState.statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    CosmicUniverseBackground {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = true,
            drawerContent = {
                ModalDrawerSheet(
                    drawerContainerColor = NocturnalBlue.copy(alpha = 0.96f),
                    drawerContentColor = ColdWhite,
                    modifier = Modifier.width(300.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .safeDrawingPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BioluminescentFlowerArtwork(
                                species = FlowerSpecies.LOTO_ESTELAR,
                                isDiscovered = true,
                                size = 46.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = uiState.appSettings.appTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ColdWhite
                                )
                                Text(
                                    text = uiState.appSettings.welcomeSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LuminousBlue
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        HorizontalDivider(color = GlassBorderDim)
                        Spacer(Modifier.height(10.dp))

                        navItems.forEach { item ->
                            val selected = currentRoute == item.destination.route
                            NavigationDrawerItem(
                                label = { Text(item.label) },
                                selected = selected,
                                onClick = { navigateTo(item.destination) },
                                icon = {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = ElectricBlue.copy(alpha = 0.28f),
                                    selectedIconColor = LuminousBlue,
                                    selectedTextColor = ColdWhite,
                                    unselectedContainerColor = Color.Transparent,
                                    unselectedIconColor = SoftIceMuted,
                                    unselectedTextColor = SoftIceMuted
                                ),
                                modifier = Modifier
                                    .padding(vertical = 2.dp)
                                    .testTag("drawer_item_${item.destination.route}")
                            )
                        }
                    }
                }
            }
        ) {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = DeepSapphire,
                            contentColor = ColdWhite
                        )
                    }
                },
                topBar = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("open_drawer_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Menu,
                                    contentDescription = stringResource(R.string.cd_open_menu),
                                    tint = ColdWhite
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = navItems.firstOrNull { it.destination.route == currentRoute }?.label
                                    ?: uiState.appSettings.appTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = ColdWhite
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (uiState.isOfflineFallback) {
                                CosmicPillBadge(text = "Sin conexión", color = AmberStarlight)
                                Spacer(Modifier.width(6.dp))
                            } else if (canShowAdmin) {
                                CosmicPillBadge(text = "ADMIN", color = LuminousBlue)
                                Spacer(Modifier.width(4.dp))
                            }
                            IconButton(onClick = { viewModel.refreshUniverse() }) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = stringResource(R.string.action_refresh),
                                    tint = LuminousBlue,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = AppDestination.HOME.route,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(AppDestination.HOME.route) {
                            HomeScreen(uiState = uiState, onNavigate = navigateTo)
                        }
                        composable(AppDestination.LETTERS.route) {
                            LettersScreen(
                                letters = uiState.letters,
                                onToggleFavorite = viewModel::toggleLetterFavorite
                            )
                        }
                        composable(AppDestination.MEMORIES.route) {
                            MemoriesScreen(
                                albums = uiState.albums,
                                memories = uiState.memories,
                                onToggleFavorite = viewModel::toggleMemoryFavorite
                            )
                        }
                        composable(AppDestination.GARDEN.route) {
                            GardenScreen(
                                flowers = uiState.flowers,
                                onDiscoverFlower = viewModel::discoverFlower
                            )
                        }
                        composable(AppDestination.SURPRISES.route) {
                            SurprisesScreen(
                                surprises = uiState.surprises,
                                riddleFeedback = uiState.riddleFeedback,
                                isOfflineFallback = uiState.isOfflineFallback,
                                onSubmitRiddle = viewModel::submitSurpriseRiddle
                            )
                        }
                        composable(AppDestination.MUSIC.route) {
                            MusicScreen(
                                playlists = uiState.playlists,
                                tracks = uiState.tracks,
                                audioState = audioState,
                                onPlayTrack = viewModel::playTrack
                            )
                        }
                        composable(AppDestination.CALENDAR.route) {
                            CalendarScreen(uiState = uiState)
                        }
                        composable(AppDestination.MY_SPACE.route) {
                            MySpaceScreen(uiState = uiState)
                        }
                        composable(AppDestination.SETTINGS.route) {
                            SettingsScreen(
                                uiState = uiState,
                                onUpdatePreferences = viewModel::updateUserPreferences,
                                onRefreshSync = viewModel::refreshUniverse,
                                onSignOut = viewModel::signOut
                            )
                        }
                        composable(AppDestination.ADMIN.route) {
                            AdminPanelScreen(uiState = uiState, viewModel = viewModel)
                        }
                    }

                    // Persistent bottom mini player above navigation bar
                    if (audioState.currentTrack != null) {
                        MiniAudioPlayerBar(
                            audioState = audioState,
                            onTogglePlayPause = { viewModel.audioController.togglePlayPause() },
                            onNext = { viewModel.audioController.nextTrack() },
                            onExpand = { expandFullPlayer = true },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }
    }

    if (expandFullPlayer && audioState.currentTrack != null) {
        FullMusicPlayerDialog(
            audioState = audioState,
            onTogglePlayPause = { viewModel.audioController.togglePlayPause() },
            onNext = { viewModel.audioController.nextTrack() },
            onPrevious = { viewModel.audioController.previousTrack() },
            onSeek = { viewModel.audioController.seekTo(it) },
            onVolumeChange = { vol ->
                viewModel.audioController.setVolume(vol)
                viewModel.updateUserPreferences(uiState.userPreferences.copy(musicVolume = vol))
            },
            onToggleRepeat = { viewModel.audioController.toggleRepeat() },
            onDismiss = { expandFullPlayer = false }
        )
    }
}
