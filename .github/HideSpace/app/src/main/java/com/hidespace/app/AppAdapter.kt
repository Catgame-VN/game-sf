package com.hidespace.app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

/** Danh sách có checkbox (màn hình cài đặt). */
class AppAdapter(
    private val loader: IconLoader,
    private val hidden: MutableSet<String>,
    private val onToggle: (AppInfo, Boolean) -> Unit
) : RecyclerView.Adapter<AppAdapter.VH>() {

    private var items: List<AppInfo> = emptyList()

    fun submit(list: List<AppInfo>) {
        items = list
        notifyDataSetChanged()
    }

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val icon: ImageView = v.findViewById(R.id.imgIcon)
        val name: TextView = v.findViewById(R.id.tvName)
        val cb: CheckBox = v.findViewById(R.id.cbHide)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_app, parent, false)
        return VH(v)
    }

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.name.text = item.name
        loader.bind(holder.icon, item.packageName)
        holder.cb.setOnCheckedChangeListener(null)
        holder.cb.isChecked = hidden.contains(item.packageName)
        holder.cb.setOnCheckedChangeListener { _, isChecked -> onToggle(item, isChecked) }
    }
}
