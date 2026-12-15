package com.example.medicaremobile.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.medicaremobile.R
import com.example.medicaremobile.model.NotificationMobile

class NotificationAdapter(
    private var notifications: List<NotificationMobile>,
    private val onClick: (NotificationMobile) -> Unit
) : RecyclerView.Adapter<NotificationAdapter.NotificationViewHolder>() {

    class NotificationViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val message: TextView = view.findViewById(R.id.tvNotificationMessage)
        val date: TextView = view.findViewById(R.id.tvNotificationDate)
        val status: TextView = view.findViewById(R.id.tvNotificationStatus)
        val unreadDot: View = view.findViewById(R.id.notificationUnreadDot)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotificationViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_notification, parent, false)
        return NotificationViewHolder(view)
    }

    override fun onBindViewHolder(holder: NotificationViewHolder, position: Int) {
        val notification = notifications[position]
        holder.message.text = notification.message
        holder.date.text = notification.dateCreation.replace('T', ' ')
        holder.status.text = if (notification.lue) "Lue" else "Nouvelle"
        holder.status.setTextColor(
            ContextCompat.getColor(
                holder.itemView.context,
                if (notification.lue) R.color.text_secondary else R.color.primary
            )
        )
        holder.unreadDot.visibility = if (notification.lue) View.GONE else View.VISIBLE
        holder.itemView.setOnClickListener { onClick(notification) }
    }

    override fun getItemCount(): Int = notifications.size

    fun updateList(nouvellesNotifications: List<NotificationMobile>) {
        notifications = nouvellesNotifications
        notifyDataSetChanged()
    }
}
