package com.fayza.assistant.automation

import com.fayza.assistant.models.ActionModel
import java.util.concurrent.ConcurrentLinkedQueue

object ActionQueue {
    private val queue = ConcurrentLinkedQueue<ActionModel>()

    fun enqueue(action: ActionModel) = queue.offer(action)
    fun dequeue(): ActionModel? = queue.poll()
    fun isEmpty() = queue.isEmpty()
    fun clear() = queue.clear()
    fun size() = queue.size
}
