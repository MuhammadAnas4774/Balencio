package com.balencio.app.ui.kit

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import androidx.viewbinding.ViewBinding

/** A list where every row uses one layout. [id] says which rows are the same thing after a change. */
class Rows<T : Any, B : ViewBinding>(
    private val inflate: (LayoutInflater, ViewGroup, Boolean) -> B,
    private val id: (T) -> Any,
    private val bind: B.(T) -> Unit
) : ListAdapter<T, Rows.Holder<B>>(Same(id)) {

    class Holder<B : ViewBinding>(val b: B) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, type: Int) =
        Holder(inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder<B>, position: Int) = holder.b.bind(getItem(position))

    private class Same<T : Any>(private val id: (T) -> Any) : DiffUtil.ItemCallback<T>() {
        override fun areItemsTheSame(a: T, b: T) = id(a) == id(b)
        @SuppressLint("DiffUtilEquals") // Every row type is a data class.
        override fun areContentsTheSame(a: T, b: T) = a == b
    }
}
