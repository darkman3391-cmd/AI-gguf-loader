package com.haxad.ai.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.haxad.ai.R
import com.haxad.ai.utils.SavedModel

class ModelAdapter(
    private val models: MutableList<SavedModel>,
    private val onSelect: (SavedModel) -> Unit,
    private val onDelete: (SavedModel) -> Unit,
    private val onConfig: (SavedModel) -> Unit
) : RecyclerView.Adapter<ModelAdapter.ModelViewHolder>() {

    inner class ModelViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tvModelName)
        val tvInfo: TextView = view.findViewById(R.id.tvModelInfo)
        val tvType: TextView = view.findViewById(R.id.tvModelType)
        val tvSize: TextView = view.findViewById(R.id.tvModelSize)
        val tvStatus: TextView = view.findViewById(R.id.tvModelStatus)
        val btnDelete: ImageButton = view.findViewById(R.id.btnDelete)
        val btnConfig: ImageButton = view.findViewById(R.id.btnConfig)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ModelViewHolder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_model, parent, false)
        return ModelViewHolder(v)
    }

    override fun onBindViewHolder(holder: ModelViewHolder, position: Int) {
        val model = models[position]

        holder.tvName.text = model.name
        holder.tvInfo.text = model.quantization
        holder.tvType.text = "${model.type.icon} ${model.type.label}"
        holder.tvSize.text = model.sizeDisplay()
        holder.tvStatus.text = if (model.isValid()) "✅ উপলব্ধ" else "❌ ফাইল নেই"
        holder.tvStatus.setTextColor(
            if (model.isValid()) 0xFF4CAF50.toInt() else 0xFFE53935.toInt()
        )

        holder.itemView.setOnClickListener { onSelect(model) }
        holder.btnDelete.setOnClickListener { onDelete(model) }
        holder.btnConfig.setOnClickListener { onConfig(model) }

        // Dim if file missing
        holder.itemView.alpha = if (model.isValid()) 1f else 0.5f
    }

    override fun getItemCount() = models.size

    fun updateModels(newModels: List<SavedModel>) {
        models.clear()
        models.addAll(newModels)
        notifyDataSetChanged()
    }
}
