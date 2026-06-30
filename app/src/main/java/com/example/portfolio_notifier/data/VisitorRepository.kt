package com.example.portfolio_notifier.data

import com.example.portfolio_notifier.model.ContactMessage
import com.example.portfolio_notifier.model.Visitor
import com.google.firebase.database.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class VisitorRepository {
    private val database = FirebaseDatabase.getInstance().reference

    fun getVisitors(): Flow<List<Visitor>> = callbackFlow {
        val ref = database.child("visitorLogs")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val visitors = snapshot.children.mapNotNull { 
                    it.getValue(Visitor::class.java)?.copy(id = it.key) 
                }
                trySend(visitors.reversed())
            }
            override fun onCancelled(error: DatabaseError) { close(error.toException()) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun getMessages(): Flow<List<ContactMessage>> = callbackFlow {
        val ref = database.child("contactMessages")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val messages = snapshot.children.mapNotNull { 
                    it.getValue(ContactMessage::class.java)?.copy(id = it.key) 
                }
                trySend(messages.reversed())
            }
            override fun onCancelled(error: DatabaseError) { close(error.toException()) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun clearVisitors() {
        database.child("visitorLogs").removeValue()
    }

    fun clearMessages() {
        database.child("contactMessages").removeValue()
    }
}
