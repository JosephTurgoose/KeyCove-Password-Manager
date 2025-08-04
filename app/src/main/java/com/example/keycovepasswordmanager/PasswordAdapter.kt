package com.josephturgoose.keycovepasswordmanager

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView


class PasswordAdapter(
    private val passwordList: MutableList<SavedPasswordEntity>,
    private val onItemClick: (SavedPasswordEntity) -> Unit
) : RecyclerView.Adapter<PasswordAdapter.PasswordViewHolder>() {

    class PasswordViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val titleText: TextView = itemView.findViewById(R.id.passwordTitle)
        //val usernameText: TextView = itemView.findViewById(R.id.passwordUsername)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PasswordViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_password, parent, false)
        return PasswordViewHolder(view)
    }

    override fun onBindViewHolder(holder: PasswordViewHolder, position: Int) {
        val password = passwordList[position]
        holder.titleText.text = password.title
        //holder.usernameText.text = password.username
        holder.itemView.setOnClickListener { onItemClick(password) } //Tells the main_activity to do something when you click it
    }

    override fun getItemCount() = passwordList.size


    // Enable password reordering
    fun moveItem(fromPosition: Int, toPosition: Int) {
        val item = passwordList.removeAt(fromPosition)
        passwordList.add(toPosition, item)
        notifyItemMoved(fromPosition, toPosition)
    }

    fun updateList(newList: List<SavedPasswordEntity>) {
        passwordList.clear()
        passwordList.addAll(newList)
        notifyDataSetChanged()
    }


    fun getPasswordList(): MutableList<SavedPasswordEntity> = passwordList


}
