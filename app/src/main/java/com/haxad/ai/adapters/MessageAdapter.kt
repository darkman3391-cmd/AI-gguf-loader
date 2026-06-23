package com.haxad.ai.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.haxad.ai.R
import com.haxad.ai.engine.ChatMessage
import io.noties.markwon.Markwon
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MessageAdapter(
    private val messages: MutableList<ChatMessage>
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val TYPE_USER = 0
        private const val TYPE_AI = 1
    }

    override fun getItemViewType(position: Int) =
        if (messages[position].isUser) TYPE_USER else TYPE_AI

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_USER) {
            val view = inflater.inflate(R.layout.item_message_user, parent, false)
            UserViewHolder(view)
        } else {
            val view = inflater.inflate(R.layout.item_message_ai, parent, false)
            AiViewHolder(view)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val msg = messages[position]
        when (holder) {
            is UserViewHolder -> holder.bind(msg)
            is AiViewHolder -> holder.bind(msg)
        }
    }

    override fun getItemCount() = messages.size

    inner class UserViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val tvContent: TextView = view.findViewById(R.id.tvContent)
        private val ivImage: ImageView = view.findViewById(R.id.ivImage)
        private val tvTime: TextView = view.findViewById(R.id.tvTime)

        fun bind(msg: ChatMessage) {
            tvContent.text = msg.content
            tvTime.text = formatTime(msg.timestamp)

            if (msg.imageUri != null) {
                ivImage.visibility = View.VISIBLE
                Glide.with(itemView).load(android.net.Uri.parse(msg.imageUri)).into(ivImage)
            } else {
                ivImage.visibility = View.GONE
            }
        }
    }

    inner class AiViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val tvContent: TextView = view.findViewById(R.id.tvContent)
        private val tvTime: TextView = view.findViewById(R.id.tvTime)
        private val markwon = Markwon.create(view.context)

        fun bind(msg: ChatMessage) {
            if (msg.content.isEmpty()) {
                tvContent.text = "▌"
            } else {
                markwon.setMarkdown(tvContent, msg.content)
            }
            tvTime.text = formatTime(msg.timestamp)
        }
    }

    private fun formatTime(ts: Long): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        return sdf.format(Date(ts))
    }
}
