package com.wa.beastclient.data.db

/** [again] with the furthest tick of the two and the times it was first delivered, read and played. */
internal fun keepFurthestStatus(saved: MessageEntity, again: MessageEntity): MessageEntity = again.copy(
    deliveryStatus = if (WaDao.deliveryRank(saved.deliveryStatus) > WaDao.deliveryRank(again.deliveryStatus)) {
        saved.deliveryStatus
    } else {
        again.deliveryStatus
    },
    deliveredAt = saved.deliveredAt.takeIf { it > 0L } ?: again.deliveredAt,
    readAt = saved.readAt.takeIf { it > 0L } ?: again.readAt,
    playedAt = saved.playedAt.takeIf { it > 0L } ?: again.playedAt
)
