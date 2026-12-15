package com.example.medicaremobile.ui.rendezvous

import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.medicaremobile.R
import com.example.medicaremobile.repository.RendezVousRepository
import com.example.medicaremobile.ui.adapter.NotificationAdapter
import com.example.medicaremobile.viewmodel.RendezVousViewModel
import com.example.medicaremobile.viewmodel.RendezVousViewModelFactory

class NotificationsFragment : Fragment(R.layout.fragment_notifications) {
    private val viewModel: RendezVousViewModel by activityViewModels {
        RendezVousViewModelFactory(RendezVousRepository())
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val progress = view.findViewById<ProgressBar>(R.id.notificationsProgress)
        val empty = view.findViewById<TextView>(R.id.tvNotificationsEmpty)
        val error = view.findViewById<TextView>(R.id.tvNotificationsError)
        val recycler = view.findViewById<RecyclerView>(R.id.recyclerNotifications)
        val adapter = NotificationAdapter(emptyList()) { notification ->
            if (!notification.lue) {
                viewModel.marquerNotificationLue(notification.id)
            }
        }

        recycler.layoutManager = LinearLayoutManager(requireContext())
        recycler.adapter = adapter

        viewModel.notificationLoading.observe(viewLifecycleOwner) { loading ->
            progress.visibility = if (loading) View.VISIBLE else View.GONE
        }
        viewModel.notifications.observe(viewLifecycleOwner) { notifications ->
            adapter.updateList(notifications)
            empty.visibility = if (notifications.isEmpty()) View.VISIBLE else View.GONE
            recycler.visibility = if (notifications.isEmpty()) View.GONE else View.VISIBLE
        }
        viewModel.notificationError.observe(viewLifecycleOwner) { message ->
            error.text = message.orEmpty()
            error.visibility = if (message.isNullOrBlank()) View.GONE else View.VISIBLE
        }

        viewModel.chargerNotifications()
    }
}
