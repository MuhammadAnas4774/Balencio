package com.balencio.app.ui.kit

import android.app.Application
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.Fragment
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.balencio.app.R
import com.balencio.app.data.Repos
import com.balencio.app.data.repository.SaveResult
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

/** Something that should happen once, even if the screen is drawn again. */
class Once<out T : Any>(private val content: T) {
    private var taken = false
    fun take(): T? = if (taken) null else content.also { taken = true }
}

/** Saves a form one time only, however often the button is tapped, and reports when it is really done. */
abstract class FormViewModel(app: Application) : AndroidViewModel(app) {
    protected val repos = Repos(app)
    private val _saving = MutableLiveData(false)
    private val _result = MutableLiveData<Once<SaveResult>>()
    private var saved = false
    val saving: LiveData<Boolean> = _saving
    val result: LiveData<Once<SaveResult>> = _result

    protected fun saveOnce(block: suspend () -> SaveResult) {
        if (saved || _saving.value == true) return
        _saving.value = true
        viewModelScope.launch {
            val result = try { block() } finally { _saving.value = false }
            saved = result is SaveResult.Saved
            _result.value = Once(result)
        }
    }
}

/** The form closes only after the save has finished. */
fun Fragment.bindForm(
    vm: FormViewModel, button: MaterialButton, onDuplicate: (Long) -> Unit = {}, onSaved: (Long) -> Unit
) {
    vm.saving.observe(viewLifecycleOwner) { button.isEnabled = !it }
    vm.result.observe(viewLifecycleOwner) { once ->
        when (val result = once.take()) {
            is SaveResult.Saved -> onSaved(result.id)
            is SaveResult.Duplicate -> onDuplicate(result.existingId)
            null -> Unit
        }
    }
}

/** Asks before Back throws away what was typed. */
fun Fragment.askBeforeLeaving(isChanged: () -> Boolean) {
    val dispatcher = requireActivity().onBackPressedDispatcher
    dispatcher.addCallback(viewLifecycleOwner, object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            fun leave() { isEnabled = false; dispatcher.onBackPressed() }
            if (!isChanged()) return leave()
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.leave_title)
                .setMessage(R.string.leave_text)
                .setNegativeButton(R.string.leave_stay, null)
                .setPositiveButton(R.string.leave_go) { _, _ -> leave() }
                .show()
        }
    })
}
