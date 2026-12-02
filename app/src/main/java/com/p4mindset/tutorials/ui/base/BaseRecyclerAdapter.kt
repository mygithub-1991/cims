package com.p4mindset.tutorials.ui.base

import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView

/**
 * Base RecyclerView Adapter with common functionality
 *
 * Reduces code duplication across 7+ adapters
 * Provides type-safe, reusable adapter implementation
 *
 * Usage:
 * ```
 * class StudentAdapter(
 *     private val onAction: (Student, String) -> Unit
 * ) : BaseRecyclerAdapter<Student, StudentViewHolder>() {
 *
 *     override fun createViewHolder(parent: ViewGroup): StudentViewHolder {
 *         // Create and return ViewHolder
 *     }
 *
 *     override fun bindViewHolder(holder: StudentViewHolder, item: Student) {
 *         // Bind data to ViewHolder
 *     }
 *
 *     override fun areItemsTheSame(oldItem: Student, newItem: Student): Boolean {
 *         return oldItem.id == newItem.id
 *     }
 *
 *     override fun areContentsTheSame(oldItem: Student, newItem: Student): Boolean {
 *         return oldItem == newItem
 *     }
 * }
 * ```
 */
abstract class BaseRecyclerAdapter<T, VH : RecyclerView.ViewHolder> :
    RecyclerView.Adapter<VH>() {

    private var items: List<T> = emptyList()

    /**
     * Create ViewHolder (to be implemented by child)
     */
    abstract fun createViewHolder(parent: ViewGroup): VH

    /**
     * Bind data to ViewHolder (to be implemented by child)
     */
    abstract fun bindViewHolder(holder: VH, item: T)

    /**
     * Check if items are the same (for DiffUtil)
     */
    abstract fun areItemsTheSame(oldItem: T, newItem: T): Boolean

    /**
     * Check if item contents are the same (for DiffUtil)
     */
    abstract fun areContentsTheSame(oldItem: T, newItem: T): Boolean

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        return createViewHolder(parent)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        bindViewHolder(holder, items[position])
    }

    override fun getItemCount(): Int = items.size

    /**
     * Get item at position
     */
    fun getItem(position: Int): T = items[position]

    /**
     * Update items with DiffUtil for efficient updates
     */
    fun submitList(newItems: List<T>) {
        val diffCallback = object : DiffUtil.Callback() {
            override fun getOldListSize() = items.size
            override fun getNewListSize() = newItems.size

            override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                return this@BaseRecyclerAdapter.areItemsTheSame(
                    items[oldItemPosition],
                    newItems[newItemPosition]
                )
            }

            override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                return this@BaseRecyclerAdapter.areContentsTheSame(
                    items[oldItemPosition],
                    newItems[newItemPosition]
                )
            }
        }

        val diffResult = DiffUtil.calculateDiff(diffCallback)
        items = newItems
        diffResult.dispatchUpdatesTo(this)
    }

    /**
     * Update items without DiffUtil (simpler but less efficient)
     */
    fun setItems(newItems: List<T>) {
        items = newItems
        notifyDataSetChanged()
    }

    /**
     * Clear all items
     */
    fun clear() {
        items = emptyList()
        notifyDataSetChanged()
    }

    /**
     * Get all items
     */
    fun getAllItems(): List<T> = items
}
