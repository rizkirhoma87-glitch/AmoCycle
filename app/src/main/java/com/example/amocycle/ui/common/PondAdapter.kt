package com.example.amocycle.ui.common

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.amocycle.data.model.PondDto
import com.example.amocycle.databinding.ItemPondCardBinding
import com.example.amocycle.utils.FormatUtils
import com.example.amocycle.utils.bindStatusBadge

class PondAdapter(
    private val showEditButton: Boolean = false,
    private val onDetailClick: (PondDto) -> Unit,
    private val onEditClick: ((PondDto) -> Unit)? = null
) : RecyclerView.Adapter<PondAdapter.PondViewHolder>() {

    private val items = mutableListOf<PondDto>()

    fun submitList(newItems: List<PondDto>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PondViewHolder {
        val binding = ItemPondCardBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return PondViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PondViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class PondViewHolder(
        private val binding: ItemPondCardBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(pond: PondDto) {
            binding.tvPondName.text = pond.name
            bindStatusBadge(
                binding.badgeStatus,
                binding.ivStatusIcon,
                binding.tvStatusLabel,
                pond.status
            )

            val limitText = pond.nh3DangerAt?.let { FormatUtils.formatThreshold(it) } ?: "-"
            binding.tvNh3Limit.text = "NH3 terkini (batas $limitText)"
            binding.tvNh3Value.text = FormatUtils.formatNh3(pond.latestReading?.nh3)
            binding.tvUpdatedAt.text = FormatUtils.formatRelativeTime(pond.latestReading?.recordedAt)

            binding.btnDetailPond.setOnClickListener { onDetailClick(pond) }
            binding.root.setOnClickListener { onDetailClick(pond) }

            if (showEditButton && onEditClick != null) {
                binding.btnEditPond.visibility = View.VISIBLE
                binding.btnEditPond.setOnClickListener { onEditClick.invoke(pond) }
            } else {
                binding.btnEditPond.visibility = View.GONE
            }
        }
    }
}
