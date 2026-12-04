package com.example.krations.inventory.ui.category

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.krations.core.state.STOP_TIMEOUT
import com.example.krations.inventory.domain.CategoryRepository
import com.example.krations.inventory.domain.DeleteCategoryResult
import com.example.krations.inventory.domain.model.Category
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * the category editor: one form for a new category and for an existing one
 * @param categoryRepository reads and writes the categories
 */
class CategoryEditViewModel(
    private val categoryRepository: CategoryRepository,
) : ViewModel() {

    private val draft = MutableStateFlow(CategoryEditUiState())

    private var loadedCategory: Category? = null

    private val backEvents = Channel<Unit>(Channel.CONFLATED)

    /**
     * tells the screen to go back, sent after a save or a delete went through
     */
    val navigateBackEvent = backEvents.receiveAsFlow()

    /**
     * what the editor shows, the draft of the category being added or edited
     */
    val uiState: StateFlow<CategoryEditUiState> = draft.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT),
        initialValue = CategoryEditUiState(),
    )

    /**
     * fills the form with a category, or with an empty one when there is no id
     * @param categoryId the category to edit, null when adding one
     */
    fun load(categoryId: String?) {
        while (backEvents.tryReceive().isSuccess) {
            // A back event queued but never consumed must not pop the screen we are opening now.
        }
        loadedCategory = null
        draft.value = CategoryEditUiState(isCreate = categoryId == null, isLoading = true)

        viewModelScope.launch {
            val category = categoryId?.let { categoryRepository.getCategory(it) }
            loadedCategory = category

            draft.value = if (category == null) {
                CategoryEditUiState(isCreate = true)
            } else {
                CategoryEditUiState(
                    isCreate = false,
                    name = category.name,
                    iconName = category.iconName,
                )
            }
        }
    }

    /**
     * changes the name, which also clears the message about a refused delete
     * @param value what was typed
     */
    fun onNameChange(value: String) {
        draft.value = draft.value.copy(name = value, deleteBlockedCount = null)
    }

    fun onIconChange(value: String) {
        draft.value = draft.value.copy(iconName = value)
    }

    /**
     * hides the message about the refused delete
     */
    fun onBlockedMessageDismissed() {
        draft.value = draft.value.copy(deleteBlockedCount = null)
    }

    /**
     * creates the category or updates the loaded one, the name is trimmed before it is stored
     */
    fun save() {
        val state = draft.value
        if (!state.canSave) return
        val name = state.name.trim()

        viewModelScope.launch {
            val existing = loadedCategory
            if (existing == null) {
                categoryRepository.addCategory(name = name, iconName = state.iconName)
            } else {
                categoryRepository.updateCategory(existing.copy(name = name, iconName = state.iconName))
            }

            backEvents.trySend(Unit)
        }
    }

    /**
     * deletes the category, which is refused while products still use it
     */
    fun delete() {
        val id = loadedCategory?.id ?: return
        viewModelScope.launch {
            when (val result = categoryRepository.deleteCategory(id)) {
                DeleteCategoryResult.Deleted -> backEvents.trySend(Unit)

                is DeleteCategoryResult.Blocked ->
                    draft.value = draft.value.copy(deleteBlockedCount = result.productCount)
            }
        }
    }
}
