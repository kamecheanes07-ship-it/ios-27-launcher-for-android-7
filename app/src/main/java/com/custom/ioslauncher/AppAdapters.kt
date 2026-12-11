package com.custom.ioslauncher

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.Animation
import android.view.animation.RotateAnimation
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

class AppGridAdapter(
    private var apps: List<AppInfo>,
    private var isEditMode: Boolean,
    private val onAppClick: (AppInfo) -> Unit,
    private val onAppLongClick: (AppInfo) -> Unit,
    private val onAppRemoveClick: (AppInfo) -> Unit
) : RecyclerView.Adapter<AppGridAdapter.AppViewHolder>() {

    class AppViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imgIcon: ImageView = view.findViewById(R.id.imgIcon)
        val txtLabel: TextView = view.findViewById(R.id.txtLabel)
        val btnRemoveBadge: TextView = view.findViewById(R.id.btnRemoveBadge)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_app, parent, false)
        return AppViewHolder(view)
    }

    override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
        val app = apps[position]
        holder.imgIcon.setImageBitmap(app.icon)
        holder.txtLabel.text = app.label

        if (isEditMode) {
            holder.btnRemoveBadge.visibility = View.VISIBLE
            val jiggle = RotateAnimation(
                -2.2f, 2.2f,
                Animation.RELATIVE_TO_SELF, 0.5f,
                Animation.RELATIVE_TO_SELF, 0.5f
            ).apply {
                duration = 130
                repeatMode = Animation.REVERSE
                repeatCount = Animation.INFINITE
            }
            holder.itemView.startAnimation(jiggle)
        } else {
            holder.btnRemoveBadge.visibility = View.GONE
            holder.itemView.clearAnimation()
        }

        holder.itemView.setOnClickListener {
            if (!isEditMode) onAppClick(app)
        }
        holder.itemView.setOnLongClickListener {
            onAppLongClick(app)
            true
        }
        holder.btnRemoveBadge.setOnClickListener {
            onAppRemoveClick(app)
        }
    }

    override fun getItemCount(): Int = apps.size

    fun updateData(newApps: List<AppInfo>) {
        apps = newApps
        notifyDataSetChanged()
    }
}

class PageAdapter(
    private val pages: List<List<AppInfo>>,
    private var isEditMode: Boolean,
    private val onAppClick: (AppInfo) -> Unit,
    private val onAppLongClick: (AppInfo) -> Unit,
    private val onAppRemoveClick: (AppInfo) -> Unit
) : RecyclerView.Adapter<PageAdapter.PageViewHolder>() {

    class PageViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val rvPageApps: RecyclerView = view.findViewById(R.id.rvPageApps)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PageViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_page, parent, false)
        return PageViewHolder(view)
    }

    override fun onBindViewHolder(holder: PageViewHolder, position: Int) {
        holder.rvPageApps.layoutManager = GridLayoutManager(holder.itemView.context, 4)
        holder.rvPageApps.adapter = AppGridAdapter(
            pages[position],
            isEditMode,
            onAppClick,
            onAppLongClick,
            onAppRemoveClick
        )
    }

    override fun getItemCount(): Int = pages.size

    fun setEditMode(edit: Boolean) {
        isEditMode = edit
        notifyDataSetChanged()
    }
}
