package com.example.locknote.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.locknote.data.SecureImage
import com.example.locknote.repository.ImageRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GalleryViewModel(private val repository: ImageRepository) : ViewModel() {

    val images: StateFlow<List<SecureImage>> = repository.getAllImages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectionMode = kotlinx.coroutines.flow.MutableStateFlow(false)
    val selectionMode: StateFlow<Boolean> = _selectionMode

    private val _selectedImages = kotlinx.coroutines.flow.MutableStateFlow<Set<Int>>(emptySet())
    val selectedImages: StateFlow<Set<Int>> = _selectedImages

    fun addImage(uri: Uri) {
        viewModelScope.launch {
            repository.addImage(uri)
        }
    }

    fun deleteImage(image: SecureImage) {
        viewModelScope.launch {
            repository.deleteImage(image)
        }
    }

    fun toggleSelection(imageId: Int) {
        val currentSelection = _selectedImages.value.toMutableSet()
        if (currentSelection.contains(imageId)) {
            currentSelection.remove(imageId)
        } else {
            currentSelection.add(imageId)
        }
        _selectedImages.value = currentSelection
        
        if (currentSelection.isEmpty()) {
            _selectionMode.value = false
        } else {
            _selectionMode.value = true
        }
    }

    fun clearSelection() {
        _selectedImages.value = emptySet()
        _selectionMode.value = false
    }

    fun deleteSelectedImages(onSuccess: () -> Unit) {
        viewModelScope.launch {
            val selectedIds = _selectedImages.value
            val allImages = images.value
            
            val imagesToDelete = allImages.filter { selectedIds.contains(it.id) }
            
            imagesToDelete.forEach { image ->
                repository.deleteImage(image)
            }
            clearSelection()
            onSuccess()
        }
    }
}

class GalleryViewModelFactory(private val repository: ImageRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(GalleryViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return GalleryViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
