package com.fayza.assistant.ui.main

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.fayza.assistant.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ── Data model ────────────────────────────────────────────────────────────────

enum class MessageType { USER, HADIA }

data class ChatMessage(
    val id: Long = System.nanoTime(),
    val text: String,
    val type: MessageType,
    val timestamp: Long = System.currentTimeMillis()
)

// ── DiffUtil callback ─────────────────────────────────────────────────────────

class ChatDiffCallback(
    private val oldList: List<ChatMessage>,
    private val newList: List<ChatMessage>
) : DiffUtil.Callback() {
    override fun getOldListSize() = oldList.size
    override fun getNewListSize() = newList.size
    override fun areItemsTheSame(oldPos: Int, newPos: Int) =
        oldList[oldPos].id == newList[newPos].id
    override fun areContentsTheSame(oldPos: Int, newPos: Int) =
        oldList[oldPos] == newList[newPos]
}

// ── ViewHolders ───────────────────────────────────────────────────────────────

class UserViewHolder(view: View) : RecyclerView.ViewHolder(view) {
    val tvMessage:   TextView = view.findViewById(R.id.tv_message)
    val tvTimestamp: TextView = view.findViewById(R.id.tv_timestamp)
}

class HadiaViewHolder(view: View) : RecyclerView.ViewHolder(view) {
    val tvMessage:   TextView = view.findViewById(R.id.tv_message)
    val tvTimestamp: TextView = view.findViewById(R.id.tv_timestamp)
}

// ── Adapter ───────────────────────────────────────────────────────────────────

class ChatAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val items = mutableListOf<ChatMessage>()
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    companion object {
        private const val VIEW_TYPE_USER  = 0
        private const val VIEW_TYPE_HADIA = 1
    }

    // ── Public API ────────────────────────────────────────────────────────────

    fun addMessage(message: ChatMessage) {
        val oldList = items.toList()
        items.add(message)
        val result = DiffUtil.calculateDiff(ChatDiffCallback(oldList, items))
        result.dispatchUpdatesTo(this)
    }

    fun clearMessages() {
        val size = items.size
        items.clear()
        notifyItemRangeRemoved(0, size)
    }

    // ── RecyclerView.Adapter overrides ────────────────────────────────────────

    override fun getItemCount() = items.size

    override fun getItemViewType(position: Int) = when (items[position].type) {
        MessageType.USER  -> VIEW_TYPE_USER
        MessageType.HADIA -> VIEW_TYPE_HADIA
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_USER -> UserViewHolder(
                inflater.inflate(R.layout.item_chat_user, parent, false)
            )
            else -> HadiaViewHolder(
                inflater.inflate(R.layout.item_chat_hadia, parent, false)
            )
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val msg = items[position]
        val timeStr = timeFormat.format(Date(msg.timestamp))
        when (holder) {
            is UserViewHolder -> {
                holder.tvMessage.text   = msg.text
                holder.tvTimestamp.text = timeStr
            }
            is HadiaViewHolder -> {
                holder.tvMessage.text   = msg.text
                holder.tvTimestamp.text = timeStr
            }
        }
    }
}
