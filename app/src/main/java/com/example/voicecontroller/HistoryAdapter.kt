package com.example.voicecontroller

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class HistoryAdapter : RecyclerView.Adapter<HistoryAdapter.VH>() {
    private val items = mutableListOf<Pair<String, String>>()

    fun add(cmd: String, res: String) {
        items.add(0, cmd to res)
        notifyItemInserted(0)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_history, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val (cmd, res) = items[position]
        holder.tvCmd.text = cmd
        holder.tvRes.text = res
    }

    override fun getItemCount() = items.size

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val tvCmd: TextView = v.findViewById(R.id.tvCmd)
        val tvRes: TextView = v.findViewById(R.id.tvRes)
    }
}
