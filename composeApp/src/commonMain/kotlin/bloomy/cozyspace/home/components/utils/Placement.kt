package bloomy.cozyspace.home.components.utils

import bloomy.cozyspace.domain.RoomType

enum class Placement {
    Wall,
    Floor,
    Surface,
}

fun RoomType.claimablePlacements(): List<Placement> = when (this) {
    RoomType.GARDEN -> listOf(Placement.Floor)
    RoomType.WORK -> listOf(Placement.Floor, Placement.Surface)
    RoomType.KITCHEN -> Placement.entries
    RoomType.BATHROOM, RoomType.BEDROOM -> emptyList()
}
