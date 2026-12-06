package bloomy.cozyspace.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import bloomy.cozyspace.store.*
import bloomy.cozyspace.utils.observeState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import bloomy.cozyspace.cache.Storages
import bloomy.cozyspace.domain.House
import bloomy.cozyspace.home.components.utils.toDisplayDate
import bloomy.cozyspace.data.dto.ChooseRewardRequestDto
import bloomy.cozyspace.domain.Todo
import bloomy.cozyspace.home.components.HomeActionIcon
import bloomy.cozyspace.home.components.RoomView
import bloomy.cozyspace.home.components.InventoryPopup
import bloomy.cozyspace.home.components.SavesPopup
import bloomy.cozyspace.home.components.TodoCompletePopup
import bloomy.cozyspace.home.components.utils.Placement
import bloomy.cozyspace.home.components.utils.claimablePlacements
import bloomy.cozyspace.store.HouseStore
import bloomy.cozyspace.store.RewardStore
import bloomy.cozyspace.store.RoomStore
import bloomy.cozyspace.store.TodoDoneStore
import bloomy.cozyspace.store.TodoListStore
import bloomy.cozyspace.theme.DarkGreen
import bloomy.cozyspace.theme.WhiteBackground
import bloomy.cozyspace.utils.CustomDialogBox
import bloomy.cozyspace.utils.LoadingScreen
import cozyspace.composeapp.generated.resources.Res
import cozyspace.composeapp.generated.resources.arrow_forward
import cozyspace.composeapp.generated.resources.chair
import cozyspace.composeapp.generated.resources.featured_seasonal_and_gifts
import cozyspace.composeapp.generated.resources.file_save_off
import cozyspace.composeapp.generated.resources.logout
import cozyspace.composeapp.generated.resources.save
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource

@Composable
fun HomeMain(stores: Stores, storages: Storages, isOnline: Boolean) {
    val userState = stores.user.observeState()
    val houseState = stores.house.observeState()
    val roomState = stores.room.observeState()
    val rewardState = stores.reward.observeState()
    val todoDoneState = stores.todoDone.observeState()

    var showSavesPopup by remember { mutableStateOf(false) }
    var showTodoCompletePopup by remember { mutableStateOf(false) }
    var showInventoryPopup by remember { mutableStateOf(false) }
    var selectedPlacement by remember { mutableStateOf(Placement.Wall) }
    var todoToClaim by remember { mutableStateOf<Todo?>(null) }

    LaunchedEffect(Unit) {
        stores.user.accept(UserStore.Intent.GetUser)
        stores.house.accept(HouseStore.Intent.GetHouse)
        stores.reward.accept(RewardStore.Intent.GetRewards)
        stores.todoList.accept(TodoListStore.Intent.GetTodoList)
        stores.todoDone.accept(TodoDoneStore.Intent.GetTodoDone)
        stores.todoDone.accept(TodoDoneStore.Intent.GetNotClaimedTodoDone)
        stores.timerMusic.accept(TimerMusicStore.Intent.GetTimersMusics)
    }

    if (houseState.house != null) {
        LaunchedEffect(Unit) {
            stores.room.accept(RoomStore.Intent.GetRooms(houseState.house!!.id))
        }
    }

    var saveHouseViewMode by remember { mutableStateOf(false) }
    var viewedHouse by remember { mutableStateOf<House?>(null) }

    // Room actuellement affichée, trackée par id
    var currentRoomId by rememberSaveable { mutableStateOf<String?>(null) }

    // Direction de la dernière navigation : 1 = suivant (slide vers la gauche), -1 = précédent (slide vers la droite)
    var navigationDirection by remember { mutableIntStateOf(1) }

    LaunchedEffect(roomState.rooms) {
        if (roomState.rooms.none { it.id == currentRoomId }) {
            currentRoomId = roomState.rooms.firstOrNull()?.id
        }
    }

    val currentRoomIndex = roomState.rooms.indexOfFirst { it.id == currentRoomId }
    val currentRoom = roomState.rooms.getOrNull(currentRoomIndex)
    val placedRewardIds = roomState.rooms.flatMap { it.furniture }.toSet()
    val inventoryCount = currentRoom?.let { room ->
        (rewardState.rewards + rewardState.inventory)
            .distinctBy { it.id }
            .count { it.roomType == room.type && it.id !in placedRewardIds }
    } ?: 0
    val claimableTodosForCurrentRoom = currentRoom?.let { room ->
        todoDoneState.todoDoneNotClaimed.filter {
            it.type == room.type && it.type.claimablePlacements().isNotEmpty()
        }
    }.orEmpty()
    val claimableRewardCount = claimableTodosForCurrentRoom.size
    var previousInventoryCount by rememberSaveable { mutableIntStateOf(inventoryCount) }
    var previousClaimableRewardCount by rememberSaveable {
        mutableIntStateOf(claimableRewardCount)
    }
    var previousClaimableRoomType by rememberSaveable {
        mutableStateOf(currentRoom?.type?.name)
    }
    var inventoryBlinking by remember { mutableStateOf(false) }
    var rewardsBlinking by remember { mutableStateOf(false) }

    LaunchedEffect(inventoryCount) {
        val increased = inventoryCount > previousInventoryCount
        previousInventoryCount = inventoryCount
        if (increased) {
            try {
                repeat(2) {
                    inventoryBlinking = true
                    delay(150)
                    inventoryBlinking = false
                    delay(150)
                }
            } finally {
                inventoryBlinking = false
            }
        }
    }

    LaunchedEffect(currentRoom?.type, claimableRewardCount) {
        val roomTypeChanged = currentRoom?.type?.name != previousClaimableRoomType
        val increased = claimableRewardCount > previousClaimableRewardCount
        previousClaimableRewardCount = claimableRewardCount
        previousClaimableRoomType = currentRoom?.type?.name
        if (claimableRewardCount > 0 && (roomTypeChanged || increased)) {
            try {
                repeat(2) {
                    rewardsBlinking = true
                    delay(150)
                    rewardsBlinking = false
                    delay(150)
                }
            } finally {
                rewardsBlinking = false
            }
        }
    }

    fun goToRoom(offset: Int) {
        if (roomState.rooms.isEmpty() || currentRoomIndex == -1) return
        navigationDirection = offset
        val newIndex = (currentRoomIndex + offset).mod(roomState.rooms.size)
        currentRoomId = roomState.rooms[newIndex].id
    }

    fun goToPreviousRoom() = goToRoom(-1)
    fun goToNextRoom() = goToRoom(1)

    val density = LocalDensity.current
    val swipeThresholdPx = remember(density) { with(density) { 80.dp.toPx() } }

    Scaffold(
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .background(
                        color = DarkGreen.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(18.dp),
                    )
                    .padding(horizontal = 18.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = if (saveHouseViewMode) "Saves: Currently on view mode only" else "Welcome back,",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = DarkGreen,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = if (saveHouseViewMode) "Save of ${viewedHouse?.saveDate?.toDisplayDate() ?: "--/--/----"}" else userState.user.pseudo
                                ?: "John Doe",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (!saveHouseViewMode) {
                            FilledIconButton(
                                onClick = {
                                    showSavesPopup = true
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = DarkGreen,
                                ),
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.save),
                                    contentDescription = "Saves",
                                    tint = WhiteBackground,
                                )
                            }

                            FilledIconButton(
                                onClick = { showInventoryPopup = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = DarkGreen,
                                ),
                            ) {
                                HomeActionIcon(
                                    painter = painterResource(Res.drawable.chair),
                                    contentDescription = "Inventory",
                                    count = inventoryCount,
                                    isBlinking = inventoryBlinking,
                                )
                            }

                            if (claimableRewardCount > 0) {
                                FilledIconButton(
                                    onClick = {
                                        val todo = claimableTodosForCurrentRoom.first()
                                        val placements = todo.type.claimablePlacements()
                                        todoToClaim = todo
                                        selectedPlacement = selectedPlacement
                                            .takeIf { it in placements }
                                            ?: placements.first()
                                        showTodoCompletePopup = true
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = DarkGreen)
                                ) {
                                    HomeActionIcon(
                                        painter = painterResource(Res.drawable.featured_seasonal_and_gifts),
                                        contentDescription = "Get a reward",
                                        count = claimableRewardCount,
                                        isBlinking = rewardsBlinking,
                                    )
                                }
                            }
                        } else {
                            FilledIconButton(
                                onClick = {
                                    saveHouseViewMode = false
                                    viewedHouse = null

                                    currentRoomId = null

                                    stores.room.accept(RoomStore.Intent.GetRooms(houseState.house!!.id))
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = DarkGreen,
                                ),
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.file_save_off),
                                    contentDescription = "Exit save view mode",
                                    tint = WhiteBackground,
                                )
                            }
                        }
                        FilledIconButton(
                            onClick = {
                                stores.user.accept(UserStore.Intent.Logout)
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = DarkGreen,
                            ),
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.logout),
                                contentDescription = "Log out",
                                tint = WhiteBackground,
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().background(WhiteBackground).padding(padding),
            contentAlignment = Alignment.Center,
        ) {
            if (currentRoom != null) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { goToPreviousRoom() }) {
                        Icon(
                            painter = painterResource(Res.drawable.arrow_forward),
                            contentDescription = "Previous room",
                            modifier = Modifier
                                .size(36.dp)
                                .graphicsLayer { scaleX = -1f }, // flip pour pointer à gauche
                            tint = DarkGreen,
                        )
                    }

                    AnimatedContent(
                        targetState = currentRoomId,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .pointerInput(currentRoomId) {
                                var totalDrag = 0f
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        when {
                                            totalDrag > swipeThresholdPx -> goToPreviousRoom()
                                            totalDrag < -swipeThresholdPx -> goToNextRoom()
                                        }
                                        totalDrag = 0f
                                    },
                                ) { change, dragAmount ->
                                    change.consume()
                                    totalDrag += dragAmount
                                }
                            },
                        contentAlignment = Alignment.Center,
                        transitionSpec = {
                            val direction = if (navigationDirection >= 0) {
                                AnimatedContentTransitionScope.SlideDirection.Left
                            } else {
                                AnimatedContentTransitionScope.SlideDirection.Right
                            }
                            slideIntoContainer(direction, animationSpec = tween(300)) togetherWith
                                slideOutOfContainer(direction, animationSpec = tween(300))
                        },
                        label = "room_transition",
                    ) { targetRoomId ->
                        val room = roomState.rooms.firstOrNull { it.id == targetRoomId }
                        if (room != null) {
                            val availableRewards =
                                if (saveHouseViewMode) rewardState.rewards
                                else rewardState.rewards + rewardState.inventory
                            RoomView(
                                roomType = room.type,
                                rewards = availableRewards
                                    .distinctBy { it.id }
                                    .filter { reward -> room.furniture.contains(reward.id) },
                                storages = storages,
                                modifier = Modifier
                            )
                        }
                    }

                    IconButton(onClick = { goToNextRoom() }) {
                        Icon(
                            painter = painterResource(Res.drawable.arrow_forward),
                            contentDescription = "Next room",
                            modifier = Modifier.size(36.dp),
                            tint = DarkGreen,
                        )
                    }
                }
            } else {
                LoadingScreen()
            }
        }
    }

    if (showSavesPopup) {
        CustomDialogBox(
            onDismiss = { showSavesPopup = false },
        ) {
            SavesPopup(
                stores = stores,
                isOnline = isOnline,
                onViewHouse = {
                    showSavesPopup = false
                    saveHouseViewMode = true
                    viewedHouse = it

                    currentRoomId = null

                    stores.room.accept(RoomStore.Intent.GetRooms(it.id, true))
                },
                onAddClick = {
                    stores.house.accept(HouseStore.Intent.SaveHouse(houseState.house!!.id))
                },
            )
        }
    }

    if (showInventoryPopup && currentRoom != null && !saveHouseViewMode) {
        val houseId = houseState.house?.id
        InventoryPopup(
            room = currentRoom,
            rooms = roomState.rooms,
            rewards = rewardState.rewards,
            inventory = rewardState.inventory,
            storages = storages,
            onDismiss = { showInventoryPopup = false },
            onPlaceItem = { rewardId ->
                if (houseId != null) {
                    stores.room.accept(
                        RoomStore.Intent.PlaceItem(
                            houseId = houseId,
                            roomId = currentRoom.id,
                            rewardId = rewardId,
                        ),
                    )
                }
            },
            onRemoveItem = { rewardId ->
                if (houseId != null) {
                    stores.room.accept(
                        RoomStore.Intent.RemoveItem(
                            houseId = houseId,
                            roomId = currentRoom.id,
                            rewardId = rewardId,
                        ),
                    )
                }
            },
        )
    }

    fun onTodoCompleted(todoDoneId: String, placement: String) {
        val rewardRequest = ChooseRewardRequestDto(
            todoDoneId = todoDoneId,
            placement = placement,
        )

        stores.reward.accept(RewardStore.Intent.ChooseReward(rewardRequest))
    }

    if (showTodoCompletePopup) {
        todoToClaim?.let { todo ->
            TodoCompletePopup(
                roomType = todo.type,
                selectedPlacement = selectedPlacement,
                onPlacementSelected = { selectedPlacement = it },
                onDismiss = {
                    showTodoCompletePopup = false
                },
                onConfirm = {
                    onTodoCompleted(
                        todoDoneId = todo.id,
                        placement = selectedPlacement.name,
                    )
                    showTodoCompletePopup = false
                }
            )
        }
    }
}
