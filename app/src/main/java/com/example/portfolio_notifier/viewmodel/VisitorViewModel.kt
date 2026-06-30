package com.example.portfolio_notifier.viewmodel

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.portfolio_notifier.data.VisitorRepository
import com.example.portfolio_notifier.model.ContactMessage
import com.example.portfolio_notifier.model.Visitor
import kotlinx.coroutines.flow.*
import java.text.SimpleDateFormat
import java.util.*

enum class SortType { DAILY, MONTHLY, YEARLY }
enum class MainTab { VISITORS, MESSAGES }

class VisitorViewModel(
    private val repository: VisitorRepository = VisitorRepository()
) : ViewModel() {

    private val _sortType = MutableStateFlow(SortType.DAILY)
    val sortType: StateFlow<SortType> = _sortType

    private val _currentTab = MutableStateFlow(MainTab.VISITORS)
    val currentTab: StateFlow<MainTab> = _currentTab

    private val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    private val toneGenerator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100)

    val visitors: StateFlow<List<Visitor>> = combine(
        repository.getVisitors(),
        _sortType
    ) { visitors, sortType ->
        filterVisitors(visitors, sortType)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val messages: StateFlow<List<ContactMessage>> = repository.getMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setSortType(type: SortType) { _sortType.value = type }
    fun setTab(tab: MainTab) { _currentTab.value = tab }

    fun clearVisitors() {
        repository.clearVisitors()
    }

    fun clearMessages() {
        repository.clearMessages()
    }

    fun playNotificationSound() {
        toneGenerator.startTone(ToneGenerator.TONE_PROP_ACK, 200)
    }

    private fun filterVisitors(visitors: List<Visitor>, sortType: SortType): List<Visitor> {
        val now = Calendar.getInstance()
        return visitors.filter { visitor ->
            val visitorDate = parseTimestamp(visitor.timestamp) ?: return@filter false
            when (sortType) {
                SortType.DAILY -> isSameDay(now, visitorDate)
                SortType.MONTHLY -> isSameMonth(now, visitorDate)
                SortType.YEARLY -> isSameYear(now, visitorDate)
            }
        }
    }

    private fun parseTimestamp(timestamp: String?): Calendar? {
        if (timestamp == null) return null
        return try {
            val date = isoFormat.parse(timestamp)
            Calendar.getInstance().apply { time = date!! }
        } catch (e: Exception) {
            null
        }
    }

    private fun isSameDay(cal1: Calendar, cal2: Calendar): Boolean =
        cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) && cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)

    private fun isSameMonth(cal1: Calendar, cal2: Calendar): Boolean =
        cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) && cal1.get(Calendar.MONTH) == cal2.get(Calendar.MONTH)

    private fun isSameYear(cal1: Calendar, cal2: Calendar): Boolean =
        cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR)

    override fun onCleared() {
        super.onCleared()
        toneGenerator.release()
    }
}
