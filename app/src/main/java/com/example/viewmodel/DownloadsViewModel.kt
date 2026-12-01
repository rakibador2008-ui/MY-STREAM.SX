package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.DownloadEntity
import com.example.data.repository.DownloadRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DownloadsViewModel(
  private val downloadRepository: DownloadRepository,
) : ViewModel() {

  val downloadsFlow: StateFlow<List<DownloadEntity>> =
    downloadRepository.downloadsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = emptyList(),
    )

  fun deleteDownload(downloadId: String) {
    viewModelScope.launch {
      downloadRepository.deleteDownload(downloadId)
    }
  }

  fun clearAll() {
    viewModelScope.launch {
      downloadRepository.clearAllDownloads()
    }
  }
}
