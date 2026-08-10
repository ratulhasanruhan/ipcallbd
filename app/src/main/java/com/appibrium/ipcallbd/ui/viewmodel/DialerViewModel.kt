package com.appibrium.ipcallbd.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.appibrium.ipcallbd.IpCallApp
import com.appibrium.ipcallbd.core.Contact
import com.appibrium.ipcallbd.data.db.CallLogEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DialerViewModel : ViewModel() {

    private val container = IpCallApp.instance.container

    private val _number = MutableStateFlow("")
    val number: StateFlow<String> = _number.asStateFlow()

    private val _contacts = MutableStateFlow<List<Contact>>(emptyList())
    val contacts: StateFlow<List<Contact>> = _contacts.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    val registration = container.sip.registration

    val recents: StateFlow<List<CallLogEntity>> =
        container.callHistory.all().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val missed: StateFlow<List<CallLogEntity>> =
        container.callHistory.missed().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun press(digit: Char) {
        if (_number.value.length < 20) _number.value += digit
    }

    fun backspace() {
        _number.value = _number.value.dropLast(1)
    }

    fun clear() { _number.value = "" }

    fun onQuery(value: String) { _query.value = value }

    fun loadContacts() {
        viewModelScope.launch { _contacts.value = container.contacts.load() }
    }

    fun call(number: String = _number.value) {
        if (number.isBlank()) return
        container.sip.call(number)
    }
}
